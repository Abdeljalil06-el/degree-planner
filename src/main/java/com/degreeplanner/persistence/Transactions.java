package com.degreeplanner.persistence;

import java.sql.Connection;
import java.sql.SQLException;

import javax.sql.DataSource;

/**
 * Runs several SQL statements as one transaction: either all of them are saved, or none.
 *
 * <p>Used when one change touches several rows or tables, for example a course and its offering terms, or a
 * requirement group and its alternatives. Without it, a failure in the middle (an unknown course, a trigger that
 * refuses a row) would leave half of the change in the database.
 */
final class Transactions {

    /** The statements to run, on the connection of the transaction. */
    @FunctionalInterface
    interface Work<T> {
        T run(Connection connection) throws SQLException;
    }

    /** Private: every method is static. */
    private Transactions() {
    }

    /**
     * Opens a connection, runs {@code work} in a transaction, commits it, or rolls it back if anything fails.
     *
     * @param failure the message of the {@link DataAccessException} thrown if the database refuses the work
     * @return what {@code work} returned
     */
    static <T> T inTransaction(DataSource dataSource, String failure, Work<T> work) {
        try (Connection connection = dataSource.getConnection()) {
            connection.setAutoCommit(false);
            try {
                T result = work.run(connection);
                connection.commit();
                return result;
            } catch (SQLException | RuntimeException e) {
                try {
                    connection.rollback();
                } catch (SQLException rollbackFailure) {
                    e.addSuppressed(rollbackFailure);
                }
                throw e;
            }
        } catch (SQLException e) {
            throw new DataAccessException(failure, e);
        }
    }
}
