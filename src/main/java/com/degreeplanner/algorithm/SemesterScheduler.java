package com.degreeplanner.algorithm;

import com.degreeplanner.domain.Course;
import com.degreeplanner.domain.PrerequisiteGraph;

import java.util.List;
import java.util.Map;
import java.util.Set;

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
     * @throws IllegalArgumentException if the limit is not positive, or if one course alone exceeds it
     * @throws IllegalStateException    if the graph contains a cycle
     */
    public static List<Semester> schedule(PrerequisiteGraph graph, Map<String, Course> courses,
                                          int maxCreditsPerSemester, Set<String> passed) {
        throw new UnsupportedOperationException("Not implemented yet (step 6)");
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
     * @throws IllegalArgumentException if the limit is not positive
     * @throws IllegalStateException    if the graph contains a cycle
     */
    public static int lowerBound(PrerequisiteGraph graph, Map<String, Course> courses,
                                 int maxCreditsPerSemester, Set<String> passed) {
        throw new UnsupportedOperationException("Not implemented yet (step 6)");
    }
}
