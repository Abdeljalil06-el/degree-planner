package com.degreeplanner.persistence;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Integration tests of {@link JdbcCourseDao} against a real PostgreSQL database, written in step 8.
 *
 * <p>The database is described in {@code config/database-test.properties}; its schema is created by the same Flyway
 * migrations as production, and every test starts from empty tables. The {@code IT} suffix keeps these tests out of
 * {@code mvn test} (Surefire): they are meant for {@code mvn verify} (Failsafe), since they need a running server.
 * Disabled until step 8.
 */
@Tag("integration")
@Disabled("Step 8: tests not written yet")
class JdbcCourseDaoIT {

    @Test
    void savedCourseIsFoundByItsCode() {
    }

    @Test
    void findAllReturnsCoursesOrderedByCode() {
    }

    @Test
    void savingAnExistingCodeUpdatesNameAndCredits() {
    }

    @Test
    void deletingACourseDeletesItsLinks() {
    }

    @Test
    void databaseRejectsNonPositiveCredits() {
    }
}
