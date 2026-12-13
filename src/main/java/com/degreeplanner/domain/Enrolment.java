package com.degreeplanner.domain;

import java.util.Objects;

/**
 * One attempt of a student at a course, in one term. A failed course can be taken again: that is another enrolment,
 * in a later term. A course is passed at most once.
 *
 * @param studentNumber the student
 * @param courseCode    the course
 * @param year          the calendar year of the term: autumn 2026 runs from September to December 2026, spring
 *                      2027 from February to June 2027
 * @param term          the term
 * @param status        in progress, passed or failed
 */
public record Enrolment(String studentNumber, String courseCode, int year, Term term, EnrolmentStatus status) {

    public Enrolment {
        if (studentNumber == null || studentNumber.isBlank()) {
            throw new IllegalArgumentException("an enrolment needs a student");
        }
        if (courseCode == null || courseCode.isBlank()) {
            throw new IllegalArgumentException("an enrolment needs a course: " + studentNumber);
        }
        Objects.requireNonNull(term, "term");
        Objects.requireNonNull(status, "status");
    }
}
