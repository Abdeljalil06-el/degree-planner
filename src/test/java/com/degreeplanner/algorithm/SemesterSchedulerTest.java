package com.degreeplanner.algorithm;

import static com.degreeplanner.domain.Term.AUTUMN;
import static com.degreeplanner.domain.Term.SPRING;
import static com.degreeplanner.testsupport.TestGraphs.coursesWithCredits;
import static com.degreeplanner.testsupport.TestGraphs.graphWith;
import static com.degreeplanner.testsupport.TestGraphs.guideCourses;
import static com.degreeplanner.testsupport.TestGraphs.guideCoursesWithOnlyOneTerm;
import static com.degreeplanner.testsupport.TestGraphs.guideExample;
import static com.degreeplanner.testsupport.TestGraphs.guideExampleWithCycle;
import static com.degreeplanner.testsupport.TestGraphs.guideExampleWithOneOf;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.degreeplanner.domain.Course;
import com.degreeplanner.domain.PrerequisiteGraph;
import com.degreeplanner.domain.Term;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

/**
 * Specification of {@link SemesterScheduler} (docs/guide.pdf, section 2.4), written test-first in step 6.
 *
 * <p>Expected plan for the guide example at 15 credits per semester: [PROG1, MATH1, ENG] 15 credits,
 * [PROG2, DB] 12, [ALGO, MATH2] 12, [PROJ] 12; lower bound max(4, ceil(51 / 15)) = 4.
 */
class SemesterSchedulerTest {

    /** Credit limits from the largest single course (PROJ, 12) to everything in one semester (51). */
    private static final int[] LIMITS = {12, 13, 15, 18, 24, 51};

    @Test
    void guideExampleAtFifteenCreditsTakesFourSemesters() {
        List<Semester> plan = SemesterScheduler.schedule(guideExample(), guideCourses(), 15, Set.of());

        assertEquals(List.of(
                new Semester(1, AUTUMN, List.of("PROG1", "MATH1", "ENG"), 15),
                new Semester(2, SPRING, List.of("PROG2", "DB"), 12),        // MATH2 would make 18 > 15: it waits
                new Semester(3, AUTUMN, List.of("ALGO", "MATH2"), 12),
                new Semester(4, SPRING, List.of("PROJ"), 12)), plan);
    }

    @Test
    void noSemesterExceedsTheCreditLimit() {
        Map<String, Course> courses = guideCourses();
        for (int limit : LIMITS) {
            for (Semester semester : SemesterScheduler.schedule(guideExample(), courses, limit, Set.of())) {
                int sum = 0;
                for (String course : semester.courses()) {
                    sum += courses.get(course).getCredits();
                }
                assertEquals(sum, semester.totalCredits(), "total of semester " + semester.number());
                assertTrue(sum <= limit, "semester " + semester.number() + " has " + sum + " > " + limit);
            }
        }
    }

    @Test
    void courseAndItsPrerequisiteAreNeverInTheSameSemester() {
        PrerequisiteGraph graph = guideExample();
        for (int limit : LIMITS) {
            Map<String, Integer> semesterOf = new HashMap<>();
            for (Semester semester : SemesterScheduler.schedule(graph, guideCourses(), limit, Set.of())) {
                for (String course : semester.courses()) {
                    semesterOf.put(course, semester.number());
                }
            }
            assertEquals(graph.getCourses(), semesterOf.keySet(), "every course is planned exactly once");
            for (String course : graph.getCourses()) {
                for (String prerequisite : graph.getPrerequisites(course)) {
                    assertTrue(semesterOf.get(prerequisite) < semesterOf.get(course),
                            prerequisite + " must come before " + course + " (limit " + limit + ")");
                }
            }
        }
    }

    @Test
    void criticalCoursesAreScheduledFirst() {
        // Z -> Y -> X is a chain of 3; A, B and C have no links. Room for two 6-credit courses per semester.
        // Alphabetical order would take A and B first and need 4 semesters; the longest chain first needs 3.
        PrerequisiteGraph graph = graphWith("A", "B", "C", "X", "Y", "Z");
        graph.addPrerequisite("Y", "Z");
        graph.addPrerequisite("X", "Y");
        Map<String, Course> courses = coursesWithCredits(
                new String[] {"A", "B", "C", "X", "Y", "Z"}, new int[] {6, 6, 6, 6, 6, 6});

        assertEquals(List.of(
                new Semester(1, AUTUMN, List.of("Z", "A"), 12),
                new Semester(2, SPRING, List.of("Y", "B"), 12),
                new Semester(3, AUTUMN, List.of("C", "X"), 12)),         // both have tail 1 here: alphabetical
                SemesterScheduler.schedule(graph, courses, 12, Set.of()));
    }

    @Test
    void passedCoursesAreNotPlannedAgain() {
        List<Semester> plan = SemesterScheduler.schedule(
                guideExample(), guideCourses(), 15, Set.of("PROG1", "MATH1", "ENG"));

        assertEquals(List.of(
                new Semester(1, AUTUMN, List.of("PROG2", "DB"), 12),
                new Semester(2, SPRING, List.of("ALGO", "MATH2"), 12),
                new Semester(3, AUTUMN, List.of("PROJ"), 12)), plan);
    }

    @Test
    void everythingPassedGivesAnEmptyPlan() {
        PrerequisiteGraph graph = guideExample();

        assertEquals(List.of(), SemesterScheduler.schedule(graph, guideCourses(), 15, graph.getCourses()));
    }

    @Test
    void lowerBoundOfTheGuideExampleIsFour() {
        // max(critical path 4, ceil(51 / 15) = 4)
        assertEquals(4, SemesterScheduler.lowerBound(guideExample(), guideCourses(), 15, Set.of()));
        // at 12 credits the credits decide: ceil(51 / 12) = 5 > 4
        assertEquals(5, SemesterScheduler.lowerBound(guideExample(), guideCourses(), 12, Set.of()));
    }

    @Test
    void lowerBoundCountsOnlyCoursesNotPassedYet() {
        // Left: ENG, MATH2, DB, ALGO, PROJ = 33 credits; longest chain left: ALGO -> PROJ = 2.
        Set<String> passed = Set.of("PROG1", "PROG2", "MATH1");

        assertEquals(3, SemesterScheduler.lowerBound(guideExample(), guideCourses(), 15, passed));   // ceil(33/15)
        assertEquals(2, SemesterScheduler.lowerBound(guideExample(), guideCourses(), 40, passed));   // the chain
    }

    @Test
    void refusesNonPositiveCreditLimit() {
        PrerequisiteGraph graph = guideExample();
        Map<String, Course> courses = guideCourses();

        assertThrows(IllegalArgumentException.class, () -> SemesterScheduler.schedule(graph, courses, 0, Set.of()));
        assertThrows(IllegalArgumentException.class, () -> SemesterScheduler.schedule(graph, courses, -6, Set.of()));
        assertThrows(IllegalArgumentException.class, () -> SemesterScheduler.lowerBound(graph, courses, 0, Set.of()));
    }

    @Test
    void refusesCourseLargerThanTheCreditLimit() {
        // PROJ has 12 credits: it could never fit in a semester of 10, and the scheduler would loop forever
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> SemesterScheduler.schedule(guideExample(), guideCourses(), 10, Set.of()));
        assertTrue(e.getMessage().contains("PROJ"));
    }

    @Test
    void aPassedCourseMayExceedTheLimit() {
        // PROJ is not planned again, so its 12 credits do not matter at a limit of 10
        PrerequisiteGraph graph = guideExample();
        Set<String> passed = Set.of("PROG1", "MATH1", "ENG", "PROG2", "MATH2", "DB", "ALGO", "PROJ");

        assertEquals(List.of(), SemesterScheduler.schedule(graph, guideCourses(), 10, passed));
    }

    @Test
    void refusesCourseWithoutCredits() {
        Map<String, Course> courses = guideCourses();
        courses.remove("DB");

        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> SemesterScheduler.schedule(guideExample(), courses, 15, Set.of()));
        assertTrue(e.getMessage().contains("DB"));
    }

    @Test
    void refusesGraphWithCycle() {
        PrerequisiteGraph graph = guideExampleWithCycle();
        Map<String, Course> courses = guideCourses();

        assertThrows(IllegalStateException.class, () -> SemesterScheduler.schedule(graph, courses, 15, Set.of()));
        assertThrows(IllegalStateException.class, () -> SemesterScheduler.lowerBound(graph, courses, 15, Set.of()));
    }

    // ------------------------------------------------------------------ offering terms (step 14)

    @Test
    void courseOfferedInOneTermOnlyWaitsForThatTerm() {
        // ALGO is given in spring only. Semester 3 is in autumn, so ALGO moves to semester 4 and PROJ to 5.
        List<Semester> plan = SemesterScheduler.schedule(
                guideExample(), guideCoursesWithOnlyOneTerm("ALGO", SPRING), 15, Set.of(), AUTUMN);

        assertEquals(List.of(
                new Semester(1, AUTUMN, List.of("PROG1", "MATH1", "ENG"), 15),
                new Semester(2, SPRING, List.of("PROG2", "DB"), 12),
                new Semester(3, AUTUMN, List.of("MATH2"), 6),
                new Semester(4, SPRING, List.of("ALGO"), 6),
                new Semester(5, AUTUMN, List.of("PROJ"), 12)), plan);
    }

    @Test
    void semesterStaysEmptyWhenNothingReadyIsOffered() {
        // PROJ is given in autumn only. It is ready for semester 4, a spring: the student waits one semester.
        List<Semester> plan = SemesterScheduler.schedule(
                guideExample(), guideCoursesWithOnlyOneTerm("PROJ", AUTUMN), 15, Set.of(), AUTUMN);

        assertEquals(List.of(
                new Semester(1, AUTUMN, List.of("PROG1", "MATH1", "ENG"), 15),
                new Semester(2, SPRING, List.of("PROG2", "DB"), 12),
                new Semester(3, AUTUMN, List.of("ALGO", "MATH2"), 12),
                new Semester(4, SPRING, List.of(), 0),
                new Semester(5, AUTUMN, List.of("PROJ"), 12)), plan);
    }

    @Test
    void startingInSpringCanSaveASemester() {
        // Same programme as above, but semester 4 is now an autumn: PROJ is given then.
        List<Semester> plan = SemesterScheduler.schedule(
                guideExample(), guideCoursesWithOnlyOneTerm("PROJ", AUTUMN), 15, Set.of(), SPRING);

        assertEquals(List.of(
                new Semester(1, SPRING, List.of("PROG1", "MATH1", "ENG"), 15),
                new Semester(2, AUTUMN, List.of("PROG2", "DB"), 12),
                new Semester(3, SPRING, List.of("ALGO", "MATH2"), 12),
                new Semester(4, AUTUMN, List.of("PROJ"), 12)), plan);
    }

    @Test
    void planStartsInAutumnUnlessToldOtherwise() {
        assertEquals(SemesterScheduler.schedule(guideExample(), guideCourses(), 15, Set.of(), AUTUMN),
                SemesterScheduler.schedule(guideExample(), guideCourses(), 15, Set.of()));
        assertEquals(SemesterScheduler.lowerBound(guideExample(), guideCourses(), 15, Set.of(), AUTUMN),
                SemesterScheduler.lowerBound(guideExample(), guideCourses(), 15, Set.of()));
    }

    @Test
    void lowerBoundCountsSemestersLostToOfferings() {
        // ALGO in spring only: ALGO in 4 instead of 3, so PROJ in 5. PROJ in autumn only: PROJ in 5 instead of 4.
        assertEquals(5, SemesterScheduler.lowerBound(
                guideExample(), guideCoursesWithOnlyOneTerm("ALGO", SPRING), 15, Set.of(), AUTUMN));
        assertEquals(5, SemesterScheduler.lowerBound(
                guideExample(), guideCoursesWithOnlyOneTerm("PROJ", AUTUMN), 15, Set.of(), AUTUMN));
        // Starting in spring, semester 4 is an autumn: no semester is lost.
        assertEquals(4, SemesterScheduler.lowerBound(
                guideExample(), guideCoursesWithOnlyOneTerm("PROJ", AUTUMN), 15, Set.of(), SPRING));
    }

    // ------------------------------------------------------------------ "one of" groups (step 14)

    @Test
    void courseIsAvailableOnceOneAlternativeIsDone() {
        // Z requires X or Y, and Y requires X. Z does not wait for Y: X is enough.
        PrerequisiteGraph graph = graphWith("X", "Y", "Z");
        graph.addPrerequisite("Y", "X");
        graph.addOneOf("Z", Set.of("X", "Y"));
        Map<String, Course> courses = coursesWithCredits(new String[] {"X", "Y", "Z"}, new int[] {6, 6, 6});

        assertEquals(List.of(
                new Semester(1, AUTUMN, List.of("X"), 6),
                new Semester(2, SPRING, List.of("Y", "Z"), 12)),
                SemesterScheduler.schedule(graph, courses, 12, Set.of()));
    }

    @Test
    void passedAlternativeSatisfiesItsGroup() {
        // Same programme, X already passed: Y and Z can both start at once.
        PrerequisiteGraph graph = graphWith("X", "Y", "Z");
        graph.addPrerequisite("Y", "X");
        graph.addOneOf("Z", Set.of("X", "Y"));
        Map<String, Course> courses = coursesWithCredits(new String[] {"X", "Y", "Z"}, new int[] {6, 6, 6});

        assertEquals(List.of(new Semester(1, AUTUMN, List.of("Y", "Z"), 12)),
                SemesterScheduler.schedule(graph, courses, 12, Set.of("X")));
    }

    @Test
    void oneOfLetsThePlanFinishEarlier() {
        // With "PROJ requires ALGO and DB" this needs 4 semesters at 40 credits; with "ALGO or DB", 3.
        assertEquals(List.of(
                new Semester(1, AUTUMN, List.of("PROG1", "MATH1", "ENG"), 15),
                new Semester(2, SPRING, List.of("DB", "PROG2", "MATH2"), 18),
                new Semester(3, AUTUMN, List.of("ALGO", "PROJ"), 18)),
                SemesterScheduler.schedule(guideExampleWithOneOf(), guideCourses(), 40, Set.of()));
        assertEquals(3, SemesterScheduler.lowerBound(guideExampleWithOneOf(), guideCourses(), 40, Set.of()));
    }

    // ------------------------------------------------------------------ "not before" semesters (step 18)

    @Test
    void notBeforeHoldsACourseBack() {
        // What remains after the first year, at 18 credits: DB would go in semester 1; not before 2, it waits.
        Set<String> passed = Set.of("PROG1", "MATH1", "ENG", "PROG2");

        assertEquals(List.of(
                new Semester(1, AUTUMN, List.of("ALGO", "DB", "MATH2"), 18),
                new Semester(2, SPRING, List.of("PROJ"), 12)),
                SemesterScheduler.schedule(guideExample(), guideCourses(), 18, passed, AUTUMN, Map.of()));
        assertEquals(List.of(
                new Semester(1, AUTUMN, List.of("ALGO", "MATH2"), 12),
                new Semester(2, SPRING, List.of("DB"), 6),
                new Semester(3, AUTUMN, List.of("PROJ"), 12)),
                SemesterScheduler.schedule(guideExample(), guideCourses(), 18, passed, AUTUMN, Map.of("DB", 2)));
    }

    @Test
    void semestersStayEmptyWhileACourseWaitsForItsSemester() {
        PrerequisiteGraph graph = graphWith("X");
        Map<String, Course> courses = coursesWithCredits(new String[] {"X"}, new int[] {6});

        assertEquals(List.of(
                new Semester(1, AUTUMN, List.of(), 0),
                new Semester(2, SPRING, List.of(), 0),
                new Semester(3, AUTUMN, List.of("X"), 6)),
                SemesterScheduler.schedule(graph, courses, 12, Set.of(), AUTUMN, Map.of("X", 3)));
    }

    @Test
    void courseCanWaitForItsSemesterAndThenForItsTerm() {
        // X is given only in autumn: not before semester 2 (spring), so it waits until semester 3.
        PrerequisiteGraph graph = graphWith("X");
        Map<String, Course> courses = Map.of("X", new Course("X", "X", 6, Set.of(AUTUMN)));

        assertEquals(List.of(
                new Semester(1, AUTUMN, List.of(), 0),
                new Semester(2, SPRING, List.of(), 0),
                new Semester(3, AUTUMN, List.of("X"), 6)),
                SemesterScheduler.schedule(graph, courses, 12, Set.of(), AUTUMN, Map.of("X", 2)));
    }

    @Test
    void notBeforeBelowOneIsRefused() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> SemesterScheduler.schedule(
                guideExample(), guideCourses(), 18, Set.of(), AUTUMN, Map.of("DB", 0)));
        assertTrue(e.getMessage().contains("DB"));
    }

    // ------------------------------------------------------------------ every rule, on many inputs (step 14)

    @Test
    void everyPlanRespectsLimitsGroupsAndOfferings() {
        for (PrerequisiteGraph graph : List.of(guideExample(), guideExampleWithOneOf())) {
            for (String code : List.of("PROG1", "MATH2", "ALGO", "PROJ")) {
                for (Term only : Term.values()) {
                    Map<String, Course> courses = guideCoursesWithOnlyOneTerm(code, only);
                    for (Term first : Term.values()) {
                        for (int limit : LIMITS) {
                            String inputs = code + " only in " + only + ", start " + first + ", limit " + limit;
                            List<Semester> plan = SemesterScheduler.schedule(graph, courses, limit, Set.of(), first);
                            assertValidPlan(graph, courses, limit, first, plan, inputs);
                            assertTrue(plan.size() >= SemesterScheduler.lowerBound(
                                    graph, courses, limit, Set.of(), first), "no plan beats the bound: " + inputs);
                        }
                    }
                }
            }
        }
    }

    /** Checks every rule a plan must follow; {@code inputs} says which case failed. */
    private static void assertValidPlan(PrerequisiteGraph graph, Map<String, Course> courses, int limit,
                                        Term first, List<Semester> plan, String inputs) {
        Map<String, Integer> semesterOf = new HashMap<>();
        for (Semester semester : plan) {
            assertEquals(Term.ofSemester(semester.number(), first), semester.term(), "term: " + inputs);
            int sum = 0;
            for (String course : semester.courses()) {
                assertTrue(courses.get(course).isOfferedIn(semester.term()),
                        course + " is not given in " + semester.term() + ": " + inputs);
                semesterOf.put(course, semester.number());
                sum += courses.get(course).getCredits();
            }
            assertEquals(sum, semester.totalCredits(), "total of semester " + semester.number() + ": " + inputs);
            assertTrue(sum <= limit, "semester " + semester.number() + " is over the limit: " + inputs);
        }
        assertEquals(graph.getCourses(), semesterOf.keySet(), "every course planned exactly once: " + inputs);
        for (String course : graph.getCourses()) {
            for (Set<String> group : graph.getRequirementGroups(course)) {
                boolean metEarlier = group.stream().anyMatch(p -> semesterOf.get(p) < semesterOf.get(course));
                assertTrue(metEarlier, course + " needs one of " + group + " in an earlier semester: " + inputs);
            }
        }
    }
}
