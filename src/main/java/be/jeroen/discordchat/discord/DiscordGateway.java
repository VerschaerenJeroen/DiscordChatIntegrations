package be.jeroen.discordchat.discord;

import com.google.gson.JsonElement;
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
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

public final class DiscordGateway {
    private static final Logger LOGGER = LoggerFactory.getLogger("DiscordChat");
    private static final String DEFAULT_URL = "wss://gateway.discord.gg";
    private static final String QUERY = "/?v=10&encoding=json";
    private static final int INTENTS = (1 << 9) | (1 << 15);

    private final HttpClient http;
    private final String token;
    private final Consumer<JsonObject> onMessage;
    private final ScheduledExecutorService executor = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread t = new Thread(r, "DiscordChat-Gateway");
        t.setDaemon(true);
        return t;
    });

    private WebSocket socket;
    private int generation;
    private ScheduledFuture<?> heartbeatTask;
    private boolean heartbeatAcked = true;
    private Integer sequence;
    private String sessionId;
    private String resumeUrl;
    private int failedAttempts;
    private volatile boolean stopped;
    private volatile boolean ready;
    private volatile String selfId;

    public DiscordGateway(HttpClient http, String token, Consumer<JsonObject> onMessage) {
        this.http = http;
        this.token = token;
        this.onMessage = onMessage;
    }

    public boolean isReady() {
        return ready;
    }

    public String selfId() {
        return selfId;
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
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        executor.shutdownNow();
    }

    private void connect(boolean resume) {
        if (stopped) return;
        int gen = ++generation;
        String base = resume && resumeUrl != null ? resumeUrl : DEFAULT_URL;
        if (!resume) {
            sessionId = null;
            sequence = null;
        }
        http.newWebSocketBuilder()
                .connectTimeout(Duration.ofSeconds(20))
                .buildAsync(URI.create(base + QUERY), new Listener(gen))
                .whenComplete((ws, error) -> executor.execute(() -> {
                    if (gen != generation) {
                        if (ws != null) ws.abort();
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
        long delay = Math.min(60, 1L << Math.min(failedAttempts, 6)) * 1000L
                + ThreadLocalRandom.current().nextLong(1000);
        failedAttempts++;
        boolean canResume = resume && sessionId != null;
        executor.schedule(() -> connect(canResume), delay, TimeUnit.MILLISECONDS);
    }

    private void send(JsonObject payload) {
        if (socket == null) return;
        try {
            socket.sendText(payload.toString(), true).get(10, TimeUnit.SECONDS);
        } catch (Exception e) {
            LOGGER.debug("Gateway send failed: {}", e.toString());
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
        int op = payload.get("op").getAsInt();
        JsonElement d = payload.get("d");
        switch (op) {
            case 0 -> {
                if (payload.has("s") && !payload.get("s").isJsonNull()) sequence = payload.get("s").getAsInt();
                dispatch(payload.get("t").getAsString(), d == null || d.isJsonNull() ? null : d.getAsJsonObject());
            }
            case 1 -> sendHeartbeat();
            case 7 -> scheduleReconnect(true);
            case 9 -> {
                boolean resumable = d != null && d.isJsonPrimitive() && d.getAsBoolean();
                if (!resumable) sessionId = null;
                scheduleReconnect(resumable);
            }
            case 10 -> hello(d.getAsJsonObject().get("heartbeat_interval").getAsLong());
            case 11 -> heartbeatAcked = true;
            default -> {
            }
        }
    }

    private void hello(long interval) {
        cancelHeartbeat();
        heartbeatAcked = true;
        long jitter = (long) (interval * ThreadLocalRandom.current().nextDouble());
        heartbeatTask = executor.scheduleAtFixedRate(() -> {
            if (!heartbeatAcked) {
                LOGGER.warn("Discord stopped answering heartbeats, reconnecting");
                scheduleReconnect(true);
                return;
            }
            sendHeartbeat();
        }, jitter, interval, TimeUnit.MILLISECONDS);

        if (sessionId != null && sequence != null) {
            JsonObject d = new JsonObject();
            d.addProperty("token", token);
            d.addProperty("session_id", sessionId);
            d.addProperty("seq", sequence);
            send(op(6, d));
        } else {
            JsonObject props = new JsonObject();
            props.addProperty("os", System.getProperty("os.name", "unknown"));
            props.addProperty("browser", "DiscordChatIntegration");
            props.addProperty("device", "DiscordChatIntegration");
            JsonObject d = new JsonObject();
            d.addProperty("token", token);
            d.addProperty("intents", INTENTS);
            d.add("properties", props);
            send(op(2, d));
        }
    }

    private void sendHeartbeat() {
        heartbeatAcked = false;
        JsonObject hb = new JsonObject();
        hb.addProperty("op", 1);
        if (sequence == null) hb.add("d", com.google.gson.JsonNull.INSTANCE);
        else hb.addProperty("d", sequence);
        send(hb);
    }

    private void dispatch(String type, JsonObject d) {
        switch (type) {
            case "READY" -> {
                sessionId = d.get("session_id").getAsString();
                resumeUrl = d.has("resume_gateway_url") ? d.get("resume_gateway_url").getAsString() : null;
                JsonObject user = d.getAsJsonObject("user");
                selfId = user.get("id").getAsString();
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
                    onMessage.accept(d);
                } catch (RuntimeException e) {
                    LOGGER.error("Error while handling a Discord message", e);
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
            case 4004 -> fatal("The bot token is invalid. Check botToken in config/discordchat.json");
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
        stopped = true;
        cancelHeartbeat();
    }

    private static JsonObject op(int op, JsonObject d) {
        JsonObject o = new JsonObject();
        o.addProperty("op", op);
        o.add("d", d);
        return o;
    }

    private static String rootMessage(Throwable t) {
        while (t.getCause() != null) t = t.getCause();
        return t.toString();
    }

    private final class Listener implements WebSocket.Listener {
        private final int gen;
        private final StringBuilder buffer = new StringBuilder();

        Listener(int gen) {
            this.gen = gen;
        }

        @Override
        public void onOpen(WebSocket ws) {
            executor.execute(() -> {
                if (gen == generation) socket = ws;
                else ws.abort();
            });
            ws.request(1);
        }

        @Override
        public CompletionStage<?> onText(WebSocket ws, CharSequence data, boolean last) {
            buffer.append(data);
            if (last) {
                String text = buffer.toString();
                buffer.setLength(0);
                executor.execute(() -> {
                    if (gen != generation) return;
                    try {
                        handle(text);
                    } catch (RuntimeException e) {
                        LOGGER.warn("Could not handle a gateway payload: {}", e.toString());
                    }
                });
            }
            ws.request(1);
            return null;
        }

        @Override
        public CompletionStage<?> onBinary(WebSocket ws, ByteBuffer data, boolean last) {
            ws.request(1);
            return null;
        }

        @Override
        public CompletionStage<?> onClose(WebSocket ws, int statusCode, String reason) {
            if (!executor.isShutdown()) {
                executor.execute(() -> {
                    if (gen == generation) onClosed(statusCode, reason);
                });
            }
            return null;
        }

        @Override
        public void onError(WebSocket ws, Throwable error) {
            if (!executor.isShutdown()) {
                executor.execute(() -> {
                    if (gen != generation) return;
                    LOGGER.warn("Discord connection error: {}", rootMessage(error));
                    scheduleReconnect(true);
                });
            }
        }
    }
}
