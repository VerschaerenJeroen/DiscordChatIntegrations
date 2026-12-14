package be.jeroen.discordchat.config;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.Strictness;
import com.google.gson.stream.JsonReader;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Optional;

import static be.jeroen.discordchat.util.ModLog.LOGGER;

final class ConfigFile {
    private static final String BACKUP_SUFFIX = ".old";

    private ConfigFile() {
    }

    static Optional<JsonObject> readJson(Path file) throws IOException {
        if (!Files.exists(file)) return Optional.empty();
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            JsonReader jsonReader = new JsonReader(reader);
            jsonReader.setStrictness(Strictness.LENIENT);
            JsonElement root = JsonParser.parseReader(jsonReader);
            return root.isJsonObject() ? Optional.of(root.getAsJsonObject()) : Optional.empty();
        }
    }

    static void write(Path file, String text) throws IOException {
        Files.createDirectories(file.getParent());
        Files.writeString(file, text, StandardCharsets.UTF_8);
    }

    static void backup(Path file) throws IOException {
        Path backup = file.resolveSibling(file.getFileName() + BACKUP_SUFFIX);
        Files.copy(file, backup, StandardCopyOption.REPLACE_EXISTING);
        LOGGER.info("Moved the settings in {} to the new layout; the original is kept as {}", file, backup.getFileName());
    }
}
