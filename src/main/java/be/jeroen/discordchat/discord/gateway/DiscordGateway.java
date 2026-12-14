package be.jeroen.discordchat.discord.gateway;

import be.jeroen.discordchat.discord.DiscordMessage;
import be.jeroen.discordchat.util.DaemonThreads;
import be.jeroen.discordchat.util.ExecutorShutdown;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.time.Duration;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

import static be.jeroen.discordchat.util.ModLog.LOGGER;
import static be.jeroen.discordchat.util.Throwables.rootMessage;

public final class DiscordGateway {
    private static final String DEFAULT_GATEWAY_URL = "wss://gateway.discord.gg";
    private static final String CONNECTION_QUERY = "/?v=10&encoding=json";
    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(20);
    private static final long HELLO_TIMEOUT_SECONDS = 30;
    private static final long SEND_TIMEOUT_SECONDS = 10;
    private static final long CLOSE_TIMEOUT_SECONDS = 2;
    private static final long STOP_TIMEOUT_MILLIS = 3000;

    private final HttpClient httpClient;
    private final String token;
    private final Consumer<DiscordMessage> onMessage;
    private final ScheduledThreadPoolExecutor executor = createExecutor();
    private final Heartbeat heartbeat = new Heartbeat(executor);
    private final GatewaySession session = new GatewaySession();
    private final ReconnectBackoff backoff = new ReconnectBackoff();

    private WebSocket socket;
    private int generation;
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

    public String failureReason() {
        return failureReason;
    }

    public String botUserId() {
        return botUserId;
    }

    public void start() {
        executor.execute(() -> connect(false));
    }

    public void stop() {
        stopped = true;
        ready = false;
        executor.execute(this::closeSocketGracefully);
        ExecutorShutdown.awaitThenForce(executor, STOP_TIMEOUT_MILLIS);
    }

    private static ScheduledThreadPoolExecutor createExecutor() {
        ScheduledThreadPoolExecutor scheduledExecutor = new ScheduledThreadPoolExecutor(1, DaemonThreads.named("DiscordChat-Gateway"));
        scheduledExecutor.setExecuteExistingDelayedTasksAfterShutdownPolicy(false);
        scheduledExecutor.setRemoveOnCancelPolicy(true);
        return scheduledExecutor;
    }

    private void connect(boolean resume) {
        if (stopped) return;
        int connectionGeneration = ++generation;
        if (!resume) session.forget();
        URI gatewayUri = URI.create(session.connectUrl(resume, DEFAULT_GATEWAY_URL) + CONNECTION_QUERY);
        httpClient.newWebSocketBuilder()
                .connectTimeout(CONNECT_TIMEOUT)
                .buildAsync(gatewayUri, new GatewayConnectionListener(new ConnectionCallbacks(connectionGeneration)))
                .whenComplete((webSocket, error) -> runOnGatewayThread(
                        () -> onConnectAttemptFinished(connectionGeneration, webSocket, error, resume)));
    }

    private void onConnectAttemptFinished(int connectionGeneration, WebSocket webSocket, Throwable error, boolean resume) {
        if (connectionGeneration != generation) {
            if (webSocket != null) webSocket.abort();
            return;
        }
        if (error != null) {
            LOGGER.warn("Could not connect to Discord: {}", rootMessage(error));
            scheduleReconnect(resume);
        }
    }

    private void scheduleReconnect(boolean resume) {
        if (stopped || executor.isShutdown()) return;
        ready = false;
        heartbeat.stop();
        abortSocket();
        generation++;
        boolean canResume = resume && session.hasSession();
        executor.schedule(() -> connect(canResume), backoff.nextDelayMillis(), TimeUnit.MILLISECONDS);
    }

    private void onSocketOpened(WebSocket webSocket) {
        socket = webSocket;
        int openedGeneration = generation;
        executor.schedule(() -> reconnectIfHelloMissing(openedGeneration), HELLO_TIMEOUT_SECONDS, TimeUnit.SECONDS);
    }

    private void reconnectIfHelloMissing(int openedGeneration) {
        if (openedGeneration != generation || heartbeat.isRunning()) return;
        LOGGER.warn("Discord did not answer after connecting, reconnecting");
        scheduleReconnect(true);
    }

    private void onSocketFailed(Throwable error) {
        LOGGER.warn("Discord connection error: {}", rootMessage(error));
        scheduleReconnect(true);
    }

    private void onSocketClosed(int code, String reason) {
        ready = false;
        if (stopped) return;
        CloseDecision decision = CloseDecision.forCode(code, reason);
        if (decision.isFatal()) {
            stopWithFailure(decision.failureMessage());
            return;
        }
        LOGGER.info("Discord connection closed ({} {}), reconnecting", code, reason);
        scheduleReconnect(decision.resume());
    }

    private void handlePayloadSafely(String text) {
        try {
            handlePayload(text);
        } catch (RuntimeException exception) {
            LOGGER.warn("Could not handle a gateway payload: {}", exception.toString());
        }
    }

    private void handlePayload(String text) {
        JsonObject payload = JsonParser.parseString(text).getAsJsonObject();
        JsonElement data = payload.get("d");
        switch (GatewayOpcode.fromCode(payload.get("op").getAsInt())) {
            case DISPATCH -> handleDispatch(payload, data);
            case HEARTBEAT -> sendHeartbeat();
            case RECONNECT -> scheduleReconnect(true);
            case INVALID_SESSION -> handleInvalidSession(data);
            case HELLO -> handleHello(data.getAsJsonObject().get("heartbeat_interval").getAsLong());
            case HEARTBEAT_ACK -> heartbeat.acknowledge();
            default -> {
            }
        }
    }

    private void handleHello(long heartbeatIntervalMillis) {
        heartbeat.start(heartbeatIntervalMillis, this::sendHeartbeat, this::onHeartbeatMissed);
        if (session.canResume()) send(GatewayPayloads.resume(token, session.sessionId(), session.lastSequence()));
        else send(GatewayPayloads.identify(token));
    }

    private void handleInvalidSession(JsonElement data) {
        boolean resumable = data != null && data.isJsonPrimitive() && data.getAsBoolean();
        if (!resumable) session.forget();
        scheduleReconnect(resumable);
    }

    private void handleDispatch(JsonObject payload, JsonElement data) {
        JsonElement sequence = payload.get("s");
        if (sequence != null && !sequence.isJsonNull()) session.updateSequence(sequence.getAsInt());
        JsonObject eventData = data != null && data.isJsonObject() ? data.getAsJsonObject() : new JsonObject();
        switch (payload.get("t").getAsString()) {
            case "READY" -> onReady(ReadyEvent.parse(eventData));
            case "RESUMED" -> onResumed();
            case "MESSAGE_CREATE" -> onMessageCreated(eventData);
            default -> {
            }
        }
    }

    private void onReady(ReadyEvent readyEvent) {
        session.start(readyEvent.sessionId(), readyEvent.resumeUrl());
        botUserId = readyEvent.botUserId();
        markConnected();
        LOGGER.info("Connected to Discord as {}", readyEvent.botUsername());
    }

    private void onResumed() {
        markConnected();
        LOGGER.info("Resumed Discord session");
    }

    private void onMessageCreated(JsonObject data) {
        try {
            onMessage.accept(DiscordMessage.parse(data));
        } catch (RuntimeException exception) {
            LOGGER.error("Error while handling a Discord message", exception);
        }
    }

    private void markConnected() {
        backoff.reset();
        ready = true;
    }

    private void onHeartbeatMissed() {
        LOGGER.warn("Discord stopped answering heartbeats, reconnecting");
        scheduleReconnect(true);
    }

    private void sendHeartbeat() {
        heartbeat.markSent();
        send(GatewayPayloads.heartbeat(session.lastSequence()));
    }

    private void send(JsonObject payload) {
        if (socket == null) return;
        try {
            socket.sendText(payload.toString(), true).get(SEND_TIMEOUT_SECONDS, TimeUnit.SECONDS);
        } catch (Exception exception) {
            LOGGER.debug("Gateway send failed: {}", exception.toString());
        }
    }

    private void stopWithFailure(String message) {
        LOGGER.error(message);
        failureReason = message;
        stopped = true;
        heartbeat.stop();
    }

    private void closeSocketGracefully() {
        heartbeat.stop();
        if (socket == null) return;
        try {
            socket.sendClose(WebSocket.NORMAL_CLOSURE, "shutdown").get(CLOSE_TIMEOUT_SECONDS, TimeUnit.SECONDS);
        } catch (Exception exception) {
            LOGGER.debug("Could not close the gateway connection cleanly: {}", exception.toString());
            socket.abort();
        }
        socket = null;
    }

    private void abortSocket() {
        if (socket == null) return;
        socket.abort();
        socket = null;
    }

    private void runOnGatewayThread(Runnable action) {
        try {
            executor.execute(action);
        } catch (RejectedExecutionException alreadyStopped) {
            LOGGER.debug("Ignoring a gateway event after shutdown");
        }
    }

    private final class ConnectionCallbacks implements GatewayConnectionListener.Callbacks {
        private final int connectionGeneration;

        ConnectionCallbacks(int connectionGeneration) {
            this.connectionGeneration = connectionGeneration;
        }

        @Override
        public void onOpened(WebSocket webSocket) {
            runOnGatewayThread(() -> {
                if (isCurrent()) onSocketOpened(webSocket);
                else webSocket.abort();
            });
        }

        @Override
        public void onText(String text) {
            runIfCurrent(() -> handlePayloadSafely(text));
        }

        @Override
        public void onClosed(int statusCode, String reason) {
            runIfCurrent(() -> onSocketClosed(statusCode, reason));
        }

        @Override
        public void onFailed(Throwable error) {
            runIfCurrent(() -> onSocketFailed(error));
        }

        private boolean isCurrent() {
            return connectionGeneration == generation;
        }

        private void runIfCurrent(Runnable action) {
            runOnGatewayThread(() -> {
                if (isCurrent()) action.run();
            });
        }
    }
}
