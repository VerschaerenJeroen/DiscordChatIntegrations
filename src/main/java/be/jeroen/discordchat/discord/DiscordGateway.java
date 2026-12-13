package be.jeroen.discordchat.discord;

import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.nio.ByteBuffer;
import java.time.Duration;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

public final class DiscordGateway {
    private static final Logger LOGGER = LoggerFactory.getLogger("DiscordChat");
    private static final String DEFAULT_URL = "wss://gateway.discord.gg";
    private static final String QUERY = "/?v=10&encoding=json";
    private static final int INTENTS = (1 << 9) | (1 << 15);
    private static final long HELLO_TIMEOUT_SECONDS = 30;

    private final HttpClient httpClient;
    private final String token;
    private final Consumer<DiscordMessage> onMessage;
    private final ScheduledThreadPoolExecutor executor = createExecutor();

    private WebSocket socket;
    private int generation;
    private ScheduledFuture<?> heartbeatTask;
    private boolean heartbeatAcknowledged = true;
    private Integer sequence;
    private String sessionId;
    private String resumeUrl;
    private int failedAttempts;
    private volatile boolean stopped;
    private volatile boolean ready;
    private volatile String failureReason;
    private volatile String botUserId;

    public DiscordGateway(HttpClient httpClient, String token, Consumer<DiscordMessage> onMessage) {
        this.httpClient = httpClient;
        this.token = token;
        this.onMessage = onMessage;
    }

    public boolean isReady() {
        return ready;
    }

    /** Why the gateway gave up for good, or null while it is connected or still trying. */
    public String failureReason() {
        return failureReason;
    }

    /** The user id of this bot, known once Discord has accepted the connection. */
    public String botUserId() {
        return botUserId;
    }

    private static ScheduledThreadPoolExecutor createExecutor() {
        ScheduledThreadPoolExecutor scheduledExecutor = new ScheduledThreadPoolExecutor(1, runnable -> {
            Thread thread = new Thread(runnable, "DiscordChat-Gateway");
            thread.setDaemon(true);
            return thread;
        });
        // A pending reconnect must not keep the executor alive after stop()
        scheduledExecutor.setExecuteExistingDelayedTasksAfterShutdownPolicy(false);
        scheduledExecutor.setRemoveOnCancelPolicy(true);
        return scheduledExecutor;
    }

    public void start() {
        executor.execute(() -> connect(false));
    }

    public void stop() {
        stopped = true;
        ready = false;
        executor.execute(() -> {
            cancelHeartbeat();
            if (socket != null) {
                try {
                    socket.sendClose(WebSocket.NORMAL_CLOSURE, "shutdown").get(2, TimeUnit.SECONDS);
                } catch (Exception ignored) {
                    socket.abort();
                }
                socket = null;
            }
        });
        executor.shutdown();
        try {
            executor.awaitTermination(3, TimeUnit.SECONDS);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
        }
        executor.shutdownNow();
    }

    private void connect(boolean resume) {
        if (stopped) return;
        int connectionGeneration = ++generation;
        String baseUrl = resume && resumeUrl != null ? resumeUrl : DEFAULT_URL;
        if (!resume) {
            sessionId = null;
            sequence = null;
        }
        httpClient.newWebSocketBuilder()
                .connectTimeout(Duration.ofSeconds(20))
                .buildAsync(URI.create(baseUrl + QUERY), new Listener(connectionGeneration))
                .whenComplete((webSocket, error) -> executor.execute(() -> {
                    if (connectionGeneration != generation) {
                        if (webSocket != null) webSocket.abort();
                        return;
                    }
                    if (error != null) {
                        LOGGER.warn("Could not connect to Discord: {}", rootMessage(error));
                        scheduleReconnect(resume);
                    }
                }));
    }

    private void scheduleReconnect(boolean resume) {
        if (stopped || executor.isShutdown()) return;
        ready = false;
        cancelHeartbeat();
        if (socket != null) {
            socket.abort();
            socket = null;
        }
        generation++;
        long delayMillis = Math.min(60, 1L << Math.min(failedAttempts, 6)) * 1000L
                + ThreadLocalRandom.current().nextLong(1000);
        failedAttempts++;
        boolean canResume = resume && sessionId != null;
        executor.schedule(() -> connect(canResume), delayMillis, TimeUnit.MILLISECONDS);
    }

    private void send(JsonObject payload) {
        if (socket == null) return;
        try {
            socket.sendText(payload.toString(), true).get(10, TimeUnit.SECONDS);
        } catch (Exception exception) {
            LOGGER.debug("Gateway send failed: {}", exception.toString());
        }
    }

    private void cancelHeartbeat() {
        if (heartbeatTask != null) {
            heartbeatTask.cancel(false);
            heartbeatTask = null;
        }
    }

    private void handle(String text) {
        JsonObject payload = JsonParser.parseString(text).getAsJsonObject();
        int opcode = payload.get("op").getAsInt();
        JsonElement data = payload.get("d");
        switch (opcode) {
            case 0 -> {
                if (payload.has("s") && !payload.get("s").isJsonNull()) sequence = payload.get("s").getAsInt();
                dispatch(payload.get("t").getAsString(), data == null || data.isJsonNull() ? null : data.getAsJsonObject());
            }
            case 1 -> sendHeartbeat();
            case 7 -> scheduleReconnect(true);
            case 9 -> {
                boolean resumable = data != null && data.isJsonPrimitive() && data.getAsBoolean();
                if (!resumable) sessionId = null;
                scheduleReconnect(resumable);
            }
            case 10 -> hello(data.getAsJsonObject().get("heartbeat_interval").getAsLong());
            case 11 -> heartbeatAcknowledged = true;
            default -> {
            }
        }
    }

    private void hello(long heartbeatIntervalMillis) {
        cancelHeartbeat();
        heartbeatAcknowledged = true;
        long jitterMillis = (long) (heartbeatIntervalMillis * ThreadLocalRandom.current().nextDouble());
        heartbeatTask = executor.scheduleAtFixedRate(() -> {
            if (!heartbeatAcknowledged) {
                LOGGER.warn("Discord stopped answering heartbeats, reconnecting");
                scheduleReconnect(true);
                return;
            }
            sendHeartbeat();
        }, jitterMillis, heartbeatIntervalMillis, TimeUnit.MILLISECONDS);

        if (sessionId != null && sequence != null) {
            JsonObject resumeData = new JsonObject();
            resumeData.addProperty("token", token);
            resumeData.addProperty("session_id", sessionId);
            resumeData.addProperty("seq", sequence);
            send(payload(6, resumeData));
        } else {
            JsonObject properties = new JsonObject();
            properties.addProperty("os", System.getProperty("os.name", "unknown"));
            properties.addProperty("browser", "DiscordChatIntegration");
            properties.addProperty("device", "DiscordChatIntegration");
            JsonObject identifyData = new JsonObject();
            identifyData.addProperty("token", token);
            identifyData.addProperty("intents", INTENTS);
            identifyData.add("properties", properties);
            send(payload(2, identifyData));
        }
    }

    private void sendHeartbeat() {
        heartbeatAcknowledged = false;
        JsonObject heartbeat = new JsonObject();
        heartbeat.addProperty("op", 1);
        if (sequence == null) heartbeat.add("d", JsonNull.INSTANCE);
        else heartbeat.addProperty("d", sequence);
        send(heartbeat);
    }

    private void dispatch(String eventType, JsonObject data) {
        switch (eventType) {
            case "READY" -> {
                sessionId = data.get("session_id").getAsString();
                resumeUrl = data.has("resume_gateway_url") ? data.get("resume_gateway_url").getAsString() : null;
                JsonObject user = data.getAsJsonObject("user");
                botUserId = user.get("id").getAsString();
                failedAttempts = 0;
                ready = true;
                LOGGER.info("Connected to Discord as {}", user.get("username").getAsString());
            }
            case "RESUMED" -> {
                failedAttempts = 0;
                ready = true;
                LOGGER.info("Resumed Discord session");
            }
            case "MESSAGE_CREATE" -> {
                try {
                    onMessage.accept(DiscordMessage.parse(data));
                } catch (RuntimeException exception) {
                    LOGGER.error("Error while handling a Discord message", exception);
                }
            }
            default -> {
            }
        }
    }

    private void onClosed(int code, String reason) {
        ready = false;
        if (stopped) return;
        switch (code) {
            case 4004 -> fatal("The bot token is invalid. Check discord.botToken in config/discordchat.json");
            case 4013, 4014 -> fatal("Discord refused the intents. Enable the MESSAGE CONTENT intent in the "
                    + "Discord developer portal (Bot tab > Privileged Gateway Intents)");
            case 4010, 4011, 4012 -> fatal("Discord closed the connection (" + code + " " + reason + ")");
            default -> {
                boolean resume = code != 4007 && code != 4009 && code != WebSocket.NORMAL_CLOSURE;
                LOGGER.info("Discord connection closed ({} {}), reconnecting", code, reason);
                scheduleReconnect(resume);
            }
        }
    }

    private void fatal(String message) {
        LOGGER.error(message);
        failureReason = message;
        stopped = true;
        cancelHeartbeat();
    }

    private static JsonObject payload(int opcode, JsonObject data) {
        JsonObject payload = new JsonObject();
        payload.addProperty("op", opcode);
        payload.add("d", data);
        return payload;
    }

    private static String rootMessage(Throwable throwable) {
        Throwable cause = throwable;
        while (cause.getCause() != null) cause = cause.getCause();
        return cause.toString();
    }

    private final class Listener implements WebSocket.Listener {
        private final int listenerGeneration;
        private final StringBuilder buffer = new StringBuilder();

        Listener(int listenerGeneration) {
            this.listenerGeneration = listenerGeneration;
        }

        @Override
        public void onOpen(WebSocket webSocket) {
            executor.execute(() -> {
                if (listenerGeneration != generation) {
                    webSocket.abort();
                    return;
                }
                socket = webSocket;
                executor.schedule(this::reconnectIfNoHello, HELLO_TIMEOUT_SECONDS, TimeUnit.SECONDS);
            });
            webSocket.request(1);
        }

        private void reconnectIfNoHello() {
            if (listenerGeneration != generation || heartbeatTask != null) return;
            LOGGER.warn("Discord did not answer after connecting, reconnecting");
            scheduleReconnect(true);
        }

        @Override
        public CompletionStage<?> onText(WebSocket webSocket, CharSequence data, boolean last) {
            buffer.append(data);
            if (last) {
                String text = buffer.toString();
                buffer.setLength(0);
                executor.execute(() -> {
                    if (listenerGeneration != generation) return;
                    try {
                        handle(text);
                    } catch (RuntimeException exception) {
                        LOGGER.warn("Could not handle a gateway payload: {}", exception.toString());
                    }
                });
            }
            webSocket.request(1);
            return null;
        }

        @Override
        public CompletionStage<?> onBinary(WebSocket webSocket, ByteBuffer data, boolean last) {
            webSocket.request(1);
            return null;
        }

        @Override
        public CompletionStage<?> onClose(WebSocket webSocket, int statusCode, String reason) {
            if (!executor.isShutdown()) {
                executor.execute(() -> {
                    if (listenerGeneration == generation) onClosed(statusCode, reason);
                });
            }
            return null;
        }

        @Override
        public void onError(WebSocket webSocket, Throwable error) {
            if (!executor.isShutdown()) {
                executor.execute(() -> {
                    if (listenerGeneration != generation) return;
                    LOGGER.warn("Discord connection error: {}", rootMessage(error));
                    scheduleReconnect(true);
                });
            }
        }
    }
}
