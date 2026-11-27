package com.degreeplanner.persistence;

import com.degreeplanner.domain.Course;

import java.util.List;
import java.util.Optional;

/**
 * Reads and writes courses (table {@code course}).
 *
 * <p>The service depends on this interface only, never on JDBC, so a test can give it an in-memory fake instead
 * of the database (DAO pattern, docs/guide.pdf section 3.4). Every method throws {@link DataAccessException} when
 * the database cannot be used. Step 8 of the build order.
 */
public interface CourseDao {

    /** Every course, ordered by code in the order of {@code String.compareTo} (specifications, section 6). */
    List<Course> findAll();

    /** The course with this code, or an empty Optional if there is none. */
    Optional<Course> findByCode(String code);

    /** Inserts the course, or updates its name and credits if a course with this code already exists. */
    void save(Course course);

    /**
     * Deletes the course and, through ON DELETE CASCADE, every prerequisite link that mentions it, on either side.
     * Deleting an unknown code has no effect.
     */
    void delete(String code);
}
