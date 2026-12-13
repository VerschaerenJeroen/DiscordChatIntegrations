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
        ModConfig defaults = new ModConfig();
        discord = Objects.requireNonNullElse(discord, defaults.discord);
        toDiscord = Objects.requireNonNullElse(toDiscord, defaults.toDiscord);
        toMinecraft = Objects.requireNonNullElse(toMinecraft, defaults.toMinecraft);
        toDiscord.formats = Objects.requireNonNullElse(toDiscord.formats, defaults.toDiscord.formats);
        toDiscord.webhook = Objects.requireNonNullElse(toDiscord.webhook, defaults.toDiscord.webhook);
        serverName = valueOrDefault(serverName, "").trim();

        discord.botToken = valueOrDefault(discord.botToken, "").trim();
        discord.channelId = valueOrDefault(discord.channelId, "").trim();
        discord.webhookUrl = valueOrDefault(discord.webhookUrl, "").trim();

        Formats formats = toDiscord.formats;
        Formats defaultFormats = defaults.toDiscord.formats;
        formats.chat = valueOrDefault(formats.chat, defaultFormats.chat);
        formats.join = valueOrDefault(formats.join, defaultFormats.join);
        formats.leave = valueOrDefault(formats.leave, defaultFormats.leave);
        formats.death = valueOrDefault(formats.death, defaultFormats.death);
        formats.advancement = valueOrDefault(formats.advancement, defaultFormats.advancement);
        formats.serverStarted = valueOrDefault(formats.serverStarted, defaultFormats.serverStarted);
        formats.serverStopped = valueOrDefault(formats.serverStopped, defaultFormats.serverStopped);

        Webhook webhook = toDiscord.webhook;
        Webhook defaultWebhook = defaults.toDiscord.webhook;
        webhook.playerUsername = valueOrDefault(webhook.playerUsername, defaultWebhook.playerUsername);
        webhook.playerAvatarUrl = valueOrDefault(webhook.playerAvatarUrl, "");
        webhook.serverUsername = valueOrDefault(webhook.serverUsername, defaultWebhook.serverUsername);
        webhook.serverAvatarUrl = valueOrDefault(webhook.serverAvatarUrl, "");

        toMinecraft.format = valueOrDefault(toMinecraft.format, defaults.toMinecraft.format);
        toMinecraft.botFormat = valueOrDefault(toMinecraft.botFormat, defaults.toMinecraft.botFormat);
        toMinecraft.listCommand = valueOrDefault(toMinecraft.listCommand, "");
    }

    private static String valueOrDefault(String value, String defaultValue) {
        return value != null ? value : defaultValue;
    }
}
