# Discord Chat Integration (Fabric 26.3)

A server-side mod that links one Discord channel with your server chat: what players say in game
shows up in Discord, and what people say in the channel shows up in game.
It only needs Fabric Loader: no Fabric API and no other mods. Discord is reached
through the JDK's own HTTP and WebSocket client.

## Download

Get the jar from the [Releases](https://github.com/VerschaerenJeroen/DiscordChatIntegrations/releases) page
and put it in the server's `mods` folder. It is not needed on clients.

| Mod version | Minecraft | Fabric Loader | Java |
|-------------|-----------|---------------|------|
| 1.0.0       | 26.3      | 0.17.0+       | 25+  |

Versions are written as `<mod version>+mc<Minecraft version>`, e.g. `1.0.0+mc26.3`.

## What gets relayed

| Minecraft → Discord                                                    | Discord → Minecraft                                                        |
|------------------------------------------------------------------------|----------------------------------------------------------------------------|
| Chat, `/say`, `/me`                                                    | Messages in the linked channel (mentions and emoji shown as readable text) |
| Join / leave                                                           | Attachments and stickers shown as `[file.png]` / `[sticker]`               |
| Deaths (follows `showDeathMessages` and team death message visibility) |                                                                            |
| Advancements (follows `showAdvancementMessages`)                       |                                                                            |
| Server start / stop                                                    |                                                                            |

Messages use fixed formats. Discord messages appear in game as `[Discord] <name> message`.
Messages from bots and webhooks in the channel are not shown in game, unless `serverName` is set (see below).
`@everyone`, role and user pings from in-game chat are always blocked.

## Setup

1. Create an application at <https://discord.com/developers/applications>, open **Bot**,
   copy the token and enable **Message Content Intent**.
2. Invite the bot with the `bot` scope and the *View Channel*, *Send Messages* and
   *Read Message History* permissions.
3. (Optional but recommended) Create a webhook in the channel (*Edit Channel → Integrations → Webhooks*).
   Chat is then posted under each player's name with their skin as the avatar.
4. Start the server once, then fill in `config/discordchat.json`.
5. Run `/discordchat reload` (permission level 3), or restart. `/discordchat status` shows the connection.

Only a webhook and no bot token = one-way (Minecraft → Discord only).

## Configuration

`config/discordchat.json` is plain JSON. It is created on first start, and options added by a
newer version are filled in with their defaults. Apply changes with `/discordchat reload`.

| Option                   | Default | What it does                                                                                                           |
|--------------------------|---------|------------------------------------------------------------------------------------------------------------------------|
| `discord.botToken`       |         | Bot token (*Bot* tab of the developer portal). Needed to read the channel. Leave empty to only send through a webhook. |
| `discord.channelId`      |         | Channel to link (Developer Mode → right-click the channel → *Copy Channel ID*).                                        |
| `discord.webhookUrl`     |         | Webhook in that channel. Chat is then posted under the player's name and skin.                                         |
| `serverName`             |         | Name of this server, e.g. `Survival`. Only needed when several servers share the channel; see below.                   |
| `events.joinLeave`       | `true`  | Post when a player joins or leaves.                                                                                    |
| `events.deaths`          | `true`  | Post player deaths.                                                                                                    |
| `events.advancements`    | `true`  | Post advancements.                                                                                                     |
| `events.serverStartStop` | `true`  | Post when the server starts and stops.                                                                                 |

## Several servers in one channel

Give each server its own `serverName` (e.g. `Survival`, `Creative`) and, when using webhooks, **its own webhook**.

- In Discord, everything a server posts starts with its name: `[Creative] Steve: hello`,
  `[Creative] Steve joined the server`.
- In game, the other servers' messages show up in gray: `[Creative] Steve: hello` on the Survival server.
  A server never shows its own messages twice.
- With `serverName` set, other bots in the channel are shown in game too, as `BotName: message`.

## Building

Requires JDK 25.

```
./gradlew build
```

The jar lands in `build/libs/`, e.g. `discord-chat-integration-1.0.0+mc26.3.jar`.
`./gradlew runServer` starts a dev server in `run/`.

## Releasing

`gradle.properties` holds the versions: `mod_version`, `minecraft_version` and `loader_version`.
The jar's version and the Minecraft version required in `fabric.mod.json` both come from there.

1. Update `gradle.properties` and run `./gradlew build`.
2. Commit, then tag the commit as `v<mod version>+mc<Minecraft version>`, e.g. `v1.0.0+mc26.3`, and push the tag.
3. Create a GitHub release from that tag and attach the jar from `build/libs/` (not the `-sources` jar).
