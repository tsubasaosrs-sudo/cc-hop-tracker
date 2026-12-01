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
		name = "Friends chat name",
		description = "Name/owner of the friends chat to watch (empty = any friends chat)",
		position = 1
	)
	default String ccName()
	{
		return "agilitycc";
	}

	@Range(min = 1, max = 500)
	@ConfigItem(
		keyName = "minLaps",
		name = "Min. laps for alert",
		description = "Create an alert when a player with at least this many laps hops or logs out at the gate",
		position = 2
	)
	default int minLaps()
	{
		return 10;
	}

	@ConfigItem(
		keyName = "showOverlay",
		name = "Show laps above players",
		description = "Show the lap count above players on the course",
		position = 3
	)
	default boolean showOverlay()
	{
		return true;
	}

	@ConfigItem(
		keyName = "webhookUrl",
		name = "Discord webhook URL",
		description = "Discord channel > Edit channel > Integrations > Webhooks > Copy webhook URL",
		secret = true,
		position = 4
	)
	default String webhookUrl()
	{
		return "";
	}

	@ConfigItem(
		keyName = "allHopsToDiscord",
		name = "Send all hops to Discord",
		description = "Off = only alerts (runners with enough laps). On = also normal friends chat hops",
		position = 5
	)
	default boolean allHopsToDiscord()
	{
		return false;
	}

	@ConfigItem(
		keyName = "watchedWorlds",
		name = "World filter (normal hops)",
		description = "Comma separated, e.g. 318,319. Applies to normal friends chat hops. Empty = all worlds",
		position = 6
	)
	default String watchedWorlds()
	{
		return "318,319";
	}

	@ConfigItem(
		keyName = "chatMessage",
		name = "Show in chat",
		description = "Show alerts as a message in your chatbox (only visible to you)",
		position = 7
	)
	default boolean chatMessage()
	{
		return true;
	}

	@ConfigItem(
		keyName = "ignoreSelf",
		name = "Ignore own hops",
		description = "Do not log your own world hops",
		position = 8
	)
	default boolean ignoreSelf()
	{
		return true;
	}

	@Range(min = 5, max = 500)
	@ConfigItem(
		keyName = "maxEntries",
		name = "Max. entries",
		description = "How many hops stay in the list",
		position = 9
	)
	default int maxEntries()
	{
		return 50;
	}
}
