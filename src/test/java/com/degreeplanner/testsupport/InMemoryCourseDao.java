package com.degreeplanner.testsupport;

import com.degreeplanner.domain.Course;
import com.degreeplanner.persistence.CourseDao;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

/**
 * A fake {@link CourseDao} that keeps courses in a map instead of PostgreSQL.
 *
 * <p>It lets {@code PlannerServiceTest} run in milliseconds without a database, and lets a test check what was
 * saved. It must behave like the real DAO (including deleting a course's links), otherwise the service tests prove
 * nothing. Step 9 of the build order.
 *
 * <p>Deleting a course's links needs the link fake: build it with {@code new InMemoryPrerequisiteDao(courseDao)},
 * which connects the two, like the two tables of one database.
 */
public class InMemoryCourseDao implements CourseDao {

    /** The table {@code course}: code -> course. A TreeMap keeps the codes in {@code String.compareTo} order. */
    private final Map<String, Course> courses = new TreeMap<>();

    /** The links to clean up when a course is deleted (ON DELETE CASCADE); null if no link fake was built. */
    private InMemoryPrerequisiteDao links;

    /** Ordered by code, like {@code ORDER BY code} with the "C" collation. */
    @Override
    public List<Course> findAll() {
        return List.copyOf(courses.values());
    }

    @Override
    public Optional<Course> findByCode(String code) {
        return Optional.ofNullable(courses.get(code));
    }

    /** Inserts the course, or replaces the one with the same code (an "upsert", like the real DAO). */
    @Override
    public void save(Course course) {
        courses.put(course.getCode(), course);
    }

    /** Deletes the course and every link that mentions it, on either side. An unknown code has no effect. */
    @Override
    public void delete(String code) {
        if (courses.remove(code) != null && links != null) {
            links.removeEveryLinkOf(code);
        }
    }

    /** Called by the {@link InMemoryPrerequisiteDao} constructor, so that {@link #delete} also deletes links. */
    void cascadeDeletesTo(InMemoryPrerequisiteDao links) {
        this.links = links;
    }
}
