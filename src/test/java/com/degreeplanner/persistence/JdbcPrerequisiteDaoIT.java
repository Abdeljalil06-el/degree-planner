package com.degreeplanner.persistence;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Integration tests of {@link JdbcPrerequisiteDao} against a real PostgreSQL database, written in step 8.
 * Same set-up as {@link JdbcCourseDaoIT}. They also check that the database constraints are the last guard behind
 * the Java checks. Disabled until step 8.
 */
@Tag("integration")
@Disabled("Step 8: tests not written yet")
class JdbcPrerequisiteDaoIT {

    @Test
    void addedLinkIsReturnedByFindAll() {
    }

    @Test
    void removeDeletesOnlyThatLink() {
    }

    @Test
    void databaseRejectsSelfLoop() {
    }

    @Test
    void databaseRejectsLinkToUnknownCourse() {
    }

    @Test
    void databaseRejectsDuplicateLink() {
    }
}
