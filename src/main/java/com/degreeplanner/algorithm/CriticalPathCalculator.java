package com.degreeplanner.algorithm;

import com.degreeplanner.domain.PrerequisiteGraph;

import java.util.List;
import java.util.Map;

/**
 * Answers "how many semesters at least, and which courses are critical?" with dynamic programming on a DAG.
 *
 * <p>The earliest semester of a course is 1 if it has no prerequisites, otherwise 1 + the largest earliest
 * semester of its prerequisites. Computing the values in topological order ({@link TopologicalSorter}) makes the
 * value of every prerequisite final before it is used, so one pass is enough. The tail of a course is the same
 * idea backwards: the number of courses on the longest chain that starts at it. With L the length of the critical
 * path, latest = L - tail + 1 and slack = latest - earliest; a course is critical when its slack is 0.
 *
 * <p>Time O(V log V + E). Explained in docs/guide.pdf, section 2.3. Step 5 of the build order.
 */
public final class CriticalPathCalculator {

    /** Private: every method is static. */
    private CriticalPathCalculator() {
    }

    /**
     * The earliest semester in which each course can be taken, with unlimited credits per semester.
     *
     * @param graph the prerequisite graph
     * @return course code -> earliest semester, 1 for a course without prerequisites
     * @throws IllegalStateException if the graph contains a cycle
     */
    public static Map<String, Integer> earliestSemesters(PrerequisiteGraph graph) {
        throw new UnsupportedOperationException("Not implemented yet (step 5)");
    }

    /**
     * The tail of each course: the number of courses on the longest chain that starts at it.
     * {@link SemesterScheduler} uses it as its priority.
     *
     * @param graph the prerequisite graph
     * @return course code -> tail, 1 for a course that unlocks nothing
     * @throws IllegalStateException if the graph contains a cycle
     */
    public static Map<String, Integer> tails(PrerequisiteGraph graph) {
        throw new UnsupportedOperationException("Not implemented yet (step 5)");
    }

    /**
     * How many semesters each course can be postponed without delaying graduation.
     *
     * @param graph the prerequisite graph
     * @return course code -> slack, 0 for a critical course
     * @throws IllegalStateException if the graph contains a cycle
     */
    public static Map<String, Integer> slack(PrerequisiteGraph graph) {
        throw new UnsupportedOperationException("Not implemented yet (step 5)");
    }

    /**
     * The critical path: the longest chain of prerequisites, ties broken alphabetically.
     * Its length is the minimum number of semesters needed to graduate.
     *
     * @param graph the prerequisite graph
     * @return the courses of the critical path in order (for the guide example: [PROG1, PROG2, ALGO, PROJ]),
     *         or an empty list for an empty graph
     * @throws IllegalStateException if the graph contains a cycle
     */
    public static List<String> criticalPath(PrerequisiteGraph graph) {
        throw new UnsupportedOperationException("Not implemented yet (step 5)");
    }
}
