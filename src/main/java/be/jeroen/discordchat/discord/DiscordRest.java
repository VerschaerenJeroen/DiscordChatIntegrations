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
    private static final String API = "https://discord.com/api/v10";
    private static final Pattern WEBHOOK_ID = Pattern.compile("/webhooks/(\\d+)/");
    private static final int MAX_CONTENT = 2000;
    private static final Pattern RESERVED_NAME_WORD = Pattern.compile("(?i)(disc)(ord)|(cl)(yde)");

    private final HttpClient http;
    private final String botToken;
    private final String channelId;
    private final String webhookUrl;
    private final String webhookId;
    private final ExecutorService queue = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "DiscordChat-Sender");
        t.setDaemon(true);
        return t;
    });

    private final Set<String> sentNonces = Collections.synchronizedSet(Collections.newSetFromMap(new LinkedHashMap<>() {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, Boolean> eldest) {
            return size() > 200;
        }
    }));

    public DiscordRest(HttpClient http, String botToken, String channelId, String webhookUrl) {
        this.http = http;
        this.botToken = botToken;
        this.channelId = channelId;
        this.webhookUrl = webhookUrl;
        Matcher m = WEBHOOK_ID.matcher(webhookUrl);
        this.webhookId = m.find() ? m.group(1) : null;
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
        if (username != null && !username.isBlank()) body.addProperty("username", truncate(safeWebhookName(username), 80));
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
        enqueue(API + "/channels/" + channelId + "/messages", body, true);
    }

    private static JsonObject baseBody(String content) {
        JsonObject body = new JsonObject();
        body.addProperty("content", truncate(content, MAX_CONTENT));
        JsonObject allowedMentions = new JsonObject();
        allowedMentions.add("parse", new JsonArray());
        body.add("allowed_mentions", allowedMentions);
        return body;
    }

    private void enqueue(String url, JsonObject body, boolean auth) {
        if (queue.isShutdown()) return;
        queue.execute(() -> post(url, body, auth));
    }

    private void post(String url, JsonObject body, boolean auth) {
        for (int attempt = 0; attempt < 4; attempt++) {
            try {
                String json = body.toString();
                HttpRequest.Builder req = HttpRequest.newBuilder(URI.create(url))
                        .timeout(Duration.ofSeconds(15))
                        .header("Content-Type", "application/json")
                        .header("User-Agent", "DiscordBot (https://fabricmc.net, 1.0) DiscordChatIntegration")
                        .POST(HttpRequest.BodyPublishers.ofString(json));
                if (auth) req.header("Authorization", "Bot " + botToken);
                HttpResponse<String> res = http.send(req.build(), HttpResponse.BodyHandlers.ofString());
                int code = res.statusCode();
                if (code == 429) {
                    double retryAfter = 1.0;
                    try {
                        retryAfter = JsonParser.parseString(res.body()).getAsJsonObject().get("retry_after").getAsDouble();
                    } catch (RuntimeException ignored) {
                    }
                    Thread.sleep((long) (retryAfter * 1000) + 50);
                    continue;
                }
                if (code >= 500) {
                    Thread.sleep(1000L * (attempt + 1));
                    continue;
                }
                if (code == 400 && body.has("username") && res.body().contains("\"username\"")) {
                    LOGGER.warn("Discord refused the webhook name \"{}\", sending the message under the default name", body.get("username").getAsString());
                    body = withNameInContent(body);
                    continue;
                }
                if (code >= 400) {
                    LOGGER.warn("Discord rejected a message ({}): {}", code, res.body());
                }
                return;
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            } catch (Exception e) {
                LOGGER.warn("Could not send a message to Discord: {}", e.toString());
                return;
            }
        }
        LOGGER.warn("Gave up sending a message to Discord after several retries");
    }

    public void shutdown(long timeoutMillis) {
        queue.shutdown();
        try {
            if (!queue.awaitTermination(timeoutMillis, TimeUnit.MILLISECONDS)) queue.shutdownNow();
        } catch (InterruptedException e) {
            queue.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }

    static String safeWebhookName(String name) {
        String safe = RESERVED_NAME_WORD.matcher(name).replaceAll(m -> m.group(1) != null
                ? m.group(1) + "\u200B" + m.group(2)
                : m.group(3) + "\u200B" + m.group(4));
        return safe.equalsIgnoreCase("everyone") || safe.equalsIgnoreCase("here") ? safe + "\u200B" : safe;
    }

    private static JsonObject withNameInContent(JsonObject body) {
        JsonObject copy = body.deepCopy();
        String name = copy.remove("username").getAsString().replace("\u200B", "");
        copy.remove("avatar_url");
        String content = "**" + DiscordText.escapeMarkdown(name) + "**: " + copy.get("content").getAsString();
        copy.addProperty("content", truncate(content, MAX_CONTENT));
        return copy;
    }

    private static String truncate(String s, int max) {
        return s.length() <= max ? s : s.substring(0, max - 1) + "…";
    }
}
