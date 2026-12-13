package be.jeroen.discordchat.mixin;

import be.jeroen.discordchat.DiscordChat;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalBooleanRef;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.server.PlayerAdvancements;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.gamerules.GameRules;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerAdvancements.class)
public abstract class PlayerAdvancementsMixin {
    @Shadow
    private ServerPlayer player;

    @Shadow
    public abstract AdvancementProgress getOrStartProgress(AdvancementHolder advancement);

    @Inject(method = "award", at = @At("HEAD"))
    private void discordchat$beforeAward(AdvancementHolder advancement, String criterion, CallbackInfoReturnable<Boolean> callbackInfo,
                                         @Share("wasDone") LocalBooleanRef wasDone) {
        wasDone.set(getOrStartProgress(advancement).isDone());
    }

    @Inject(method = "award", at = @At("RETURN"))
    private void discordchat$afterAward(AdvancementHolder advancement, String criterion, CallbackInfoReturnable<Boolean> callbackInfo,
                                        @Share("wasDone") LocalBooleanRef wasDone) {
        if (wasDone.get() || !getOrStartProgress(advancement).isDone()) return;
        advancement.value().display().ifPresent(display -> {
            if (display.announceToChat() && player.level().getGameRules().get(GameRules.SHOW_ADVANCEMENT_MESSAGES)) {
                DiscordChat.bridge().toDiscord().onAdvancement(player, display.type().createAnnouncement(advancement, player));
            }
        });
    }
}
