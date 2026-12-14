package be.jeroen.discordchat.discord.rest;

import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class WebhookUrls {
    private static final Pattern WEBHOOK_ID = Pattern.compile("/webhooks/(\\d+)/");

    private WebhookUrls() {
    }

    static Optional<String> idOf(String webhookUrl) {
        Matcher matcher = WEBHOOK_ID.matcher(webhookUrl);
        return matcher.find() ? Optional.of(matcher.group(1)) : Optional.empty();
    }
}
