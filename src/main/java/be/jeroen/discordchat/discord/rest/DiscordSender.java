package be.jeroen.discordchat.discord.rest;

import com.google.gson.JsonObject;

import java.net.http.HttpClient;
import java.util.Optional;

public final class DiscordSender {
    private static final String API_URL = "https://discord.com/api/v10";

    private final DiscordCredentials credentials;
    private final DiscordHttpPoster poster;
    private final SendQueue sendQueue = new SendQueue();
    private final SentMessageTracker sentMessages;

    public DiscordSender(HttpClient httpClient, String userAgent, DiscordCredentials credentials) {
        this.credentials = credentials;
        this.poster = new DiscordHttpPoster(httpClient, userAgent);
        this.sentMessages = new SentMessageTracker(WebhookUrls.idOf(credentials.webhookUrl()));
    }

    public boolean isOwnMessage(String messageWebhookId, String messageNonce) {
        return sentMessages.isOwnMessage(messageWebhookId, messageNonce);
    }

    public void sendWebhook(String content, String username, String avatarUrl) {
        JsonObject body = MessageBodies.withWebhookIdentity(MessageBodies.withContent(content), username, avatarUrl);
        sendQueue.submit(() -> poster.post(credentials.webhookUrl(), body, Optional.empty()));
    }

    public void sendAsBot(String content) {
        if (!credentials.hasBot()) return;
        JsonObject body = MessageBodies.withNonce(MessageBodies.withContent(content), sentMessages.createNonce());
        sendQueue.submit(() -> poster.post(channelMessagesUrl(), body, Optional.of(botAuthorization())));
    }

    public void shutdown(long flushTimeoutMillis) {
        sendQueue.shutdown(flushTimeoutMillis);
    }

    private String channelMessagesUrl() {
        return API_URL + "/channels/" + credentials.channelId() + "/messages";
    }

    private String botAuthorization() {
        return "Bot " + credentials.botToken();
    }
}
