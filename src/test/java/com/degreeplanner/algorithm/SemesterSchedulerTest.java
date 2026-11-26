package com.degreeplanner.algorithm;

import static com.degreeplanner.testsupport.TestGraphs.coursesWithCredits;
import static com.degreeplanner.testsupport.TestGraphs.graphWith;
import static com.degreeplanner.testsupport.TestGraphs.guideCourses;
import static com.degreeplanner.testsupport.TestGraphs.guideExample;
import static com.degreeplanner.testsupport.TestGraphs.guideExampleWithCycle;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.degreeplanner.domain.Course;
import com.degreeplanner.domain.PrerequisiteGraph;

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
                new Semester(1, List.of("PROG1", "MATH1", "ENG"), 15),
                new Semester(2, List.of("PROG2", "DB"), 12),        // MATH2 would make 18 > 15: it waits
                new Semester(3, List.of("ALGO", "MATH2"), 12),
                new Semester(4, List.of("PROJ"), 12)), plan);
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
                new Semester(1, List.of("Z", "A"), 12),
                new Semester(2, List.of("Y", "B"), 12),
                new Semester(3, List.of("C", "X"), 12)),         // both have tail 1 here: alphabetical
                SemesterScheduler.schedule(graph, courses, 12, Set.of()));
    }

    @Test
    void passedCoursesAreNotPlannedAgain() {
        List<Semester> plan = SemesterScheduler.schedule(
                guideExample(), guideCourses(), 15, Set.of("PROG1", "MATH1", "ENG"));

        assertEquals(List.of(
                new Semester(1, List.of("PROG2", "DB"), 12),
                new Semester(2, List.of("ALGO", "MATH2"), 12),
                new Semester(3, List.of("PROJ"), 12)), plan);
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
}
