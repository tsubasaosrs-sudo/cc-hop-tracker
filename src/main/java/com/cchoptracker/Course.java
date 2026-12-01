package com.cchoptracker;

import net.runelite.api.coords.WorldPoint;

/**
 * Bereiche des Wildnis-Agility-Kurses.
 *
 * Runde = Spieler war im Norden (Seilschwung / Trittsteine) und kommt danach
 * unten links an den Felsen an (Ende der Runde).
 *
 * Die Koordinaten sind ungefaehr. Wenn Runden nicht gezaehlt werden:
 * RuneLite Developer Tools > "Location" einschalten, die echten Koordinaten
 * ablesen und hier anpassen.
 */
final class Course
{
	// Ganzer Kurs (innerhalb der Mauern, noerdlich vom Tor)
	static final int MIN_X = 2988;
	static final int MAX_X = 3012;
	static final int MIN_Y = 3932;
	static final int MAX_Y = 3967;

	// Norden: Seilschwung / Trittsteine
	static final int FAR_MIN_Y = 3956;

	// Ende der Runde: unten links nach den Felsen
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
