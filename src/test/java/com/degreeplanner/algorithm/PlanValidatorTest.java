package com.degreeplanner.algorithm;

import static com.degreeplanner.algorithm.PlanViolation.Rule.ALREADY_DONE;
import static com.degreeplanner.algorithm.PlanViolation.Rule.CREDIT_LIMIT;
import static com.degreeplanner.algorithm.PlanViolation.Rule.NOT_OFFERED;
import static com.degreeplanner.algorithm.PlanViolation.Rule.NOT_PLANNED;
import static com.degreeplanner.algorithm.PlanViolation.Rule.PLANNED_TWICE;
import static com.degreeplanner.algorithm.PlanViolation.Rule.PREREQUISITE;
import static com.degreeplanner.algorithm.PlanViolation.Rule.UNKNOWN_COURSE;
import static com.degreeplanner.domain.Term.AUTUMN;
import static com.degreeplanner.domain.Term.SPRING;
import static com.degreeplanner.testsupport.TestGraphs.guideCourses;
import static com.degreeplanner.testsupport.TestGraphs.guideCoursesWithOnlyOneTerm;
import static com.degreeplanner.testsupport.TestGraphs.guideExample;
import static com.degreeplanner.testsupport.TestGraphs.guideExampleWithOneOf;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.degreeplanner.domain.Course;
import com.degreeplanner.domain.PrerequisiteGraph;
import com.degreeplanner.domain.Term;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

/**
 * Specification of {@link PlanValidator}, written test-first in step 19: the rules behind drag-and-drop, every
 * problem reported at once.
 *
 * <p>Most tests start from the valid plan of the guide example at 18 credits, starting in autumn:
 * [PROG1, MATH1, ENG] [PROG2, DB, MATH2] [ALGO] [PROJ], and change it the way a user dragging courses would.
 */
class PlanValidatorTest {

    private static final List<List<String>> VALID = List.of(
            List.of("PROG1", "MATH1", "ENG"),
            List.of("PROG2", "DB", "MATH2"),
            List.of("ALGO"),
            List.of("PROJ"));

    @Test
    void validPlanHasNoProblem() {
        assertEquals(List.of(), validate(VALID));
    }

    @Test
    void draggingAlgoIntoSemesterTwoBreaksTwoRulesAtOnce() {
        List<List<String>> dragged = List.of(
                List.of("PROG1", "MATH1", "ENG"),
                List.of("PROG2", "DB", "MATH2", "ALGO"),
                List.of(),
                List.of("PROJ"));

        assertEquals(List.of(
                new PlanViolation(PREREQUISITE, 2, "ALGO", "ALGO (semester 2) needs PROG2 in an earlier semester"),
                new PlanViolation(CREDIT_LIMIT, 2, "", "Semester 2 has 24 credits, more than the limit of 18")),
                validate(dragged));
    }

    @Test
    void prerequisitePlannedLaterIsAProblem() {
        List<List<String>> plan = List.of(
                List.of("PROG2", "MATH1", "ENG"),
                List.of("PROG1", "MATH2"),
                List.of("DB", "ALGO"),
                List.of("PROJ"));

        assertEquals(List.of("PREREQUISITE 1 PROG2"), summary(validate(plan)));
    }

    @Test
    void passedPrerequisiteCounts() {
        List<List<String>> plan = List.of(List.of("PROG2", "DB", "MATH2"), List.of("ALGO"), List.of("PROJ"));

        assertEquals(List.of(), PlanValidator.validate(guideExample(), guideCourses(), 18,
                Set.of("PROG1", "MATH1", "ENG"), AUTUMN, plan));
    }

    @Test
    void oneOfGroupIsMetByAnyAlternative() {
        // PROJ requires ALGO or DB: DB in semester 2 is enough, ALGO can come after PROJ.
        List<List<String>> plan = List.of(
                List.of("PROG1", "MATH1", "ENG"),
                List.of("PROG2", "DB", "MATH2"),
                List.of("PROJ"),
                List.of("ALGO"));

        assertEquals(List.of(), PlanValidator.validate(guideExampleWithOneOf(), guideCourses(), 18, Set.of(), AUTUMN,
                plan));
    }

    @Test
    void oneOfGroupWithNoAlternativeEarlierIsAProblem() {
        List<List<String>> plan = List.of(
                List.of("PROG1", "MATH1", "ENG"),
                List.of("PROJ", "PROG2", "DB"),
                List.of("MATH2", "ALGO"));

        assertEquals(List.of(new PlanViolation(PREREQUISITE, 2, "PROJ",
                        "PROJ (semester 2) needs one of [ALGO, DB] in an earlier semester")),
                PlanValidator.validate(guideExampleWithOneOf(), guideCourses(), 24, Set.of(), AUTUMN, plan));
    }

    @Test
    void courseMustBeGivenInTheTermOfItsSemester() {
        Map<String, Course> algoOnlyInSpring = guideCoursesWithOnlyOneTerm("ALGO", SPRING);

        // Starting in autumn, semester 3 is in autumn; starting in spring, it is in spring.
        assertEquals(List.of(new PlanViolation(NOT_OFFERED, 3, "ALGO", "ALGO (semester 3) is not given in autumn")),
                PlanValidator.validate(guideExample(), algoOnlyInSpring, 18, Set.of(), AUTUMN, VALID));
        assertEquals(List.of(),
                PlanValidator.validate(guideExample(), algoOnlyInSpring, 18, Set.of(), SPRING, VALID));
    }

    @Test
    void courseCannotBePlannedTwice() {
        List<List<String>> plan = withExtra(VALID, 3, "DB");

        assertEquals(List.of(new PlanViolation(PLANNED_TWICE, 4, "DB", "DB (semester 4) is already planned in semester 2")),
                validate(plan));
    }

    @Test
    void courseAlreadyDoneCannotBePlanned() {
        List<List<String>> plan = List.of(List.of("PROG1", "PROG2", "DB"), List.of("MATH2", "ALGO"), List.of("PROJ"));

        assertEquals(List.of(new PlanViolation(ALREADY_DONE, 1, "PROG1", "PROG1 (semester 1) is already done")),
                PlanValidator.validate(guideExample(), guideCourses(), 18, Set.of("PROG1", "MATH1", "ENG"), AUTUMN,
                        plan));
    }

    @Test
    void unknownCourseIsAProblemAndHasNoCredits() {
        List<List<String>> plan = withExtra(VALID, 1, "PHYS");

        assertEquals(List.of(new PlanViolation(UNKNOWN_COURSE, 2, "PHYS",
                        "PHYS (semester 2) is not one of the courses to plan")),
                validate(plan));
    }

    @Test
    void everyCourseStillToDoMustBePlanned() {
        List<List<String>> plan = List.of(
                List.of("PROG1", "MATH1", "ENG"),
                List.of("PROG2", "DB"),
                List.of("ALGO"),
                List.of("PROJ"));

        assertEquals(List.of(new PlanViolation(NOT_PLANNED, 0, "MATH2", "MATH2 is not planned")), validate(plan));
    }

    @Test
    void emptySemestersAreAllowed() {
        List<List<String>> plan = new ArrayList<>(VALID);
        plan.add(1, List.of());   // the student waits one term

        assertEquals(List.of(), validate(plan));
    }

    @Test
    void everyProblemComesBackInReadingOrder() {
        List<List<String>> plan = List.of(
                List.of("PROJ", "PHYS"),
                List.of("PROG1", "MATH1", "ENG", "PROG2", "DB", "MATH2"));

        assertEquals(List.of(
                "PREREQUISITE 1 PROJ",        // needs ALGO...
                "PREREQUISITE 1 PROJ",        // ...and DB
                "UNKNOWN_COURSE 1 PHYS",
                "PREREQUISITE 2 PROG2",       // PROG1 is in the same semester: not earlier
                "PREREQUISITE 2 DB",
                "PREREQUISITE 2 MATH2",
                "CREDIT_LIMIT 2 ",            // 33 credits
                "NOT_PLANNED 0 ALGO"),
                summary(validate(plan)));
    }

    @Test
    void limitMustBePositive() {
        assertThrows(IllegalArgumentException.class,
                () -> PlanValidator.validate(guideExample(), guideCourses(), 0, Set.of(), AUTUMN, VALID));
    }

    @Test
    void plannedCourseWithoutCourseObjectIsRefused() {
        Map<String, Course> courses = guideCourses();
        courses.remove("DB");

        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> PlanValidator.validate(guideExample(), courses, 18, Set.of(), AUTUMN, VALID));
        assertTrue(e.getMessage().contains("DB"));
    }

    @Test
    void returnedListIsReadOnly() {
        List<PlanViolation> problems = validate(List.of());

        assertThrows(UnsupportedOperationException.class, () -> problems.clear());
    }

    // ------------------------------------------------------------------ the scheduler and the validator agree

    @Test
    void everyPlanOfTheSchedulerIsValid() {
        int[] limits = {12, 13, 15, 18, 24, 51};
        for (PrerequisiteGraph graph : List.of(guideExample(), guideExampleWithOneOf())) {
            for (String code : List.of("PROG1", "MATH2", "ALGO", "PROJ")) {
                for (Term only : Term.values()) {
                    Map<String, Course> courses = guideCoursesWithOnlyOneTerm(code, only);
                    for (Term first : Term.values()) {
                        for (int limit : limits) {
                            for (Set<String> passed : List.of(Set.<String>of(), Set.of("PROG1", "MATH1"))) {
                                List<List<String>> plan = new ArrayList<>();
                                for (Semester semester : SemesterScheduler.schedule(graph, courses, limit, passed,
                                        first)) {
                                    plan.add(semester.courses());
                                }
                                assertEquals(List.of(),
                                        PlanValidator.validate(graph, courses, limit, passed, first, plan),
                                        code + " only in " + only + ", start " + first + ", limit " + limit
                                                + ", passed " + passed);
                            }
                        }
                    }
                }
            }
        }
    }

    // ------------------------------------------------------------------ helpers

    /** The guide example at 18 credits, nothing passed, starting in autumn. */
    private static List<PlanViolation> validate(List<List<String>> semesters) {
        return PlanValidator.validate(guideExample(), guideCourses(), 18, Set.of(), AUTUMN, semesters);
    }

    /** "RULE semester course" for each problem, to compare long lists. */
    private static List<String> summary(List<PlanViolation> problems) {
        return problems.stream().map(p -> p.rule() + " " + p.semester() + " " + p.course()).toList();
    }

    /** The plan with one more course at the end of semester {@code index + 1}. */
    private static List<List<String>> withExtra(List<List<String>> plan, int index, String course) {
        List<List<String>> copy = new ArrayList<>(plan);
        List<String> semester = new ArrayList<>(copy.get(index));
        semester.add(course);
        copy.set(index, semester);
        return copy;
    }
}
