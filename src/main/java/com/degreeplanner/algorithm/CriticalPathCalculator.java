package com.degreeplanner.algorithm;

import com.degreeplanner.domain.PrerequisiteGraph;

import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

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
        return earliest(graph, Set.of(), new HashMap<>());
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
        List<String> order = TopologicalSorter.sort(graph);
        Map<String, Integer> tail = new TreeMap<>();

        // Reverse topological order: every course this one unlocks already has its final tail.
        for (int i = order.size() - 1; i >= 0; i--) {
            String course = order.get(i);
            int longestAfter = 0;
            for (String next : graph.getDependents(course)) {
                longestAfter = Math.max(longestAfter, tail.get(next));
            }
            tail.put(course, 1 + longestAfter);
        }
        return tail;
    }

    /**
     * How many semesters each course can be postponed without delaying graduation.
     *
     * @param graph the prerequisite graph
     * @return course code -> slack, 0 for a critical course
     * @throws IllegalStateException if the graph contains a cycle
     */
    public static Map<String, Integer> slack(PrerequisiteGraph graph) {
        Map<String, Integer> earliest = earliestSemesters(graph);
        Map<String, Integer> tail = tails(graph);
        int length = largestValue(earliest);   // L, the length of the critical path

        Map<String, Integer> slack = new TreeMap<>();
        for (String course : earliest.keySet()) {
            int latest = length - tail.get(course) + 1;
            slack.put(course, latest - earliest.get(course));
        }
        return slack;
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
        Map<String, String> via = new HashMap<>();
        Map<String, Integer> earliest = earliest(graph, Set.of(), via);

        // The path ends at the course with the largest earliest semester; the keys of the TreeMap come in
        // alphabetical order and only a strictly larger value replaces 'last', so ties go to the first code.
        String last = null;
        for (String course : earliest.keySet()) {
            if (last == null || earliest.get(course) > earliest.get(last)) {
                last = course;
            }
        }

        // Follow the "via" links back to a course without prerequisites, adding each one in front.
        LinkedList<String> path = new LinkedList<>();
        for (String course = last; course != null; course = via.get(course)) {
            path.addFirst(course);
        }
        return path;
    }

    /**
     * The length of the critical path counting only the courses not passed yet: the minimum number of semesters
     * still needed, with unlimited credits. A passed prerequisite no longer delays anything.
     * {@link SemesterScheduler#lowerBound} uses it.
     *
     * @param graph  the prerequisite graph
     * @param passed the codes of the courses already passed
     * @return the minimum number of semesters still needed, 0 if every course is passed
     * @throws IllegalStateException if the graph contains a cycle
     */
    static int minimumSemesters(PrerequisiteGraph graph, Set<String> passed) {
        return largestValue(earliest(graph, passed, new HashMap<>()));
    }

    /**
     * Pseudocode "criticalPath" of guide section 2.3: the earliest semester of every course not passed yet,
     * computed in topological order so that the values of its prerequisites are already final.
     *
     * @param via filled with course -> the prerequisite that gave its earliest semester (alphabetical on ties)
     */
    private static Map<String, Integer> earliest(PrerequisiteGraph graph, Set<String> passed,
                                                 Map<String, String> via) {
        Map<String, Integer> earliest = new TreeMap<>();

        for (String course : TopologicalSorter.sort(graph)) {   // throws IllegalStateException on a cycle
            if (passed.contains(course)) {
                continue;
            }
            int semester = 1;
            for (String prerequisite : new TreeSet<>(graph.getPrerequisites(course))) {   // alphabetical order
                if (passed.contains(prerequisite)) {
                    continue;   // already passed: it does not delay the course
                }
                if (earliest.get(prerequisite) + 1 > semester) {
                    semester = earliest.get(prerequisite) + 1;
                    via.put(course, prerequisite);
                }
            }
            earliest.put(course, semester);
        }
        return earliest;
    }

    /** The largest value of the map, 0 for an empty map. */
    private static int largestValue(Map<String, Integer> values) {
        int largest = 0;
        for (int value : values.values()) {
            largest = Math.max(largest, value);
        }
        return largest;
    }
}
