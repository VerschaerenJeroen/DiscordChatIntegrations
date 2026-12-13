package be.jeroen.discordchat.config;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

final class LegacyConfigMigration {
    private static final String[][] MOVES = {
            {"botToken", "discord.botToken"},
            {"channelId", "discord.channelId"},
            {"webhookUrl", "discord.webhookUrl"},
            {"sendJoinLeave", "events.joinLeave"},
            {"sendDeaths", "events.deaths"},
            {"sendAdvancements", "events.advancements"},
            {"sendServerStartStop", "events.serverStartStop"},
            {"toDiscord.joinLeave", "events.joinLeave"},
            {"toDiscord.deaths", "events.deaths"},
            {"toDiscord.advancements", "events.advancements"},
            {"toDiscord.serverStartStop", "events.serverStartStop"},
    };

    private static final String[] REMOVED_OPTIONS = {
            "toDiscord", "toMinecraft", "sendChat", "receiveMessages", "relayBotMessages", "listCommand",
            "chatFormat", "joinFormat", "leaveFormat", "deathFormat", "advancementFormat", "serverStartedFormat",
            "serverStoppedFormat", "webhookUsername", "webhookAvatarUrl", "webhookServerUsername",
            "webhookServerAvatarUrl", "discordFormat", "botFormat",
    };

    private LegacyConfigMigration() {
    }

    static boolean migrate(JsonObject root) {
        boolean changed = false;
        for (String[] move : MOVES) {
            JsonElement value = remove(root, move[0]);
            if (value == null) continue;
            changed = true;
            String[] path = move[1].split("\\.");
            JsonObject target = root;
            for (int depth = 0; depth < path.length - 1; depth++) {
                JsonObject child = target.get(path[depth]) instanceof JsonObject existing ? existing : new JsonObject();
                target.add(path[depth], child);
                target = child;
            }
            String key = path[path.length - 1];
            if (!target.has(key)) target.add(key, value);
        }
        for (String option : REMOVED_OPTIONS) {
            if (root.remove(option) != null) changed = true;
        }
        return changed;
    }

    private static JsonElement remove(JsonObject root, String dottedPath) {
        String[] path = dottedPath.split("\\.");
        JsonObject parent = root;
        for (int depth = 0; depth < path.length - 1; depth++) {
            if (!(parent.get(path[depth]) instanceof JsonObject child)) return null;
            parent = child;
        }
        return parent.remove(path[path.length - 1]);
    }
}
