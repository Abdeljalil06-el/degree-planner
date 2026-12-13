package com.degreeplanner.persistence;

import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * Reads and writes the requirements of the courses (tables {@code prerequisite_group} and
 * {@code prerequisite_option}).
 *
 * <p>A course needs every one of its requirement groups, and one course of each group is enough: ALGO with the
 * groups {PROG2} and {MATH1, MATH2} needs PROG2, and MATH1 or MATH2. A plain prerequisite ("PROG2 requires PROG1")
 * is a group of one course; {@link #add}, {@link #remove} and {@link #findAll} work with those.
 *
 * <p>This interface does not check for cycles: {@code PlannerService} checks the graph in memory before saving.
 * The database refuses an unknown course (foreign keys) and a course among its own alternatives (a trigger). Every
 * method throws {@link DataAccessException} when the database cannot be used or refuses the change.
 */
public interface PrerequisiteDao {

    /**
     * Every requirement group: course code -> its groups, each group being the set of its alternatives. A course
     * without requirements is not a key.
     */
    Map<String, Set<Set<String>>> findAllGroups();

    /**
     * Records "courseCode requires one of these alternatives", all at once (one transaction). A group with exactly
     * these alternatives already recorded for this course has no effect.
     *
     * @throws IllegalArgumentException if {@code alternatives} is empty
     */
    void addGroup(String courseCode, Set<String> alternatives);

    /** Removes the group of this course whose alternatives are exactly these, if it exists. */
    void removeGroup(String courseCode, Set<String> alternatives);

    /**
     * Every course that appears, directly or indirectly, in the requirements of this course: the courses that may
     * have to be passed before it, all alternatives included. Computed by the database with {@code WITH RECURSIVE}.
     * Sorted in the order of {@code String.compareTo}; empty for a course without requirements or an unknown code.
     */
    Set<String> findAllRequirementsOf(String courseCode);

    /** Stores the plain prerequisite "courseCode requires prerequisiteCode": a group of one course. */
    default void add(String courseCode, String prerequisiteCode) {
        addGroup(courseCode, Set.of(prerequisiteCode));
    }

    /** Removes the plain prerequisite "courseCode requires prerequisiteCode" (its group of one course), if any. */
    default void remove(String courseCode, String prerequisiteCode) {
        removeGroup(courseCode, Set.of(prerequisiteCode));
    }

    /**
     * The arrows of the prerequisite graph: course code -> every course of every one of its groups. A course without
     * requirements is not a key. Sorted maps and sets, so the same data always comes back in the same order.
     */
    default Map<String, Set<String>> findAll() {
        Map<String, Set<String>> arrows = new TreeMap<>();
        findAllGroups().forEach((course, groups) -> {
            Set<String> all = new TreeSet<>();
            groups.forEach(all::addAll);
            arrows.put(course, all);
        });
        return arrows;
    }
}
