package com.degreeplanner.algorithm;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.degreeplanner.domain.PrerequisiteGraph;

import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

class TopologicalSorterTest {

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
    void emptyGraphGivesEmptyOrder() {
        assertEquals(List.of(), TopologicalSorter.sort(new PrerequisiteGraph()));
    }

    @Test
    void coursesWithoutLinksComeInAlphabeticalOrder() {
        PrerequisiteGraph graph = graphWith("C", "A", "B");

        assertEquals(List.of("A", "B", "C"), TopologicalSorter.sort(graph));
    }

    @Test
    void prerequisiteComesFirstEvenAgainstAlphabeticalOrder() {
        PrerequisiteGraph graph = graphWith("A", "B");
        graph.addPrerequisite("A", "B");   // A requires B, so B must come first

        assertEquals(List.of("B", "A"), TopologicalSorter.sort(graph));
    }

    @Test
    void courseWaitsForAllItsPrerequisites() {
        PrerequisiteGraph graph = graphWith("A", "B", "C");
        graph.addPrerequisite("B", "A");   // A -> B
        graph.addPrerequisite("B", "C");   // C -> B: B becomes ready only once A and C are both taken

        assertEquals(List.of("A", "C", "B"), TopologicalSorter.sort(graph));
    }

    @Test
    void guideExampleGivesTheOrderOfTheGuide() {
        // Guide section 2.2. MATH2 comes before PROG1: both are ready after MATH1, and M < P.
        assertEquals(List.of("ENG", "MATH1", "MATH2", "PROG1", "DB", "PROG2", "ALGO", "PROJ"),
                TopologicalSorter.sort(guideExample()));
    }

    @Test
    void everyCourseComesAfterItsPrerequisites() {
        PrerequisiteGraph graph = guideExample();

        List<String> order = TopologicalSorter.sort(graph);

        assertEquals(graph.getCourses().size(), order.size());
        for (String course : order) {
            for (String prerequisite : graph.getPrerequisites(course)) {
                assertTrue(order.indexOf(prerequisite) < order.indexOf(course),
                        prerequisite + " must come before " + course);
            }
        }
    }

    @Test
    void refusesGraphWithCycle() {
        PrerequisiteGraph graph = guideExample();
        graph.addPrerequisite("PROG1", "ALGO");   // the mistake from guide section 1.2

        IllegalStateException e = assertThrows(IllegalStateException.class, () -> TopologicalSorter.sort(graph));
        assertTrue(e.getMessage().contains("cycle"));
    }

    @Test
    void refusesCycleEvenWhenOtherCoursesCanBeTaken() {
        PrerequisiteGraph graph = graphWith("A", "X", "Y");   // A is fine, but X and Y require each other
        graph.addPrerequisite("X", "Y");
        graph.addPrerequisite("Y", "X");

        assertThrows(IllegalStateException.class, () -> TopologicalSorter.sort(graph));
    }

    @Test
    void everyOneOfAlternativeComesBeforeTheCourse() {
        // Step 14: the order respects every arrow, so it is valid whichever alternative the student takes.
        PrerequisiteGraph graph = graphWith("A", "Y", "Z");
        graph.addOneOf("A", Set.of("Y", "Z"));   // A requires Y or Z

        assertEquals(List.of("Y", "Z", "A"), TopologicalSorter.sort(graph));
    }
}
