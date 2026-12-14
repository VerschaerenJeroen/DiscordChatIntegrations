package be.jeroen.discordchat.discord.rest;

import be.jeroen.discordchat.util.DaemonThreads;
import be.jeroen.discordchat.util.ExecutorShutdown;

import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import static be.jeroen.discordchat.util.ModLog.LOGGER;

final class SendQueue {
    private static final int MAX_QUEUED_MESSAGES = 100;

    private final AtomicBoolean droppingMessages = new AtomicBoolean();
    private final ThreadPoolExecutor executor = new ThreadPoolExecutor(1, 1, 0L, TimeUnit.MILLISECONDS,
            new LinkedBlockingQueue<>(MAX_QUEUED_MESSAGES),
            DaemonThreads.named("DiscordChat-Sender"),
            this::onQueueFull);

    void submit(Runnable sendTask) {
        if (executor.isShutdown()) return;
        executor.execute(() -> {
            resetDroppingWhenCaughtUp();
            sendTask.run();
        });
    }

    void shutdown(long flushTimeoutMillis) {
        ExecutorShutdown.awaitThenForce(executor, flushTimeoutMillis);
    }

    private void resetDroppingWhenCaughtUp() {
        if (executor.getQueue().isEmpty()) droppingMessages.set(false);
    }

    private void onQueueFull(Runnable rejectedTask, ThreadPoolExecutor rejectingExecutor) {
        if (!rejectingExecutor.isShutdown() && droppingMessages.compareAndSet(false, true)) {
            LOGGER.warn("Discord cannot keep up with the messages from the server, skipping messages until it catches up");
        }
    }
}
