package com.degreeplanner.testsupport;

import com.degreeplanner.persistence.DatabaseConfig;
import com.degreeplanner.persistence.DatabaseMigrator;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

import javax.sql.DataSource;

/**
 * The PostgreSQL database used by the integration tests ({@code *IT} classes).
 *
 * <p>Its settings are read from {@code config/database-test.properties}. The first call to {@link #dataSource()}
 * brings its schema up to date with the same Flyway migrations as the application; every test then starts from
 * empty tables by calling {@link #deleteAllRows()}.
 *
 * <p>Safety: because the tests delete every row, they refuse to run against a database whose name does not end with
 * {@code _test}, so a copy-paste mistake in the settings cannot wipe the real curriculum.
 */
public final class TestDatabase {

    private static final Path SETTINGS = Path.of("config", "database-test.properties");

    /** Created and migrated once, then shared by every integration test of the run. */
    private static DataSource dataSource;

    /** Private: every method is static. */
    private TestDatabase() {
    }

    /** The test database, migrated to the latest schema. */
    public static synchronized DataSource dataSource() {
        if (dataSource == null) {
            dataSource = config().dataSource();
            DatabaseMigrator.migrate(dataSource);
        }
        return dataSource;
    }

    /** The settings of the test database, after checking that its name ends with {@code _test}. */
    public static DatabaseConfig config() {
        DatabaseConfig config = DatabaseConfig.load(SETTINGS);
        requireTestDatabase(config.url());
        return config;
    }

    /** Empties both tables. Called before each test, so that no test depends on another. */
    public static void deleteAllRows() throws SQLException {
        execute("TRUNCATE prerequisite, course");
    }

    /**
     * Runs one SQL statement directly, without a DAO. Used to check a database constraint with a row that the Java
     * code would refuse to build, such as a course with 0 credits.
     */
    public static void execute(String sql) throws SQLException {
        try (Connection connection = dataSource().getConnection();
             Statement statement = connection.createStatement()) {
            statement.execute(sql);
        }
    }

    /** Runs a query and returns the first column of every row, as text. */
    public static List<String> firstColumn(String sql) throws SQLException {
        try (Connection connection = dataSource().getConnection();
             Statement statement = connection.createStatement();
             ResultSet rows = statement.executeQuery(sql)) {
            List<String> values = new ArrayList<>();
            while (rows.next()) {
                values.add(rows.getString(1));
            }
            return values;
        }
    }

    /**
     * A data source pointing at a port where no server listens, to test what happens when the database is down.
     * Port 1 is reserved and never used by PostgreSQL, so the connection is refused at once.
     */
    public static DataSource unreachable() {
        return new DatabaseConfig("jdbc:postgresql://127.0.0.1:1/none", "nobody", "nothing").dataSource();
    }

    private static void requireTestDatabase(String url) {
        String afterHost = url.substring(url.lastIndexOf('/') + 1);
        String databaseName = afterHost.split("\\?")[0];
        if (!databaseName.endsWith("_test")) {
            throw new IllegalStateException("The integration tests delete every row, so they only run against a"
                    + " database whose name ends with _test, not '" + databaseName + "'. Check " + SETTINGS + ".");
        }
    }
}
