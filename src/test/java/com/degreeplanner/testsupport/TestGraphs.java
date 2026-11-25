package com.degreeplanner.testsupport;

import com.degreeplanner.domain.Course;
import com.degreeplanner.domain.PrerequisiteGraph;

import java.util.Map;

/**
 * Graphs and courses shared by the tests of steps 5 and later, so each test class does not copy them again.
 * The guide example is the curriculum of docs/guide.pdf, section 1.1: 8 courses, 7 links, 51 credits.
 */
public final class TestGraphs {

    /** Private: every method is static. */
    private TestGraphs() {
    }

    /** A graph containing the given courses, without any links. */
    public static PrerequisiteGraph graphWith(String... codes) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    /** The guide example: PROG1, MATH1, ENG, PROG2, MATH2, DB, ALGO, PROJ and their 7 links. No cycle. */
    public static PrerequisiteGraph guideExample() {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    /** The guide example plus the mistake "PROG1 requires ALGO", which closes ALGO -> PROG1 -> PROG2 -> ALGO. */
    public static PrerequisiteGraph guideExampleWithCycle() {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    /** The eight Course objects of the guide example, by code (credits 6, except ENG 3 and PROJ 12). */
    public static Map<String, Course> guideCourses() {
        throw new UnsupportedOperationException("Not implemented yet");
    }
}
