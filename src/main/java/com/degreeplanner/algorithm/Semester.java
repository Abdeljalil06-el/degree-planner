package com.degreeplanner.algorithm;

import com.degreeplanner.domain.Term;

import java.util.List;

/**
 * One semester of a plan built by {@link SemesterScheduler}.
 *
 * @param number       1 for the first planned semester, 2 for the next one, and so on
 * @param term         the term of this semester (step 14); plans alternate between autumn and spring
 * @param courses      the codes of the courses taken in this semester, in the order they were chosen; empty when
 *                     nothing ready is given in this term and the student has to wait
 * @param totalCredits the sum of the credits of these courses, never above the credit limit
 */
public record Semester(int number, Term term, List<String> courses, int totalCredits) {
}
