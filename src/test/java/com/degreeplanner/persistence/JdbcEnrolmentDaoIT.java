package com.degreeplanner.persistence;

import static com.degreeplanner.domain.EnrolmentStatus.FAILED;
import static com.degreeplanner.domain.EnrolmentStatus.IN_PROGRESS;
import static com.degreeplanner.domain.EnrolmentStatus.PASSED;
import static com.degreeplanner.domain.Term.AUTUMN;
import static com.degreeplanner.domain.Term.SPRING;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.degreeplanner.domain.Course;
import com.degreeplanner.domain.Enrolment;
import com.degreeplanner.domain.Programme;
import com.degreeplanner.domain.Student;
import com.degreeplanner.testsupport.TestDatabase;

import java.sql.SQLException;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/** Integration tests of {@link JdbcEnrolmentDao} against a real PostgreSQL database. */
@Tag("integration")
class JdbcEnrolmentDaoIT {

    private final CourseDao courses = new JdbcCourseDao(TestDatabase.dataSource());
    private final ProgrammeDao programmes = new JdbcProgrammeDao(TestDatabase.dataSource());
    private final StudentDao students = new JdbcStudentDao(TestDatabase.dataSource());
    private final EnrolmentDao enrolments = new JdbcEnrolmentDao(TestDatabase.dataSource());

    /** Three courses, one programme, one student who started in autumn 2026, and no enrolment yet. */
    @BeforeEach
    void startWithOneStudentAndNoEnrolment() throws SQLException {
        TestDatabase.deleteAllRows();
        for (String code : List.of("MATH1", "PROG1", "PROG2")) {
            courses.save(new Course(code, "Course " + code, 6));
        }
        programmes.save(new Programme("BSC", "Bachelor", Set.of("MATH1", "PROG1", "PROG2")));
        students.save(new Student("S1", "Amina", "BSC", 2026, AUTUMN));
    }

    @Test
    void enrolmentsComeBackInChronologicalOrder() {
        Enrolment prog2 = new Enrolment("S1", "PROG2", 2027, AUTUMN, IN_PROGRESS);
        Enrolment math1Again = new Enrolment("S1", "MATH1", 2027, SPRING, PASSED);
        Enrolment prog1 = new Enrolment("S1", "PROG1", 2026, AUTUMN, PASSED);
        Enrolment math1 = new Enrolment("S1", "MATH1", 2026, AUTUMN, FAILED);
        for (Enrolment enrolment : List.of(prog2, math1Again, prog1, math1)) {
            enrolments.save(enrolment);
        }

        // autumn 2026, then spring 2027 (February), then autumn 2027; the same term by course code
        assertEquals(List.of(math1, prog1, math1Again, prog2), enrolments.findByStudent("S1"));
    }

    @Test
    void savingTheSameAttemptUpdatesItsStatus() {
        enrolments.save(new Enrolment("S1", "PROG1", 2026, AUTUMN, IN_PROGRESS));

        enrolments.save(new Enrolment("S1", "PROG1", 2026, AUTUMN, PASSED));

        assertEquals(List.of(new Enrolment("S1", "PROG1", 2026, AUTUMN, PASSED)), enrolments.findByStudent("S1"));
    }

    @Test
    void courseCannotBePassedTwice() {
        enrolments.save(new Enrolment("S1", "PROG1", 2026, AUTUMN, PASSED));

        assertThrows(DataAccessException.class,
                () -> enrolments.save(new Enrolment("S1", "PROG1", 2027, SPRING, PASSED)));

        assertEquals(1, enrolments.findByStudent("S1").size());
    }

    @Test
    void enrolmentInAnUnknownCourseIsRefused() {
        assertThrows(DataAccessException.class,
                () -> enrolments.save(new Enrolment("S1", "NOPE", 2026, AUTUMN, IN_PROGRESS)));
    }

    @Test
    void deleteRemovesOnlyThatAttempt() {
        Enrolment failed = new Enrolment("S1", "MATH1", 2026, AUTUMN, FAILED);
        Enrolment passed = new Enrolment("S1", "MATH1", 2027, SPRING, PASSED);
        enrolments.save(failed);
        enrolments.save(passed);

        enrolments.delete(failed);

        assertEquals(List.of(passed), enrolments.findByStudent("S1"));
    }

    @Test
    void courseWithEnrolmentsCannotBeDeleted() {
        // A student's results must not disappear with the course they are about.
        enrolments.save(new Enrolment("S1", "PROG1", 2026, AUTUMN, PASSED));

        assertThrows(DataAccessException.class, () -> courses.delete("PROG1"));

        assertTrue(courses.findByCode("PROG1").isPresent());
    }

    @Test
    void databaseRejectsAnUnknownStatus() {
        SQLException e = assertThrows(SQLException.class, () -> TestDatabase.execute(
                "INSERT INTO enrolment (student_number, course_code, year, term, status)"
                        + " VALUES ('S1', 'PROG1', 2026, 'AUTUMN', 'GRADUATED')"));

        assertEquals("23514", e.getSQLState(), "23514 = check_violation");
    }
}
