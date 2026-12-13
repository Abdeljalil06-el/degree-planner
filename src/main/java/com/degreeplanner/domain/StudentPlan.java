package com.degreeplanner.domain;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * A plan saved for a student: the courses of each semester, from a first term onwards. Semester {@code n} (from 1)
 * is {@code semesters.get(n - 1)}; its term is {@code Term.ofSemester(n, firstTerm)}. A semester may be empty, when
 * the student waits for a course given in the other term.
 *
 * @param studentNumber         the student
 * @param maxCreditsPerSemester the credit limit the plan was made with; positive
 * @param firstYear             the calendar year of semester 1
 * @param firstTerm             the term of semester 1
 * @param semesters             the course codes of each semester, in order; copied and read-only
 */
public record StudentPlan(String studentNumber, int maxCreditsPerSemester, int firstYear, Term firstTerm,
                          List<List<String>> semesters) {

    public StudentPlan {
        if (studentNumber == null || studentNumber.isBlank()) {
            throw new IllegalArgumentException("a plan needs a student");
        }
        if (maxCreditsPerSemester <= 0) {
            throw new IllegalArgumentException("the credit limit must be positive, but was " + maxCreditsPerSemester);
        }
        Objects.requireNonNull(firstTerm, "firstTerm");
        List<List<String>> copy = new ArrayList<>();
        for (List<String> semester : semesters) {
            copy.add(List.copyOf(semester));
        }
        semesters = List.copyOf(copy);
    }
}
