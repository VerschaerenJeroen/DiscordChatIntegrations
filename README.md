# Discord Chat Integration

**Link one Discord channel with your Minecraft server chat.**<br>
What players say in game shows up in Discord, and what people say in Discord shows up in game.

[![Build](https://github.com/VerschaerenJeroen/DiscordChatIntegrations/actions/workflows/build.yml/badge.svg?branch=main)](https://github.com/VerschaerenJeroen/DiscordChatIntegrations/actions/workflows/build.yml)
![Minecraft 26.4 | 26.3](https://img.shields.io/badge/Minecraft-26.4_%7C_26.3-62B47A?style=flat-square)
![Fabric Loader 0.17.0+](https://img.shields.io/badge/Fabric_Loader-0.17.0+-DBD0B4?style=flat-square)
![Java 25](https://img.shields.io/badge/Java-25-E76F00?style=flat-square)
![Server-side only](https://img.shields.io/badge/side-server_only-5865F2?style=flat-square)
![License Apache-2.0](https://img.shields.io/badge/license-Apache--2.0-blue?style=flat-square)

[Download](#download) · [Setup](#setup) · [Configuration](#configuration) · [Several servers](#several-servers-in-one-channel) · [Building](#building)

---

## Highlights

- **Server-side only.** Players don't need to install anything.
- **Lightweight.** Only Fabric Loader and Fabric API are needed, no other mods or libraries. Discord is reached
  through the JDK's own HTTP and WebSocket client.
- **Player names and skins in Discord.** With a webhook, chat is posted under each player's name with their skin as the avatar.
- **Safe by default.** `@everyone`, role and user pings from in-game chat are always blocked, and Markdown in chat is
  escaped, so players cannot post disguised links.
- **Several servers, one channel.** Give each server a name and they all share the same channel.

## Download

Get the jar from the [**Releases**](https://github.com/VerschaerenJeroen/DiscordChatIntegrations/releases) page
and put it in the server's `mods` folder, together with [Fabric API](https://modrinth.com/mod/fabric-api).
Pick the newest version for your Minecraft version.

| Mod version | Minecraft | Fabric Loader | Java |
|:-----------:|:---------:|:-------------:|:----:|
|  **1.1.0**  | **26.4**  |    0.17.0+    | 25+  |
|  **1.1.0**  | **26.3**  |    0.17.0+    | 25+  |
|    1.0.5    |   26.4    |    0.17.0+    | 25+  |
|    1.0.5    |   26.3    |    0.17.0+    | 25+  |
|    1.0.4    |   26.4    |    0.17.0+    | 25+  |
|    1.0.4    |   26.3    |    0.17.0+    | 25+  |
|    1.0.3    |   26.3    |    0.17.0+    | 25+  |
|    1.0.2    |   26.3    |    0.17.0+    | 25+  |
|    1.0.1    |   26.3    |    0.17.0+    | 25+  |
|    1.0.0    |   26.3    |    0.17.0+    | 25+  |

> [!NOTE]
> Versions are written as `<mod version>+mc<Minecraft version>`, e.g. `1.0.0+mc26.3`.

## What gets relayed

#### Minecraft → Discord

- Chat, `/say` and `/me`
- Joins and leaves, e.g. `[Survival] Steve joined the server`
- Deaths<br><sub>follows `showDeathMessages` and team death message visibility</sub>
- Advancements<br><sub>follows `showAdvancementMessages`</sub>
- Server start and stop

#### Discord → Minecraft

- Messages in the linked channel, shown in game as<br>`[Discord] <name> message`
- Mentions and emoji shown as readable text
- Attachments and stickers shown as `[file.png]` / `[sticker]`
- Bot and webhook messages are skipped, unless `serverName` is set

## Setup

1. **Create a bot.** Make an application at <https://discord.com/developers/applications>, open **Bot**,
   copy the token and enable **Message Content Intent**.
2. **Invite it.** Use the `bot` scope with the *View Channel*, *Send Messages* and *Read Message History* permissions.
3. **Pick a style.**
   - **Bot only:** everything is posted by the bot, one line per message: `[Survival] Steve: hello`.
   - **With a webhook:** chat is posted under each player's name, with their skin as the avatar.
     Create one in the channel under *Edit Channel → Integrations → Webhooks* and put its URL in `discord.webhookUrl`.
4. **Configure.** Start the server once, then fill in `config/discordchat.json`.
5. **Reload.** Run `/discordchat reload`, or restart the server.

> [!TIP]
> `/discordchat status` shows whether the mod is connected. Both commands need permission level 3.

> [!NOTE]
> With only a webhook and no bot token, the link is one-way: Minecraft → Discord only.

## Configuration

`config/discordchat.json` is created on first start. Options added by a newer version are filled in
with their defaults. Apply changes with `/discordchat reload`.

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

| Option                   | Default | What it does                                                                                                           |
|--------------------------|:-------:|------------------------------------------------------------------------------------------------------------------------|
| `discord.botToken`       |         | Bot token (*Bot* tab of the developer portal). Needed to read the channel. Leave empty to only send through a webhook. |
| `discord.channelId`      |         | Channel to link (Developer Mode → right-click the channel → *Copy Channel ID*).                                        |
| `discord.webhookUrl`     |         | Webhook in that channel. Chat is then posted under the player's name and skin.                                         |
| `serverName`             |         | Name of this server, e.g. `Survival`. Only needed when several servers share the channel.                              |
| `events.joinLeave`       | `true`  | Post when a player joins or leaves.                                                                                    |
| `events.deaths`          | `true`  | Post player deaths.                                                                                                    |
| `events.advancements`    | `true`  | Post advancements.                                                                                                     |
| `events.serverStartStop` | `true`  | Post when the server starts and stops.                                                                                 |

> [!CAUTION]
> Keep your bot token and webhook URL private. Anyone who has them can post as your bot or webhook.

## Several servers in one channel

Install the mod on every server and point them all at the same channel. Each server gets its own `serverName`;
everything else can be the same. For example, on the Survival server:

```json
{
  "discord": {
    "botToken": "<the same bot token on every server>",
    "channelId": "<the same channel id on every server>",
    "webhookUrl": ""
  },
  "serverName": "Survival"
}
```

The Creative server uses the same file with `"serverName": "Creative"`. Run `/discordchat reload` on each server afterwards.

- **Use one bot for all servers.** The mod then recognizes the other servers' messages. Messages from a different bot
  are shown in game with that bot's name in front.
- **When using webhooks, give each server its own webhook.** A server ignores messages from its own webhook, so servers
  that share one would never see each other's chat. The bot token can still be shared.

|                | What you see                                                                                                         |
|----------------|----------------------------------------------------------------------------------------------------------------------|
| **In Discord** | Everything a server posts starts with its name: `[Creative] Steve: hello`, `[Creative] Steve joined the server`      |
| **In game**    | The other servers' messages show up in gray: `[Creative] Steve: hello`. A server never shows its own messages twice. |
| **Other bots** | With `serverName` set, other bots in the channel are shown in game too, as `BotName: message`.                       |

## Building

Requires **JDK 25**.

```sh
./gradlew build
```

This builds and tests the mod for every supported Minecraft version. Each jar lands in its version's folder, e.g.
`versions/26.4/build/libs/discord-chat-integration-1.1.0+mc26.4.jar`.
`./gradlew :26.4:runServer` starts a dev server in `versions/26.4/run/`; `./gradlew :26.4:test` runs the unit tests
for one version.

**Minecraft versions.** All versions are built from the same code in `src/` with
[Stonecutter](https://stonecutter.kikugie.dev/). Each version has a folder under `versions/` whose `gradle.properties`
holds `minecraft_version` and `fabric_api_version`; everything else is shared. Where the code differs between versions,
a Stonecutter comment picks the right lines:

```java
//? if >=26.4 {
.requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_ADMINS))
//?} else
//.requires(Commands.hasPermission(Commands.LEVEL_ADMINS))
```

`src/` is written for the active version, 26.4. To work on another version in the IDE, run
`./gradlew "Set active project to 26.3"`, which comments and uncomments those lines. Run
`./gradlew "Reset active project"` before committing, so `src/` is always committed for 26.4.

<details>
<summary><b>Adding a Minecraft version</b></summary>

<br>

The steps below use 26.5 as the example.

1. **Add the version.** Add it to the list in `settings.gradle`: `versions '26.3', '26.4', '26.5'`. Then create
   `versions/26.5/gradle.properties`:

   ```properties
   minecraft_version=26.5
   fabric_api_version=<Fabric API build for 26.5>
   ```

   The Fabric API version is listed on <https://fabricmc.net/develop>. If that page also lists a newer Fabric Loader,
   raise `loader_version` in the root `gradle.properties`, which every version shares.

2. **Make it compile.** Run `./gradlew build`. Where the new version changed something, wrap the lines in a
   Stonecutter comment:

   ```java
   //? if >=26.5 {
   newCode();
   //?} else
   //oldCode();
   ```

   Run `./gradlew "Set active project to 26.5"` to edit the code as it is for 26.5, and
   `./gradlew "Reset active project"` before committing. Try it in game with `./gradlew :26.5:runServer`.

3. **Make it the main version** once it works. Run `./gradlew "Set active project to 26.5"`, then set
   `vcsVersion = '26.5'` in `settings.gradle` and check that `stonecutter.gradle` says `stonecutter.active '26.5'`.
   From then on, `src/` is written for 26.5.

4. **Dependency updates.** Copy one of the Fabric API rules in `renovate.json` and change both versions to 26.5.
   Without that rule, Renovate could move the folder to a Fabric API build for another Minecraft version.

5. **README.** Add the version to the Minecraft badge at the top. The release script adds its rows to the table
   under [Download](#download).

6. **Release.** Commit the new version, then run `./release.sh`. It finds the new folder by itself. If nothing but
   chores changed since the last release, it releases only 26.5, as `v<mod version>+mc26.5` with the current mod
   version, and leaves the other Minecraft versions alone. Otherwise it bumps the mod version and releases 26.5
   alongside the others. The Release workflow marks the release for the newest Minecraft version as the latest, and
   the Modrinth upload fills in the matching game versions.

**Dropping a version** works the other way round: remove it from `settings.gradle`, delete its `versions/` folder
and remove its rule from `renovate.json`. Conditions that only existed for that version can then become plain code;
once 26.3 is gone, for example, the `//? if >=26.4` lines in `DiscordChatCommand` are no longer needed.

</details>

<details>
<summary><b>Releasing a new version</b></summary>

<br>

`gradle.properties` holds `mod_version`, which every Minecraft version shares, and `loader_version`. The jar's
version and the Minecraft version required in `fabric.mod.json` come from there and from `versions/<version>/`.

To release, run the release script:

```sh
./release.sh                       # 1.0.5 -> 1.0.6
./release.sh minor                 # 1.0.5 -> 1.1.0 (or major)
./release.sh --notes notes.md      # use your own release notes instead of the commit subjects
./release.sh --dry-run             # show the new tags and release notes, change nothing
./release.sh --yes                 # push without asking
```

The options can be combined, for example `./release.sh minor --notes notes.md`.

It looks at the commits since the last release tag. Commits whose subject starts with `Chore:` are left out. If
anything else is left, it:

1. bumps `mod_version` in `gradle.properties` and adds the new version to the table under [Download](#download),
2. runs `./gradlew build` for every Minecraft version, and undoes the bump if it fails,
3. commits `Release <version>` and creates one annotated tag `v<mod version>+mc<Minecraft version>` per Minecraft
   version, with one changelog line per commit subject, or the contents of the `--notes` file,
4. asks once before pushing the commit and the tags.

If only chores are left, it releases the Minecraft versions that have no release of the current `mod_version` yet,
such as a newly added one, without bumping `mod_version`. It adds their rows to the table, commits
`Release <version> for Minecraft <versions>` and tags only those versions. If every version already has that release,
there is nothing to release. `patch`, `minor` and `major` are refused then, because there is nothing to bump.

**Release notes.** By default the notes list the commit subjects, which are written for developers. For a release
that server owners should read carefully, write the notes in a file and pass it with `--notes`. `{version}` and
`{minecraft_version}` in the file are filled in per Minecraft version, so one file works for every tag:

```markdown
Drop-in replacement, no config changes needed.

**Changes**
- Fixed join messages for Minecraft {minecraft_version}
```

The file does not need to be committed; untracked files never block a release.

The [Release workflow](.github/workflows/release.yml) then runs once per tag: it checks that the tag matches
`gradle.properties` and an existing `versions/` folder, builds and tests that Minecraft version, and publishes the
GitHub release with its jar attached. The tag message without its first line becomes the release notes. Only the
release for the newest Minecraft version is marked as the latest release.

**Publishing to Modrinth.** The Release workflow also uploads each release to Modrinth once it is set up:

1. Create the project on Modrinth (the page text is in [`docs/modrinth.md`](docs/modrinth.md)) and copy its project ID.
2. Create a personal access token at <https://modrinth.com/settings/pats> with the *Create versions* scope.
3. In the GitHub repository, under *Settings → Secrets and variables → Actions*, add the token as the secret
   `MODRINTH_TOKEN` and the project ID as the variable `MODRINTH_PROJECT_ID`.

Until both are set, releases are only published on GitHub.

**Dependency updates.** [Renovate](https://docs.renovatebot.com/) opens pull requests for new versions of the
libraries, Gradle plugins, Gradle itself and the GitHub Actions on Monday mornings. Its settings are in [`renovate.json`](renovate.json):

- Minecraft is never updated automatically.
- Fabric API is updated per folder under `versions/`, and only to builds for that folder's Minecraft version. Each
  folder has an `allowedVersions` rule in `renovate.json`; add one when you add a Minecraft version.
- Minor and patch updates of the test libraries (JUnit, Mockito, AssertJ) are merged automatically once the build
  passes, since they never end up in the mod jar. Everything else waits for review.
- Its commits start with `Chore:`, so they are left out of the release notes.

</details>

## License

[Apache License 2.0](LICENSE)
