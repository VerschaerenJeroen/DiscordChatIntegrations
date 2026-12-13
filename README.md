# Discord Chat Integration (Fabric 26.3)

A server-side mod that links one Discord channel with your server chat.
It only needs Fabric Loader: no Fabric API and no other mods. Discord is reached
through the JDK's own HTTP and WebSocket client.

## What gets relayed

| Minecraft → Discord | Discord → Minecraft |
|---|---|
| Chat, `/say`, `/me` | Messages in the linked channel (mentions and emoji shown as readable text) |
| Join / leave | Attachments and stickers shown as `[file.png]` / `[sticker]` |
| Deaths (vanilla text, follows `showDeathMessages`) | `!list` in the channel replies with who is online |
| Advancements (follows `showAdvancementMessages`) | |
| Server start / stop | |

`@everyone`, role and user pings from in-game chat are always blocked.

## Setup

1. Create an application at <https://discord.com/developers/applications>, open **Bot**,
   copy the token and enable **Message Content Intent**.
2. Invite the bot with the `bot` scope and the *View Channel*, *Send Messages* and
   *Read Message History* permissions.
3. (Optional but recommended) Create a webhook in the channel (*Edit Channel → Integrations → Webhooks*).
   Chat is then posted under each player's name with their skin as the avatar.
4. Start the server once, then fill in `config/discordchat.json`:
   `botToken`, `channelId`, optionally `webhookUrl` and `serverName`.
5. Run `/discordchat reload` (permission level 3), or restart. `/discordchat status` shows the connection.

Only a webhook and no bot token = one-way (Minecraft → Discord only).

## Several servers in one channel

Give each server its own `serverName` (e.g. `Survival`, `Creative`) and **its own webhook**.
Every message then gets a prefix such as `[Survival] Steve`. With `relayBotMessages: true` (default),
the chat of the other servers also shows up in game, so the servers can talk to each other.
Each server skips the messages it sent itself, both with webhooks (by webhook ID) and when
all servers share one bot token (by message nonce).

## Building

Requires JDK 25.

```
./gradlew build
```

The jar lands in `build/libs/`. `./gradlew runServer` starts a dev server in `run/`.
