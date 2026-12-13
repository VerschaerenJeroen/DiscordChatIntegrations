package be.jeroen.discordchat.command;

import be.jeroen.discordchat.DiscordChat;
import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;

public final class DiscordChatCommand {
    private DiscordChatCommand() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("discordchat")
                .requires(Commands.hasPermission(Commands.LEVEL_ADMINS))
                .then(Commands.literal("reload").executes(ctx -> {
                    CommandSourceStack source = ctx.getSource();
                    Thread.ofVirtual().name("DiscordChat-Reload").start(() -> {
                        boolean ok = DiscordChat.bridge().reload();
                        source.getServer().execute(() -> {
                            if (ok) source.sendSuccess(() -> Component.literal("Discord Chat Integration reloaded"), true);
                            else source.sendFailure(Component.literal("Could not read config/discordchat.json, see the server log"));
                        });
                    });
                    return 1;
                }))
                .then(Commands.literal("status").executes(ctx -> {
                    ctx.getSource().sendSuccess(() -> Component.literal(DiscordChat.bridge().status()), false);
                    return 1;
                })));
    }
}
