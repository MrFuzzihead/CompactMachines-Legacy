package org.dave.CompactMachines.handler;

import java.util.concurrent.atomic.AtomicInteger;

import org.junit.After;
import org.junit.Assert;
import org.junit.Test;

public class ServerThreadExecutorTest {

    @After
    public void clearQueue() {
        ServerThreadExecutor.clear();
    }

    @Test
    public void queuedTasksRunOnlyWhenDrained() {
        AtomicInteger runs = new AtomicInteger();

        ServerThreadExecutor.execute(runs::incrementAndGet);
        ServerThreadExecutor.execute(runs::incrementAndGet);

        Assert.assertEquals(0, runs.get());

        ServerThreadExecutor.drain();

        Assert.assertEquals(2, runs.get());
    }

    @Test
    public void aFailingTaskDoesNotStopTheRestOfTheQueue() {
        AtomicInteger runs = new AtomicInteger();

        ServerThreadExecutor.execute(() -> { throw new IllegalStateException("expected test failure"); });
        ServerThreadExecutor.execute(runs::incrementAndGet);

        ServerThreadExecutor.drain();

        Assert.assertEquals(1, runs.get());
    }
}
