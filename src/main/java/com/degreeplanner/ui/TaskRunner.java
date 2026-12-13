package com.degreeplanner.ui;

import java.util.concurrent.Executor;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;
import java.util.function.Supplier;

import javafx.application.Platform;

/**
 * Runs slow work (database access, planning) on a background thread and hands the result back to the JavaFX
 * Application Thread.
 *
 * <p>JavaFX draws the window on a single thread; a slow query on that thread would freeze the window (NFR5). And
 * JavaFX controls may only be changed on that thread. So {@link #run} does the work on one background thread, then
 * passes the result (or the error) to {@code Platform.runLater}. The controllers never deal with threads directly.
 *
 * <p>There is one background thread, so the tasks run one after another in the order they were submitted: two
 * clicks can never modify the database at the same time. Step 10 of the build order.
 */
public class TaskRunner {

    private final ExecutorService background;
    private final Executor uiThread;

    /** The runner used by the application: one daemon thread, results delivered with {@code Platform.runLater}. */
    public TaskRunner() {
        this(Executors.newSingleThreadExecutor(work -> {
            Thread thread = new Thread(work, "degree-planner-worker");
            thread.setDaemon(true); // never keeps the program alive after the window is closed
            return thread;
        }), Platform::runLater);
    }

    /**
     * For the tests, which replace the JavaFX thread by an executor they control.
     *
     * @param background where the work runs
     * @param uiThread   where {@code onSuccess} and {@code onFailure} run
     */
    TaskRunner(ExecutorService background, Executor uiThread) {
        this.background = background;
        this.uiThread = uiThread;
    }

    /**
     * @param work      what to compute, off the UI thread
     * @param onSuccess what to do with the result, on the UI thread
     * @param onFailure what to do with the exception, on the UI thread
     * @param <T>       the type of the result
     */
    public <T> void run(Supplier<T> work, Consumer<T> onSuccess, Consumer<Throwable> onFailure) {
        background.execute(() -> {
            T result;
            try {
                result = work.get();
            } catch (Throwable error) { // also Errors: the user must get a message, not a silent dead thread
                uiThread.execute(() -> onFailure.accept(error));
                return;
            }
            uiThread.execute(() -> onSuccess.accept(result));
        });
    }

    /** Stops the background thread when the application closes. */
    public void shutdown() {
        background.shutdownNow();
    }
}
