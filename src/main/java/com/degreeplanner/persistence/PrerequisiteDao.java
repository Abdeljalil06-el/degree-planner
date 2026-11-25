package com.degreeplanner.persistence;

import java.util.Map;
import java.util.Set;

/**
 * Reads and writes prerequisite links (table {@code prerequisite}). One row is one arrow of the graph:
 * (course_code, prerequisite_code) = (PROG2, PROG1) means "PROG2 requires PROG1".
 *
 * <p>This interface does not check for cycles: the database cannot (a cycle spans several rows), so
 * {@code PlannerService} checks the graph in memory before calling {@link #add}. Every method throws
 * {@link DataAccessException} when the database cannot be used. Step 8 of the build order.
 */
public interface PrerequisiteDao {

    /** Every link: course code -> the codes of its prerequisites. */
    Map<String, Set<String>> findAll();

    /** Stores "courseCode requires prerequisiteCode". */
    void add(String courseCode, String prerequisiteCode);

    /** Removes the link "courseCode requires prerequisiteCode", if it exists. */
    void remove(String courseCode, String prerequisiteCode);
}
