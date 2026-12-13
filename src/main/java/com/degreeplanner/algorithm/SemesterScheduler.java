package com.degreeplanner.algorithm;

import com.degreeplanner.domain.Course;
import com.degreeplanner.domain.PrerequisiteGraph;
import com.degreeplanner.domain.Term;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;

/**
 * Builds a semester plan under a credit limit, with greedy list scheduling.
 *
 * <p>Semester after semester, a remaining course is available when each of its requirement groups has a course
 * passed in an earlier semester (for a plain prerequisite: that prerequisite) and when the course is given in the
 * term of the semester. Available courses are taken by decreasing tail ({@link CriticalPathCalculator#tails}),
 * then alphabetically, as long as they fit under the limit. The set of passed courses is updated only once a
 * semester is complete, so a course and its prerequisite are never in the same semester. When nothing ready is
 * given in a term, the semester stays empty: the student waits for the next term.
 *
 * <p>Finding the shortest plan is NP-hard (it contains bin packing), so this is a heuristic, and
 * {@link #lowerBound} gives the number of semesters no plan can beat. Explained in docs/guide.pdf, section 2.4.
 * Step 6 of the build order; "one of" groups and offering terms added in step 14.
 */
public final class SemesterScheduler {

    /** Private: every method is static. */
    private SemesterScheduler() {
    }

    /** Same as {@link #schedule(PrerequisiteGraph, Map, int, Set, Term)}, starting in autumn. */
    public static List<Semester> schedule(PrerequisiteGraph graph, Map<String, Course> courses,
                                          int maxCreditsPerSemester, Set<String> passed) {
        return schedule(graph, courses, maxCreditsPerSemester, passed, Term.AUTUMN);
    }

    /** Same as {@link #schedule(PrerequisiteGraph, Map, int, Set, Term, Map)}, with no course held back. */
    public static List<Semester> schedule(PrerequisiteGraph graph, Map<String, Course> courses,
                                          int maxCreditsPerSemester, Set<String> passed, Term first) {
        return schedule(graph, courses, maxCreditsPerSemester, passed, first, Map.of());
    }

    /**
     * Plans every course that has not been passed yet.
     *
     * @param graph                 the prerequisite graph
     * @param courses               course code -> course, giving the credits and offering terms of every course
     * @param maxCreditsPerSemester the credit limit of one semester
     * @param passed                the codes of the courses already passed; they are not planned again
     * @param first                 the term of semester 1
     * @param notBefore             course code -> the first semester it may be planned in, for a course held back
     *                              by the "what if" mode (step 18); a course not in the map may start in semester 1
     * @return the planned semesters, numbered from 1; empty if every course is already passed
     * @throws IllegalArgumentException if the limit is not positive, if a course to plan has no {@link Course}
     *                                  in {@code courses}, if one course to plan alone exceeds the limit, or if a
     *                                  "not before" semester is below 1
     * @throws IllegalStateException    if the graph contains a cycle
     */
    public static List<Semester> schedule(PrerequisiteGraph graph, Map<String, Course> courses,
                                          int maxCreditsPerSemester, Set<String> passed, Term first,
                                          Map<String, Integer> notBefore) {
        requirePositive(maxCreditsPerSemester);
        Objects.requireNonNull(first, "first");
        notBefore.forEach((course, semester) -> {
            if (semester < 1) {
                throw new IllegalArgumentException("semesters are numbered from 1, but " + course
                        + " is held back until semester " + semester);
            }
        });
        Map<String, Integer> tail = CriticalPathCalculator.tails(graph);   // throws IllegalStateException on a cycle

        Set<String> done = new HashSet<>(passed);                 // passed before the semester being planned
        Set<String> remaining = new TreeSet<>(graph.getCourses());
        remaining.removeAll(passed);

        // Every course to plan must fit into an empty semester, otherwise the loop below would never end.
        // Courses already passed are not planned again, so their credits do not matter.
        for (String course : remaining) {
            int credits = courseOf(courses, course).getCredits();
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
        boolean previousWasEmpty = false;   // empty, and not because a course was held back
        while (!remaining.isEmpty()) {
            int number = plan.size() + 1;
            Term term = Term.ofSemester(number, first);

            // (1) available: every requirement group met in an earlier semester, given in this term, not held back
            List<String> available = new ArrayList<>();
            boolean someoneHeldBack = false;
            for (String course : remaining) {
                if (notBefore.getOrDefault(course, 1) > number) {
                    someoneHeldBack = true;
                } else if (requirementsMet(graph, course, done) && courseOf(courses, course).isOfferedIn(term)) {
                    available.add(course);
                }
            }
            available.sort(mostCriticalFirst);

            // (2) fill the semester greedily; a course that does not fit waits, a smaller one may still fit
            List<String> taken = new ArrayList<>();
            int used = 0;
            for (String course : available) {
                int credits = courseOf(courses, course).getCredits();
                if (used + credits <= maxCreditsPerSemester) {
                    taken.add(course);
                    used += credits;
                }
            }
            if (taken.isEmpty() && someoneHeldBack) {
                // Waiting for a course held back: allowed as often as needed, the "not before" semester comes.
                previousWasEmpty = false;
            } else if (taken.isEmpty()) {
                // Allowed once: what is ready is not given in this term. Every course is given at least once a
                // year and fits under the limit, so the next semester always takes something; guards against
                // looping forever.
                if (previousWasEmpty) {
                    throw new IllegalStateException("no course can be taken in semesters " + (number - 1)
                            + " and " + number);
                }
                previousWasEmpty = true;
            } else {
                previousWasEmpty = false;
            }

            // (3) only now are the courses of this semester passed: their dependents wait for the next semester
            plan.add(new Semester(number, term, List.copyOf(taken), used));
            done.addAll(taken);
            remaining.removeAll(taken);
        }
        return plan;
    }

    /** Same as {@link #lowerBound(PrerequisiteGraph, Map, int, Set, Term)}, starting in autumn. */
    public static int lowerBound(PrerequisiteGraph graph, Map<String, Course> courses,
                                 int maxCreditsPerSemester, Set<String> passed) {
        return lowerBound(graph, courses, maxCreditsPerSemester, passed, Term.AUTUMN);
    }

    /**
     * The number of semesters no plan can go below, for the courses not passed yet: the larger of the critical
     * path length (counting the semesters lost waiting for a term that gives a course) and the remaining credits
     * divided by the limit, rounded up. The Plan screen shows it next to the plan, so the user can see how close
     * the heuristic is.
     *
     * @param graph                 the prerequisite graph
     * @param courses               course code -> course, giving the credits and offering terms of every course
     * @param maxCreditsPerSemester the credit limit of one semester
     * @param passed                the codes of the courses already passed
     * @param first                 the term of semester 1
     * @return the lower bound on the number of semesters
     * @throws IllegalArgumentException if the limit is not positive, or if a course to plan has no {@link Course}
     * @throws IllegalStateException    if the graph contains a cycle
     */
    public static int lowerBound(PrerequisiteGraph graph, Map<String, Course> courses,
                                 int maxCreditsPerSemester, Set<String> passed, Term first) {
        requirePositive(maxCreditsPerSemester);
        Objects.requireNonNull(first, "first");
        int longestChain = CriticalPathCalculator.minimumSemesters(graph, passed, courses, first);

        int remainingCredits = 0;
        for (String course : graph.getCourses()) {
            if (!passed.contains(course)) {
                remainingCredits += courseOf(courses, course).getCredits();
            }
        }
        // Integer division rounded up: (a + b - 1) / b. For example 51 credits at 15 per semester gives 4.
        int byCredits = (remainingCredits + maxCreditsPerSemester - 1) / maxCreditsPerSemester;

        return Math.max(longestChain, byCredits);
    }

    /** True when each requirement group of the course has at least one course in {@code done}. */
    private static boolean requirementsMet(PrerequisiteGraph graph, String course, Set<String> done) {
        for (Set<String> group : graph.getRequirementGroups(course)) {
            if (Collections.disjoint(group, done)) {
                return false;
            }
        }
        return true;
    }

    private static void requirePositive(int maxCreditsPerSemester) {
        if (maxCreditsPerSemester <= 0) {
            throw new IllegalArgumentException(
                    "the credit limit must be positive, but was " + maxCreditsPerSemester);
        }
    }

    private static Course courseOf(Map<String, Course> courses, String code) {
        Course course = courses.get(code);
        if (course == null) {
            throw new IllegalArgumentException("no Course object, so no credits, for " + code);
        }
        return course;
    }
}
