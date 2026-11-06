package com.degreeplanner.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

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
    }
}
