package be.jeroen.discordchat.config;

import java.util.regex.Pattern;

final class CredentialFormats {
    private static final Pattern WEBHOOK_URL = Pattern.compile(
            "https://(?:(?:ptb|canary)\\.)?discord(?:app)?\\.com/api(?:/v\\d+)?/webhooks/\\d+/[\\w-]+(?:\\?[\\w=&-]*)?");
    private static final Pattern CHANNEL_ID = Pattern.compile("\\d{1,20}");
    private static final Pattern BOT_TOKEN = Pattern.compile("[\\w.-]+");

    private CredentialFormats() {
    }

    static boolean isWebhookUrl(String value) {
        return WEBHOOK_URL.matcher(value).matches();
    }

    static boolean isChannelId(String value) {
        return CHANNEL_ID.matcher(value).matches();
    }

    static boolean isBotToken(String value) {
        return BOT_TOKEN.matcher(value).matches();
    }
}
