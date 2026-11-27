package com.degreeplanner.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Specification of {@link DatabaseConfig}, written test-first in step 7. Each test writes a small properties file
 * in a temporary folder that JUnit creates and deletes ({@code @TempDir}), so no database is needed.
 */
class DatabaseConfigTest {

    @TempDir
    Path folder;

    /** Writes {@code content} to {@code database.properties} in the temporary folder, encoded in UTF-8. */
    private Path propertiesFile(String content) throws IOException {
        Path file = folder.resolve("database.properties");
        Files.writeString(file, content);
        return file;
    }

    @Test
    void readsUrlUserAndPasswordFromThePropertiesFile() throws IOException {
        Path file = propertiesFile("""
                db.url=jdbc:postgresql://localhost:5432/degree_planner
                db.user=degree_planner
                db.password=s3cret
                """);

        assertEquals(new DatabaseConfig("jdbc:postgresql://localhost:5432/degree_planner", "degree_planner", "s3cret"),
                DatabaseConfig.load(file));
    }

    @Test
    void passwordWithAccentsIsReadCorrectly() throws IOException {
        // The file is read as UTF-8. Read with the default ISO-8859-1 of Properties.load(InputStream),
        // "é" (two bytes in UTF-8) would become "Ã©" and the login would fail.
        Path file = propertiesFile("""
                db.url=jdbc:postgresql://localhost:5432/degree_planner
                db.user=degree_planner
                db.password=mot-de-passe-é
                """);

        assertEquals("mot-de-passe-é", DatabaseConfig.load(file).password());
    }

    @Test
    void missingFileIsReportedClearly() {
        Path missing = folder.resolve("database.properties");

        IllegalStateException e = assertThrows(IllegalStateException.class, () -> DatabaseConfig.load(missing));

        assertTrue(e.getMessage().contains(missing.toString()), "names the file: " + e.getMessage());
        assertTrue(e.getMessage().contains(".example"), "says how to create it: " + e.getMessage());
    }

    @Test
    void missingKeyIsReportedClearly() throws IOException {
        Path file = propertiesFile("""
                db.url=jdbc:postgresql://localhost:5432/degree_planner
                db.user=degree_planner
                """);

        IllegalStateException e = assertThrows(IllegalStateException.class, () -> DatabaseConfig.load(file));

        assertTrue(e.getMessage().contains("db.password"), "names the key: " + e.getMessage());
    }

    @Test
    void blankValueIsReportedClearly() throws IOException {
        Path file = propertiesFile("""
                db.url=jdbc:postgresql://localhost:5432/degree_planner
                db.user=
                db.password=s3cret
                """);

        IllegalStateException e = assertThrows(IllegalStateException.class, () -> DatabaseConfig.load(file));

        assertTrue(e.getMessage().contains("db.user"), "names the key: " + e.getMessage());
    }

    @Test
    void toStringDoesNotRevealThePassword() {
        DatabaseConfig config =
                new DatabaseConfig("jdbc:postgresql://localhost:5432/degree_planner", "degree_planner", "s3cret");

        assertFalse(config.toString().contains("s3cret"), config.toString());
        assertTrue(config.toString().contains("degree_planner"), "still shows where it connects: " + config);
    }
}
