package com.degreeplanner.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/**
 * Specification of {@link TaskRunner}, without JavaFX: the "UI thread" is replaced by a queue that the test empties
 * itself, so it can check that results are handed over to the UI side and never applied on the background thread.
 */
class TaskRunnerTest {

    /** What the TaskRunner hands to the "UI thread"; the test runs these actions with {@link #runNextUiAction}. */
    private final BlockingQueue<Runnable> uiActions = new LinkedBlockingQueue<>();
    private final ExecutorService background = Executors.newSingleThreadExecutor();
    private final TaskRunner tasks = new TaskRunner(background, uiActions::add);

    @AfterEach
    void stopTheBackgroundThread() {
        tasks.shutdown();
    }

    /** Waits (at most 5 seconds) for the next action handed to the UI side, and runs it. */
    private void runNextUiAction() throws InterruptedException {
        Runnable action = uiActions.poll(5, TimeUnit.SECONDS);
        assertNotNull(action, "nothing was handed to the UI thread");
        action.run();
    }

    @Test
    void resultIsHandedToOnSuccessThroughTheUiThread() throws InterruptedException {
        AtomicReference<Integer> result = new AtomicReference<>();

        tasks.run(() -> 6 * 7, result::set, error -> fail("unexpected failure: " + error));

        assertNull(result.get(), "not applied before the UI thread runs it");
        runNextUiAction();
        assertEquals(42, result.get());
    }

    @Test
    void exceptionIsHandedToOnFailure() throws InterruptedException {
        RuntimeException boom = new IllegalStateException("database stopped");
        AtomicReference<Throwable> failure = new AtomicReference<>();

        tasks.run(() -> {
            throw boom;
        }, result -> fail("unexpected success: " + result), failure::set);

        runNextUiAction();
        assertSame(boom, failure.get());
    }

    @Test
    void errorIsReportedTooInsteadOfKillingTheThreadSilently() throws InterruptedException {
        // For example a StackOverflowError on a huge curriculum: the user must still get a message.
        AtomicReference<Throwable> failure = new AtomicReference<>();

        tasks.run(() -> {
            throw new StackOverflowError();
        }, result -> fail("unexpected success"), failure::set);

        runNextUiAction();
        assertTrue(failure.get() instanceof StackOverflowError);
    }

    @Test
    void workRunsOffTheCallingThread() throws InterruptedException {
        AtomicReference<Thread> worker = new AtomicReference<>();

        tasks.run(() -> {
            worker.set(Thread.currentThread());
            return "done";
        }, result -> { }, error -> fail("unexpected failure: " + error));

        runNextUiAction();
        assertNotSame(Thread.currentThread(), worker.get());
    }

    @Test
    void shutdownStopsTheBackgroundThread() {
        tasks.shutdown();

        assertTrue(background.isShutdown());
    }
}
