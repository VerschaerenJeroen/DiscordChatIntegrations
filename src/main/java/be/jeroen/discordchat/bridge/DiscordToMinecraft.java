package be.jeroen.discordchat.bridge;

import be.jeroen.discordchat.discord.DiscordMessage;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;

import java.util.Optional;
import java.util.function.Supplier;

final class DiscordToMinecraft {
    private final Supplier<Optional<BridgeConnection>> activeConnection;
    private final Supplier<Optional<MinecraftServer>> runningServer;

    DiscordToMinecraft(Supplier<Optional<BridgeConnection>> activeConnection, Supplier<Optional<MinecraftServer>> runningServer) {
        this.activeConnection = activeConnection;
        this.runningServer = runningServer;
    }

    void onMessage(DiscordMessage message) {
        Optional<MinecraftServer> server = runningServer.get();
        Optional<BridgeConnection> connection = activeConnection.get();
        if (server.isEmpty() || connection.isEmpty()) return;
        chatLineFor(message, connection.get()).ifPresent(line -> broadcast(server.get(), line));
    }

    private static Optional<Component> chatLineFor(DiscordMessage message, BridgeConnection connection) {
        if (!IncomingMessageFilter.shouldRelay(message, connection)) return Optional.empty();
        if (message.fromBot()) return IncomingChatFormatter.otherServerLine(message, connection.botUserId());
        return IncomingChatFormatter.discordUserLine(message);
    }

    private static void broadcast(MinecraftServer server, Component line) {
        server.execute(() -> server.getPlayerList().broadcastSystemMessage(line, false));
    }
}
