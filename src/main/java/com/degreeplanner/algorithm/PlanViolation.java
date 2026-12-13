package com.degreeplanner.algorithm;

import java.util.Objects;

/**
 * One problem found in a plan by {@link PlanValidator}: which rule is broken, where, and a message for the screen.
 * Step 19 of the build order.
 *
 * @param rule     the rule that is broken
 * @param semester the semester of the problem, numbered from 1; 0 for a course that is not planned at all
 * @param course   the course of the problem; empty when the problem is the whole semester (the credit limit)
 * @param message  the problem in words, for example "ALGO (semester 2) needs PROG2 in an earlier semester"
 */
public record PlanViolation(Rule rule, int semester, String course, String message) {

    /** The rules a plan must follow. */
    public enum Rule {
        /** The course is not one of the courses to plan. */
        UNKNOWN_COURSE,
        /** The course is already passed (or, for a student, in progress). */
        ALREADY_DONE,
        /** The course is already planned in an earlier place. */
        PLANNED_TWICE,
        /** The course is not given in the term of its semester. */
        NOT_OFFERED,
        /** A requirement group of the course has no course done or planned in an earlier semester. */
        PREREQUISITE,
        /** The semester has more credits than the limit. */
        CREDIT_LIMIT,
        /** A course still to do is in no semester. */
        NOT_PLANNED
    }

    public PlanViolation {
        Objects.requireNonNull(rule, "rule");
        Objects.requireNonNull(course, "course");
        Objects.requireNonNull(message, "message");
    }
}
