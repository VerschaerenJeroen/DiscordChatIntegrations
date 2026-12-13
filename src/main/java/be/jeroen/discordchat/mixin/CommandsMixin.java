package be.jeroen.discordchat.mixin;

import be.jeroen.discordchat.command.DiscordChatCommand;
import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Commands.class)
public abstract class CommandsMixin {
    @Inject(method = "registerVanillaCommands", at = @At("TAIL"))
    private static void discordchat$register(CommandDispatcher<CommandSourceStack> dispatcher, Commands.CommandSelection selection,
                                             CommandBuildContext context, CallbackInfo callbackInfo) {
        DiscordChatCommand.register(dispatcher);
    }
}
