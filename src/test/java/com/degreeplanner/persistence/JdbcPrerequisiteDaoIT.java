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
 * Integration tests of {@link JdbcPrerequisiteDao} against a real PostgreSQL database. Same set-up as
 * {@link JdbcCourseDaoIT}. They also check that the database constraints and triggers are the last guard behind the
 * Java checks.
 */
@Tag("integration")
class JdbcPrerequisiteDaoIT {

    private final CourseDao courses = new JdbcCourseDao(TestDatabase.dataSource());
    private final PrerequisiteDao prerequisites = new JdbcPrerequisiteDao(TestDatabase.dataSource());

    /** Empty tables, then five courses of the guide's example and no requirement yet. */
    @BeforeEach
    void startWithFiveCoursesAndNoRequirement() throws SQLException {
        TestDatabase.deleteAllRows();
        for (String code : List.of("ALGO", "MATH1", "MATH2", "PROG1", "PROG2")) {
            courses.save(new Course(code, "Course " + code, 6));
        }
    }

    // ------------------------------------------------------------------ plain prerequisites (groups of one)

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

        // MATH1, MATH2 and PROG1 have no prerequisite, so they are not keys of the map.
        assertEquals(Map.of("ALGO", Set.of("MATH1", "PROG2"), "PROG2", Set.of("PROG1")), prerequisites.findAll());
    }

    @Test
    void addingAnExistingLinkHasNoEffect() {
        prerequisites.add("PROG2", "PROG1");

        prerequisites.add("PROG2", "PROG1"); // invariant I3: the links form a set

        assertEquals(Map.of("PROG2", Set.of(Set.of("PROG1"))), prerequisites.findAllGroups());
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

        assertTrue(prerequisites.findAllGroups().isEmpty());
    }

    @Test
    void databaseRejectsLinkToUnknownCourse() {
        assertThrows(DataAccessException.class, () -> prerequisites.add("PROG2", "NOPE"));
        assertThrows(DataAccessException.class, () -> prerequisites.add("NOPE", "PROG1"));

        assertTrue(prerequisites.findAllGroups().isEmpty());
    }

    // ------------------------------------------------------------------ "one of" groups

    @Test
    void oneOfGroupIsStoredAsOneGroup() {
        prerequisites.addGroup("ALGO", Set.of("MATH1", "MATH2"));

        assertEquals(Map.of("ALGO", Set.of(Set.of("MATH1", "MATH2"))), prerequisites.findAllGroups());
    }

    @Test
    void courseKeepsEveryOneOfItsGroups() {
        prerequisites.addGroup("ALGO", Set.of("PROG2"));
        prerequisites.addGroup("ALGO", Set.of("MATH1", "MATH2"));

        assertEquals(Map.of("ALGO", Set.of(Set.of("PROG2"), Set.of("MATH1", "MATH2"))),
                prerequisites.findAllGroups());
        assertEquals(Map.of("ALGO", Set.of("MATH1", "MATH2", "PROG2")), prerequisites.findAll(),
                "findAll gives every alternative: the arrows of the graph");
    }

    @Test
    void addingTheSameGroupAgainHasNoEffect() {
        prerequisites.addGroup("ALGO", Set.of("MATH1", "MATH2"));

        prerequisites.addGroup("ALGO", Set.of("MATH2", "MATH1"));

        assertEquals(Map.of("ALGO", Set.of(Set.of("MATH1", "MATH2"))), prerequisites.findAllGroups());
    }

    @Test
    void removeGroupRemovesOnlyTheGroupWithExactlyTheseAlternatives() {
        prerequisites.addGroup("ALGO", Set.of("PROG2"));
        prerequisites.addGroup("ALGO", Set.of("MATH1", "MATH2"));

        prerequisites.removeGroup("ALGO", Set.of("MATH1")); // no such group: only {MATH1, MATH2} exists
        prerequisites.removeGroup("ALGO", Set.of("MATH1", "MATH2"));

        assertEquals(Map.of("ALGO", Set.of(Set.of("PROG2"))), prerequisites.findAllGroups());
    }

    @Test
    void emptyGroupIsRefused() {
        assertThrows(IllegalArgumentException.class, () -> prerequisites.addGroup("ALGO", Set.of()));
    }

    @Test
    void courseAmongItsOwnAlternativesIsRefusedAndNothingIsSaved() throws SQLException {
        // The group row is written first, then the trigger refuses the option ALGO: the transaction must undo both.
        assertThrows(DataAccessException.class, () -> prerequisites.addGroup("ALGO", Set.of("MATH1", "ALGO")));

        assertTrue(prerequisites.findAllGroups().isEmpty());
        assertEquals(List.of("0"), TestDatabase.firstColumn("SELECT count(*) FROM prerequisite_group"));
    }

    @Test
    void triggerRefusesACourseAsItsOwnPrerequisite() throws SQLException {
        // Written in SQL directly, to check the trigger itself: the course and the option are in two tables, so a
        // CHECK constraint cannot compare them.
        TestDatabase.execute("INSERT INTO prerequisite_group (course_code) VALUES ('PROG1')");

        SQLException e = assertThrows(SQLException.class, () -> TestDatabase.execute(
                "INSERT INTO prerequisite_option (group_id, option_code)"
                        + " SELECT id, 'PROG1' FROM prerequisite_group WHERE course_code = 'PROG1'"));

        assertEquals("23514", e.getSQLState(), "23514 = check_violation, raised by the trigger");
        assertTrue(e.getMessage().contains("cannot be its own prerequisite"), e.getMessage());
    }

    @Test
    void databaseRejectsTheSameAlternativeTwiceInAGroup() throws SQLException {
        TestDatabase.execute("INSERT INTO prerequisite_group (course_code) VALUES ('ALGO')");
        String insert = "INSERT INTO prerequisite_option (group_id, option_code)"
                + " SELECT id, 'MATH1' FROM prerequisite_group WHERE course_code = 'ALGO'";
        TestDatabase.execute(insert);

        SQLException e = assertThrows(SQLException.class, () -> TestDatabase.execute(insert));

        assertEquals("23505", e.getSQLState(), "23505 = unique_violation");
    }

    @Test
    void deletingAnAlternativeKeepsTheOthers() {
        prerequisites.addGroup("ALGO", Set.of("MATH1", "MATH2"));

        courses.delete("MATH1");

        assertEquals(Map.of("ALGO", Set.of(Set.of("MATH2"))), prerequisites.findAllGroups());
    }

    @Test
    void deletingTheLastAlternativeDeletesTheGroup() throws SQLException {
        prerequisites.add("ALGO", "PROG2");

        courses.delete("PROG2");

        assertTrue(prerequisites.findAllGroups().isEmpty());
        assertEquals(List.of("0"), TestDatabase.firstColumn("SELECT count(*) FROM prerequisite_group"),
                "the clean-up trigger deleted the empty group");
    }

    // ------------------------------------------------------------------ WITH RECURSIVE

    @Test
    void requirementsIncludeEveryCourseNeededDirectlyOrIndirectly() {
        prerequisites.add("PROG2", "PROG1");
        prerequisites.add("ALGO", "PROG2");
        prerequisites.addGroup("ALGO", Set.of("MATH1", "MATH2"));

        assertEquals(Set.of("MATH1", "MATH2", "PROG1", "PROG2"), prerequisites.findAllRequirementsOf("ALGO"));
        assertEquals(Set.of("PROG1"), prerequisites.findAllRequirementsOf("PROG2"));
        assertEquals(Set.of(), prerequisites.findAllRequirementsOf("PROG1"));
    }

    @Test
    void requirementsOfAnUnknownCourseAreEmpty() {
        assertEquals(Set.of(), prerequisites.findAllRequirementsOf("NOPE"));
    }
}
