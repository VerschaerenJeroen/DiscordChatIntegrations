package be.jeroen.discordchat.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.Strictness;
import com.google.gson.stream.JsonReader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Objects;

public final class ModConfig {
    private static final Logger LOGGER = LoggerFactory.getLogger("DiscordChat");
    private static final Gson GSON = new GsonBuilder()
            .setPrettyPrinting()
            .disableHtmlEscaping()
            .setStrictness(Strictness.LENIENT)
            .create();

    public Discord discord = new Discord();
    public String serverName = "";
    public ToDiscord toDiscord = new ToDiscord();
    public ToMinecraft toMinecraft = new ToMinecraft();

    public static final class Discord {
        public String botToken = "";
        public String channelId = "";
        public String webhookUrl = "";
    }

    public static final class ToDiscord {
        public boolean chat = true;
        public boolean joinLeave = true;
        public boolean deaths = true;
        public boolean advancements = true;
        public boolean serverStartStop = true;
        public Formats formats = new Formats();
        public Webhook webhook = new Webhook();
    }

    public static final class Formats {
        public String chat = "{prefix}**{player}**: {message}";
        public String join = "{prefix}:arrow_right: **{player}** joined the server";
        public String leave = "{prefix}:arrow_left: **{player}** left the server";
        public String death = "{prefix}:skull: {message}";
        public String advancement = "{prefix}:medal: {message}";
        public String serverStarted = "{prefix}:white_check_mark: Server started";
        public String serverStopped = "{prefix}:octagonal_sign: Server stopped";
    }

    public static final class Webhook {
        public String playerUsername = "{prefix}{player}";
        public String playerAvatarUrl = "https://mc-heads.net/avatar/{uuid}/128";
        public String serverUsername = "{server}";
        public String serverAvatarUrl = "";
    }

    public static final class ToMinecraft {
        public boolean enabled = true;
        public boolean relayBotMessages = true;
        public String format = "§9[Discord] §f<{user}> {message}";
        public String botFormat = "§9[Discord] §7{user}§f: {message}";
        public String listCommand = "!list";
    }

    public String prefix() {
        return serverName.isBlank() ? "" : "[" + serverName + "] ";
    }

    public String displayServerName() {
        return serverName.isBlank() ? "Minecraft" : serverName;
    }

    public boolean hasBot() {
        return !discord.botToken.isBlank() && !discord.channelId.isBlank();
    }

    public boolean hasWebhook() {
        return !discord.webhookUrl.isBlank();
    }

    public static ModConfig load(Path file) throws IOException {
        JsonObject json = null;
        if (Files.exists(file)) {
            try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                JsonReader jsonReader = new JsonReader(reader);
                jsonReader.setStrictness(Strictness.LENIENT);
                JsonElement root = JsonParser.parseReader(jsonReader);
                if (root.isJsonObject()) json = root.getAsJsonObject();
            }
            if (json != null && LegacyConfigMigration.migrate(json)) {
                Path backup = file.resolveSibling(file.getFileName() + ".old");
                Files.copy(file, backup, StandardCopyOption.REPLACE_EXISTING);
                LOGGER.info("Moved the settings in {} to the new layout; the original is kept as {}", file, backup.getFileName());
            }
        }
        ModConfig config = json == null ? null : GSON.fromJson(json, ModConfig.class);
        if (config == null) config = new ModConfig();
        config.fillMissing();
        Files.createDirectories(file.getParent());
        Files.writeString(file, GSON.toJson(config) + System.lineSeparator(), StandardCharsets.UTF_8);
        return config;
    }

    private void fillMissing() {
        ModConfig d = new ModConfig();
        discord = Objects.requireNonNullElse(discord, d.discord);
        toDiscord = Objects.requireNonNullElse(toDiscord, d.toDiscord);
        toMinecraft = Objects.requireNonNullElse(toMinecraft, d.toMinecraft);
        toDiscord.formats = Objects.requireNonNullElse(toDiscord.formats, d.toDiscord.formats);
        toDiscord.webhook = Objects.requireNonNullElse(toDiscord.webhook, d.toDiscord.webhook);
        serverName = or(serverName, "").trim();

        discord.botToken = or(discord.botToken, "").trim();
        discord.channelId = or(discord.channelId, "").trim();
        discord.webhookUrl = or(discord.webhookUrl, "").trim();

        Formats f = toDiscord.formats;
        f.chat = or(f.chat, d.toDiscord.formats.chat);
        f.join = or(f.join, d.toDiscord.formats.join);
        f.leave = or(f.leave, d.toDiscord.formats.leave);
        f.death = or(f.death, d.toDiscord.formats.death);
        f.advancement = or(f.advancement, d.toDiscord.formats.advancement);
        f.serverStarted = or(f.serverStarted, d.toDiscord.formats.serverStarted);
        f.serverStopped = or(f.serverStopped, d.toDiscord.formats.serverStopped);

        Webhook w = toDiscord.webhook;
        w.playerUsername = or(w.playerUsername, d.toDiscord.webhook.playerUsername);
        w.playerAvatarUrl = or(w.playerAvatarUrl, "");
        w.serverUsername = or(w.serverUsername, d.toDiscord.webhook.serverUsername);
        w.serverAvatarUrl = or(w.serverAvatarUrl, "");

        ToMinecraft m = toMinecraft;
        m.format = or(m.format, d.toMinecraft.format);
        m.botFormat = or(m.botFormat, d.toMinecraft.botFormat);
        m.listCommand = or(m.listCommand, "");
    }

    private static String or(String value, String fallback) {
        return value != null ? value : fallback;
    }
}
