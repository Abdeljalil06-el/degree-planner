package com.degreeplanner.testsupport;

import com.degreeplanner.persistence.DatabaseConfig;
import com.degreeplanner.persistence.DatabaseMigrator;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

import javax.sql.DataSource;

import org.testcontainers.DockerClientFactory;
import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * The PostgreSQL database used by the integration tests ({@code *IT} classes).
 *
 * <p>It is chosen once per test run, in this order:
 * <ol>
 *   <li>the environment variables {@code TEST_DB_URL}, {@code TEST_DB_USER} and {@code TEST_DB_PASSWORD}, if
 *       {@code TEST_DB_URL} is set: an existing server, for example the PostgreSQL service of the CI;</li>
 *   <li>otherwise, if Docker is running: a brand-new PostgreSQL 18 that Testcontainers starts in a Docker container
 *       for this test run and removes after it. Nothing to install or configure: {@code mvn verify} is enough;</li>
 *   <li>otherwise, {@code config/database-test.properties}: a database prepared by hand on this machine.</li>
 * </ol>
 * The first call to {@link #dataSource()} brings the schema up to date with the same Flyway migrations as the
 * application; every test then starts from empty tables by calling {@link #deleteAllRows()}.
 *
 * <p>Safety: because the tests delete every row, a database given by the environment or by the file must have a
 * name ending with {@code _test}, so a copy-paste mistake in the settings cannot wipe the real curriculum. The
 * container needs no such check: it exists only for the tests.
 */
public final class TestDatabase {

    /** The image of the container: the same major version of PostgreSQL as the application uses. */
    private static final String POSTGRES_IMAGE = "postgres:18-alpine";

    private static final Path SETTINGS = Path.of("config", "database-test.properties");

    /** Chosen once, then shared by every integration test of the run. */
    private static DatabaseConfig config;

    /** Created and migrated once, then shared by every integration test of the run. */
    private static DataSource dataSource;

    /**
     * The container, when Testcontainers is used. It is stopped and removed when the test run ends, by the small
     * clean-up container ("Ryuk") that Testcontainers starts next to it.
     */
    private static PostgreSQLContainer container;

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

    /** Where the test database is and how to log in; the password is never printed. */
    public static synchronized DatabaseConfig config() {
        if (config == null) {
            config = chooseDatabase();
            System.out.println("Integration tests use " + config);
        }
        return config;
    }

    /** Empties both tables. Called before each test, so that no test depends on another. */
    public static void deleteAllRows() throws SQLException {
        execute("TRUNCATE plan_course, plan, enrolment, student, programme_course, programme,"
                + " prerequisite_option, prerequisite_group, course_offering, course");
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

    private static DatabaseConfig chooseDatabase() {
        String url = System.getenv("TEST_DB_URL");
        if (url != null && !url.isBlank()) {
            requireTestDatabase(url, "the environment variable TEST_DB_URL");
            return new DatabaseConfig(url, requiredEnvironment("TEST_DB_USER"),
                    requiredEnvironment("TEST_DB_PASSWORD"));
        }
        if (DockerClientFactory.instance().isDockerAvailable()) {
            container = new PostgreSQLContainer(POSTGRES_IMAGE).withDatabaseName("degree_planner_test");
            container.start();
            return new DatabaseConfig(container.getJdbcUrl(), container.getUsername(), container.getPassword());
        }
        if (Files.exists(SETTINGS)) {
            DatabaseConfig fromFile = DatabaseConfig.load(SETTINGS);
            requireTestDatabase(fromFile.url(), SETTINGS.toString());
            return fromFile;
        }
        throw new IllegalStateException("No database for the integration tests. Start Docker (the tests then start"
                + " their own PostgreSQL), or create " + SETTINGS + " from " + SETTINGS + ".example.");
    }

    private static String requiredEnvironment(String name) {
        String value = System.getenv(name);
        if (value == null) {
            throw new IllegalStateException("TEST_DB_URL is set, so " + name + " must be set too");
        }
        return value;
    }

    private static void requireTestDatabase(String url, String source) {
        String afterHost = url.substring(url.lastIndexOf('/') + 1);
        String databaseName = afterHost.split("\\?")[0];
        if (!databaseName.endsWith("_test")) {
            throw new IllegalStateException("The integration tests delete every row, so they only run against a"
                    + " database whose name ends with _test, not '" + databaseName + "'. Check " + source + ".");
        }
    }
}
