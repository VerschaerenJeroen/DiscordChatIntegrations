package be.jeroen.discordchat.bridge;

import be.jeroen.discordchat.config.ModConfig;
import be.jeroen.discordchat.discord.gateway.DiscordGateway;
import be.jeroen.discordchat.discord.rest.DiscordSender;

import java.util.Optional;

record BridgeConnection(ModConfig config, DiscordSender sender, Optional<DiscordGateway> gateway) {
    Optional<String> botUserId() {
        return gateway.map(DiscordGateway::botUserId);
    }

    void close(long flushTimeoutMillis) {
        gateway.ifPresent(DiscordGateway::stop);
        sender.shutdown(flushTimeoutMillis);
    }
}
