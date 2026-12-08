package org.dave.CompactMachines.handler;

import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

import org.dave.CompactMachines.utility.LogHelper;

/**
 * Small server-thread hand-off queue for 1.7.10 network handlers.
 *
 * <p>
 * 1.7.10 Forge simple-channel handlers are invoked on the Netty thread and there is no built-in server task queue.
 * Network handlers enqueue their world/storage mutations here; {@link CMTickHandler} drains the queue at the start
 * of each server tick.
 * </p>
 */
public final class ServerThreadExecutor {

    private static final Queue<Runnable> QUEUE = new ConcurrentLinkedQueue<Runnable>();

    private ServerThreadExecutor() {}

    public static void execute(Runnable task) {
        if (task != null) {
            QUEUE.add(task);
        }
    }

    public static void drain() {
        Runnable task;
        while ((task = QUEUE.poll()) != null) {
            try {
                task.run();
            } catch (Throwable throwable) {
                LogHelper.error("Error while processing a queued server task: " + throwable);
            }
        }
    }

    public static void clear() {
        QUEUE.clear();
    }

    public static int pendingTasks() {
        return QUEUE.size();
    }
}
