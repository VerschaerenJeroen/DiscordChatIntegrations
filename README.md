# Discord Chat Integration (Fabric 26.3)

A server-side mod that links one Discord channel with your server chat.
It only needs Fabric Loader: no Fabric API and no other mods. Discord is reached
through the JDK's own HTTP and WebSocket client.

## What gets relayed

| Minecraft → Discord                                | Discord → Minecraft                                                        |
|----------------------------------------------------|----------------------------------------------------------------------------|
| Chat, `/say`, `/me`                                | Messages in the linked channel (mentions and emoji shown as readable text) |
| Join / leave                                       | Attachments and stickers shown as `[file.png]` / `[sticker]`               |
| Deaths (vanilla text, follows `showDeathMessages`) | `!list` in the channel replies with who is online                          |
| Advancements (follows `showAdvancementMessages`)   |                                                                            |
| Server start / stop                                |                                                                            |

`@everyone`, role and user pings from in-game chat are always blocked.

## Setup

1. Create an application at <https://discord.com/developers/applications>, open **Bot**,
   copy the token and enable **Message Content Intent**.
2. Invite the bot with the `bot` scope and the *View Channel*, *Send Messages* and
   *Read Message History* permissions.
3. (Optional but recommended) Create a webhook in the channel (*Edit Channel → Integrations → Webhooks*).
   Chat is then posted under each player's name with their skin as the avatar.
4. Start the server once, then fill in `config/discordchat.json`:
   `discord.botToken`, `discord.channelId`, optionally `discord.webhookUrl` and `serverName`.
5. Run `/discordchat reload` (permission level 3), or restart. `/discordchat status` shows the connection.

Only a webhook and no bot token = one-way (Minecraft → Discord only).

## Several servers in one channel

Give each server its own `serverName` (e.g. `Survival`, `Creative`) and **its own webhook**.
Every message then gets a prefix such as `[Survival] Steve`. With `toMinecraft.relayBotMessages: true` (default),
the chat of the other servers also shows up in game, so the servers can talk to each other.
Each server skips the messages it sent itself, both with webhooks (by webhook ID) and when
all servers share one bot token (by message nonce).

## Configuration

`config/discordchat.json` is plain JSON. It is created on first start, and options added by a
newer version are filled in with their defaults. Apply changes with `/discordchat reload`.

| Option                                                                         | Default                                 | What it does                                                                                                                              |
|--------------------------------------------------------------------------------|-----------------------------------------|-------------------------------------------------------------------------------------------------------------------------------------------|
| `discord.botToken`                                                             |                                         | Bot token (*Bot* tab of the developer portal). Needed to read the channel. Leave empty to only send through a webhook.                    |
| `discord.channelId`                                                            |                                         | Channel to bridge (Developer Mode → right-click the channel → *Copy Channel ID*).                                                         |
| `discord.webhookUrl`                                                           |                                         | Webhook in that channel. Chat is then posted under the player's name and skin.                                                            |
| `serverName`                                                                   |                                         | Name of this server, e.g. `Survival`. Fills `{server}` and `{prefix}` (`[Survival] `). Leave empty with one server.                       |
| `toDiscord.chat`, `.joinLeave`, `.deaths`, `.advancements`, `.serverStartStop` | `true`                                  | Which events are sent to Discord.                                                                                                         |
| `toDiscord.formats.*`                                                          |                                         | Text for each event. Discord markdown is allowed. `formats.chat` is only used when sending as the bot; a webhook posts the message as is. |
| `toDiscord.webhook.playerUsername`, `.playerAvatarUrl`                         | `{prefix}{player}`, mc-heads.net avatar | Webhook name and avatar for chat.                                                                                                         |
| `toDiscord.webhook.serverUsername`, `.serverAvatarUrl`                         | `{server}`, none                        | Webhook name and avatar for join, leave, death, advancement and start/stop messages.                                                      |
| `toMinecraft.enabled`                                                          | `true`                                  | Show Discord messages in game. Needs `botToken` and `channelId`.                                                                          |
| `toMinecraft.relayBotMessages`                                                 | `true`                                  | Also show bot and webhook messages, such as another server's bridge. Messages this server sent are always skipped.                        |
| `toMinecraft.format`, `.botFormat`                                             | `§9[Discord] ...`                       | How Discord messages look in game. Use `§` colour codes.                                                                                  |
| `toMinecraft.listCommand`                                                      | `!list`                                 | Typing this in the channel replies with the online players. Empty to disable.                                                             |

Placeholders: `{prefix}`, `{server}`, `{player}`, `{uuid}` and `{message}` in `toDiscord`
(`{message}` is the vanilla text for deaths and advancements); `{user}` and `{message}` in `toMinecraft`.

## Building

Requires JDK 25.

```
./gradlew build
```

The jar lands in `build/libs/`. `./gradlew runServer` starts a dev server in `run/`.
