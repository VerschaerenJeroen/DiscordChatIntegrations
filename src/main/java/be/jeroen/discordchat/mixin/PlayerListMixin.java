package be.jeroen.discordchat.mixin;

import be.jeroen.discordchat.DiscordChat;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.ChatType;
import net.minecraft.network.chat.PlayerChatMessage;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.players.PlayerList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerList.class)
public abstract class PlayerListMixin {
    @Inject(method = "placeNewPlayer", at = @At("TAIL"))
    private void discordchat$onJoin(Connection connection, ServerPlayer player, CommonListenerCookie cookie, CallbackInfo callbackInfo) {
        DiscordChat.bridge().toDiscord().onJoin(player);
    }

    @Inject(method = "remove", at = @At("HEAD"))
    private void discordchat$onLeave(ServerPlayer player, CallbackInfo callbackInfo) {
        DiscordChat.bridge().toDiscord().onLeave(player);
    }

    @Inject(method = "broadcastChatMessage(Lnet/minecraft/network/chat/PlayerChatMessage;Lnet/minecraft/server/level/ServerPlayer;Lnet/minecraft/network/chat/ChatType$Bound;)V",
            at = @At("HEAD"))
    private void discordchat$onChat(PlayerChatMessage message, ServerPlayer sender, ChatType.Bound chatType, CallbackInfo callbackInfo) {
        DiscordChat.bridge().toDiscord().onChat(sender, message.signedContent());
    }

    @Inject(method = "broadcastChatMessage(Lnet/minecraft/network/chat/PlayerChatMessage;Lnet/minecraft/commands/CommandSourceStack;Lnet/minecraft/network/chat/ChatType$Bound;)V",
            at = @At("HEAD"))
    private void discordchat$onCommandChat(PlayerChatMessage message, CommandSourceStack sender, ChatType.Bound chatType, CallbackInfo callbackInfo) {
        ServerPlayer player = sender.getPlayer();
        if (player != null) {
            DiscordChat.bridge().toDiscord().onChat(player, message.signedContent());
        } else {
            DiscordChat.bridge().toDiscord().onCommandChat(sender.getTextName(), message.signedContent());
        }
    }
}
