# CC Hop Tracker

A RuneLite plugin for the **Wilderness Agility Course**.

- Counts the laps of every player you can see on the course (shown above their head and in a side panel).
- Watches the members of a friends chat (default: `agilitycc`) and logs when they change worlds.
- When a player with many laps (default 10+) hops **inside the course**, or walks out through the gate and is gone within **10 seconds** ("logged out at the gate"), an alert is shown with the world they went to.
- Alerts can optionally be sent to a **Discord webhook** that you configure yourself.

The plugin only reads information that is already visible to you in the client (players on screen and the friends chat member list). It does not send any input to the game.

## Settings

| Setting | Description |
|---|---|
| Friends chat name | Friends chat to watch (empty = any) |
| Min. laps for alert | Minimum laps before an alert is created |
| Show laps above players | Show lap count above players |
| Discord webhook URL | Optional, alerts are posted here |
| Send all hops to Discord | Also post normal friends chat hops |
| World filter | Only log normal hops from/to these worlds |
