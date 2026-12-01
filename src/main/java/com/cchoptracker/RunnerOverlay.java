package com.cchoptracker;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import javax.inject.Inject;
import net.runelite.api.Client;
import net.runelite.api.Player;
import net.runelite.api.Point;
import net.runelite.api.WorldView;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;
import net.runelite.client.ui.overlay.OverlayUtil;

/** Zeigt "12 Runden" ueber den Spielern im Kurs. */
class RunnerOverlay extends Overlay
{
	private final Client client;
	private final CcHopTrackerPlugin plugin;
	private final CcHopTrackerConfig config;

	@Inject
	RunnerOverlay(Client client, CcHopTrackerPlugin plugin, CcHopTrackerConfig config)
	{
		this.client = client;
		this.plugin = plugin;
		this.config = config;
		setPosition(OverlayPosition.DYNAMIC);
		setLayer(OverlayLayer.ABOVE_SCENE);
	}

	@Override
	public Dimension render(Graphics2D g)
	{
		if (!config.showOverlay())
		{
			return null;
		}
		WorldView wv = client.getTopLevelWorldView();
		if (wv == null)
		{
			return null;
		}
		for (Player p : wv.players())
		{
			if (p == null || p.getName() == null)
			{
				continue;
			}
			Runner r = plugin.getRunner(p.getName());
			if (r == null)
			{
				continue;
			}
			String text = r.exited ? r.laps + " Runden (raus)" : r.laps + " Runden";
			Color color = r.exited ? Color.GRAY
				: r.laps >= config.minLaps() ? Color.GREEN : Color.YELLOW;
			Point loc = p.getCanvasTextLocation(g, text, p.getLogicalHeight() + 40);
			if (loc != null)
			{
				OverlayUtil.renderTextLocation(g, loc, text, color);
			}
		}
		return null;
	}
}
