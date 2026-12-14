package be.jeroen.discordchat.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.Strictness;

import java.util.Objects;

final class ConfigJson {
    private static final Gson GSON = new GsonBuilder()
            .setPrettyPrinting()
            .disableHtmlEscaping()
            .setStrictness(Strictness.LENIENT)
            .create();

    private ConfigJson() {
    }

    static ModConfig fromJson(JsonObject json) {
        return Objects.requireNonNullElseGet(GSON.fromJson(json, ModConfig.class), ModConfig::new);
    }

    static JsonElement toTree(ModConfig config) {
        return GSON.toJsonTree(config);
    }

    static String toText(ModConfig config) {
        return GSON.toJson(config) + System.lineSeparator();
    }
}
