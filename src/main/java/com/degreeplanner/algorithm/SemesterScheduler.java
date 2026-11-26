package com.degreeplanner.algorithm;

import com.degreeplanner.domain.Course;
import com.degreeplanner.domain.PrerequisiteGraph;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * Builds a semester plan under a credit limit, with greedy list scheduling.
 *
 * <p>Semester after semester, a remaining course is available when all of its prerequisites were passed in an
 * earlier semester. Available courses are taken by decreasing tail ({@link CriticalPathCalculator#tails}), then
 * alphabetically, as long as they fit under the limit. The set of passed courses is updated only once a semester
 * is complete, so a course and its prerequisite are never in the same semester.
 *
 * <p>Finding the shortest plan is NP-hard (it contains bin packing), so this is a heuristic, and
 * {@link #lowerBound} gives the number of semesters no plan can beat. Explained in docs/guide.pdf, section 2.4.
 * Step 6 of the build order.
 */
public final class SemesterScheduler {

    /** Private: every method is static. */
    private SemesterScheduler() {
    }

    /**
     * Plans every course that has not been passed yet.
     *
     * @param graph                 the prerequisite graph
     * @param courses               course code -> course, giving the credits of every course of the graph
     * @param maxCreditsPerSemester the credit limit of one semester
     * @param passed                the codes of the courses already passed; they are not planned again
     * @return the planned semesters, numbered from 1; empty if every course is already passed
     * @throws IllegalArgumentException if the limit is not positive, if a course to plan has no {@link Course}
     *                                  in {@code courses}, or if one course to plan alone exceeds the limit
     * @throws IllegalStateException    if the graph contains a cycle
     */
    public static List<Semester> schedule(PrerequisiteGraph graph, Map<String, Course> courses,
                                          int maxCreditsPerSemester, Set<String> passed) {
        requirePositive(maxCreditsPerSemester);
        Map<String, Integer> tail = CriticalPathCalculator.tails(graph);   // throws IllegalStateException on a cycle

        Set<String> done = new HashSet<>(passed);                 // passed before the semester being planned
        Set<String> remaining = new TreeSet<>(graph.getCourses());
        remaining.removeAll(passed);

        // Every course to plan must fit into an empty semester, otherwise the loop below would never end.
        // Courses already passed are not planned again, so their credits do not matter.
        for (String course : remaining) {
            int credits = creditsOf(courses, course);
            if (credits > maxCreditsPerSemester) {
                throw new IllegalArgumentException(course + " has " + credits + " credits, more than the limit of "
                        + maxCreditsPerSemester + " per semester: it could never be planned");
            }
        }

        // The most critical course first: the longest chain still ahead of it (largest tail), then by code.
        Comparator<String> mostCriticalFirst = Comparator.comparing((String course) -> tail.get(course))
                .reversed()
                .thenComparing(Comparator.naturalOrder());

        List<Semester> plan = new ArrayList<>();
        while (!remaining.isEmpty()) {
            // (1) available: every prerequisite was passed in an earlier semester
            List<String> available = new ArrayList<>();
            for (String course : remaining) {
                if (done.containsAll(graph.getPrerequisites(course))) {
                    available.add(course);
                }
            }
            available.sort(mostCriticalFirst);

            // (2) fill the semester greedily; a course that does not fit waits, a smaller one may still fit
            List<String> taken = new ArrayList<>();
            int used = 0;
            for (String course : available) {
                int credits = creditsOf(courses, course);
                if (used + credits <= maxCreditsPerSemester) {
                    taken.add(course);
                    used += credits;
                }
            }
            if (taken.isEmpty()) {
                // Cannot happen after the checks above (no cycle, every course fits); guards against looping forever.
                throw new IllegalStateException("no course can be taken in semester " + (plan.size() + 1));
            }

            // (3) only now are the courses of this semester passed: their dependents wait for the next semester
            plan.add(new Semester(plan.size() + 1, List.copyOf(taken), used));
            done.addAll(taken);
            remaining.removeAll(taken);
        }
        return plan;
    }

    /**
     * The number of semesters no plan can go below, for the courses not passed yet: the larger of the critical
     * path length and the remaining credits divided by the limit, rounded up. The Plan screen shows it next to
     * the plan, so the user can see how close the heuristic is.
     *
     * @param graph                 the prerequisite graph
     * @param courses               course code -> course, giving the credits of every course of the graph
     * @param maxCreditsPerSemester the credit limit of one semester
     * @param passed                the codes of the courses already passed
     * @return the lower bound on the number of semesters
     * @throws IllegalArgumentException if the limit is not positive, or if a course to plan has no {@link Course}
     * @throws IllegalStateException    if the graph contains a cycle
     */
    public static int lowerBound(PrerequisiteGraph graph, Map<String, Course> courses,
                                 int maxCreditsPerSemester, Set<String> passed) {
        requirePositive(maxCreditsPerSemester);
        int longestChain = CriticalPathCalculator.minimumSemesters(graph, passed);

        int remainingCredits = 0;
        for (String course : graph.getCourses()) {
            if (!passed.contains(course)) {
                remainingCredits += creditsOf(courses, course);
            }
        }
        // Integer division rounded up: (a + b - 1) / b. For example 51 credits at 15 per semester gives 4.
        int byCredits = (remainingCredits + maxCreditsPerSemester - 1) / maxCreditsPerSemester;

        return Math.max(longestChain, byCredits);
    }

    private static void requirePositive(int maxCreditsPerSemester) {
        if (maxCreditsPerSemester <= 0) {
            throw new IllegalArgumentException(
                    "the credit limit must be positive, but was " + maxCreditsPerSemester);
        }
    }

    private static int creditsOf(Map<String, Course> courses, String code) {
        Course course = courses.get(code);
        if (course == null) {
            throw new IllegalArgumentException("no Course object, so no credits, for " + code);
        }
        return course.getCredits();
    }
}
