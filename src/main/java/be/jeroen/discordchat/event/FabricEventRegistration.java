package be.jeroen.discordchat.event;

import be.jeroen.discordchat.bridge.DiscordBridge;
import be.jeroen.discordchat.bridge.MinecraftToDiscord;
import be.jeroen.discordchat.command.DiscordChatCommand;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.message.v1.ServerMessageEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.PlayerChatMessage;
import net.minecraft.server.level.ServerPlayer;

public final class FabricEventRegistration {
    private FabricEventRegistration() {
    }

    public static void registerAll(DiscordBridge bridge) {
        registerServerLifecycle(bridge);
        registerCommands();
        registerPlayerConnections(bridge.toDiscord());
        registerChat(bridge.toDiscord());
    }

    private static void registerServerLifecycle(DiscordBridge bridge) {
        ServerLifecycleEvents.SERVER_STARTED.register(bridge::onServerStarted);
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> bridge.onServerStopping());
    }

    private static void registerCommands() {
        CommandRegistrationCallback.EVENT.register((dispatcher, buildContext, selection) -> DiscordChatCommand.register(dispatcher));
    }

    private static void registerPlayerConnections(MinecraftToDiscord toDiscord) {
        ServerPlayConnectionEvents.JOIN.register((listener, packetSender, server) -> toDiscord.onJoin(listener.getPlayer()));
        ServerPlayConnectionEvents.DISCONNECT.register((listener, server) -> toDiscord.onLeave(listener.getPlayer()));
    }

    private static void registerChat(MinecraftToDiscord toDiscord) {
        ServerMessageEvents.CHAT_MESSAGE.register((message, sender, chatType) -> toDiscord.onChat(sender, message.signedContent()));
        ServerMessageEvents.COMMAND_MESSAGE.register((message, source, chatType) -> relayCommandMessage(toDiscord, message, source));
    }

    private static void relayCommandMessage(MinecraftToDiscord toDiscord, PlayerChatMessage message, CommandSourceStack source) {
        ServerPlayer player = source.getPlayer();
        if (player != null) toDiscord.onChat(player, message.signedContent());
        else toDiscord.onCommandChat(source.getTextName(), message.signedContent());
    }
}
