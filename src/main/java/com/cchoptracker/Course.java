package com.cchoptracker;

import net.runelite.api.coords.WorldPoint;

/**
 * Areas of the Wilderness Agility Course.
 *
 * Lap = the player reached the north part (rope swing / stepping stones) and
 * then arrives at the bottom left after the rocks (end of the lap).
 *
 * Coordinates are approximate.
 */
final class Course
{
	// Whole course (inside the walls, north of the gate)
	static final int MIN_X = 2988;
	static final int MAX_X = 3012;
	static final int MIN_Y = 3932;
	static final int MAX_Y = 3967;

	// North: rope swing / stepping stones
	static final int FAR_MIN_Y = 3956;

	// End of lap: bottom left after the rocks
	static final int END_MAX_X = 2999;
	static final int END_MAX_Y = 3936;

	private Course()
	{
	}

	static boolean inCourse(WorldPoint p)
	{
		return p.getPlane() == 0
			&& p.getX() >= MIN_X && p.getX() <= MAX_X
			&& p.getY() >= MIN_Y && p.getY() <= MAX_Y;
	}

	static boolean far(WorldPoint p)
	{
		return inCourse(p) && p.getY() >= FAR_MIN_Y;
	}

	static boolean lapEnd(WorldPoint p)
	{
		return inCourse(p) && p.getX() <= END_MAX_X && p.getY() <= END_MAX_Y;
	}
}
