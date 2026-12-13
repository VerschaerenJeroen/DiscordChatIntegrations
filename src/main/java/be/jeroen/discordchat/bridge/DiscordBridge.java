package be.jeroen.discordchat.bridge;

import be.jeroen.discordchat.config.ModConfig;
import be.jeroen.discordchat.discord.DiscordGateway;
import be.jeroen.discordchat.discord.DiscordRest;
import net.minecraft.server.MinecraftServer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.http.HttpClient;
import java.nio.file.Path;
import java.time.Duration;

public final class DiscordBridge {
    private static final Logger LOGGER = LoggerFactory.getLogger("DiscordChat");
    private static final HttpClient HTTP_CLIENT = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(20)).build();

    private final Path configFile;
    private final MinecraftToDiscord toDiscord = new MinecraftToDiscord(this);
    private final DiscordToMinecraft toMinecraft = new DiscordToMinecraft(this);

    private volatile ModConfig config = new ModConfig();
    private volatile DiscordRest rest;
    private volatile DiscordGateway gateway;
    private volatile MinecraftServer server;
    private volatile boolean stopping;

    public DiscordBridge(Path configFile) {
        this.configFile = configFile;
    }

    public MinecraftToDiscord toDiscord() {
        return toDiscord;
    }

    ModConfig config() {
        return config;
    }

    DiscordRest rest() {
        return rest;
    }

    MinecraftServer server() {
        return server;
    }

    boolean isStopping() {
        return stopping;
    }

    public boolean loadConfig() {
        try {
            config = ModConfig.load(configFile);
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
        disconnect(5000);
        server = null;
    }

    public boolean reload() {
        if (!loadConfig()) return false;
        synchronized (this) {
            disconnect(2000);
            connect();
        }
        return true;
    }

    public String status() {
        ModConfig currentConfig = config;
        if (!currentConfig.hasBot() && !currentConfig.hasWebhook()) {
            return "Not configured (edit config/discordchat.json, then /discordchat reload)";
        }
        DiscordGateway currentGateway = gateway;
        String receiving = currentGateway == null ? "off" : currentGateway.isReady() ? "connected" : "connecting / disconnected";
        StringBuilder status = new StringBuilder("Receiving: ").append(receiving)
                .append(" | Sending via: ").append(currentConfig.hasWebhook() ? "webhook" : "bot");
        if (!currentConfig.serverName.isBlank()) status.append(" | Server name: ").append(currentConfig.serverName);
        return status.toString();
    }

    private synchronized void connect() {
        if (stopping || server == null) return;
        ModConfig currentConfig = config;
        if (!currentConfig.hasBot() && !currentConfig.hasWebhook()) {
            LOGGER.warn("Discord Chat Integration is not set up yet: fill in {}", configFile);
            return;
        }
        ModConfig.Discord discord = currentConfig.discord;
        rest = new DiscordRest(HTTP_CLIENT, discord.botToken, discord.channelId, discord.webhookUrl);
        if (!currentConfig.hasBot()) {
            LOGGER.info("No bot token/channel configured: only sending to Discord through the webhook");
        } else if (currentConfig.toMinecraft.enabled) {
            gateway = new DiscordGateway(HTTP_CLIENT, discord.botToken, toMinecraft::onMessage);
            gateway.start();
        }
    }

    private synchronized void disconnect(long flushTimeoutMillis) {
        if (gateway != null) {
            gateway.stop();
            gateway = null;
        }
        if (rest != null) {
            rest.shutdown(flushTimeoutMillis);
            rest = null;
        }
    }
}
