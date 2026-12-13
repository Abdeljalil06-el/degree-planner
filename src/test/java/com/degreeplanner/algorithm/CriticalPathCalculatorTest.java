package com.degreeplanner.algorithm;

import static com.degreeplanner.testsupport.TestGraphs.graphWith;
import static com.degreeplanner.testsupport.TestGraphs.guideExample;
import static com.degreeplanner.testsupport.TestGraphs.guideExampleWithCycle;
import static com.degreeplanner.testsupport.TestGraphs.guideExampleWithOneOf;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.degreeplanner.domain.PrerequisiteGraph;

import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

/**
 * Specification of {@link CriticalPathCalculator} (docs/guide.pdf, section 2.3), written test-first in step 5.
 *
 * <p>Expected values for the guide example: earliest ENG 1, MATH1 1, MATH2 2, PROG1 1, DB 2, PROG2 2, ALGO 3,
 * PROJ 4; critical path PROG1, PROG2, ALGO, PROJ; slack ENG 3, MATH2 2, MATH1 1, DB 1, critical courses 0.
 */
class CriticalPathCalculatorTest {

    @Test
    void courseWithoutPrerequisitesCanBeTakenInSemesterOne() {
        assertEquals(Map.of("A", 1), CriticalPathCalculator.earliestSemesters(graphWith("A")));
    }

    @Test
    void courseComesOneSemesterAfterItsLatestPrerequisite() {
        PrerequisiteGraph graph = graphWith("A", "B", "C");
        graph.addPrerequisite("B", "A");   // A -> B: B can start in semester 2
        graph.addPrerequisite("C", "A");   // A -> C and B -> C: C waits for the later one, B
        graph.addPrerequisite("C", "B");

        assertEquals(Map.of("A", 1, "B", 2, "C", 3), CriticalPathCalculator.earliestSemesters(graph));
    }

    @Test
    void earliestSemestersOfTheGuideExample() {
        assertEquals(Map.of("ENG", 1, "MATH1", 1, "MATH2", 2, "PROG1", 1, "DB", 2, "PROG2", 2, "ALGO", 3, "PROJ", 4),
                CriticalPathCalculator.earliestSemesters(guideExample()));
    }

    @Test
    void tailsOfTheGuideExample() {
        // tail = number of courses on the longest chain that starts at the course (guide section 2.3, "Slack")
        assertEquals(Map.of("PROG1", 4, "MATH1", 3, "ENG", 1, "PROG2", 3, "MATH2", 1, "DB", 2, "ALGO", 2, "PROJ", 1),
                CriticalPathCalculator.tails(guideExample()));
    }

    @Test
    void criticalPathOfTheGuideExampleIsProg1Prog2AlgoProj() {
        assertEquals(List.of("PROG1", "PROG2", "ALGO", "PROJ"), CriticalPathCalculator.criticalPath(guideExample()));
    }

    @Test
    void criticalCoursesHaveNoSlack() {
        Map<String, Integer> slack = CriticalPathCalculator.slack(guideExample());

        for (String course : CriticalPathCalculator.criticalPath(guideExample())) {
            assertEquals(0, slack.get(course), course + " is critical");
        }
    }

    @Test
    void engHasSlackThreeInTheGuideExample() {
        // ENG can go in any semester from 1 to 4 without delaying graduation
        assertEquals(3, CriticalPathCalculator.slack(guideExample()).get("ENG"));
    }

    @Test
    void slackOfTheGuideExample() {
        assertEquals(Map.of("PROG1", 0, "MATH1", 1, "ENG", 3, "PROG2", 0, "MATH2", 2, "DB", 1, "ALGO", 0, "PROJ", 0),
                CriticalPathCalculator.slack(guideExample()));
    }

    @Test
    void tiesAreBrokenAlphabetically() {
        // Two chains of the same length, A -> B and C -> D, and X with two prerequisites of the same earliest semester.
        PrerequisiteGraph graph = graphWith("A", "B", "C", "D");
        graph.addPrerequisite("B", "A");
        graph.addPrerequisite("D", "C");
        assertEquals(List.of("A", "B"), CriticalPathCalculator.criticalPath(graph));

        PrerequisiteGraph twoRoads = graphWith("Q", "P", "X");
        twoRoads.addPrerequisite("X", "Q");
        twoRoads.addPrerequisite("X", "P");
        assertEquals(List.of("P", "X"), CriticalPathCalculator.criticalPath(twoRoads));
    }

    @Test
    void emptyGraphHasEmptyCriticalPath() {
        PrerequisiteGraph empty = new PrerequisiteGraph();

        assertEquals(List.of(), CriticalPathCalculator.criticalPath(empty));
        assertEquals(Map.of(), CriticalPathCalculator.earliestSemesters(empty));
        assertEquals(Map.of(), CriticalPathCalculator.slack(empty));
    }

    @Test
    void refusesGraphWithCycle() {
        PrerequisiteGraph graph = guideExampleWithCycle();

        IllegalStateException e = assertThrows(IllegalStateException.class,
                () -> CriticalPathCalculator.criticalPath(graph));
        assertTrue(e.getMessage().contains("cycle"));
        assertThrows(IllegalStateException.class, () -> CriticalPathCalculator.earliestSemesters(graph));
        assertThrows(IllegalStateException.class, () -> CriticalPathCalculator.tails(graph));
        assertThrows(IllegalStateException.class, () -> CriticalPathCalculator.slack(graph));
    }

    // ------------------------------------------------------------------ "one of" groups (step 14)
    // In guideExampleWithOneOf, PROJ requires one of ALGO or DB instead of both.

    @Test
    void oneOfGroupWaitsOnlyForItsFastestAlternative() {
        // PROJ: 1 + min(ALGO 3, DB 2) = 3 instead of 4; the other courses do not change.
        assertEquals(Map.of("ENG", 1, "MATH1", 1, "MATH2", 2, "PROG1", 1, "DB", 2, "PROG2", 2, "ALGO", 3,
                "PROJ", 3), CriticalPathCalculator.earliestSemesters(guideExampleWithOneOf()));
    }

    @Test
    void courseWaitsForTheSlowestOfItsGroups() {
        // C requires A and (B or D): the plain group {A} decides, because B and D are faster than A.
        PrerequisiteGraph graph = graphWith("A", "B", "C", "D", "S");
        graph.addPrerequisite("A", "S");   // A: semester 2
        graph.addPrerequisite("C", "A");
        graph.addOneOf("C", Set.of("B", "D"));

        assertEquals(3, CriticalPathCalculator.earliestSemesters(graph).get("C"));
    }

    @Test
    void criticalPathFollowsTheAlternativeThatDecides() {
        // Length 3 now: ALGO and PROJ both end in semester 3, ALGO first alphabetically.
        assertEquals(List.of("PROG1", "PROG2", "ALGO"), CriticalPathCalculator.criticalPath(guideExampleWithOneOf()));

        PrerequisiteGraph graph = guideExampleWithOneOf();
        graph.addPrerequisite("PROJ", "MATH2");   // PROJ now waits for MATH2 (2) and for DB (2): 3, via DB
        graph.addCourse("THESIS");
        graph.addPrerequisite("THESIS", "PROJ");  // THESIS: 4, so the path ends with ... DB, PROJ, THESIS
        assertEquals(List.of("PROG1", "DB", "PROJ", "THESIS"), CriticalPathCalculator.criticalPath(graph));
    }

    @Test
    void slackFollowsOnlyTheAlternativesThatDecide() {
        // PROJ waits for DB, not for ALGO, so ALGO ends a chain of its own and nothing is pushed beyond L = 3.
        assertEquals(Map.of("PROG1", 0, "MATH1", 1, "ENG", 2, "PROG2", 0, "MATH2", 1, "DB", 0, "ALGO", 0,
                "PROJ", 0), CriticalPathCalculator.slack(guideExampleWithOneOf()));
    }

    @Test
    void slackIsNeverNegative() {
        PrerequisiteGraph graph = guideExampleWithOneOf();
        graph.addOneOf("MATH2", Set.of("ENG", "PROG2"));
        graph.addOneOf("ALGO", Set.of("DB", "MATH2"));

        for (Map.Entry<String, Integer> entry : CriticalPathCalculator.slack(graph).entrySet()) {
            assertTrue(entry.getValue() >= 0, entry.getKey() + " has slack " + entry.getValue());
        }
    }
}
