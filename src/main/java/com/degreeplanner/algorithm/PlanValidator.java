package com.degreeplanner.algorithm;

import com.degreeplanner.domain.Course;
import com.degreeplanner.domain.PrerequisiteGraph;
import com.degreeplanner.domain.Term;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;

/**
 * Checks a plan against the rules the scheduler follows, for example after the user drags a course to another
 * semester. Step 19 of the build order.
 *
 * <p>Every problem is reported, not only the first one: each rule is checked on its own and adds a
 * {@link PlanViolation} to a list, so the screen can show every mistake at once. An empty list means the plan is
 * valid. The problems come in reading order: semester by semester, in each semester course by course and then the
 * credit total, and at the end the courses that are not planned.
 *
 * <p>The rules are those of {@link SemesterScheduler}: a requirement group needs a course done before the plan or
 * planned in an earlier semester (the same semester is not enough), a course must be given in the term of its
 * semester, and a semester must stay under the credit limit. An empty semester is allowed.
 */
public final class PlanValidator {

    /** Private: every method is static. */
    private PlanValidator() {
    }

    /**
     * Finds every problem in a plan.
     *
     * @param graph                 the prerequisite graph: its courses are the courses to plan, except those done
     * @param courses               course code -> course, giving the credits and offering terms
     * @param maxCreditsPerSemester the credit limit of one semester
     * @param done                  the courses done before the plan starts: they must not be planned again
     * @param first                 the term of semester 1
     * @param semesters             the course codes of each semester, in order; semester {@code n} is
     *                              {@code semesters.get(n - 1)}
     * @return the problems in reading order, read-only; empty if the plan is valid
     * @throws IllegalArgumentException if the limit is not positive, or if a course of the graph has no
     *                                  {@link Course} in {@code courses}
     */
    public static List<PlanViolation> validate(PrerequisiteGraph graph, Map<String, Course> courses,
                                               int maxCreditsPerSemester, Set<String> done, Term first,
                                               List<List<String>> semesters) {
        if (maxCreditsPerSemester <= 0) {
            throw new IllegalArgumentException(
                    "the credit limit must be positive, but was " + maxCreditsPerSemester);
        }
        Objects.requireNonNull(first, "first");

        // Where each course of the graph is planned first, so a requirement can be looked up in one step.
        Map<String, Integer> plannedIn = new HashMap<>();
        for (int number = semesters.size(); number >= 1; number--) {
            for (String course : semesters.get(number - 1)) {
                plannedIn.put(course, number);
            }
        }

        List<PlanViolation> problems = new ArrayList<>();
        Set<String> seen = new TreeSet<>();
        for (int number = 1; number <= semesters.size(); number++) {
            Term term = Term.ofSemester(number, first);
            int credits = 0;
            for (String code : semesters.get(number - 1)) {
                String where = code + " (semester " + number + ")";
                if (!graph.getCourses().contains(code)) {
                    problems.add(new PlanViolation(PlanViolation.Rule.UNKNOWN_COURSE, number, code,
                            where + " is not one of the courses to plan"));
                    continue;   // no credits, no requirements to check
                }
                Course course = courseOf(courses, code);
                credits += course.getCredits();
                if (done.contains(code)) {
                    problems.add(new PlanViolation(PlanViolation.Rule.ALREADY_DONE, number, code,
                            where + " is already done"));
                } else if (!seen.add(code)) {
                    problems.add(new PlanViolation(PlanViolation.Rule.PLANNED_TWICE, number, code,
                            where + " is already planned in semester " + plannedIn.get(code)));
                } else {
                    if (!course.isOfferedIn(term)) {
                        problems.add(new PlanViolation(PlanViolation.Rule.NOT_OFFERED, number, code,
                                where + " is not given in " + term.name().toLowerCase(Locale.ROOT)));
                    }
                    for (Set<String> group : graph.getRequirementGroups(code)) {
                        if (!metBefore(group, number, done, plannedIn)) {
                            String needed = group.size() == 1 ? group.iterator().next() : "one of " + group;
                            problems.add(new PlanViolation(PlanViolation.Rule.PREREQUISITE, number, code,
                                    where + " needs " + needed + " in an earlier semester"));
                        }
                    }
                }
            }
            if (credits > maxCreditsPerSemester) {
                problems.add(new PlanViolation(PlanViolation.Rule.CREDIT_LIMIT, number, "", "Semester " + number
                        + " has " + credits + " credits, more than the limit of " + maxCreditsPerSemester));
            }
        }

        for (String code : new TreeSet<>(graph.getCourses())) {
            if (!done.contains(code) && !plannedIn.containsKey(code)) {
                problems.add(new PlanViolation(PlanViolation.Rule.NOT_PLANNED, 0, code, code + " is not planned"));
            }
        }
        return List.copyOf(problems);
    }

    /** True when a course of the group is done, or planned in a semester before {@code number}. */
    private static boolean metBefore(Set<String> group, int number, Set<String> done,
                                     Map<String, Integer> plannedIn) {
        for (String alternative : group) {
            if (done.contains(alternative) || plannedIn.getOrDefault(alternative, number) < number) {
                return true;
            }
        }
        return false;
    }

    private static Course courseOf(Map<String, Course> courses, String code) {
        Course course = courses.get(code);
        if (course == null) {
            throw new IllegalArgumentException("no Course object, so no credits, for " + code);
        }
        return course;
    }
}
