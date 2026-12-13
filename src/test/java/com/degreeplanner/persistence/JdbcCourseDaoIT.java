package com.degreeplanner.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import static com.degreeplanner.domain.Term.AUTUMN;
import static com.degreeplanner.domain.Term.SPRING;

import com.degreeplanner.domain.Course;
import com.degreeplanner.testsupport.TestDatabase;

import java.sql.SQLException;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Integration tests of {@link JdbcCourseDao} against a real PostgreSQL database, written in step 8.
 *
 * <p>The database is described in {@code config/database-test.properties}; its schema is created by the same Flyway
 * migrations as production, and every test starts from empty tables ({@link TestDatabase}). The {@code IT} suffix
 * keeps these tests out of {@code mvn test} (Surefire): they run with {@code mvn verify} (Failsafe), since they need
 * a running server.
 */
@Tag("integration")
class JdbcCourseDaoIT {

    private final CourseDao courses = new JdbcCourseDao(TestDatabase.dataSource());
    private final PrerequisiteDao prerequisites = new JdbcPrerequisiteDao(TestDatabase.dataSource());

    @BeforeEach
    void startFromEmptyTables() throws SQLException {
        TestDatabase.deleteAllRows();
    }

    @Test
    void savedCourseIsFoundByItsCode() {
        courses.save(new Course("PROG1", "Programming 1", 6));

        assertCourse("PROG1", "Programming 1", 6, courses.findByCode("PROG1").orElseThrow());
    }

    @Test
    void unknownCodeIsNotFound() {
        assertTrue(courses.findByCode("NOPE").isEmpty());
    }

    @Test
    void findAllReturnsCoursesOrderedByCodeLikeStringCompareTo() {
        for (String code : List.of("PROG2", "algo", "PROG10", "DB")) {
            courses.save(new Course(code, "Course " + code, 3));
        }

        // String.compareTo order (specifications, section 6): digits before letters, uppercase before lowercase.
        // The server's French collation would give [algo, DB, PROG10, PROG2]; COLLATE "C" in V1 prevents it.
        assertEquals(List.of("DB", "PROG10", "PROG2", "algo"), codes(courses.findAll()));
    }

    @Test
    void savingAnExistingCodeUpdatesNameAndCredits() {
        courses.save(new Course("DB", "Databases", 6));

        courses.save(new Course("DB", "Database Systems", 4));

        List<Course> all = courses.findAll();
        assertEquals(1, all.size(), "updated, not inserted twice");
        assertCourse("DB", "Database Systems", 4, all.get(0));
    }

    @Test
    void deletingACourseDeletesItsLinks() {
        for (String code : List.of("A", "B", "C")) {
            courses.save(new Course(code, "Course " + code, 3));
        }
        prerequisites.add("B", "A"); // B requires A: B is the course
        prerequisites.add("C", "B"); // C requires B: B is the prerequisite
        prerequisites.add("C", "A"); // does not mention B

        courses.delete("B");

        assertEquals(List.of("A", "C"), codes(courses.findAll()));
        assertEquals(Map.of("C", Set.of("A")), prerequisites.findAll(), "both links of B are gone, the other stays");
    }

    @Test
    void deletingAnUnknownCodeChangesNothing() {
        courses.save(new Course("A", "Course A", 3));

        courses.delete("NOPE");

        assertEquals(List.of("A"), codes(courses.findAll()));
    }

    @Test
    void courseWithoutNameIsRefusedByTheDatabase() {
        // The Course constructor accepts a null name, but the column is NOT NULL: the DAO must report the refusal
        // as a DataAccessException that keeps the SQLException as its cause.
        DataAccessException e =
                assertThrows(DataAccessException.class, () -> courses.save(new Course("X", null, 3)));

        assertTrue(e.getMessage().contains("X"), "names the course: " + e.getMessage());
        assertInstanceOf(SQLException.class, e.getCause());
        assertTrue(courses.findAll().isEmpty(), "nothing was saved");
    }

    @Test
    void databaseRejectsNonPositiveCredits() {
        // The Course constructor already refuses credits <= 0, so the row is written in SQL directly: this checks the
        // last guard, the CHECK constraint of V1.
        SQLException e = assertThrows(SQLException.class,
                () -> TestDatabase.execute("INSERT INTO course (code, name, credits) VALUES ('X', 'Course X', 0)"));

        assertEquals("23514", e.getSQLState(), "23514 = check_violation");
    }

    // ------------------------------------------------------------------ offering terms

    @Test
    void courseGivenInOneTermKeepsThatTerm() {
        courses.save(new Course("MATH2", "Discrete Mathematics", 6, EnumSet.of(SPRING)));

        assertEquals(Set.of(SPRING), courses.findByCode("MATH2").orElseThrow().getOfferedIn());
    }

    @Test
    void courseCreatedWithoutTermsIsGivenInBoth() {
        courses.save(new Course("ENG", "English", 3));

        assertEquals(Set.of(AUTUMN, SPRING), courses.findByCode("ENG").orElseThrow().getOfferedIn());
    }

    @Test
    void savingAgainReplacesTheTerms() {
        courses.save(new Course("DB", "Databases", 6));

        courses.save(new Course("DB", "Databases", 6, EnumSet.of(AUTUMN)));

        List<Course> all = courses.findAll();
        assertEquals(1, all.size(), "one course, not one row per term");
        assertEquals(Set.of(AUTUMN), all.get(0).getOfferedIn());
    }

    @Test
    void findAllGivesEachCourseOnceWithAllItsTerms() {
        courses.save(new Course("A", "Course A", 3));
        courses.save(new Course("B", "Course B", 3, EnumSet.of(SPRING)));

        List<Course> all = courses.findAll();

        assertEquals(List.of("A", "B"), codes(all));
        assertEquals(Set.of(AUTUMN, SPRING), all.get(0).getOfferedIn());
        assertEquals(Set.of(SPRING), all.get(1).getOfferedIn());
    }

    @Test
    void deletingACourseDeletesItsTerms() throws SQLException {
        courses.save(new Course("A", "Course A", 3));

        courses.delete("A");

        assertEquals(List.of("0"), TestDatabase.firstColumn("SELECT count(*) FROM course_offering"));
    }

    @Test
    void databaseRejectsAnUnknownTerm() throws SQLException {
        courses.save(new Course("A", "Course A", 3, EnumSet.of(AUTUMN)));

        SQLException e = assertThrows(SQLException.class,
                () -> TestDatabase.execute("INSERT INTO course_offering (course_code, term) VALUES ('A', 'SUMMER')"));

        assertEquals("23514", e.getSQLState(), "23514 = check_violation");
    }

    @Test
    void unreachableDatabaseGivesDataAccessException() {
        CourseDao offline = new JdbcCourseDao(TestDatabase.unreachable());

        assertThrows(DataAccessException.class, offline::findAll);
    }

    private static List<String> codes(List<Course> courses) {
        return courses.stream().map(Course::getCode).toList();
    }

    private static void assertCourse(String code, String name, int credits, Course actual) {
        assertEquals(code, actual.getCode());
        assertEquals(name, actual.getName());
        assertEquals(credits, actual.getCredits());
    }
}
