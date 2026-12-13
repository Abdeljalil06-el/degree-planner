package com.degreeplanner.persistence;

import com.degreeplanner.domain.Student;

import java.util.List;
import java.util.Optional;

/**
 * Reads and writes students (table {@code student}). Every method throws {@link DataAccessException} when the
 * database cannot be used or refuses the change.
 */
public interface StudentDao {

    /** Every student, ordered by number. */
    List<Student> findAll();

    /** The student with this number, or an empty Optional if there is none. */
    Optional<Student> findByNumber(String number);

    /** Inserts the student, or updates them if the number exists. An unknown programme is refused. */
    void save(Student student);

    /** Deletes the student with their enrolments and plans. Deleting an unknown number has no effect. */
    void delete(String number);
}
