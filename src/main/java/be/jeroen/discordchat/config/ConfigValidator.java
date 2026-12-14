package be.jeroen.discordchat.config;

import java.nio.file.Path;

import static be.jeroen.discordchat.util.ModLog.LOGGER;

final class ConfigValidator {
    private ConfigValidator() {
    }

    static void warnAboutInvalidSettings(ModConfig config, Path file) {
        ModConfig.Discord discord = config.discord;
        if (isFilledButInvalid(discord.webhookUrl, config.hasWebhook())) {
            LOGGER.warn("discord.webhookUrl in {} is not a Discord webhook URL, so it is not used. "
                    + "Copy it again from Edit Channel > Integrations > Webhooks", file);
        }
        if (isFilledButInvalid(discord.channelId, CredentialFormats.isChannelId(discord.channelId))) {
            LOGGER.warn("discord.channelId in {} should only contain digits, so the bot is not used", file);
        }
        if (isFilledButInvalid(discord.botToken, CredentialFormats.isBotToken(discord.botToken))) {
            LOGGER.warn("discord.botToken in {} contains characters a bot token cannot have, so the bot is not used", file);
        }
    }

    private static boolean isFilledButInvalid(String value, boolean valid) {
        return !value.isEmpty() && !valid;
    }
}
