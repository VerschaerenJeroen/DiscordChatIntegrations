package be.jeroen.discordchat;

import be.jeroen.discordchat.bridge.DiscordBridge;
import net.fabricmc.api.DedicatedServerModInitializer;
import net.fabricmc.loader.api.FabricLoader;

public final class DiscordChat implements DedicatedServerModInitializer {
    private static final DiscordBridge BRIDGE =
            new DiscordBridge(FabricLoader.getInstance().getConfigDir().resolve("discordchat.json"));

    public static DiscordBridge bridge() {
        return BRIDGE;
    }

    @Override
    public void onInitializeServer() {
        BRIDGE.loadConfig();
    }
}
