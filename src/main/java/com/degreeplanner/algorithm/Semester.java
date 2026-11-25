package com.degreeplanner.algorithm;

import java.util.List;

/**
 * One semester of a plan built by {@link SemesterScheduler}.
 *
 * @param number       1 for the first planned semester, 2 for the next one, and so on
 * @param courses      the codes of the courses taken in this semester, in the order they were chosen
 * @param totalCredits the sum of the credits of these courses, never above the credit limit
 */
public record Semester(int number, List<String> courses, int totalCredits) {
}
