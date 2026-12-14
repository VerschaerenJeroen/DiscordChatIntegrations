package be.jeroen.discordchat.config;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.List;

final class LegacyConfigMigration {
    private static final List<Move> MOVES = List.of(
            new Move("botToken", "discord.botToken"),
            new Move("channelId", "discord.channelId"),
            new Move("webhookUrl", "discord.webhookUrl"),
            new Move("sendJoinLeave", "events.joinLeave"),
            new Move("sendDeaths", "events.deaths"),
            new Move("sendAdvancements", "events.advancements"),
            new Move("sendServerStartStop", "events.serverStartStop"),
            new Move("toDiscord.joinLeave", "events.joinLeave"),
            new Move("toDiscord.deaths", "events.deaths"),
            new Move("toDiscord.advancements", "events.advancements"),
            new Move("toDiscord.serverStartStop", "events.serverStartStop"));

    private static final List<String> REMOVED_OPTIONS = List.of(
            "toDiscord", "toMinecraft", "sendChat", "receiveMessages", "relayBotMessages", "listCommand",
            "chatFormat", "joinFormat", "leaveFormat", "deathFormat", "advancementFormat", "serverStartedFormat",
            "serverStoppedFormat", "webhookUsername", "webhookAvatarUrl", "webhookServerUsername",
            "webhookServerAvatarUrl", "discordFormat", "botFormat");

    private record Move(String source, String destination) {
    }

    private LegacyConfigMigration() {
    }

    static boolean migrate(JsonObject root) {
        boolean moved = moveRenamedOptions(root);
        boolean removed = removeDroppedOptions(root);
        return moved || removed;
    }

    private static boolean moveRenamedOptions(JsonObject root) {
        boolean changed = false;
        for (Move move : MOVES) {
            JsonElement value = JsonPaths.remove(root, move.source());
            if (value == null) continue;
            JsonPaths.putIfAbsent(root, move.destination(), value);
            changed = true;
        }
        return changed;
    }

    private static boolean removeDroppedOptions(JsonObject root) {
        boolean changed = false;
        for (String option : REMOVED_OPTIONS) {
            if (root.remove(option) != null) changed = true;
        }
        return changed;
    }
}
