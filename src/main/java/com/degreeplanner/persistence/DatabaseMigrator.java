package com.degreeplanner.persistence;

import javax.sql.DataSource;

/**
 * Brings the database schema up to date with Flyway, once at start-up, before any DAO is used.
 *
 * <p>Flyway runs the SQL files of {@code src/main/resources/db/migration} ({@code V1__...}, {@code V2__...}) in
 * version order, each exactly once, and records them in the table {@code flyway_schema_history}. Golden rule: never
 * edit a migration that has already run; add a new {@code V2__...} file instead.
 *
 * <p>Needs the {@code flyway-core} and {@code flyway-database-postgresql} dependencies (not in pom.xml yet).
 * Step 7 of the build order.
 */
public final class DatabaseMigrator {

    /** Private: every method is static. */
    private DatabaseMigrator() {
    }

    /**
     * Applies every pending migration to the database behind this data source.
     *
     * @param dataSource the database to migrate
     * @throws DataAccessException if a migration fails
     */
    public static void migrate(DataSource dataSource) {
        throw new UnsupportedOperationException("Not implemented yet (step 7)");
    }
}
