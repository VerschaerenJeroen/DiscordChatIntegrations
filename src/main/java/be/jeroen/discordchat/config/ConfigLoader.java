package be.jeroen.discordchat.config;

import com.google.gson.JsonObject;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Optional;

public final class ConfigLoader {
    private ConfigLoader() {
    }

    public static ModConfig load(Path file) throws IOException {
        Optional<JsonObject> storedJson = ConfigFile.readJson(file);
        boolean migrated = storedJson.map(LegacyConfigMigration::migrate).orElse(false);
        if (migrated) ConfigFile.backup(file);

        ModConfig config = storedJson.map(ConfigJson::fromJson).orElseGet(ModConfig::new);
        ConfigNormalizer.normalize(config);
        ConfigValidator.warnAboutInvalidSettings(config, file);

        if (needsRewrite(storedJson, migrated, config)) ConfigFile.write(file, ConfigJson.toText(config));
        return config;
    }

    private static boolean needsRewrite(Optional<JsonObject> storedJson, boolean migrated, ModConfig config) {
        return storedJson.isEmpty() || migrated || !ConfigJson.toTree(config).equals(storedJson.get());
    }
}
