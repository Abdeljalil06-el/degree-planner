package com.degreeplanner.ui;

import com.degreeplanner.algorithm.Semester;
import com.degreeplanner.domain.Term;
import com.degreeplanner.service.DegreePlan;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * A plan the user changes by dragging courses on the Plan screen: the course codes of each semester, in order.
 *
 * <p>It only moves courses; whether the result follows the rules (prerequisites, credit limit, terms) is the job of
 * {@code PlanValidator}, called after every move. Empty semesters at the end disappear, but an empty semester in the
 * middle stays: a student may wait one term for a course given only in the other one. No JavaFX here: it is
 * unit-tested without a window ({@code EditablePlanTest}).
 */
public final class EditablePlan {

    private final List<List<String>> semesters = new ArrayList<>();
    private final Map<String, Integer> credits;
    private final Term firstTerm;

    /**
     * @param semesters the course codes of each semester, from semester 1; copied
     * @param credits   course code -> credits, for the totals
     * @param firstTerm the term of semester 1; the terms then alternate
     */
    public EditablePlan(List<List<String>> semesters, Map<String, Integer> credits, Term firstTerm) {
        semesters.forEach(semester -> this.semesters.add(new ArrayList<>(semester)));
        this.credits = Map.copyOf(credits);
        this.firstTerm = Objects.requireNonNull(firstTerm, "firstTerm");
    }

    /** The semesters of a plan made by the scheduler. */
    public static EditablePlan of(DegreePlan plan, Map<String, Integer> credits, Term firstTerm) {
        return new EditablePlan(plan.semesters().stream().map(Semester::courses).toList(), credits, firstTerm);
    }

    /** The course codes of each semester, from semester 1; a copy. */
    public List<List<String>> semesters() {
        return semesters.stream().map(List::copyOf).toList();
    }

    public int semesterCount() {
        return semesters.size();
    }

    /** The credits of semester {@code number}, from 1. */
    public int creditsOf(int number) {
        return semesters.get(number - 1).stream().mapToInt(code -> credits.getOrDefault(code, 0)).sum();
    }

    /** The term of semester {@code number}, from 1. */
    public Term termOf(int number) {
        return Term.ofSemester(number, firstTerm);
    }

    /**
     * Moves a course to the end of another semester; {@code semesterCount() + 1} opens a new semester. Dropping a
     * course on its own semester changes nothing.
     *
     * @throws IllegalArgumentException if the course is not in the plan, or the semester does not exist
     */
    public void move(String course, int toSemester) {
        if (toSemester < 1 || toSemester > semesters.size() + 1) {
            throw new IllegalArgumentException("no semester " + toSemester + " in a plan of " + semesters.size());
        }
        int from = semesterOf(course);
        if (from == toSemester) {
            return;
        }
        semesters.get(from - 1).remove(course);
        if (toSemester == semesters.size() + 1) {
            semesters.add(new ArrayList<>());
        }
        semesters.get(toSemester - 1).add(course);
        while (!semesters.isEmpty() && semesters.get(semesters.size() - 1).isEmpty()) {
            semesters.remove(semesters.size() - 1);
        }
    }

    /** The plan as the scheduler's type, for the CSV export. */
    public DegreePlan toDegreePlan(List<String> criticalPath, int lowerBound) {
        List<Semester> result = new ArrayList<>();
        for (int number = 1; number <= semesters.size(); number++) {
            result.add(new Semester(number, termOf(number), List.copyOf(semesters.get(number - 1)), creditsOf(number)));
        }
        return new DegreePlan(result, criticalPath, lowerBound);
    }

    private int semesterOf(String course) {
        for (int number = 1; number <= semesters.size(); number++) {
            if (semesters.get(number - 1).contains(course)) {
                return number;
            }
        }
        throw new IllegalArgumentException("course not in the plan: " + course);
    }
}
