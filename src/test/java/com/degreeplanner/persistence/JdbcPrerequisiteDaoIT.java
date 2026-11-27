package com.degreeplanner.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.degreeplanner.domain.Course;
import com.degreeplanner.testsupport.TestDatabase;

import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Integration tests of {@link JdbcPrerequisiteDao} against a real PostgreSQL database, written in step 8.
 * Same set-up as {@link JdbcCourseDaoIT}. They also check that the database constraints are the last guard behind
 * the Java checks.
 */
@Tag("integration")
class JdbcPrerequisiteDaoIT {

    private final CourseDao courses = new JdbcCourseDao(TestDatabase.dataSource());
    private final PrerequisiteDao prerequisites = new JdbcPrerequisiteDao(TestDatabase.dataSource());

    /** Empty tables, then four courses of the guide's example and no link yet. */
    @BeforeEach
    void startWithFourCoursesAndNoLink() throws SQLException {
        TestDatabase.deleteAllRows();
        for (String code : List.of("ALGO", "MATH1", "PROG1", "PROG2")) {
            courses.save(new Course(code, "Course " + code, 6));
        }
    }

    @Test
    void addedLinkIsReturnedByFindAll() {
        prerequisites.add("PROG2", "PROG1");

        assertEquals(Map.of("PROG2", Set.of("PROG1")), prerequisites.findAll());
    }

    @Test
    void findAllGroupsThePrerequisitesOfEachCourse() {
        prerequisites.add("ALGO", "PROG2");
        prerequisites.add("ALGO", "MATH1");
        prerequisites.add("PROG2", "PROG1");

        // MATH1 and PROG1 have no prerequisite, so they are not keys of the map.
        assertEquals(Map.of("ALGO", Set.of("MATH1", "PROG2"), "PROG2", Set.of("PROG1")), prerequisites.findAll());
    }

    @Test
    void addingAnExistingLinkHasNoEffect() {
        prerequisites.add("PROG2", "PROG1");

        prerequisites.add("PROG2", "PROG1"); // invariant I3: the links form a set

        assertEquals(Map.of("PROG2", Set.of("PROG1")), prerequisites.findAll());
    }

    @Test
    void removeDeletesOnlyThatLink() {
        prerequisites.add("ALGO", "PROG2");
        prerequisites.add("ALGO", "MATH1");

        prerequisites.remove("ALGO", "MATH1");

        assertEquals(Map.of("ALGO", Set.of("PROG2")), prerequisites.findAll());
    }

    @Test
    void removingAMissingLinkChangesNothing() {
        prerequisites.add("PROG2", "PROG1");

        prerequisites.remove("PROG1", "PROG2"); // the opposite direction does not exist

        assertEquals(Map.of("PROG2", Set.of("PROG1")), prerequisites.findAll());
    }

    @Test
    void databaseRejectsSelfLoop() {
        assertThrows(DataAccessException.class, () -> prerequisites.add("PROG1", "PROG1"));

        assertTrue(prerequisites.findAll().isEmpty());
    }

    @Test
    void databaseRejectsLinkToUnknownCourse() {
        assertThrows(DataAccessException.class, () -> prerequisites.add("PROG2", "NOPE"));
        assertThrows(DataAccessException.class, () -> prerequisites.add("NOPE", "PROG1"));

        assertTrue(prerequisites.findAll().isEmpty());
    }

    @Test
    void databaseRejectsDuplicateLink() throws SQLException {
        // The DAO ignores a duplicate on purpose (see addingAnExistingLinkHasNoEffect), so the primary key is checked
        // with SQL written directly.
        String insert = "INSERT INTO prerequisite (course_code, prerequisite_code) VALUES ('PROG2', 'PROG1')";
        TestDatabase.execute(insert);

        SQLException e = assertThrows(SQLException.class, () -> TestDatabase.execute(insert));

        assertEquals("23505", e.getSQLState(), "23505 = unique_violation");
    }
}
