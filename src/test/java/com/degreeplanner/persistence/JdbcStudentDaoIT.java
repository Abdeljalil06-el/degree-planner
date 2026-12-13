package com.degreeplanner.persistence;

import static com.degreeplanner.domain.Term.AUTUMN;
import static com.degreeplanner.domain.Term.SPRING;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.degreeplanner.domain.Course;
import com.degreeplanner.domain.Enrolment;
import com.degreeplanner.domain.EnrolmentStatus;
import com.degreeplanner.domain.Programme;
import com.degreeplanner.domain.Student;
import com.degreeplanner.domain.StudentPlan;
import com.degreeplanner.testsupport.TestDatabase;

import java.sql.SQLException;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/** Integration tests of {@link JdbcStudentDao} against a real PostgreSQL database. */
@Tag("integration")
class JdbcStudentDaoIT {

    private final CourseDao courses = new JdbcCourseDao(TestDatabase.dataSource());
    private final ProgrammeDao programmes = new JdbcProgrammeDao(TestDatabase.dataSource());
    private final StudentDao students = new JdbcStudentDao(TestDatabase.dataSource());
    private final EnrolmentDao enrolments = new JdbcEnrolmentDao(TestDatabase.dataSource());
    private final PlanDao plans = new JdbcPlanDao(TestDatabase.dataSource());

    @BeforeEach
    void startWithOneProgrammeAndNoStudent() throws SQLException {
        TestDatabase.deleteAllRows();
        courses.save(new Course("PROG1", "Programming 1", 6));
        programmes.save(new Programme("BSC", "Bachelor", Set.of("PROG1")));
    }

    @Test
    void savedStudentIsFoundByNumber() {
        Student amina = new Student("S1", "Amina", "BSC", 2026, AUTUMN);

        students.save(amina);

        assertEquals(amina, students.findByNumber("S1").orElseThrow());
    }

    @Test
    void unknownNumberIsNotFound() {
        assertTrue(students.findByNumber("NOPE").isEmpty());
    }

    @Test
    void findAllReturnsStudentsOrderedByNumber() {
        students.save(new Student("S2", "Youssef", "BSC", 2027, SPRING));
        students.save(new Student("S1", "Amina", "BSC", 2026, AUTUMN));

        assertEquals(List.of("S1", "S2"), students.findAll().stream().map(Student::number).toList());
    }

    @Test
    void savingAnExistingNumberUpdatesTheStudent() {
        students.save(new Student("S1", "Amina", "BSC", 2026, AUTUMN));

        students.save(new Student("S1", "Amina El Idrissi", "BSC", 2027, SPRING));

        assertEquals(List.of(new Student("S1", "Amina El Idrissi", "BSC", 2027, SPRING)), students.findAll());
    }

    @Test
    void studentOfAnUnknownProgrammeIsRefused() {
        assertThrows(DataAccessException.class, () -> students.save(new Student("S1", "Amina", "NOPE", 2026, AUTUMN)));

        assertTrue(students.findAll().isEmpty());
    }

    @Test
    void deletingAStudentDeletesTheirEnrolmentsAndPlans() {
        students.save(new Student("S1", "Amina", "BSC", 2026, AUTUMN));
        enrolments.save(new Enrolment("S1", "PROG1", 2026, AUTUMN, EnrolmentStatus.PASSED));
        plans.save(new StudentPlan("S1", 30, 2027, SPRING, List.of(List.of("PROG1"))));

        students.delete("S1");

        assertTrue(students.findByNumber("S1").isEmpty());
        assertTrue(enrolments.findByStudent("S1").isEmpty());
        assertTrue(plans.findLatest("S1").isEmpty());
    }

    @Test
    void databaseRejectsAnUnknownStartTerm() {
        SQLException e = assertThrows(SQLException.class, () -> TestDatabase.execute(
                "INSERT INTO student (student_number, name, programme_code, start_year, start_term)"
                        + " VALUES ('S9', 'Test', 'BSC', 2026, 'SUMMER')"));

        assertEquals("23514", e.getSQLState(), "23514 = check_violation");
    }
}
