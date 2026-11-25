package com.degreeplanner.ui;

/**
 * Small helpers around JavaFX {@code Alert} dialogs, shared by the three controllers. Step 10 of the build order.
 */
public final class Dialogs {

    /** Private: every method is static. */
    private Dialogs() {
    }

    /** Shows an error, for example invalid input, a refused cycle or a database failure. */
    public static void showError(String title, String message) {
        throw new UnsupportedOperationException("Not implemented yet (step 10)");
    }

    /** Asks the user to confirm an action, for example deleting a course; true if confirmed. */
    public static boolean confirm(String title, String message) {
        throw new UnsupportedOperationException("Not implemented yet (step 10)");
    }
}
