package be.jeroen.discordchat;

import be.jeroen.discordchat.bridge.DiscordBridge;
import be.jeroen.discordchat.bridge.MinecraftToDiscord;
import be.jeroen.discordchat.config.ModConfig;
import be.jeroen.discordchat.discord.rest.UserAgent;
import be.jeroen.discordchat.event.FabricEventRegistration;
import net.fabricmc.api.DedicatedServerModInitializer;
import net.fabricmc.loader.api.FabricLoader;

public final class DiscordChat implements DedicatedServerModInitializer {
    public static final String MOD_ID = "discordchat";

    private static final DiscordBridge BRIDGE = new DiscordBridge(
            FabricLoader.getInstance().getConfigDir().resolve(ModConfig.FILE_NAME),
            UserAgent.forModVersion(modVersion()));

    public static DiscordBridge bridge() {
        return BRIDGE;
    }

    public static MinecraftToDiscord minecraftEvents() {
        return BRIDGE.toDiscord();
    }

    @Override
    public void onInitializeServer() {
        BRIDGE.loadConfig();
        FabricEventRegistration.registerAll(BRIDGE);
    }

    private static String modVersion() {
        return FabricLoader.getInstance().getModContainer(MOD_ID)
                .map(container -> container.getMetadata().getVersion().getFriendlyString())
                .orElse("unknown");
    }
}
