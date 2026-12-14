package be.jeroen.discordchat.bridge;

import be.jeroen.discordchat.config.ConfigLoader;
import be.jeroen.discordchat.config.ModConfig;
import net.minecraft.server.MinecraftServer;

import java.nio.file.Path;
import java.util.Optional;

import static be.jeroen.discordchat.util.ModLog.LOGGER;

public final class DiscordBridge {
    private static final long SHUTDOWN_FLUSH_TIMEOUT_MILLIS = 5000;
    private static final long RELOAD_FLUSH_TIMEOUT_MILLIS = 2000;

    private final Path configFile;
    private final ConnectionFactory connectionFactory;
    private final MinecraftToDiscord toDiscord;
    private final DiscordToMinecraft toMinecraft;

    private volatile ModConfig config = new ModConfig();
    private volatile BridgeConnection connection;
    private volatile MinecraftServer server;
    private volatile boolean stopping;

    public DiscordBridge(Path configFile, String userAgent) {
        this.configFile = configFile;
        this.connectionFactory = new ConnectionFactory(userAgent);
        this.toDiscord = new MinecraftToDiscord(this::activeConnection, this::isStopping);
        this.toMinecraft = new DiscordToMinecraft(this::activeConnection, this::runningServer);
    }

    public MinecraftToDiscord toDiscord() {
        return toDiscord;
    }

    public boolean loadConfig() {
        try {
            config = ConfigLoader.load(configFile);
            return true;
        } catch (Exception exception) {
            LOGGER.error("Could not load {}, keeping the previous settings", configFile, exception);
            return false;
        }
    }

    public void onServerStarted(MinecraftServer minecraftServer) {
        server = minecraftServer;
        stopping = false;
        connect();
        toDiscord.onServerStarted();
    }

    public void onServerStopping() {
        if (stopping) return;
        stopping = true;
        toDiscord.onServerStopped();
        disconnect(SHUTDOWN_FLUSH_TIMEOUT_MILLIS);
        server = null;
    }

    public boolean reload() {
        if (!loadConfig()) return false;
        synchronized (this) {
            disconnect(RELOAD_FLUSH_TIMEOUT_MILLIS);
            connect();
        }
        return true;
    }

    public String status() {
        return BridgeStatus.describe(config, activeConnection());
    }

    private Optional<BridgeConnection> activeConnection() {
        return Optional.ofNullable(connection);
    }

    private Optional<MinecraftServer> runningServer() {
        return Optional.ofNullable(server);
    }

    private boolean isStopping() {
        return stopping;
    }

    private synchronized void connect() {
        if (stopping || server == null) return;
        ModConfig currentConfig = config;
        if (!currentConfig.isConfigured()) {
            LOGGER.warn("Discord Chat Integration is not set up yet: fill in {}, then run /discordchat reload", configFile);
            return;
        }
        connection = connectionFactory.open(currentConfig, toMinecraft::onMessage);
    }

    private synchronized void disconnect(long flushTimeoutMillis) {
        BridgeConnection closingConnection = connection;
        connection = null;
        if (closingConnection != null) closingConnection.close(flushTimeoutMillis);
    }
}
