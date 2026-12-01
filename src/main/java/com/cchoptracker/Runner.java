package com.cchoptracker;

/** A player seen on the agility course. */
final class Runner
{
	final String name;
	int laps;
	/** Reached the north part since the last counted lap. */
	boolean reachedFar;
	/** Walked out through the gate (no longer on the course). */
	boolean exited;
	/** Time when the player walked out through the gate. */
	long exitedAt;
	/** "Logged out at the gate" was reported, new world not known yet. */
	boolean loggedOutAtGate;
	/** Currently visible on screen. */
	boolean visible;
	long lastSeen;
	/** Your world when the player was last seen. */
	int seenWorld;
	/** An alert was already sent for this player. */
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
			return "left";
		}
		return visible ? "on course" : "not visible";
	}
}
