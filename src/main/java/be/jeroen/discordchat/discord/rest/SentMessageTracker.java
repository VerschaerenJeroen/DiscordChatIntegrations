package be.jeroen.discordchat.discord.rest;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

final class SentMessageTracker {
    private static final int REMEMBERED_NONCES = 200;

    private final Optional<String> ownWebhookId;
    private final Set<String> sentNonces = Collections.synchronizedSet(Collections.newSetFromMap(new LinkedHashMap<String, Boolean>() {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, Boolean> eldest) {
            return size() > REMEMBERED_NONCES;
        }
    }));

    SentMessageTracker(Optional<String> ownWebhookId) {
        this.ownWebhookId = ownWebhookId;
    }

    String createNonce() {
        String nonce = Long.toString(ThreadLocalRandom.current().nextLong(1L, Long.MAX_VALUE));
        sentNonces.add(nonce);
        return nonce;
    }

    boolean isOwnMessage(String messageWebhookId, String messageNonce) {
        return isFromOwnWebhook(messageWebhookId) || isOwnNonce(messageNonce);
    }

    private boolean isFromOwnWebhook(String messageWebhookId) {
        return messageWebhookId != null && ownWebhookId.filter(messageWebhookId::equals).isPresent();
    }

    private boolean isOwnNonce(String messageNonce) {
        return messageNonce != null && sentNonces.contains(messageNonce);
    }
}
