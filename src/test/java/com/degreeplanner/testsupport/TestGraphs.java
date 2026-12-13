package com.degreeplanner.testsupport;

import com.degreeplanner.domain.Course;
import com.degreeplanner.domain.PrerequisiteGraph;
import com.degreeplanner.domain.Term;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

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
        PrerequisiteGraph graph = new PrerequisiteGraph();
        for (String code : codes) {
            graph.addCourse(code);
        }
        return graph;
    }

    /** The guide example: PROG1, MATH1, ENG, PROG2, MATH2, DB, ALGO, PROJ and their 7 links. No cycle. */
    public static PrerequisiteGraph guideExample() {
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

    /** The guide example plus the mistake "PROG1 requires ALGO", which closes ALGO -> PROG1 -> PROG2 -> ALGO. */
    public static PrerequisiteGraph guideExampleWithCycle() {
        PrerequisiteGraph graph = guideExample();
        graph.addPrerequisite("PROG1", "ALGO");
        return graph;
    }

    /**
     * The guide example, except that PROJ requires one of ALGO or DB instead of both (step 14). PROJ then waits
     * only for the faster one, DB, and can start in semester 3 instead of 4.
     */
    public static PrerequisiteGraph guideExampleWithOneOf() {
        PrerequisiteGraph graph = graphWith("PROG1", "MATH1", "ENG", "PROG2", "MATH2", "DB", "ALGO", "PROJ");
        graph.addPrerequisite("PROG2", "PROG1");
        graph.addPrerequisite("MATH2", "MATH1");
        graph.addPrerequisite("DB", "PROG1");
        graph.addPrerequisite("ALGO", "PROG2");
        graph.addPrerequisite("ALGO", "MATH1");
        graph.addOneOf("PROJ", Set.of("ALGO", "DB"));
        return graph;
    }

    /** The guide courses, except that the given course is offered in one term only (step 14). */
    public static Map<String, Course> guideCoursesWithOnlyOneTerm(String code, Term term) {
        Map<String, Course> courses = guideCourses();
        Course course = courses.get(code);
        courses.put(code, new Course(code, course.getName(), course.getCredits(), Set.of(term)));
        return courses;
    }

    /** The eight Course objects of the guide example, by code (credits 6, except ENG 3 and PROJ 12). */
    public static Map<String, Course> guideCourses() {
        Map<String, Course> courses = new HashMap<>();
        add(courses, "PROG1", "Programming 1", 6);
        add(courses, "MATH1", "Mathematics 1", 6);
        add(courses, "ENG", "English", 3);
        add(courses, "PROG2", "Programming 2", 6);
        add(courses, "MATH2", "Discrete Mathematics", 6);
        add(courses, "DB", "Databases", 6);
        add(courses, "ALGO", "Algorithms", 6);
        add(courses, "PROJ", "Final Project", 12);
        return courses;
    }

    /** Courses with the given codes and credits, for small graphs: codes[i] gets credits[i]; the name is the code. */
    public static Map<String, Course> coursesWithCredits(String[] codes, int[] credits) {
        if (codes.length != credits.length) {
            throw new IllegalArgumentException("one credit value is needed for every code");
        }
        Map<String, Course> courses = new HashMap<>();
        for (int i = 0; i < codes.length; i++) {
            add(courses, codes[i], codes[i], credits[i]);
        }
        return courses;
    }

    private static void add(Map<String, Course> courses, String code, String name, int credits) {
        courses.put(code, new Course(code, name, credits));
    }
}
