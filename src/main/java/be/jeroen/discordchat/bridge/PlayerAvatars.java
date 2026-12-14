package be.jeroen.discordchat.bridge;

import net.minecraft.server.level.ServerPlayer;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

final class PlayerAvatars {
    private static final String AVATAR_URL = "https://mc-heads.net/avatar/%s/128";
    private static final int MOJANG_ACCOUNT_UUID_VERSION = 4;

    private PlayerAvatars() {
    }

    static String urlFor(ServerPlayer player) {
        return AVATAR_URL.formatted(skinOwner(player));
    }

    private static String skinOwner(ServerPlayer player) {
        UUID uuid = player.getUUID();
        if (uuid.version() == MOJANG_ACCOUNT_UUID_VERSION) return uuid.toString();
        return URLEncoder.encode(player.getName().getString(), StandardCharsets.UTF_8);
    }
}
