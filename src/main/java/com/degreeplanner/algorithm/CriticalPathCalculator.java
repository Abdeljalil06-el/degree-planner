package com.degreeplanner.algorithm;

import com.degreeplanner.domain.Course;
import com.degreeplanner.domain.PrerequisiteGraph;
import com.degreeplanner.domain.Term;

import java.util.ArrayList;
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
 * <p>"One of" groups (step 14): a course waits for the slowest of its groups, but in each group only for the
 * fastest alternative: earliest = 1 + max over the groups of (min over the alternatives). That fastest alternative
 * is the one the group "waits for"; the critical path, the tails and the slack follow only those links, so the
 * slack can never be negative.
 *
 * <p>Time O(V log V + E). Explained in docs/guide.pdf, section 2.3. Step 5 of the build order.
 */
public final class CriticalPathCalculator {

    /** The result of the forward pass over the courses not passed yet. */
    private record Forward(List<String> order, Map<String, Integer> earliest, Map<String, String> via,
                           Map<String, Set<String>> waitsFor) {
    }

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
        return forward(graph, Set.of(), null, null).earliest();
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
        Forward forward = forward(graph, Set.of(), null, null);

        // course -> the courses that wait for it (the links of the forward pass, reversed)
        Map<String, List<String>> unlocks = new HashMap<>();
        forward.waitsFor().forEach((course, prerequisites) -> {
            for (String prerequisite : prerequisites) {
                unlocks.computeIfAbsent(prerequisite, key -> new ArrayList<>()).add(course);
            }
        });

        // Reverse topological order: every course this one unlocks already has its final tail.
        Map<String, Integer> tail = new TreeMap<>();
        List<String> order = forward.order();
        for (int i = order.size() - 1; i >= 0; i--) {
            String course = order.get(i);
            int longestAfter = 0;
            for (String next : unlocks.getOrDefault(course, List.of())) {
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
        Forward forward = forward(graph, Set.of(), null, null);
        Map<String, Integer> earliest = forward.earliest();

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
        for (String course = last; course != null; course = forward.via().get(course)) {
            path.addFirst(course);
        }
        return path;
    }

    /**
     * The minimum number of semesters still needed for the courses not passed yet, with unlimited credits, when
     * every course can only be taken in a term in which it is given. A passed prerequisite no longer delays
     * anything. No plan can be shorter: {@link SemesterScheduler#lowerBound} uses it.
     *
     * @param graph   the prerequisite graph
     * @param passed  the codes of the courses already passed
     * @param courses course code -> course, giving the terms in which each course still to plan is given
     * @param first   the term of semester 1
     * @return the minimum number of semesters still needed, 0 if every course is passed
     * @throws IllegalArgumentException if a course to plan has no {@link Course} in {@code courses}
     * @throws IllegalStateException    if the graph contains a cycle
     */
    static int minimumSemesters(PrerequisiteGraph graph, Set<String> passed, Map<String, Course> courses, Term first) {
        return largestValue(forward(graph, passed, courses, first).earliest());
    }

    /**
     * Pseudocode "criticalPath" of guide section 2.3, with "one of" groups and, if {@code courses} is given,
     * offering terms: the earliest semester of every course not passed yet, computed in topological order so that
     * the values of its prerequisites are already final.
     *
     * @param courses null to ignore offering terms; otherwise a course is moved to the next semester whose term
     *                gives it
     * @param first   the term of semester 1; used only with {@code courses}
     */
    private static Forward forward(PrerequisiteGraph graph, Set<String> passed, Map<String, Course> courses,
                                   Term first) {
        List<String> order = TopologicalSorter.sort(graph);   // throws IllegalStateException on a cycle
        Map<String, Integer> earliest = new TreeMap<>();
        Map<String, String> via = new HashMap<>();
        Map<String, Set<String>> waitsFor = new HashMap<>();

        for (String course : order) {
            if (passed.contains(course)) {
                continue;
            }
            // In each group, the fastest alternative (alphabetical on ties); a passed one satisfies the group.
            Set<String> chosen = new TreeSet<>();
            for (Set<String> group : graph.getRequirementGroups(course)) {
                String fastest = null;
                boolean alreadyPassed = false;
                for (String alternative : group) {   // sorted alphabetically by getRequirementGroups
                    if (passed.contains(alternative)) {
                        alreadyPassed = true;
                        break;
                    }
                    if (fastest == null || earliest.get(alternative) < earliest.get(fastest)) {
                        fastest = alternative;
                    }
                }
                if (!alreadyPassed) {
                    chosen.add(fastest);
                }
            }
            // The course waits for the slowest of the chosen ones.
            int semester = 1;
            for (String prerequisite : chosen) {   // alphabetical order
                if (earliest.get(prerequisite) + 1 > semester) {
                    semester = earliest.get(prerequisite) + 1;
                    via.put(course, prerequisite);
                }
            }
            if (courses != null) {
                semester = firstSemesterGiving(courses, course, semester, first);
            }
            earliest.put(course, semester);
            waitsFor.put(course, chosen);
        }
        return new Forward(order, earliest, via, waitsFor);
    }

    /** The first semester from {@code semester} on whose term gives the course: at most one semester later. */
    private static int firstSemesterGiving(Map<String, Course> courses, String code, int semester, Term first) {
        Course course = courses.get(code);
        if (course == null) {
            throw new IllegalArgumentException("no Course object, so no offering terms, for " + code);
        }
        while (!course.isOfferedIn(Term.ofSemester(semester, first))) {
            semester++;
        }
        return semester;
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
