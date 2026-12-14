package be.jeroen.discordchat.discord.gateway;

final class GatewaySession {
    private String sessionId;
    private Integer lastSequence;
    private String resumeUrl;

    void start(String newSessionId, String newResumeUrl) {
        sessionId = newSessionId;
        resumeUrl = newResumeUrl;
    }

    void updateSequence(int sequence) {
        lastSequence = sequence;
    }

    void forget() {
        sessionId = null;
        lastSequence = null;
    }

    boolean hasSession() {
        return sessionId != null;
    }

    boolean canResume() {
        return sessionId != null && lastSequence != null;
    }

    String connectUrl(boolean resume, String defaultUrl) {
        return resume && resumeUrl != null ? resumeUrl : defaultUrl;
    }

    String sessionId() {
        return sessionId;
    }

    Integer lastSequence() {
        return lastSequence;
    }
}
