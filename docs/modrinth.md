**Link one Discord channel with your Minecraft server chat.** What players say in game shows up in Discord, and what
people say in Discord shows up in game.

A small, server-side mod that only needs **Fabric API**: no other mods, no extra libraries.
Players don't need to install anything.

## Features

- **Two-way chat** between the game and one Discord channel
- **Joins, leaves, deaths, advancements and server start/stop** posted to Discord, each of which can be turned off
- **Follows your game rules**: deaths respect `showDeathMessages` and team death message visibility,
  advancements respect `showAdvancementMessages`
- **Two styles**: one bot posting compact lines (`[Survival] Steve: hello`), or a webhook that posts chat under each
  player's name with their skin as the avatar
- **Several servers in one channel**: give each server a name and they all share the channel, with the other servers'
  chat shown in game
- **Safe by default**: players cannot ping `@everyone`, roles or users, and cannot post disguised links
- Discord mentions, custom emoji, attachments and stickers are shown in game as readable text

## Setup

1. Create an application at the [Discord Developer Portal](https://discord.com/developers/applications), open **Bot**,
   copy the token and enable **Message Content Intent**.
2. Invite the bot with the `bot` scope and the *View Channels*, *Send Messages* and *Read Message History* permissions.
3. *(Optional)* Create a webhook in the channel (*Edit Channel → Integrations → Webhooks*) to post chat under each
   player's name and skin.
4. Put the mod in your server's `mods` folder and start the server once.
5. Fill in `config/discordchat.json`, then run `/discordchat reload`.

`/discordchat status` shows whether the mod is connected. Both commands need permission level 3.

## Configuration

```json
{
  "discord": {
    "botToken": "",
    "channelId": "",
    "webhookUrl": ""
  },
  "serverName": "",
  "events": {
    "joinLeave": true,
    "deaths": true,
    "advancements": true,
    "serverStartStop": true
  }
}
```

| Option               | What it does                                                                                   |
|----------------------|------------------------------------------------------------------------------------------------|
| `discord.botToken`   | Bot token. Needed to read the channel. Leave empty to only send through a webhook.             |
| `discord.channelId`  | Channel to link (Developer Mode → right-click the channel → *Copy Channel ID*).                |
| `discord.webhookUrl` | Optional webhook in that channel, for player names and skins.                                  |
| `serverName`         | Name of this server, e.g. `Survival`. Only needed when several servers share the channel.      |
| `events.*`           | Turn joins/leaves, deaths, advancements and server start/stop messages on or off.              |

Keep your bot token and webhook URL private.

## Several servers in one channel

Install the mod on every server with the same bot token and channel, and give each server its own `serverName`.
When using webhooks, give each server **its own webhook**.

## Requirements

- Fabric Loader 0.17.0 or newer
- Fabric API
- Java 25
- Server-side only
