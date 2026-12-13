package com.degreeplanner.ui;

import com.degreeplanner.persistence.DataAccessException;
import com.degreeplanner.service.CycleDetectedException;

/**
 * Turns an exception into the text of an error dialog (FR8).
 *
 * <p>It contains no JavaFX code, so it is unit-tested without a window ({@code ErrorMessagesTest}).
 */
public final class ErrorMessages {

    /** Private: every method is static. */
    private ErrorMessages() {
    }

    /**
     * The message to show to the user for this error.
     *
     * <ul>
     *   <li>a refused cycle: the cycle in order, and the fact that nothing was saved;</li>
     *   <li>a database error: what the application was doing, then the database's own message;</li>
     *   <li>invalid input: the message of the rule, starting with a capital letter;</li>
     *   <li>anything else: its message, or its name if it has none.</li>
     * </ul>
     */
    public static String of(Throwable error) {
        if (error instanceof CycleDetectedException) {
            return error.getMessage() + "\n\nThese courses would require each other, so the link was not saved.";
        }
        if (error instanceof DataAccessException) {
            String message = error.getMessage() + ".";
            Throwable root = rootCause(error);
            if (root != error && root.getMessage() != null) {
                message += "\n\nDatabase message: " + root.getMessage();
            }
            return message;
        }
        String message = error.getMessage();
        if (message == null || message.isBlank()) {
            return "Unexpected error: " + error.getClass().getSimpleName();
        }
        return Character.toUpperCase(message.charAt(0)) + message.substring(1);
    }

    /**
     * True when the database refused a deletion because other rows still use the deleted one: a programme that
     * students follow, a course with results. PostgreSQL reports it with the SQL state 23503 (foreign key violation),
     * so the screen can say what to do instead of showing the database's own words.
     */
    public static boolean isStillInUse(Throwable error) {
        return error instanceof DataAccessException
                && rootCause(error) instanceof java.sql.SQLException sql
                && "23503".equals(sql.getSQLState());
    }

    /** The deepest cause: for a database error, the exception of the PostgreSQL driver. */
    private static Throwable rootCause(Throwable error) {
        Throwable root = error;
        while (root.getCause() != null && root.getCause() != root) {
            root = root.getCause();
        }
        return root;
    }
}
