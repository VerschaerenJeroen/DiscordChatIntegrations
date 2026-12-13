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
import java.util.regex.Pattern;

public final class ModConfig {
    private static final Logger LOGGER = LoggerFactory.getLogger("DiscordChat");
    private static final Gson GSON = new GsonBuilder()
            .setPrettyPrinting()
            .disableHtmlEscaping()
            .setStrictness(Strictness.LENIENT)
            .create();
    private static final Pattern WEBHOOK_URL = Pattern.compile(
            "https://(?:(?:ptb|canary)\\.)?discord(?:app)?\\.com/api(?:/v\\d+)?/webhooks/\\d+/[\\w-]+(?:\\?[\\w=&-]*)?");
    private static final Pattern CHANNEL_ID = Pattern.compile("\\d{1,20}");
    private static final Pattern BOT_TOKEN = Pattern.compile("[\\w.-]+");

    public Discord discord = new Discord();
    public String serverName = "";
    public Events events = new Events();

    public static final class Discord {
        public String botToken = "";
        public String channelId = "";
        public String webhookUrl = "";
    }

    public static final class Events {
        public boolean joinLeave = true;
        public boolean deaths = true;
        public boolean advancements = true;
        public boolean serverStartStop = true;
    }

    public boolean hasServerName() {
        return !serverName.isBlank();
    }

    public boolean hasBot() {
        return BOT_TOKEN.matcher(discord.botToken).matches() && CHANNEL_ID.matcher(discord.channelId).matches();
    }

    public boolean hasWebhook() {
        return WEBHOOK_URL.matcher(discord.webhookUrl).matches();
    }

    /** Warns about malformed settings. The values themselves are never logged: they are secret. */
    private void warnAboutInvalidSettings(Path file) {
        if (!discord.webhookUrl.isEmpty() && !hasWebhook()) {
            LOGGER.warn("discord.webhookUrl in {} is not a Discord webhook URL, so it is not used. "
                    + "Copy it again from Edit Channel > Integrations > Webhooks", file);
        }
        if (!discord.channelId.isEmpty() && !CHANNEL_ID.matcher(discord.channelId).matches()) {
            LOGGER.warn("discord.channelId in {} should only contain digits, so the bot is not used", file);
        }
        if (!discord.botToken.isEmpty() && !BOT_TOKEN.matcher(discord.botToken).matches()) {
            LOGGER.warn("discord.botToken in {} contains characters a bot token cannot have, so the bot is not used", file);
        }
    }

    public static ModConfig load(Path file) throws IOException {
        JsonObject json = null;
        boolean migrated = false;
        if (Files.exists(file)) {
            try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                JsonReader jsonReader = new JsonReader(reader);
                jsonReader.setStrictness(Strictness.LENIENT);
                JsonElement root = JsonParser.parseReader(jsonReader);
                if (root.isJsonObject()) json = root.getAsJsonObject();
            }
            migrated = json != null && LegacyConfigMigration.migrate(json);
            if (migrated) {
                Path backup = file.resolveSibling(file.getFileName() + ".old");
                Files.copy(file, backup, StandardCopyOption.REPLACE_EXISTING);
                LOGGER.info("Moved the settings in {} to the new layout; the original is kept as {}", file, backup.getFileName());
            }
        }
        ModConfig config = json == null ? null : GSON.fromJson(json, ModConfig.class);
        if (config == null) config = new ModConfig();
        config.fillMissing();
        config.warnAboutInvalidSettings(file);
        // Only rewrite the file when something is missing or was moved, so comments in it are kept otherwise
        if (json == null || migrated || !GSON.toJsonTree(config).equals(json)) {
            Files.createDirectories(file.getParent());
            Files.writeString(file, GSON.toJson(config) + System.lineSeparator(), StandardCharsets.UTF_8);
        }
        return config;
    }

    private void fillMissing() {
        ModConfig defaults = new ModConfig();
        discord = Objects.requireNonNullElse(discord, defaults.discord);
        events = Objects.requireNonNullElse(events, defaults.events);
        serverName = Objects.requireNonNullElse(serverName, "").trim();
        discord.botToken = Objects.requireNonNullElse(discord.botToken, "").trim();
        discord.channelId = Objects.requireNonNullElse(discord.channelId, "").trim();
        discord.webhookUrl = Objects.requireNonNullElse(discord.webhookUrl, "").trim();
    }
}
