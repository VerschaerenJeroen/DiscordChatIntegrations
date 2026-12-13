package be.jeroen.discordchat.text;

import be.jeroen.discordchat.config.ModConfig;

public final class Placeholders {
    private final String prefix;
    private final String server;
    private String player;
    private String uuid;
    private String message;

    private Placeholders(ModConfig config) {
        this.prefix = config.prefix();
        this.server = config.displayServerName();
    }

    public static Placeholders of(ModConfig config) {
        return new Placeholders(config);
    }

    public Placeholders player(String name, String uuid) {
        this.player = name;
        this.uuid = uuid;
        return this;
    }

    public Placeholders message(String message) {
        this.message = message;
        return this;
    }

    public String apply(String format) {
        String result = format.replace("{prefix}", prefix).replace("{server}", server);
        if (uuid != null) result = result.replace("{uuid}", uuid);
        if (player != null) result = result.replace("{player}", player);
        if (message != null) result = result.replace("{message}", message);
        return result;
    }
}
