package com.degreeplanner.testsupport;

import com.degreeplanner.persistence.DataAccessException;
import com.degreeplanner.persistence.PrerequisiteDao;

import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * A fake {@link PrerequisiteDao} that keeps links in a map instead of PostgreSQL.
 *
 * <p>Used by {@code PlannerServiceTest}, in particular to check that a link refused because of a cycle was never
 * saved. Step 9 of the build order.
 *
 * <p>Like the real table {@code prerequisite}, it refuses a link to an unknown course (foreign keys) and a course
 * that requires itself (CHECK constraint), and it does not check for cycles: that is the service's job.
 */
public class InMemoryPrerequisiteDao implements PrerequisiteDao {

    /** The table {@code prerequisite}: course code -> its prerequisites. A course without links is not a key. */
    private final Map<String, Set<String>> links = new TreeMap<>();

    /** The table {@code course}, to check that both courses of a link exist. */
    private final InMemoryCourseDao courses;

    /**
     * @param courses the course fake of the same "database": links are checked against it, and deleting a course
     *                there also deletes its links here
     */
    public InMemoryPrerequisiteDao(InMemoryCourseDao courses) {
        this.courses = Objects.requireNonNull(courses, "courses");
        courses.cascadeDeletesTo(this);
    }

    /** A copy, so a test cannot change the stored links by accident. */
    @Override
    public Map<String, Set<String>> findAll() {
        Map<String, Set<String>> copy = new TreeMap<>();
        links.forEach((course, prerequisites) -> copy.put(course, new TreeSet<>(prerequisites)));
        return copy;
    }

    /** Adding a link that already exists has no effect; an unknown course or a self-loop is refused. */
    @Override
    public void add(String courseCode, String prerequisiteCode) {
        String link = courseCode + " requires " + prerequisiteCode;
        for (String code : new String[] {courseCode, prerequisiteCode}) {
            if (courses.findByCode(code).isEmpty()) {
                throw new DataAccessException("Could not save the link: " + link,
                        new IllegalArgumentException("foreign key: unknown course " + code));
            }
        }
        if (courseCode.equals(prerequisiteCode)) {
            throw new DataAccessException("Could not save the link: " + link,
                    new IllegalArgumentException("check: a course cannot require itself"));
        }
        links.computeIfAbsent(courseCode, key -> new TreeSet<>()).add(prerequisiteCode);
    }

    /** Removing a link that does not exist has no effect. */
    @Override
    public void remove(String courseCode, String prerequisiteCode) {
        Set<String> prerequisites = links.get(courseCode);
        if (prerequisites != null) {
            prerequisites.remove(prerequisiteCode);
            if (prerequisites.isEmpty()) {
                links.remove(courseCode);
            }
        }
    }

    /** ON DELETE CASCADE: removes every link that mentions the course, as the course or as the prerequisite. */
    void removeEveryLinkOf(String code) {
        links.remove(code);
        links.values().forEach(prerequisites -> prerequisites.remove(code));
        links.values().removeIf(Set::isEmpty);
    }
}
