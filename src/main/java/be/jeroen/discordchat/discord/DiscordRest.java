package be.jeroen.discordchat.discord;

import be.jeroen.discordchat.text.DiscordText;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class DiscordRest {
    private static final Logger LOGGER = LoggerFactory.getLogger("DiscordChat");
    private static final String API_URL = "https://discord.com/api/v10";
    private static final Pattern WEBHOOK_ID = Pattern.compile("/webhooks/(\\d+)/");
    private static final int MAX_CONTENT_LENGTH = 2000;
    private static final int MAX_USERNAME_LENGTH = 80;
    private static final Pattern RESERVED_NAME_WORD = Pattern.compile("(?i)(disc)(ord)|(cl)(yde)");

    private final HttpClient httpClient;
    private final String botToken;
    private final String channelId;
    private final String webhookUrl;
    private final String webhookId;
    private final ExecutorService queue = Executors.newSingleThreadExecutor(runnable -> {
        Thread thread = new Thread(runnable, "DiscordChat-Sender");
        thread.setDaemon(true);
        return thread;
    });

    private final Set<String> sentNonces = Collections.synchronizedSet(Collections.newSetFromMap(new LinkedHashMap<>() {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, Boolean> eldest) {
            return size() > 200;
        }
    }));

    public DiscordRest(HttpClient httpClient, String botToken, String channelId, String webhookUrl) {
        this.httpClient = httpClient;
        this.botToken = botToken;
        this.channelId = channelId;
        this.webhookUrl = webhookUrl;
        Matcher webhookIdMatcher = WEBHOOK_ID.matcher(webhookUrl);
        this.webhookId = webhookIdMatcher.find() ? webhookIdMatcher.group(1) : null;
    }

    public String webhookId() {
        return webhookId;
    }

    public boolean isOwnNonce(String nonce) {
        return nonce != null && sentNonces.contains(nonce);
    }

    public void send(String content, String username, String avatarUrl) {
        if (!webhookUrl.isEmpty()) {
            sendWebhook(content, username, avatarUrl);
        } else {
            sendAsBot(content);
        }
    }

    public void sendWebhook(String content, String username, String avatarUrl) {
        JsonObject body = baseBody(content);
        if (username != null && !username.isBlank()) {
            body.addProperty("username", truncate(safeWebhookName(username), MAX_USERNAME_LENGTH));
        }
        if (avatarUrl != null && !avatarUrl.isBlank()) body.addProperty("avatar_url", avatarUrl);
        enqueue(webhookUrl, body, false);
    }

    public void sendAsBot(String content) {
        if (botToken.isEmpty() || channelId.isEmpty()) return;
        JsonObject body = baseBody(content);
        String nonce = Long.toString(ThreadLocalRandom.current().nextLong(1L, Long.MAX_VALUE));
        sentNonces.add(nonce);
        body.addProperty("nonce", nonce);
        body.addProperty("enforce_nonce", true);
        enqueue(API_URL + "/channels/" + channelId + "/messages", body, true);
    }

    private static JsonObject baseBody(String content) {
        JsonObject body = new JsonObject();
        body.addProperty("content", truncate(content, MAX_CONTENT_LENGTH));
        JsonObject allowedMentions = new JsonObject();
        allowedMentions.add("parse", new JsonArray());
        body.add("allowed_mentions", allowedMentions);
        return body;
    }

    private void enqueue(String url, JsonObject body, boolean useBotToken) {
        if (queue.isShutdown()) return;
        queue.execute(() -> post(url, body, useBotToken));
    }

    private void post(String url, JsonObject body, boolean useBotToken) {
        for (int attempt = 0; attempt < 4; attempt++) {
            try {
                HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(url))
                        .timeout(Duration.ofSeconds(15))
                        .header("Content-Type", "application/json")
                        .header("User-Agent", "DiscordBot (https://fabricmc.net, 1.0) DiscordChatIntegration")
                        .POST(HttpRequest.BodyPublishers.ofString(body.toString()));
                if (useBotToken) request.header("Authorization", "Bot " + botToken);
                HttpResponse<String> response = httpClient.send(request.build(), HttpResponse.BodyHandlers.ofString());
                int statusCode = response.statusCode();
                if (statusCode == 429) {
                    double retryAfterSeconds = 1.0;
                    try {
                        retryAfterSeconds = JsonParser.parseString(response.body()).getAsJsonObject().get("retry_after").getAsDouble();
                    } catch (RuntimeException ignored) {
                    }
                    Thread.sleep((long) (retryAfterSeconds * 1000) + 50);
                    continue;
                }
                if (statusCode >= 500) {
                    Thread.sleep(1000L * (attempt + 1));
                    continue;
                }
                if (statusCode == 400 && body.has("username") && response.body().contains("\"username\"")) {
                    LOGGER.warn("Discord refused the webhook name \"{}\", sending the message under the default name",
                            body.get("username").getAsString());
                    body = withNameInContent(body);
                    continue;
                }
                if (statusCode >= 400) {
                    LOGGER.warn("Discord rejected a message ({}): {}", statusCode, response.body());
                }
                return;
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
                return;
            } catch (Exception exception) {
                LOGGER.warn("Could not send a message to Discord: {}", exception.toString());
                return;
            }
        }
        LOGGER.warn("Gave up sending a message to Discord after several retries");
    }

    public void shutdown(long timeoutMillis) {
        queue.shutdown();
        try {
            if (!queue.awaitTermination(timeoutMillis, TimeUnit.MILLISECONDS)) queue.shutdownNow();
        } catch (InterruptedException exception) {
            queue.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }

    static String safeWebhookName(String name) {
        String safeName = RESERVED_NAME_WORD.matcher(name).replaceAll(match -> match.group(1) != null
                ? match.group(1) + "\u200B" + match.group(2)
                : match.group(3) + "\u200B" + match.group(4));
        boolean reservedName = safeName.equalsIgnoreCase("everyone") || safeName.equalsIgnoreCase("here");
        return reservedName ? safeName + "\u200B" : safeName;
    }

    private static JsonObject withNameInContent(JsonObject body) {
        JsonObject bodyCopy = body.deepCopy();
        String name = bodyCopy.remove("username").getAsString().replace("\u200B", "");
        bodyCopy.remove("avatar_url");
        String content = "**" + DiscordText.escapeMarkdown(name) + "**: " + bodyCopy.get("content").getAsString();
        bodyCopy.addProperty("content", truncate(content, MAX_CONTENT_LENGTH));
        return bodyCopy;
    }

    private static String truncate(String text, int maxLength) {
        return text.length() <= maxLength ? text : text.substring(0, maxLength - 1) + "…";
    }
}
