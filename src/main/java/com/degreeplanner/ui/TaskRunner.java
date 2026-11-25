package com.degreeplanner.ui;

import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Runs slow work (database access, planning) on a background thread and hands the result back to the JavaFX
 * Application Thread.
 *
 * <p>JavaFX draws the window on a single thread; a slow query on that thread would freeze the window (NFR5). This
 * class wraps {@code javafx.concurrent.Task} so the controllers never deal with threads directly. Step 10 of the
 * build order.
 */
public class TaskRunner {

    /**
     * @param work      what to compute, off the UI thread
     * @param onSuccess what to do with the result, on the UI thread
     * @param onFailure what to do with the exception, on the UI thread
     * @param <T>       the type of the result
     */
    public <T> void run(Supplier<T> work, Consumer<T> onSuccess, Consumer<Throwable> onFailure) {
        throw new UnsupportedOperationException("Not implemented yet (step 10)");
    }

    /** Stops the background thread when the application closes. */
    public void shutdown() {
        throw new UnsupportedOperationException("Not implemented yet (step 10)");
    }
}
