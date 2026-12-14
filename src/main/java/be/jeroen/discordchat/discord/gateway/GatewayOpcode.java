package be.jeroen.discordchat.discord.gateway;

enum GatewayOpcode {
    DISPATCH(0),
    HEARTBEAT(1),
    IDENTIFY(2),
    RESUME(6),
    RECONNECT(7),
    INVALID_SESSION(9),
    HELLO(10),
    HEARTBEAT_ACK(11),
    UNKNOWN(-1);

    private final int code;

    GatewayOpcode(int code) {
        this.code = code;
    }

    int code() {
        return code;
    }

    static GatewayOpcode fromCode(int code) {
        for (GatewayOpcode opcode : values()) {
            if (opcode.code == code) return opcode;
        }
        return UNKNOWN;
    }
}
