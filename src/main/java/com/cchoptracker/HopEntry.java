package com.cchoptracker;

final class HopEntry
{
	enum Kind
	{
		/** Normal friends chat hop (not a known runner). */
		HOP,
		/** Runner with many laps changed world inside the course. */
		RUNNER_HOP,
		/** Runner left through the gate and was gone within 10s (logout / hop). */
		GATE
	}

	final Kind kind;
	final String name;
	final int fromWorld;
	/** -1 if not known yet (logout). */
	final int toWorld;
	/** -1 = unknown. */
	final int laps;
	final long timestamp;

	HopEntry(Kind kind, String name, int fromWorld, int toWorld, int laps, long timestamp)
	{
		this.kind = kind;
		this.name = name;
		this.fromWorld = fromWorld;
		this.toWorld = toWorld;
		this.laps = laps;
		this.timestamp = timestamp;
	}

	boolean isAlert()
	{
		return kind != Kind.HOP;
	}

	String shortText()
	{
		String lapText = laps >= 0 ? " (" + laps + " laps)" : "";
		if (kind == Kind.GATE)
		{
			return name + lapText + " logged out at the gate "
				+ (toWorld > 0 ? "w" + fromWorld + " -> w" + toWorld : "(w" + fromWorld + ", new world unknown)");
		}
		return name + lapText + " w" + fromWorld + " -> w" + toWorld;
	}

	static String ago(long timestamp, long now)
	{
		long s = Math.max(0, (now - timestamp) / 1000);
		if (s < 60)
		{
			return s + "s ago";
		}
		if (s < 3600)
		{
			return (s / 60) + " min ago";
		}
		return (s / 3600) + " h ago";
	}
}
