package com.degreeplanner.algorithm;

import static com.degreeplanner.testsupport.TestGraphs.graphWith;
import static com.degreeplanner.testsupport.TestGraphs.guideExample;
import static com.degreeplanner.testsupport.TestGraphs.guideExampleWithCycle;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.degreeplanner.domain.PrerequisiteGraph;

import java.util.List;
import java.util.Map;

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
}
