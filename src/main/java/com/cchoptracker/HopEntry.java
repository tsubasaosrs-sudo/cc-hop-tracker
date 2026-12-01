package com.cchoptracker;

final class HopEntry
{
	enum Kind
	{
		/** Normaler CC-Hop (kein bekannter Laeufer). */
		HOP,
		/** Laeufer mit vielen Runden hat im Kurs die Welt gewechselt. */
		RUNNER_HOP,
		/** Laeufer ist durchs Tor und war innerhalb von 10s weg (Logout / Hop). */
		GATE
	}

	final Kind kind;
	final String name;
	final int fromWorld;
	/** -1 bei Logout. */
	final int toWorld;
	/** -1 = unbekannt. */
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
		String lapText = laps >= 0 ? " (" + laps + " Runden)" : "";
		if (kind == Kind.GATE)
		{
			return name + lapText + " logged out at the gate "
				+ (toWorld > 0 ? "w" + fromWorld + " -> w" + toWorld : "(w" + fromWorld + ", Welt noch unbekannt)");
		}
		return name + lapText + " w" + fromWorld + " -> w" + toWorld;
	}

	static String ago(long timestamp, long now)
	{
		long s = Math.max(0, (now - timestamp) / 1000);
		if (s < 60)
		{
			return "vor " + s + "s";
		}
		if (s < 3600)
		{
			return "vor " + (s / 60) + " min";
		}
		return "vor " + (s / 3600) + " h";
	}
}
