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
        events = Objects.requireNonNullElse(events, defaults.events);
        serverName = Objects.requireNonNullElse(serverName, "").trim();
        discord.botToken = Objects.requireNonNullElse(discord.botToken, "").trim();
        discord.channelId = Objects.requireNonNullElse(discord.channelId, "").trim();
        discord.webhookUrl = Objects.requireNonNullElse(discord.webhookUrl, "").trim();
    }
}
