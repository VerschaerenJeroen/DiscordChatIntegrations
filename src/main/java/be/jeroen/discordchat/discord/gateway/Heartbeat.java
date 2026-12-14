package be.jeroen.discordchat.discord.gateway;

import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;

final class Heartbeat {
    private final ScheduledExecutorService executor;
    private ScheduledFuture<?> task;
    private boolean acknowledged = true;

    Heartbeat(ScheduledExecutorService executor) {
        this.executor = executor;
    }

    void start(long intervalMillis, Runnable sendBeat, Runnable onMissedAcknowledgement) {
        stop();
        acknowledged = true;
        long initialDelayMillis = (long) (intervalMillis * ThreadLocalRandom.current().nextDouble());
        task = executor.scheduleAtFixedRate(() -> beat(sendBeat, onMissedAcknowledgement),
                initialDelayMillis, intervalMillis, TimeUnit.MILLISECONDS);
    }

    void markSent() {
        acknowledged = false;
    }

    void acknowledge() {
        acknowledged = true;
    }

    boolean isRunning() {
        return task != null;
    }

    void stop() {
        if (task == null) return;
        task.cancel(false);
        task = null;
    }

    private void beat(Runnable sendBeat, Runnable onMissedAcknowledgement) {
        if (acknowledged) sendBeat.run();
        else onMissedAcknowledgement.run();
    }
}
