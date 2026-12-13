package com.degreeplanner;

/**
 * The entry point of the installed application (see the packaging folder).
 *
 * <p>An installer starts the application from the class path, and JavaFX then refuses a main class that extends
 * {@code Application} ("JavaFX runtime components are missing"). This plain class only starts {@link App}.
 */
public final class Launcher {

    /** Private: only {@link #main} is used. */
    private Launcher() {
    }

    public static void main(String[] args) {
        App.main(args);
    }
}
