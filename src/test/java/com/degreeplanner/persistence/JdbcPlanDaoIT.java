package com.degreeplanner.persistence;

import static com.degreeplanner.domain.Term.AUTUMN;
import static com.degreeplanner.domain.Term.SPRING;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.degreeplanner.domain.Course;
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

/** Integration tests of {@link JdbcPlanDao} against a real PostgreSQL database. */
@Tag("integration")
class JdbcPlanDaoIT {

    private final CourseDao courses = new JdbcCourseDao(TestDatabase.dataSource());
    private final ProgrammeDao programmes = new JdbcProgrammeDao(TestDatabase.dataSource());
    private final StudentDao students = new JdbcStudentDao(TestDatabase.dataSource());
    private final PlanDao plans = new JdbcPlanDao(TestDatabase.dataSource());

    @BeforeEach
    void startWithOneStudentAndNoPlan() throws SQLException {
        TestDatabase.deleteAllRows();
        for (String code : List.of("MATH1", "PROG1", "PROG2")) {
            courses.save(new Course(code, "Course " + code, 6));
        }
        programmes.save(new Programme("BSC", "Bachelor", Set.of("MATH1", "PROG1", "PROG2")));
        students.save(new Student("S1", "Amina", "BSC", 2026, AUTUMN));
    }

    @Test
    void savedPlanComesBackIdentical() {
        // The courses keep their order inside a semester, and the empty semester (waiting for a term) is kept.
        StudentPlan plan = new StudentPlan("S1", 30, 2026, AUTUMN,
                List.of(List.of("PROG1", "MATH1"), List.of(), List.of("PROG2")));

        int id = plans.save(plan);

        assertEquals(plan, plans.findById(id).orElseThrow());
    }

    @Test
    void emptySemesterAtTheEndIsKept() {
        StudentPlan plan = new StudentPlan("S1", 30, 2027, SPRING, List.of(List.of("PROG1"), List.of()));

        assertEquals(plan, plans.findById(plans.save(plan)).orElseThrow());
    }

    @Test
    void findLatestGivesTheMostRecentPlan() {
        plans.save(new StudentPlan("S1", 30, 2026, AUTUMN, List.of(List.of("PROG1", "MATH1"), List.of("PROG2"))));
        StudentPlan afterAFailure =
                new StudentPlan("S1", 30, 2027, SPRING, List.of(List.of("MATH1"), List.of("PROG2")));

        plans.save(afterAFailure);

        assertEquals(afterAFailure, plans.findLatest("S1").orElseThrow());
    }

    @Test
    void studentWithoutPlanHasNoLatestPlan() {
        assertTrue(plans.findLatest("S1").isEmpty());
        assertTrue(plans.findById(12345).isEmpty());
    }

    @Test
    void deleteRemovesThePlan() {
        int id = plans.save(new StudentPlan("S1", 30, 2026, AUTUMN, List.of(List.of("PROG1"))));

        plans.delete(id);

        assertTrue(plans.findById(id).isEmpty());
    }

    @Test
    void planWithAnUnknownCourseIsRefusedAndNothingIsSaved() throws SQLException {
        assertThrows(DataAccessException.class,
                () -> plans.save(new StudentPlan("S1", 30, 2026, AUTUMN, List.of(List.of("PROG1", "NOPE")))));

        assertEquals(List.of("0"), TestDatabase.firstColumn("SELECT count(*) FROM plan"),
                "the plan row was rolled back with its courses");
    }

    @Test
    void planForAnUnknownStudentIsRefused() {
        assertThrows(DataAccessException.class,
                () -> plans.save(new StudentPlan("NOPE", 30, 2026, AUTUMN, List.of(List.of("PROG1")))));
    }

    @Test
    void courseCannotAppearTwiceInAPlan() {
        assertThrows(DataAccessException.class, () -> plans.save(
                new StudentPlan("S1", 30, 2026, AUTUMN, List.of(List.of("PROG1"), List.of("PROG1")))));
    }
}
