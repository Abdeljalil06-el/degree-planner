package com.degreeplanner.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.degreeplanner.testsupport.TestDatabase;

import java.sql.SQLException;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Integration tests of {@link DatabaseMigrator} against the test database ({@link TestDatabase}), written in step 7.
 * Run by {@code mvn verify} (Failsafe), not by {@code mvn test}.
 */
@Tag("integration")
class DatabaseMigratorIT {

    @Test
    void createsTheCourseAndPrerequisiteTables() throws SQLException {
        TestDatabase.dataSource(); // the first call migrates the database

        List<String> tables = TestDatabase.firstColumn("""
                SELECT table_name FROM information_schema.tables
                WHERE table_schema = 'public' AND table_name IN ('course', 'prerequisite')
                ORDER BY table_name""");

        assertEquals(List.of("course", "prerequisite"), tables);
    }

    @Test
    void recordsVersion1InTheHistoryTable() throws SQLException {
        TestDatabase.dataSource();

        List<String> applied = TestDatabase.firstColumn(
                "SELECT version FROM flyway_schema_history WHERE success ORDER BY installed_rank");

        assertEquals(List.of("1"), applied);
    }

    @Test
    void migratingAnUpToDateDatabaseChangesNothing() throws SQLException {
        String countRows = "SELECT count(*) FROM flyway_schema_history";
        List<String> before = TestDatabase.firstColumn(countRows);

        DatabaseMigrator.migrate(TestDatabase.dataSource());

        assertEquals(before, TestDatabase.firstColumn(countRows));
    }

    @Test
    void unreachableDatabaseGivesDataAccessException() {
        assertThrows(DataAccessException.class, () -> DatabaseMigrator.migrate(TestDatabase.unreachable()));
    }
}
