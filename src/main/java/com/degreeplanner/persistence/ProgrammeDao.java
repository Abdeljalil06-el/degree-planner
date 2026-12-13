package com.degreeplanner.persistence;

import com.degreeplanner.domain.Programme;

import java.util.List;
import java.util.Optional;

/**
 * Reads and writes degree programmes and their courses (tables {@code programme} and {@code programme_course}).
 * Every method throws {@link DataAccessException} when the database cannot be used or refuses the change.
 */
public interface ProgrammeDao {

    /** Every programme with its courses, ordered by code. */
    List<Programme> findAll();

    /** The programme with this code, or an empty Optional if there is none. */
    Optional<Programme> findByCode(String code);

    /**
     * Inserts the programme, or updates its name if the code exists, and replaces its list of courses: all in one
     * transaction. An unknown course is refused and nothing is saved.
     */
    void save(Programme programme);

    /**
     * Deletes the programme and its list of courses (not the courses themselves). Refused while students follow it.
     * Deleting an unknown code has no effect.
     */
    void delete(String code);
}
