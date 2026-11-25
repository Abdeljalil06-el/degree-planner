package com.degreeplanner.persistence;

/**
 * Thrown by the DAOs when the database cannot be used (connection lost, constraint violated, bad SQL).
 *
 * <p>It wraps the checked {@code SQLException} in an unchecked exception, so the service and the UI never depend
 * on JDBC types and are not forced to declare it. Step 8 of the build order.
 */
public class DataAccessException extends RuntimeException {

    /**
     * @param message what the DAO was trying to do, for example "Could not save prerequisite PROG1 -> PROG2"
     * @param cause   the original exception, usually a {@code SQLException}
     */
    public DataAccessException(String message, Throwable cause) {
        super(message, cause);
    }
}
