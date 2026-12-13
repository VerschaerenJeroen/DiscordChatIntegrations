package be.jeroen.discordchat.mixin;

import be.jeroen.discordchat.DiscordChat;
import net.minecraft.server.MinecraftServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MinecraftServer.class)
public abstract class MinecraftServerMixin {
    @Inject(method = "runServer", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/MinecraftServer;loadStatusIcon()Ljava/util/Optional;"))
    private void discordchat$onStarted(CallbackInfo callbackInfo) {
        DiscordChat.bridge().onServerStarted((MinecraftServer) (Object) this);
    }

    @Inject(method = "stopServer", at = @At("HEAD"))
    private void discordchat$onStopping(CallbackInfo callbackInfo) {
        DiscordChat.bridge().onServerStopping();
    }
}
