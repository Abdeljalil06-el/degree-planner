package com.degreeplanner.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.degreeplanner.testsupport.TestDatabase;

import java.sql.SQLException;
import java.util.List;

import javax.sql.DataSource;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Integration tests of {@link DatabaseMigrator} and of the migrations themselves, against the test database
 * ({@link TestDatabase}). Run by {@code mvn verify} (Failsafe), not by {@code mvn test}.
 */
@Tag("integration")
class DatabaseMigratorIT {

    /** A separate schema of the test database, for the upgrade test; dropped at the end of it. */
    private static final String UPGRADE_SCHEMA = "upgrade_check";

    @Test
    void createsEveryTable() throws SQLException {
        TestDatabase.dataSource(); // the first call migrates the database

        List<String> tables = TestDatabase.firstColumn("""
                SELECT table_name FROM information_schema.tables
                WHERE table_schema = 'public' AND table_name <> 'flyway_schema_history'
                ORDER BY table_name""");

        assertEquals(List.of("course", "course_offering", "enrolment", "plan", "plan_course", "prerequisite_group",
                "prerequisite_option", "programme", "programme_course", "student"), tables);
    }

    @Test
    void recordsEveryVersionInTheHistoryTable() throws SQLException {
        TestDatabase.dataSource();

        List<String> applied = TestDatabase.firstColumn(
                "SELECT version FROM flyway_schema_history WHERE success ORDER BY installed_rank");

        assertEquals(List.of("1", "2", "3"), applied);
    }

    @Test
    void migratingAnUpToDateDatabaseChangesNothing() throws SQLException {
        String countRows = "SELECT count(*) FROM flyway_schema_history";
        List<String> before = TestDatabase.firstColumn(countRows);

        DatabaseMigrator.migrate(TestDatabase.dataSource());

        assertEquals(before, TestDatabase.firstColumn(countRows));
    }

    @Test
    void upgradeFromVersion1KeepsTheCoursesAndTheirLinks() throws SQLException {
        // A database still at version 1, with data in it, then brought up to date: what an existing installation
        // goes through when it starts the new version of the application.
        DataSource dataSource = TestDatabase.dataSource();
        try {
            flyway(dataSource, "1").migrate();
            TestDatabase.execute("INSERT INTO upgrade_check.course (code, name, credits)"
                    + " VALUES ('PROG1', 'Programming 1', 6), ('PROG2', 'Programming 2', 6)");
            TestDatabase.execute("INSERT INTO upgrade_check.prerequisite (course_code, prerequisite_code)"
                    + " VALUES ('PROG2', 'PROG1')");

            flyway(dataSource, "latest").migrate();

            assertEquals(List.of("PROG2 requires one of PROG1"), TestDatabase.firstColumn("""
                    SELECT g.course_code || ' requires one of ' || string_agg(o.option_code, ', ')
                    FROM upgrade_check.prerequisite_group g
                    JOIN upgrade_check.prerequisite_option o ON o.group_id = g.id
                    GROUP BY g.id, g.course_code"""), "the link became a group of one course");
            assertEquals(List.of("PROG1 AUTUMN", "PROG1 SPRING", "PROG2 AUTUMN", "PROG2 SPRING"),
                    TestDatabase.firstColumn("SELECT course_code || ' ' || term FROM upgrade_check.course_offering"
                            + " ORDER BY course_code, term"), "existing courses are given in both terms");
            assertEquals(List.of(), TestDatabase.firstColumn("SELECT table_name FROM information_schema.tables"
                    + " WHERE table_schema = 'upgrade_check' AND table_name = 'prerequisite'"), "the old table is gone");
        } finally {
            TestDatabase.execute("DROP SCHEMA IF EXISTS " + UPGRADE_SCHEMA + " CASCADE");
        }
    }

    @Test
    void unreachableDatabaseGivesDataAccessException() {
        assertThrows(DataAccessException.class, () -> DatabaseMigrator.migrate(TestDatabase.unreachable()));
    }

    /** Flyway on the upgrade schema, stopping at {@code target} ("1", or "latest" for every migration). */
    private static Flyway flyway(DataSource dataSource, String target) {
        return Flyway.configure()
                .dataSource(dataSource)
                .schemas(UPGRADE_SCHEMA)
                .locations("classpath:db/migration")
                .target(target)
                .load();
    }
}
