package com.degreeplanner.persistence;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

import javax.sql.DataSource;

import org.postgresql.ds.PGSimpleDataSource;

/**
 * Where the database is and how to log in.
 *
 * <p>The values come from {@code config/database.properties} (the application) or
 * {@code config/database-test.properties} (the integration tests): local files that are never committed, because
 * they contain a password. The {@code .example} files next to them show their format. {@link #toString()} hides the
 * password, so it never appears in a log or an error message. Step 7 of the build order.
 *
 * @param url      the JDBC URL, for example {@code jdbc:postgresql://localhost:5432/degree_planner}
 * @param user     the database user
 * @param password the database password
 */
public record DatabaseConfig(String url, String user, String password) {

    /**
     * Reads the settings from a properties file with the keys {@code db.url}, {@code db.user} and
     * {@code db.password}. The file is read as UTF-8, so a password may contain accents.
     *
     * @param propertiesFile the file to read, usually {@code config/database.properties}
     * @return the settings found in the file
     * @throws IllegalStateException if the file cannot be read, or a key is missing or blank
     */
    public static DatabaseConfig load(Path propertiesFile) {
        Properties properties = new Properties();
        try (Reader reader = Files.newBufferedReader(propertiesFile, StandardCharsets.UTF_8)) {
            properties.load(reader);
        } catch (IOException e) {
            throw new IllegalStateException("Cannot read the database settings in " + propertiesFile
                    + ": create it from " + propertiesFile + ".example and put your own values in it", e);
        }
        return new DatabaseConfig(
                required(properties, "db.url", propertiesFile),
                required(properties, "db.user", propertiesFile),
                required(properties, "db.password", propertiesFile));
    }

    /** The value of {@code key}, or an {@code IllegalStateException} naming the key if it is missing or blank. */
    private static String required(Properties properties, String key, Path propertiesFile) {
        String value = properties.getProperty(key);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("Missing or blank key " + key + " in " + propertiesFile);
        }
        return value;
    }

    /**
     * A data source for these settings, shared by the DAOs and by {@link DatabaseMigrator}.
     *
     * <p>{@code PGSimpleDataSource} comes with the PostgreSQL JDBC driver. It opens a new connection each time one is
     * asked for, and closing that connection really closes it. That is enough for a desktop application used by one
     * person; a connection pool (such as HikariCP) would only matter with many users.
     *
     * @return a data source that opens connections to this database
     */
    public DataSource dataSource() {
        PGSimpleDataSource dataSource = new PGSimpleDataSource();
        dataSource.setURL(url);
        dataSource.setUser(user);
        dataSource.setPassword(password);
        return dataSource;
    }

    /** Shows the URL and the user, never the password. */
    @Override
    public String toString() {
        return "DatabaseConfig[url=" + url + ", user=" + user + ", password=********]";
    }
}
