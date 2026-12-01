package com.cchoptracker;

/** Ein Spieler, der im Agility-Kurs gesehen wurde. */
final class Runner
{
	final String name;
	int laps;
	/** War seit der letzten gezaehlten Runde schon im Norden. */
	boolean reachedFar;
	/** Ist durch die Tuer raus (nicht mehr im Kurs). */
	boolean exited;
	/** Zeitpunkt, an dem er durchs Tor raus ist. */
	long exitedAt;
	/** "Logged out at the gate" wurde gemeldet, Welt noch unbekannt. */
	boolean loggedOutAtGate;
	/** Gerade auf dem Bildschirm sichtbar. */
	boolean visible;
	long lastSeen;
	/** Deine Welt, als er zuletzt gesehen wurde. */
	int seenWorld;
	/** Fuer diesen Spieler wurde schon ein Alarm geschickt. */
	boolean alerted;

	Runner(String name)
	{
		this.name = name;
	}

	void resetLaps()
	{
		laps = 0;
		reachedFar = false;
		alerted = false;
		loggedOutAtGate = false;
	}

	String status()
	{
		if (exited)
		{
			return "raus";
		}
		return visible ? "im Kurs" : "nicht sichtbar";
	}
}
