package com.cchoptracker;

import com.google.gson.Gson;
import com.google.inject.Provides;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.inject.Inject;
import javax.swing.SwingUtilities;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.api.FriendsChatManager;
import net.runelite.api.FriendsChatMember;
import net.runelite.api.GameState;
import net.runelite.api.Player;
import net.runelite.api.WorldView;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.client.chat.ChatColorType;
import net.runelite.client.chat.ChatMessageBuilder;
import net.runelite.client.chat.ChatMessageManager;
import net.runelite.client.chat.QueuedMessage;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.ClientToolbar;
import net.runelite.client.ui.NavigationButton;
import net.runelite.client.ui.overlay.OverlayManager;
import net.runelite.client.util.Text;
import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.HttpUrl;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

@Slf4j
@PluginDescriptor(
	name = "CC Hop Tracker",
	description = "Counts laps on the Wilderness Agility Course and shows which world friends chat members hop to",
	tags = {"cc", "friends chat", "hop", "world", "discord", "agility", "wilderness"}
)
public class CcHopTrackerPlugin extends Plugin
{
	/** How long a member may be gone from the friends chat and still count as a hop. */
	private static final long REJOIN_WINDOW_MS = 120_000;
	/** Gone from the friends chat this long = logged out. */
	private static final long LOGOUT_AFTER_MS = 30_000;
	/** Time after leaving through the gate in which a logout / hop still counts. */
	private static final long GATE_WINDOW_MS = 10_000;
	/** Runners not seen for this long are forgotten. */
	private static final long FORGET_RUNNER_MS = 15 * 60_000;
	/** Ticks after login / own hop in which state is only re-read. */
	private static final int SETTLE_TICKS = 5;
	private static final MediaType JSON = MediaType.parse("application/json; charset=utf-8");

	@Inject private Client client;
	@Inject private CcHopTrackerConfig config;
	@Inject private ConfigManager configManager;
	@Inject private ClientToolbar clientToolbar;
	@Inject private OverlayManager overlayManager;
	@Inject private RunnerOverlay runnerOverlay;
	@Inject private ChatMessageManager chatMessageManager;
	@Inject private OkHttpClient okHttpClient;
	@Inject private Gson gson;

	private static final class Seen
	{
		final int world;
		final long lastSeen;

		Seen(int world, long lastSeen)
		{
			this.world = world;
			this.lastSeen = lastSeen;
		}
	}

	/** Friends chat members: name -> last world. */
	private final Map<String, Seen> ccSeen = new HashMap<>();
	/** Players on the agility course: name -> laps etc. */
	private final Map<String, Runner> runners = new HashMap<>();
	private final Deque<HopEntry> hops = new ArrayDeque<>();
	private int settleTicks = SETTLE_TICKS;

	private CcHopTrackerPanel panel;
	private NavigationButton navButton;

	@Provides
	CcHopTrackerConfig provideConfig(ConfigManager configManager)
	{
		return configManager.getConfig(CcHopTrackerConfig.class);
	}

	@Override
	protected void startUp()
	{
		panel = new CcHopTrackerPanel(this::toggleOverlay, config::showOverlay, this::clearAll);
		navButton = NavigationButton.builder()
			.tooltip("CC Hop Tracker")
			.icon(createIcon())
			.priority(7)
			.panel(panel)
			.build();
		clientToolbar.addNavigation(navButton);
		overlayManager.add(runnerOverlay);
		settleTicks = SETTLE_TICKS;
	}

	@Override
	protected void shutDown()
	{
		overlayManager.remove(runnerOverlay);
		clientToolbar.removeNavigation(navButton);
		panel.dispose();
		panel = null;
		ccSeen.clear();
		runners.clear();
		hops.clear();
	}

	Runner getRunner(String name)
	{
		return runners.get(key(name));
	}

	@Subscribe
	public void onGameStateChanged(GameStateChanged event)
	{
		if (event.getGameState() == GameState.HOPPING || event.getGameState() == GameState.LOGIN_SCREEN)
		{
			// You changed world / logged out yourself: the runners belong to
			// the old world, so start over.
			runners.clear();
		}
		if (event.getGameState() != GameState.LOGGED_IN)
		{
			settleTicks = SETTLE_TICKS;
		}
	}

	@Subscribe
	public void onGameTick(GameTick tick)
	{
		long now = System.currentTimeMillis();
		boolean record = settleTicks == 0;
		if (settleTicks > 0)
		{
			settleTicks--;
		}

		trackCourse(now);

		FriendsChatManager fcm = client.getFriendsChatManager();
		if (fcm != null && isWatchedCc(fcm))
		{
			trackCc(fcm, now, record);
		}
		else if (!ccSeen.isEmpty())
		{
			// Not (or no longer) in the watched friends chat -> re-read on next join
			ccSeen.clear();
			settleTicks = SETTLE_TICKS;
		}

		pushToPanel();
	}

	// ---------------------------------------------------------------- Course

	private void trackCourse(long now)
	{
		WorldView wv = client.getTopLevelWorldView();
		Player local = client.getLocalPlayer();
		if (wv == null || local == null)
		{
			return;
		}

		Set<String> visibleNow = new HashSet<>();
		for (Player p : wv.players())
		{
			if (p == null || p == local || p.getName() == null)
			{
				continue;
			}
			WorldPoint wp = p.getWorldLocation();
			boolean inCourse = Course.inCourse(wp);
			String k = key(p.getName());
			Runner r = runners.get(k);

			if (r == null)
			{
				if (!inCourse)
				{
					continue;
				}
				r = new Runner(Text.toJagexName(p.getName()));
				runners.put(k, r);
			}

			if (inCourse)
			{
				if (r.exited)
				{
					// Was outside and came back -> starts from zero
					r.exited = false;
					r.resetLaps();
				}
				if (Course.far(wp))
				{
					r.reachedFar = true;
				}
				else if (r.reachedFar && Course.lapEnd(wp))
				{
					r.laps++;
					r.reachedFar = false;
				}
			}
			else if (!r.exited)
			{
				// Just walked out through the gate -> the 10 seconds start now
				r.exited = true;
				r.exitedAt = now;
			}

			r.visible = true;
			r.lastSeen = now;
			r.seenWorld = client.getWorld();
			visibleNow.add(k);
		}

		for (Map.Entry<String, Runner> e : runners.entrySet())
		{
			if (!visibleNow.contains(e.getKey()))
			{
				e.getValue().visible = false;
			}
		}
		runners.values().removeIf(r -> !r.visible && now - r.lastSeen > FORGET_RUNNER_MS);
	}

	// ---------------------------------------------------------------- Friends chat

	private void trackCc(FriendsChatManager fcm, long now, boolean record)
	{
		Set<String> present = new HashSet<>();

		for (FriendsChatMember member : fcm.getMembers())
		{
			if (member == null || member.getName() == null)
			{
				continue;
			}
			String name = Text.toJagexName(member.getName());
			String k = key(name);
			int world = member.getWorld();
			present.add(k);

			Seen prev = ccSeen.get(k);
			if (record && prev != null && prev.world > 0 && world > 0 && prev.world != world
				&& now - prev.lastSeen <= REJOIN_WINDOW_MS
				&& !(config.ignoreSelf() && isLocalPlayer(name)))
			{
				onCcHop(name, prev.world, world, prev.lastSeen, now);
			}
			ccSeen.put(k, new Seen(world, now));
		}

		// Runner left through the gate, vanished from the friends chat within
		// 10s and did not come back = "logged out at the gate"
		if (record)
		{
			for (Map.Entry<String, Runner> e : runners.entrySet())
			{
				Runner r = e.getValue();
				Seen s = ccSeen.get(e.getKey());
				if (!r.alerted && s != null && !present.contains(e.getKey())
					&& isGateExit(r, s.lastSeen)
					&& now - s.lastSeen >= LOGOUT_AFTER_MS)
				{
					r.alerted = true;
					r.loggedOutAtGate = true;
					addEntry(new HopEntry(HopEntry.Kind.GATE, r.name, r.seenWorld, -1, r.laps, now));
				}
			}
		}

		ccSeen.entrySet().removeIf(e -> !present.contains(e.getKey())
			&& now - e.getValue().lastSeen > REJOIN_WINDOW_MS);
	}

	/** Left through the gate with enough laps, and was gone within 10s. */
	private boolean isGateExit(Runner r, long goneAt)
	{
		return r.exited && r.laps >= config.minLaps()
			&& goneAt >= r.exitedAt - 1_000
			&& goneAt - r.exitedAt <= GATE_WINDOW_MS;
	}

	/**
	 * @param goneAt last time the member was still seen on the old world
	 */
	private void onCcHop(String name, int from, int to, long goneAt, long now)
	{
		Runner r = runners.get(key(name));

		if (r != null)
		{
			// 1) Hopped INSIDE the course (did not leave first)
			if (!r.exited && !r.alerted && r.laps >= config.minLaps())
			{
				addEntry(new HopEntry(HopEntry.Kind.RUNNER_HOP, r.name, from, to, r.laps, now));
				runners.remove(key(name));
				return;
			}

			// 2) Left through the gate and hopped within 10s
			//    (or "logged out at the gate" was already reported, now the world is known)
			if (r.loggedOutAtGate || (!r.alerted && isGateExit(r, goneAt)))
			{
				addEntry(new HopEntry(HopEntry.Kind.GATE, r.name, from, to, r.laps, now));
				runners.remove(key(name));
				return;
			}
		}

		if (!passesWorldFilter(from, to))
		{
			return;
		}
		int laps = (r != null && !r.exited) ? r.laps : -1;
		addEntry(new HopEntry(HopEntry.Kind.HOP, name, from, to, laps, now));
	}

	private void addEntry(HopEntry entry)
	{
		hops.addFirst(entry);
		while (hops.size() > config.maxEntries())
		{
			hops.removeLast();
		}

		if (entry.isAlert() && config.chatMessage())
		{
			String msg = new ChatMessageBuilder()
				.append(ChatColorType.HIGHLIGHT)
				.append("[Agility] ")
				.append(ChatColorType.NORMAL)
				.append(entry.shortText())
				.build();
			chatMessageManager.queue(QueuedMessage.builder()
				.type(ChatMessageType.CONSOLE)
				.runeLiteFormattedMessage(msg)
				.build());
		}

		if (entry.isAlert() || config.allHopsToDiscord())
		{
			sendWebhook(entry);
		}
	}

	// ---------------------------------------------------------------- Discord

	private void sendWebhook(HopEntry e)
	{
		String url = config.webhookUrl().trim();
		if (url.isEmpty())
		{
			return;
		}
		HttpUrl httpUrl = HttpUrl.parse(url);
		if (httpUrl == null)
		{
			log.warn("Invalid webhook URL");
			return;
		}

		// <t:...:R> is shown by Discord as "30 seconds ago" and keeps counting
		String when = "<t:" + (e.timestamp / 1000) + ":R>";
		String name = escapeMarkdown(e.name);
		String content;
		switch (e.kind)
		{
			case RUNNER_HOP:
				content = String.format("🏃 **%s** — **%d laps** — w%d → **w%d** (%s)",
					name, e.laps, e.fromWorld, e.toWorld, when);
				break;
			case GATE:
				if (e.toWorld > 0)
				{
					content = String.format("🚪 **%s** — **%d laps** — logged out at the gate — w%d → **w%d** (%s)",
						name, e.laps, e.fromWorld, e.toWorld, when);
				}
				else
				{
					content = String.format("🚪 **%s** — **%d laps** — logged out at the gate — was on w%d, new world unknown yet (%s)",
						name, e.laps, e.fromWorld, when);
				}
				break;
			default:
				content = String.format("**%s** w%d → w%d (%s)", name, e.fromWorld, e.toWorld, when);
		}

		Map<String, Object> body = new HashMap<>();
		body.put("content", content);
		body.put("allowed_mentions", Collections.singletonMap("parse", Collections.emptyList()));

		Request request = new Request.Builder()
			.url(httpUrl)
			.post(RequestBody.create(JSON, gson.toJson(body)))
			.build();

		okHttpClient.newCall(request).enqueue(new Callback()
		{
			@Override
			public void onFailure(Call call, IOException ex)
			{
				log.warn("Discord webhook failed", ex);
			}

			@Override
			public void onResponse(Call call, Response response)
			{
				if (!response.isSuccessful())
				{
					log.warn("Discord webhook response: {}", response.code());
				}
				response.close();
			}
		});
	}

	// ---------------------------------------------------------------- Panel

	private void toggleOverlay()
	{
		configManager.setConfiguration(CcHopTrackerConfig.GROUP, "showOverlay", !config.showOverlay());
	}

	private void clearAll()
	{
		hops.clear();
		runners.clear();
		pushToPanel();
	}

	private void pushToPanel()
	{
		CcHopTrackerPanel p = panel;
		if (p == null)
		{
			return;
		}
		int min = config.minLaps();
		List<CcHopTrackerPanel.RunnerRow> rows = new ArrayList<>();
		List<Runner> sorted = new ArrayList<>(runners.values());
		sorted.sort(Comparator.comparingInt((Runner r) -> r.laps).reversed());
		for (Runner r : sorted)
		{
			rows.add(new CcHopTrackerPanel.RunnerRow(r.name, r.laps, r.status(), r.laps >= min));
		}
		List<HopEntry> copy = new ArrayList<>(hops);
		SwingUtilities.invokeLater(() -> p.setData(rows, copy));
	}

	// ---------------------------------------------------------------- Helpers

	private boolean isWatchedCc(FriendsChatManager fcm)
	{
		String wanted = normalize(config.ccName());
		if (wanted.isEmpty())
		{
			return true;
		}
		return wanted.equals(normalize(fcm.getOwner())) || wanted.equals(normalize(fcm.getName()));
	}

	private boolean passesWorldFilter(int from, int to)
	{
		String raw = config.watchedWorlds().trim();
		if (raw.isEmpty())
		{
			return true;
		}
		for (String part : raw.split(","))
		{
			String p = part.trim().toLowerCase().replace("w", "");
			if (p.isEmpty())
			{
				continue;
			}
			try
			{
				int w = Integer.parseInt(p);
				if (w == from || w == to)
				{
					return true;
				}
			}
			catch (NumberFormatException ignored)
			{
			}
		}
		return false;
	}

	private boolean isLocalPlayer(String name)
	{
		Player local = client.getLocalPlayer();
		return local != null && local.getName() != null
			&& Text.toJagexName(local.getName()).equalsIgnoreCase(name);
	}

	private static String key(String name)
	{
		return Text.toJagexName(name).toLowerCase();
	}

	private static String normalize(String s)
	{
		if (s == null)
		{
			return "";
		}
		return Text.toJagexName(s).toLowerCase().replace(" ", "").replace("_", "").replace("-", "");
	}

	private static String escapeMarkdown(String s)
	{
		return s.replaceAll("([*_~`|>\\\\])", "\\\\$1");
	}

	private static BufferedImage createIcon()
	{
		BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = img.createGraphics();
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g.setColor(new Color(0x2E7D32));
		g.fillOval(0, 0, 16, 16);
		g.setColor(Color.WHITE);
		g.setFont(new Font("SansSerif", Font.BOLD, 10));
		g.drawString("W", 3, 12);
		g.dispose();
		return img;
	}
}
