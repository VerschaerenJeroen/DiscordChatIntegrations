package be.jeroen.discordchat.config;

import java.util.Objects;

final class ConfigNormalizer {
    private ConfigNormalizer() {
    }

    static void normalize(ModConfig config) {
        config.discord = Objects.requireNonNullElseGet(config.discord, ModConfig.Discord::new);
        config.events = Objects.requireNonNullElseGet(config.events, ModConfig.Events::new);
        config.serverName = trimOrEmpty(config.serverName);
        config.discord.botToken = trimOrEmpty(config.discord.botToken);
        config.discord.channelId = trimOrEmpty(config.discord.channelId);
        config.discord.webhookUrl = trimOrEmpty(config.discord.webhookUrl);
    }

    private static String trimOrEmpty(String value) {
        return Objects.requireNonNullElse(value, "").trim();
    }
}
