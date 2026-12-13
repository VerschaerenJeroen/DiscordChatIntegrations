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

    void onMessage(DiscordMessage msg) {
        ModConfig c = bridge.config();
        DiscordRest rest = bridge.rest();
        MinecraftServer server = bridge.server();
        if (server == null || rest == null) return;
        if (!c.discord.channelId.equals(msg.channelId()) || !msg.isUserContent()) return;
        if (isOwnMessage(msg, rest)) return;
        if (msg.fromBot() && !c.toMinecraft.relayBotMessages) return;

        String listCommand = c.toMinecraft.listCommand.trim();
        if (!msg.fromBot() && !listCommand.isEmpty() && msg.content().trim().equalsIgnoreCase(listCommand)) {
            server.execute(() -> replyPlayerList(server));
            return;
        }

        String text = DiscordText.toReadableText(msg);
        if (text.isBlank()) return;
        String line = (msg.fromBot() ? c.toMinecraft.botFormat : c.toMinecraft.format)
                .replace("{user}", DiscordText.cleanForMinecraft(msg.authorName()))
                .replace("{message}", DiscordText.cleanForMinecraft(text));
        Component component = Component.literal(line);
        server.execute(() -> server.getPlayerList().broadcastSystemMessage(component, false));
    }

    private static boolean isOwnMessage(DiscordMessage msg, DiscordRest rest) {
        return (msg.webhookId() != null && msg.webhookId().equals(rest.webhookId())) || rest.isOwnNonce(msg.nonce());
    }

    private void replyPlayerList(MinecraftServer server) {
        DiscordRest rest = bridge.rest();
        if (rest == null) return;
        List<ServerPlayer> players = server.getPlayerList().getPlayers();
        String names = players.stream()
                .map(p -> p.getName().getString())
                .sorted(String.CASE_INSENSITIVE_ORDER)
                .collect(Collectors.joining(", "));
        String reply = bridge.config().prefix()
                + "**" + players.size() + "/" + server.getPlayerList().getMaxPlayers() + "** players online"
                + (players.isEmpty() ? "" : ": " + DiscordText.escapeMarkdown(names));
        rest.sendAsBot(reply);
    }
}
