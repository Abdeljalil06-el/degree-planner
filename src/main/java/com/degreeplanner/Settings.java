package com.degreeplanner;

import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Where the application looks for its database settings.
 *
 * <p>Started from the project folder ({@code mvn javafx:run}), it reads {@code config/database.properties}. Installed
 * with an installer, it has no project folder: it reads {@code .degree-planner/database.properties} in the user's
 * home folder instead.
 */
final class Settings {

    private static final String FILE = "database.properties";

    /** Private: every method is static. */
    private Settings() {
    }

    /**
     * The settings file to read: the one of the project folder if it exists, otherwise the one of the home folder,
     * whether it exists or not (the error message then tells the user where to create it).
     *
     * @param workingDirectory the folder the application was started from
     * @param home             the user's home folder
     */
    static Path locate(Path workingDirectory, Path home) {
        Path project = workingDirectory.resolve("config").resolve(FILE);
        return Files.isRegularFile(project) ? project : home.resolve(".degree-planner").resolve(FILE);
    }

    /** What to tell the user when no settings file exists. */
    static String missingMessage(Path file) {
        return "No database settings were found. Create the file " + file + " with these three lines, using your "
                + "own database:\n\n"
                + "db.url=jdbc:postgresql://localhost:5432/degree_planner\n"
                + "db.user=degree_planner\n"
                + "db.password=your password";
    }
}
