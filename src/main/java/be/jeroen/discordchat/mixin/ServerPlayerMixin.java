package be.jeroen.discordchat.mixin;

import be.jeroen.discordchat.DiscordChat;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ServerPlayer.class)
public abstract class ServerPlayerMixin {
    @ModifyExpressionValue(method = "die",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/damagesource/CombatTracker;getDeathMessage()Lnet/minecraft/network/chat/Component;"))
    private Component discordchat$onDeath(Component deathMessage) {
        DiscordChat.bridge().toDiscord().onDeath((ServerPlayer) (Object) this, deathMessage);
        return deathMessage;
    }
}
