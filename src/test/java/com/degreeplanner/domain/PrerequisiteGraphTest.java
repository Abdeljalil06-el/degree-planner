package com.degreeplanner.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

class PrerequisiteGraphTest {

    @Test
    void newCourseExistsAndHasNoLinks() {
        PrerequisiteGraph graph = new PrerequisiteGraph();

        graph.addCourse("PROG1");

        assertEquals(Set.of("PROG1"), graph.getCourses());
        assertTrue(graph.getPrerequisites("PROG1").isEmpty());
        assertTrue(graph.getDependents("PROG1").isEmpty());
    }

    @Test
    void addPrerequisiteLinksBothDirections() {
        PrerequisiteGraph graph = new PrerequisiteGraph();
        graph.addCourse("PROG1");
        graph.addCourse("PROG2");

        graph.addPrerequisite("PROG2", "PROG1");   // PROG2 requires PROG1

        assertEquals(Set.of("PROG1"), graph.getPrerequisites("PROG2"));
        assertEquals(Set.of("PROG2"), graph.getDependents("PROG1"));
        assertTrue(graph.getPrerequisites("PROG1").isEmpty());
        assertTrue(graph.getDependents("PROG2").isEmpty());
    }

    @Test
    void rejectsSelfLoop() {
        PrerequisiteGraph graph = new PrerequisiteGraph();
        graph.addCourse("PROG1");

        assertThrows(IllegalArgumentException.class,
                () -> graph.addPrerequisite("PROG1", "PROG1"));
        assertTrue(graph.getPrerequisites("PROG1").isEmpty());
    }

    @Test
    void rejectsLinkToUnknownCourse() {
        PrerequisiteGraph graph = new PrerequisiteGraph();
        graph.addCourse("PROG2");

        assertThrows(IllegalArgumentException.class,
                () -> graph.addPrerequisite("PROG2", "PORG1"));   // typo: PORG1 was never added
        assertThrows(IllegalArgumentException.class,
                () -> graph.addPrerequisite("ALGO", "PROG2"));    // ALGO was never added
        assertTrue(graph.getPrerequisites("PROG2").isEmpty());
    }

    @Test
    void addingACourseTwiceKeepsItsLinks() {
        PrerequisiteGraph graph = new PrerequisiteGraph();
        graph.addCourse("PROG1");
        graph.addCourse("PROG2");
        graph.addPrerequisite("PROG2", "PROG1");

        graph.addCourse("PROG2");
        graph.addCourse("PROG1");

        assertEquals(Set.of("PROG1"), graph.getPrerequisites("PROG2"));
        assertEquals(Set.of("PROG2"), graph.getDependents("PROG1"));
    }

    @Test
    void returnedSetsAreReadOnly() {
        PrerequisiteGraph graph = new PrerequisiteGraph();
        graph.addCourse("PROG1");
        graph.addCourse("PROG2");

        assertThrows(UnsupportedOperationException.class,
                () -> graph.getPrerequisites("PROG2").add("PROG1"));
        assertThrows(UnsupportedOperationException.class,
                () -> graph.getDependents("PROG1").add("PROG2"));
        assertThrows(UnsupportedOperationException.class,
                () -> graph.getCourses().remove("PROG1"));
    }

    @Test
    void askingAboutUnknownCourseIsRefused() {
        PrerequisiteGraph graph = new PrerequisiteGraph();

        assertThrows(IllegalArgumentException.class, () -> graph.getPrerequisites("PORG1"));
        assertThrows(IllegalArgumentException.class, () -> graph.getDependents("PORG1"));
        assertThrows(IllegalArgumentException.class, () -> graph.getRequirementGroups("PORG1"));
    }

    // ------------------------------------------------------------------ "one of" groups (step 14)

    @Test
    void plainPrerequisiteIsAGroupOfOneCourse() {
        PrerequisiteGraph graph = graphWith("PROG1", "PROG2");

        graph.addPrerequisite("PROG2", "PROG1");

        assertEquals(List.of(Set.of("PROG1")), graph.getRequirementGroups("PROG2"));
        assertEquals(List.of(), graph.getRequirementGroups("PROG1"));
    }

    @Test
    void oneOfGroupKeepsAllItsAlternatives() {
        PrerequisiteGraph graph = graphWith("MATH1", "STAT1", "ALGO");

        graph.addOneOf("ALGO", Set.of("MATH1", "STAT1"));   // ALGO requires MATH1 or STAT1

        assertEquals(List.of(Set.of("MATH1", "STAT1")), graph.getRequirementGroups("ALGO"));
        // Every alternative is an arrow of the graph: cycle detection and topological order see all of them.
        assertEquals(Set.of("MATH1", "STAT1"), graph.getPrerequisites("ALGO"));
        assertEquals(Set.of("ALGO"), graph.getDependents("MATH1"));
        assertEquals(Set.of("ALGO"), graph.getDependents("STAT1"));
    }

    @Test
    void courseCanNeedSeveralGroups() {
        PrerequisiteGraph graph = graphWith("PROG2", "MATH1", "STAT1", "ALGO");

        graph.addPrerequisite("ALGO", "PROG2");
        graph.addOneOf("ALGO", Set.of("MATH1", "STAT1"));   // ALGO requires PROG2 and (MATH1 or STAT1)

        assertEquals(List.of(Set.of("MATH1", "STAT1"), Set.of("PROG2")), graph.getRequirementGroups("ALGO"));
        assertEquals(Set.of("PROG2", "MATH1", "STAT1"), graph.getPrerequisites("ALGO"));
    }

    @Test
    void sameGroupAddedTwiceIsKeptOnce() {
        PrerequisiteGraph graph = graphWith("MATH1", "STAT1", "ALGO");

        graph.addOneOf("ALGO", Set.of("MATH1", "STAT1"));
        graph.addOneOf("ALGO", Set.of("STAT1", "MATH1"));
        graph.addPrerequisite("ALGO", "MATH1");
        graph.addPrerequisite("ALGO", "MATH1");

        assertEquals(List.of(Set.of("MATH1"), Set.of("MATH1", "STAT1")), graph.getRequirementGroups("ALGO"));
    }

    @Test
    void oneOfGroupIsCheckedLikeAPlainLink() {
        PrerequisiteGraph graph = graphWith("MATH1", "ALGO");

        assertThrows(IllegalArgumentException.class,
                () -> graph.addOneOf("ALGO", Set.of("MATH1", "STAT1")));   // STAT1 was never added
        assertThrows(IllegalArgumentException.class,
                () -> graph.addOneOf("PROJ", Set.of("MATH1")));            // PROJ was never added
        assertThrows(IllegalArgumentException.class,
                () -> graph.addOneOf("ALGO", Set.of("MATH1", "ALGO")));    // ALGO cannot require itself
        assertThrows(IllegalArgumentException.class,
                () -> graph.addOneOf("ALGO", Set.of()));                   // a group needs at least one course
        assertEquals(List.of(), graph.getRequirementGroups("ALGO"));       // nothing was half-added
        assertTrue(graph.getDependents("MATH1").isEmpty());
    }

    @Test
    void groupsAreReadOnly() {
        PrerequisiteGraph graph = graphWith("MATH1", "STAT1", "ALGO");
        graph.addOneOf("ALGO", Set.of("MATH1", "STAT1"));

        assertThrows(UnsupportedOperationException.class, () -> graph.getRequirementGroups("ALGO").clear());
        assertThrows(UnsupportedOperationException.class,
                () -> graph.getRequirementGroups("ALGO").get(0).add("ALGO"));
    }

    // ------------------------------------------------------------------ the graph of one programme (step 18)

    @Test
    void restrictedToKeepsOnlyTheGivenCoursesAndTheirLinks() {
        // B requires A; C requires A or D. Without D, C simply requires A.
        PrerequisiteGraph graph = graphWith("A", "B", "C", "D");
        graph.addPrerequisite("B", "A");
        graph.addOneOf("C", Set.of("A", "D"));

        PrerequisiteGraph restricted = graph.restrictedTo(Set.of("A", "B", "C"));

        assertEquals(Set.of("A", "B", "C"), restricted.getCourses());
        assertEquals(List.of(Set.of("A")), restricted.getRequirementGroups("B"));
        assertEquals(List.of(Set.of("A")), restricted.getRequirementGroups("C"));
        assertEquals(Set.of("B", "C"), restricted.getDependents("A"));
        assertEquals(Set.of("A", "B", "C", "D"), graph.getCourses());   // the original graph is unchanged
        assertEquals(List.of(Set.of("A", "D")), graph.getRequirementGroups("C"));
    }

    @Test
    void restrictedToRefusesARequirementLeftWithoutAnyCourse() {
        PrerequisiteGraph graph = graphWith("A", "B");
        graph.addPrerequisite("B", "A");

        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> graph.restrictedTo(Set.of("B")));
        assertTrue(e.getMessage().contains("B") && e.getMessage().contains("[A]"), e.getMessage());
    }

    @Test
    void restrictedToRefusesAnUnknownCourse() {
        PrerequisiteGraph graph = graphWith("A");

        assertThrows(IllegalArgumentException.class, () -> graph.restrictedTo(Set.of("A", "Z")));
    }

    private static PrerequisiteGraph graphWith(String... codes) {
        PrerequisiteGraph graph = new PrerequisiteGraph();
        for (String code : codes) {
            graph.addCourse(code);
        }
        return graph;
    }
}
