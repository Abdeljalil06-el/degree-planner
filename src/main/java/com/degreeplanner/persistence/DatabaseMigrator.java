package com.degreeplanner.persistence;

import javax.sql.DataSource;

import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.FlywayException;

/**
 * Brings the database schema up to date with Flyway, once at start-up, before any DAO is used.
 *
 * <p>Flyway runs the SQL files of {@code src/main/resources/db/migration} ({@code V1__...}, {@code V2__...}) in
 * version order, each exactly once, and records them in the table {@code flyway_schema_history}. On an up-to-date
 * database it does nothing. Golden rule: never edit a migration that has already run; add a new {@code V2__...} file
 * instead. Step 7 of the build order; tested by {@code DatabaseMigratorIT}.
 */
public final class DatabaseMigrator {

    /** Where Flyway looks for the SQL files: the folder {@code db/migration} of the classpath. */
    private static final String MIGRATIONS = "classpath:db/migration";

    /** Private: every method is static. */
    private DatabaseMigrator() {
    }

    /**
     * Applies every pending migration to the database behind this data source.
     *
     * @param dataSource the database to migrate
     * @throws DataAccessException if the database cannot be reached or a migration fails
     */
    public static void migrate(DataSource dataSource) {
        try {
            Flyway.configure()
                    .dataSource(dataSource)
                    .locations(MIGRATIONS)
                    .load()
                    .migrate();
        } catch (FlywayException e) {
            throw new DataAccessException("Could not bring the database schema up to date", e);
        }
    }
}
