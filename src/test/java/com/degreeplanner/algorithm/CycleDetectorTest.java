package com.degreeplanner.algorithm;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.degreeplanner.domain.PrerequisiteGraph;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.Test;

class CycleDetectorTest {

    /** Creates a graph containing the given courses, without any links. */
    private static PrerequisiteGraph graphWith(String... codes) {
        PrerequisiteGraph graph = new PrerequisiteGraph();
        for (String code : codes) {
            graph.addCourse(code);
        }
        return graph;
    }

    /** The example curriculum of docs/guide.pdf: 8 courses, 7 links, no cycle. */
    private static PrerequisiteGraph guideExample() {
        PrerequisiteGraph graph = graphWith("PROG1", "MATH1", "ENG", "PROG2", "MATH2", "DB", "ALGO", "PROJ");
        graph.addPrerequisite("PROG2", "PROG1");
        graph.addPrerequisite("MATH2", "MATH1");
        graph.addPrerequisite("DB", "PROG1");
        graph.addPrerequisite("ALGO", "PROG2");
        graph.addPrerequisite("ALGO", "MATH1");
        graph.addPrerequisite("PROJ", "ALGO");
        graph.addPrerequisite("PROJ", "DB");
        return graph;
    }

    @Test
    void emptyGraphHasNoCycle() {
        assertTrue(CycleDetector.findCycle(new PrerequisiteGraph()).isEmpty());
    }

    @Test
    void guideExampleHasNoCycle() {
        // PROJ can be reached twice (via DB and via ALGO).
        // A search with only "visited: yes/no" would wrongly report a cycle here.
        assertTrue(CycleDetector.findCycle(guideExample()).isEmpty());
    }

    @Test
    void findsCycleOfTwoCourses() {
        PrerequisiteGraph graph = graphWith("A", "B");
        graph.addPrerequisite("A", "B");
        graph.addPrerequisite("B", "A");

        assertEquals(Optional.of(List.of("A", "B", "A")), CycleDetector.findCycle(graph));
    }

    @Test
    void findsTheCycleFromTheGuide() {
        PrerequisiteGraph graph = guideExample();
        graph.addPrerequisite("PROG1", "ALGO");   // the mistake from guide section 1.2

        assertEquals(Optional.of(List.of("ALGO", "PROG1", "PROG2", "ALGO")), CycleDetector.findCycle(graph));
    }

    @Test
    void findsCycleEvenWhenFirstCourseIsNotInIt() {
        PrerequisiteGraph graph = graphWith("A", "X", "Y");   // A has no links and comes first alphabetically
        graph.addPrerequisite("X", "Y");
        graph.addPrerequisite("Y", "X");

        assertEquals(Optional.of(List.of("X", "Y", "X")), CycleDetector.findCycle(graph));
    }

    @Test
    void reportedCycleExcludesCoursesThatOnlyLeadToIt() {
        PrerequisiteGraph graph = graphWith("A", "X", "Y");
        graph.addPrerequisite("X", "A");   // A -> X  (A leads into the cycle but is not part of it)
        graph.addPrerequisite("Y", "X");   // X -> Y
        graph.addPrerequisite("X", "Y");   // Y -> X  closes the loop

        assertEquals(Optional.of(List.of("X", "Y", "X")), CycleDetector.findCycle(graph));
    }

    @Test
    void cycleThroughAOneOfAlternativeIsFound() {
        // Step 14: every alternative is an arrow. A course may not depend on itself, not even optionally.
        PrerequisiteGraph graph = graphWith("A", "B", "C");
        graph.addOneOf("A", Set.of("B", "C"));   // A requires B or C
        graph.addPrerequisite("B", "A");         // B requires A: closes A -> B -> A

        assertEquals(Optional.of(List.of("A", "B", "A")), CycleDetector.findCycle(graph));
    }
}
