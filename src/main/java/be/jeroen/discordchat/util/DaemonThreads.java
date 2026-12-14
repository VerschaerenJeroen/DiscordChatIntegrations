package be.jeroen.discordchat.util;

import java.util.concurrent.ThreadFactory;

public final class DaemonThreads {
    private DaemonThreads() {
    }

    public static ThreadFactory named(String threadName) {
        return runnable -> {
            Thread thread = new Thread(runnable, threadName);
            thread.setDaemon(true);
            return thread;
        };
    }
}
