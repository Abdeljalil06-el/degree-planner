package com.degreeplanner.persistence;

import java.nio.file.Path;

import javax.sql.DataSource;

/**
 * Where the database is and how to log in.
 *
 * <p>The values come from {@code config/database.properties}, a local file that is never committed: it contains a
 * password. {@code config/database.properties.example} shows its format. When implementing, override
 * {@code toString()} so that the password never appears in a log or an error message. Step 7 of the build order.
 *
 * @param url      the JDBC URL, for example {@code jdbc:postgresql://localhost:5432/degree_planner}
 * @param user     the database user
 * @param password the database password
 */
public record DatabaseConfig(String url, String user, String password) {

    /**
     * Reads the settings from a properties file with the keys {@code db.url}, {@code db.user} and
     * {@code db.password}.
     *
     * @param propertiesFile the file to read, usually {@code config/database.properties}
     * @return the settings found in the file
     * @throws IllegalStateException if the file cannot be read or a key is missing
     */
    public static DatabaseConfig load(Path propertiesFile) {
        throw new UnsupportedOperationException("Not implemented yet (step 7)");
    }

    /**
     * A data source for these settings, shared by the DAOs and by {@link DatabaseMigrator}.
     * Needs the PostgreSQL JDBC driver (not in pom.xml yet).
     *
     * @return a data source that opens connections to this database
     */
    public DataSource dataSource() {
        throw new UnsupportedOperationException("Not implemented yet (step 7)");
    }
}
