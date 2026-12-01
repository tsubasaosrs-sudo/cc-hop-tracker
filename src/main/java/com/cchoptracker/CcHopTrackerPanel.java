package com.cchoptracker;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.awt.Toolkit;
import java.awt.datatransfer.StringSelection;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.Timer;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.PluginPanel;

class CcHopTrackerPanel extends PluginPanel
{
	/** Schnappschuss eines Laeufers fuer die Anzeige. */
	static final class RunnerRow
	{
		final String name;
		final int laps;
		final String status;
		final boolean enough;

		RunnerRow(String name, int laps, String status, boolean enough)
		{
			this.name = name;
			this.laps = laps;
			this.status = status;
			this.enough = enough;
		}
	}

	private final JPanel runnerList = new JPanel();
	private final JPanel hopList = new JPanel();
	private final JButton toggle = new JButton();
	private final BooleanSupplier overlayOn;
	private final Timer refreshTimer;

	private List<HopEntry> entries = new ArrayList<>();
	private List<RunnerRow> runners = new ArrayList<>();

	CcHopTrackerPanel(Runnable onToggleOverlay, BooleanSupplier overlayOn, Runnable onClear)
	{
		this.overlayOn = overlayOn;
		setLayout(new BorderLayout(0, 8));
		setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

		toggle.addActionListener(e ->
		{
			onToggleOverlay.run();
			updateToggleText(overlayOn.getAsBoolean());
		});
		updateToggleText(overlayOn.getAsBoolean());

		JButton clear = new JButton("Listen leeren");
		clear.addActionListener(e -> onClear.run());

		JPanel buttons = new JPanel(new GridLayout(2, 1, 0, 4));
		buttons.add(toggle);
		buttons.add(clear);

		runnerList.setLayout(new BoxLayout(runnerList, BoxLayout.Y_AXIS));
		hopList.setLayout(new BoxLayout(hopList, BoxLayout.Y_AXIS));

		JPanel content = new JPanel();
		content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
		content.add(title("Spieler im Kurs"));
		content.add(runnerList);
		content.add(title("Hops (neueste oben)"));
		content.add(hopList);

		add(buttons, BorderLayout.NORTH);
		add(content, BorderLayout.CENTER);

		rebuild();
		refreshTimer = new Timer(1000, e -> rebuild());
		refreshTimer.start();
	}

	void setData(List<RunnerRow> runners, List<HopEntry> entries)
	{
		this.runners = runners;
		this.entries = entries;
		rebuild();
	}

	void dispose()
	{
		refreshTimer.stop();
	}

	private void updateToggleText(boolean on)
	{
		toggle.setText(on ? "Spieler anzeigen: AN" : "Spieler anzeigen: AUS");
	}

	private static JPanel title(String text)
	{
		JLabel l = new JLabel(text);
		l.setFont(FontManager.getRunescapeBoldFont());
		JPanel p = new JPanel(new BorderLayout());
		p.setBorder(BorderFactory.createEmptyBorder(8, 0, 4, 0));
		p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
		p.add(l);
		return p;
	}

	private void rebuild()
	{
		updateToggleText(overlayOn.getAsBoolean());
		long now = System.currentTimeMillis();

		runnerList.removeAll();
		if (runners.isEmpty())
		{
			runnerList.add(new JLabel("Niemand im Kurs gesehen."));
		}
		for (RunnerRow r : runners)
		{
			Color c = r.enough ? Color.GREEN : Color.YELLOW;
			runnerList.add(row(r.name, r.laps + " Runden  •  " + r.status, c, r.name + " " + r.laps + " Runden"));
		}

		hopList.removeAll();
		if (entries.isEmpty())
		{
			hopList.add(new JLabel("Noch keine Hops erkannt."));
		}
		for (HopEntry e : entries)
		{
			String detail;
			if (e.kind == HopEntry.Kind.GATE)
			{
				detail = "logged out at the gate  "
					+ (e.toWorld > 0 ? "w" + e.fromWorld + " → w" + e.toWorld : "(w" + e.fromWorld + ", Welt ?)");
			}
			else
			{
				detail = "w" + e.fromWorld + " → w" + e.toWorld;
			}
			if (e.laps >= 0)
			{
				detail = e.laps + " Runden  •  " + detail;
			}
			detail += "  •  " + HopEntry.ago(e.timestamp, now);
			Color c = e.isAlert() ? Color.ORANGE : Color.WHITE;
			hopList.add(row(e.name, detail, c, e.shortText()));
		}

		revalidate();
		repaint();
	}

	private JPanel row(String name, String detail, Color nameColor, String copyText)
	{
		JPanel row = new JPanel(new BorderLayout());
		row.setBackground(ColorScheme.DARKER_GRAY_COLOR);
		row.setBorder(BorderFactory.createEmptyBorder(4, 6, 4, 6));
		row.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		row.setToolTipText("Klicken zum Kopieren");

		JLabel n = new JLabel(name);
		n.setFont(FontManager.getRunescapeBoldFont());
		n.setForeground(nameColor);
		JLabel d = new JLabel(detail);
		d.setFont(FontManager.getRunescapeSmallFont());
		d.setForeground(ColorScheme.LIGHT_GRAY_COLOR);

		row.add(n, BorderLayout.NORTH);
		row.add(d, BorderLayout.SOUTH);
		row.addMouseListener(new MouseAdapter()
		{
			@Override
			public void mouseClicked(MouseEvent ev)
			{
				Toolkit.getDefaultToolkit().getSystemClipboard()
					.setContents(new StringSelection(copyText), null);
			}
		});

		JPanel wrap = new JPanel(new BorderLayout());
		wrap.setBorder(BorderFactory.createEmptyBorder(0, 0, 4, 0));
		wrap.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
		wrap.add(row);
		return wrap;
	}
}
