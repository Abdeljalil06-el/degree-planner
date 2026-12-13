package com.degreeplanner.persistence;

import com.degreeplanner.domain.StudentPlan;

import java.util.Optional;

/**
 * Reads and writes the plans saved for the students (tables {@code plan} and {@code plan_course}). A student can
 * have several saved plans, for example before and after a "what if"; each has an id given by the database. Every
 * method throws {@link DataAccessException} when the database cannot be used or refuses the change.
 */
public interface PlanDao {

    /**
     * Saves a new plan, with all its semesters, in one transaction. An unknown student or course is refused and
     * nothing is saved.
     *
     * @return the id of the new plan
     */
    int save(StudentPlan plan);

    /** The plan with this id, or an empty Optional if there is none. */
    Optional<StudentPlan> findById(int id);

    /** The plan saved most recently for this student, or an empty Optional if there is none. */
    Optional<StudentPlan> findLatest(String studentNumber);

    /** Deletes the plan with this id, if it exists. */
    void delete(int id);
}
