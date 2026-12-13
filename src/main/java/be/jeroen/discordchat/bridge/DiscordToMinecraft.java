package be.jeroen.discordchat.bridge;

import be.jeroen.discordchat.config.ModConfig;
import be.jeroen.discordchat.discord.DiscordMessage;
import be.jeroen.discordchat.discord.DiscordRest;
import be.jeroen.discordchat.text.DiscordText;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;
import java.util.stream.Collectors;

final class DiscordToMinecraft {
    private final DiscordBridge bridge;

    DiscordToMinecraft(DiscordBridge bridge) {
        this.bridge = bridge;
    }

    void onMessage(DiscordMessage message) {
        ModConfig config = bridge.config();
        DiscordRest rest = bridge.rest();
        MinecraftServer server = bridge.server();
        if (server == null || rest == null) return;
        if (!config.discord.channelId.equals(message.channelId()) || !message.isUserContent()) return;
        if (isOwnMessage(message, rest)) return;
        if (message.fromBot() && !config.toMinecraft.relayBotMessages) return;

        String listCommand = config.toMinecraft.listCommand.trim();
        if (!message.fromBot() && !listCommand.isEmpty() && message.content().trim().equalsIgnoreCase(listCommand)) {
            server.execute(() -> replyPlayerList(server));
            return;
        }

        String text = DiscordText.toReadableText(message);
        if (text.isBlank()) return;
        String chatLine = (message.fromBot() ? config.toMinecraft.botFormat : config.toMinecraft.format)
                .replace("{user}", DiscordText.cleanForMinecraft(message.authorName()))
                .replace("{message}", DiscordText.cleanForMinecraft(text));
        Component component = Component.literal(chatLine);
        server.execute(() -> server.getPlayerList().broadcastSystemMessage(component, false));
    }

    private static boolean isOwnMessage(DiscordMessage message, DiscordRest rest) {
        return (message.webhookId() != null && message.webhookId().equals(rest.webhookId())) || rest.isOwnNonce(message.nonce());
    }

    private void replyPlayerList(MinecraftServer server) {
        DiscordRest rest = bridge.rest();
        if (rest == null) return;
        List<ServerPlayer> players = server.getPlayerList().getPlayers();
        String names = players.stream()
                .map(player -> player.getName().getString())
                .sorted(String.CASE_INSENSITIVE_ORDER)
                .collect(Collectors.joining(", "));
        String reply = bridge.config().prefix()
                + "**" + players.size() + "/" + server.getPlayerList().getMaxPlayers() + "** players online"
                + (players.isEmpty() ? "" : ": " + DiscordText.escapeMarkdown(names));
        rest.sendAsBot(reply);
    }
}
