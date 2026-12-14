package be.jeroen.discordchat.command;

import be.jeroen.discordchat.DiscordChat;
import be.jeroen.discordchat.config.ModConfig;
import com.mojang.brigadier.CommandDispatcher;
//? if >=26.4
import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;

public final class DiscordChatCommand {
    private DiscordChatCommand() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("discordchat")
                //? if >=26.4 {
                .requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_ADMINS))
                //?} else
                //.requires(Commands.hasPermission(Commands.LEVEL_ADMINS))
                .then(Commands.literal("reload").executes(context -> reload(context.getSource())))
                .then(Commands.literal("status").executes(context -> status(context.getSource()))));
    }

    private static int reload(CommandSourceStack source) {
        Thread.ofVirtual().name("DiscordChat-Reload").start(() -> {
            boolean reloaded = DiscordChat.bridge().reload();
            source.getServer().execute(() -> {
                if (reloaded) source.sendSuccess(() -> Component.literal("Discord Chat Integration reloaded"), true);
                else source.sendFailure(Component.literal("Could not read config/" + ModConfig.FILE_NAME + ", see the server log"));
            });
        });
        return 1;
    }

    private static int status(CommandSourceStack source) {
        source.sendSuccess(() -> Component.literal(DiscordChat.bridge().status()), false);
        return 1;
    }
}
