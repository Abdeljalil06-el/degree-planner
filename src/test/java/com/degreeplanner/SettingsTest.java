package com.degreeplanner;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Specification of {@link Settings}: which database settings file the application reads. */
class SettingsTest {

    @TempDir
    Path folder;

    @Test
    void settingsOfTheProjectFolderComeFirst() throws IOException {
        Path project = Files.createDirectories(folder.resolve("project/config")).resolve("database.properties");
        Files.writeString(project, "db.url=x");
        Files.createDirectories(folder.resolve("home/.degree-planner"));
        Files.writeString(folder.resolve("home/.degree-planner/database.properties"), "db.url=y");

        assertEquals(project, Settings.locate(folder.resolve("project"), folder.resolve("home")));
    }

    @Test
    void installedApplicationReadsTheSettingsOfTheHomeFolder() throws IOException {
        Path home = Files.createDirectories(folder.resolve("home/.degree-planner")).resolve("database.properties");
        Files.writeString(home, "db.url=y");

        assertEquals(home, Settings.locate(folder.resolve("anywhere"), folder.resolve("home")));
    }

    @Test
    void withoutAnySettingsTheHomeFileIsTheOneToCreate() {
        assertEquals(folder.resolve("home/.degree-planner/database.properties"),
                Settings.locate(folder.resolve("anywhere"), folder.resolve("home")));
    }
}
