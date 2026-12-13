package com.degreeplanner.domain;

/** Where a student stands with one attempt at a course. */
public enum EnrolmentStatus {
    /** Taken this term; the result is not known yet. */
    IN_PROGRESS,
    /** Passed: the course counts towards the degree and is never planned again. */
    PASSED,
    /** Failed: the course has to be taken again. */
    FAILED
}
