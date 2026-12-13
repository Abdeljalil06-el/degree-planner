package com.degreeplanner.ui;

import static com.degreeplanner.domain.Term.AUTUMN;
import static com.degreeplanner.domain.Term.SPRING;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.degreeplanner.algorithm.Semester;
import com.degreeplanner.service.DegreePlan;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

/** Specification of {@link EditablePlan}: what dragging a course does to a plan. No window needed. */
class EditablePlanTest {

    private static final Map<String, Integer> CREDITS = Map.of("PROG1", 6, "MATH1", 6, "ENG", 3, "PROG2", 6);

    private EditablePlan plan() {
        return new EditablePlan(List.of(List.of("PROG1", "MATH1", "ENG"), List.of("PROG2")), CREDITS, AUTUMN);
    }

    @Test
    void movedCourseLeavesItsSemesterAndJoinsTheOtherAtTheEnd() {
        EditablePlan plan = plan();

        plan.move("ENG", 2);

        assertEquals(List.of(List.of("PROG1", "MATH1"), List.of("PROG2", "ENG")), plan.semesters());
    }

    @Test
    void droppingAfterTheLastSemesterOpensANewOne() {
        EditablePlan plan = plan();

        plan.move("MATH1", 3);

        assertEquals(List.of(List.of("PROG1", "ENG"), List.of("PROG2"), List.of("MATH1")), plan.semesters());
    }

    @Test
    void emptySemestersAtTheEndDisappear() {
        EditablePlan plan = plan();

        plan.move("PROG2", 1);

        assertEquals(List.of(List.of("PROG1", "MATH1", "ENG", "PROG2")), plan.semesters());
    }

    @Test
    void emptySemesterInTheMiddleStays() {
        // A student may wait one term for a course given only in the other one.
        EditablePlan plan = new EditablePlan(List.of(List.of("PROG1"), List.of("ENG"), List.of("PROG2")), CREDITS,
                AUTUMN);

        plan.move("ENG", 1);

        assertEquals(List.of(List.of("PROG1", "ENG"), List.of(), List.of("PROG2")), plan.semesters());
    }

    @Test
    void droppingACourseOnItsOwnSemesterChangesNothing() {
        EditablePlan plan = plan();

        plan.move("MATH1", 1);

        assertEquals(List.of(List.of("PROG1", "MATH1", "ENG"), List.of("PROG2")), plan.semesters());
    }

    @Test
    void creditsAndTermsFollowTheSemesters() {
        EditablePlan plan = plan();

        assertEquals(15, plan.creditsOf(1));
        assertEquals(6, plan.creditsOf(2));
        assertEquals(AUTUMN, plan.termOf(1));
        assertEquals(SPRING, plan.termOf(2));
    }

    @Test
    void courseNotInThePlanOrSemesterOutOfRangeIsRefused() {
        EditablePlan plan = plan();

        assertThrows(IllegalArgumentException.class, () -> plan.move("NOPE", 1));
        assertThrows(IllegalArgumentException.class, () -> plan.move("ENG", 4));
        assertThrows(IllegalArgumentException.class, () -> plan.move("ENG", 0));
    }

    @Test
    void editedPlanBecomesADegreePlanForTheExport() {
        EditablePlan plan = plan();
        plan.move("ENG", 2);

        DegreePlan exported = plan.toDegreePlan(List.of("PROG1", "PROG2"), 2);

        assertEquals(List.of(new Semester(1, AUTUMN, List.of("PROG1", "MATH1"), 12),
                new Semester(2, SPRING, List.of("PROG2", "ENG"), 9)), exported.semesters());
        assertEquals(2, exported.lowerBound());
    }

    @Test
    void planComesFromTheSemestersOfADegreePlan() {
        DegreePlan made = new DegreePlan(List.of(new Semester(1, SPRING, List.of("PROG1"), 6)), List.of("PROG1"), 1);

        EditablePlan plan = EditablePlan.of(made, CREDITS, SPRING);

        assertEquals(List.of(List.of("PROG1")), plan.semesters());
        assertEquals(SPRING, plan.termOf(1));
    }
}
