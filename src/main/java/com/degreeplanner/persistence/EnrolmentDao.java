package com.degreeplanner.persistence;

import com.degreeplanner.domain.Enrolment;

import java.util.List;

/**
 * Reads and writes the enrolments of the students (table {@code enrolment}): one row per attempt at a course in one
 * term. Every method throws {@link DataAccessException} when the database cannot be used or refuses the change.
 */
public interface EnrolmentDao {

    /**
     * Every enrolment of the student, in chronological order (by year, spring before autumn in the same year), then
     * by course code.
     */
    List<Enrolment> findByStudent(String studentNumber);

    /**
     * Records the enrolment, or updates the status of the same attempt (same student, course, year and term). An
     * unknown student or course is refused, and so is passing a course a second time.
     */
    void save(Enrolment enrolment);

    /** Deletes this attempt (same student, course, year and term), if it exists. */
    void delete(Enrolment enrolment);
}
