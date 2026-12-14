package be.jeroen.discordchat.bridge;

import be.jeroen.discordchat.config.ModConfig;
import be.jeroen.discordchat.discord.DiscordMessage;
import be.jeroen.discordchat.discord.gateway.DiscordGateway;
import be.jeroen.discordchat.discord.rest.DiscordCredentials;
import be.jeroen.discordchat.discord.rest.DiscordSender;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Optional;
import java.util.function.Consumer;

import static be.jeroen.discordchat.util.ModLog.LOGGER;

final class ConnectionFactory {
    private static final HttpClient HTTP_CLIENT = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(20)).build();

    private final String userAgent;

    ConnectionFactory(String userAgent) {
        this.userAgent = userAgent;
    }

    BridgeConnection open(ModConfig config, Consumer<DiscordMessage> onMessage) {
        DiscordSender sender = new DiscordSender(HTTP_CLIENT, userAgent, credentialsOf(config.discord));
        return new BridgeConnection(config, sender, startGatewayIfBotConfigured(config, onMessage));
    }

    private static Optional<DiscordGateway> startGatewayIfBotConfigured(ModConfig config, Consumer<DiscordMessage> onMessage) {
        if (!config.hasBot()) {
            LOGGER.info("No bot token/channel configured: only sending to Discord through the webhook");
            return Optional.empty();
        }
        DiscordGateway gateway = new DiscordGateway(HTTP_CLIENT, config.discord.botToken, onMessage);
        gateway.start();
        return Optional.of(gateway);
    }

    private static DiscordCredentials credentialsOf(ModConfig.Discord discord) {
        return new DiscordCredentials(discord.botToken, discord.channelId, discord.webhookUrl);
    }
}
