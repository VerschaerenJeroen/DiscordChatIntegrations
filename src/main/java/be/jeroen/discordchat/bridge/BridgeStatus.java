package be.jeroen.discordchat.bridge;

import be.jeroen.discordchat.config.ModConfig;
import be.jeroen.discordchat.discord.gateway.DiscordGateway;

import java.util.Optional;

final class BridgeStatus {
    private static final String NOT_CONFIGURED =
            "Not configured (edit config/" + ModConfig.FILE_NAME + ", then /discordchat reload)";

    private BridgeStatus() {
    }

    static String describe(ModConfig config, Optional<BridgeConnection> connection) {
        if (!config.isConfigured()) return NOT_CONFIGURED;
        Optional<DiscordGateway> gateway = connection.flatMap(BridgeConnection::gateway);
        return "Receiving: " + receivingStatus(gateway) + " | Sending via: " + sendingMethod(config);
    }

    private static String receivingStatus(Optional<DiscordGateway> gateway) {
        if (gateway.isEmpty()) return "off";
        if (gateway.get().isReady()) return "connected";
        String failure = gateway.get().failureReason();
        return failure == null ? "connecting / disconnected" : "stopped. " + failure;
    }

    private static String sendingMethod(ModConfig config) {
        return config.hasWebhook() ? "webhook" : "bot";
    }
}
