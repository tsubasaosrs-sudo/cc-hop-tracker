package com.cchoptracker;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.Range;

@ConfigGroup(CcHopTrackerConfig.GROUP)
public interface CcHopTrackerConfig extends Config
{
	String GROUP = "cchoptracker";

	@ConfigItem(
		keyName = "ccName",
		name = "CC Name",
		description = "Name/Owner des Friends Chats (leer = jeder CC)",
		position = 1
	)
	default String ccName()
	{
		return "agilitycc";
	}

	@Range(min = 1, max = 500)
	@ConfigItem(
		keyName = "minLaps",
		name = "Min. Runden fuer Alarm",
		description = "Ab so vielen Runden gibt es einen Alarm, wenn der Spieler hoppt / sich ausloggt",
		position = 2
	)
	default int minLaps()
	{
		return 10;
	}

	@ConfigItem(
		keyName = "showOverlay",
		name = "Runden ueber Spielern",
		description = "Rundenzahl ueber den Spielern im Kurs anzeigen",
		position = 3
	)
	default boolean showOverlay()
	{
		return true;
	}

	@ConfigItem(
		keyName = "webhookUrl",
		name = "Discord Webhook URL",
		description = "Discord-Kanal > Einstellungen > Integrationen > Webhooks > URL kopieren",
		secret = true,
		position = 4
	)
	default String webhookUrl()
	{
		return "";
	}

	@ConfigItem(
		keyName = "allHopsToDiscord",
		name = "Alle Hops an Discord",
		description = "Aus = nur Alarme (Laeufer mit genug Runden). An = auch normale CC-Hops",
		position = 5
	)
	default boolean allHopsToDiscord()
	{
		return false;
	}

	@ConfigItem(
		keyName = "watchedWorlds",
		name = "Welten-Filter (normale Hops)",
		description = "Komma-getrennt, z.B. 318,319. Gilt fuer normale CC-Hops. Leer = alle Welten",
		position = 6
	)
	default String watchedWorlds()
	{
		return "318,319";
	}

	@ConfigItem(
		keyName = "chatMessage",
		name = "Im Chat anzeigen",
		description = "Alarme als Nachricht in deiner Chatbox anzeigen (nur fuer dich sichtbar)",
		position = 7
	)
	default boolean chatMessage()
	{
		return true;
	}

	@ConfigItem(
		keyName = "ignoreSelf",
		name = "Eigene Hops ignorieren",
		description = "Deine eigenen Hops nicht loggen",
		position = 8
	)
	default boolean ignoreSelf()
	{
		return true;
	}

	@Range(min = 5, max = 500)
	@ConfigItem(
		keyName = "maxEntries",
		name = "Max. Eintraege",
		description = "Wie viele Hops in der Liste bleiben",
		position = 9
	)
	default int maxEntries()
	{
		return 50;
	}
}
