package com.degreeplanner.testsupport;

import com.degreeplanner.persistence.DataAccessException;
import com.degreeplanner.persistence.PrerequisiteDao;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * A fake {@link PrerequisiteDao} that keeps the requirement groups in a map instead of PostgreSQL.
 *
 * <p>Used by {@code PlannerServiceTest}, in particular to check that a link refused because of a cycle was never
 * saved. It follows the rules of the real tables: a group naming an unknown course is refused (foreign keys), a
 * course cannot be among its own alternatives (trigger), an identical group is not stored twice, and deleting a
 * course removes it from every group, a group left empty disappearing. Like the real DAO, it does not check for
 * cycles: that is the service's job.
 */
public class InMemoryPrerequisiteDao implements PrerequisiteDao {

    /** The groups: course code -> its groups. A course without requirements is not a key. */
    private final Map<String, Set<Set<String>>> groups = new TreeMap<>();

    /** The table {@code course}, to check that every course of a group exists. */
    private final InMemoryCourseDao courses;

    /**
     * @param courses the course fake of the same "database": groups are checked against it, and deleting a course
     *                there also removes it from the groups here
     */
    public InMemoryPrerequisiteDao(InMemoryCourseDao courses) {
        this.courses = Objects.requireNonNull(courses, "courses");
        courses.cascadeDeletesTo(this);
    }

    /** A copy, so a test cannot change the stored groups by accident. */
    @Override
    public Map<String, Set<Set<String>>> findAllGroups() {
        Map<String, Set<Set<String>>> copy = new TreeMap<>();
        groups.forEach((course, itsGroups) -> copy.put(course, new LinkedHashSet<>(itsGroups)));
        return copy;
    }

    @Override
    public void addGroup(String courseCode, Set<String> alternatives) {
        if (alternatives.isEmpty()) {
            throw new IllegalArgumentException("a requirement group needs at least one course: " + courseCode);
        }
        String what = courseCode + " requires one of " + new TreeSet<>(alternatives);
        Set<String> mentioned = new TreeSet<>(alternatives);
        mentioned.add(courseCode);
        for (String code : mentioned) {
            if (courses.findByCode(code).isEmpty()) {
                throw new DataAccessException("Could not save the requirement: " + what,
                        new IllegalArgumentException("foreign key: unknown course " + code));
            }
        }
        if (alternatives.contains(courseCode)) {
            throw new DataAccessException("Could not save the requirement: " + what,
                    new IllegalArgumentException("trigger: a course cannot be its own prerequisite"));
        }
        groups.computeIfAbsent(courseCode, key -> new LinkedHashSet<>()).add(Set.copyOf(alternatives));
    }

    @Override
    public void removeGroup(String courseCode, Set<String> alternatives) {
        Set<Set<String>> itsGroups = groups.get(courseCode);
        if (itsGroups != null) {
            itsGroups.remove(Set.copyOf(alternatives));
            if (itsGroups.isEmpty()) {
                groups.remove(courseCode);
            }
        }
    }

    /** Every course reachable through the groups, like the recursive query of the real DAO. */
    @Override
    public Set<String> findAllRequirementsOf(String courseCode) {
        Set<String> found = new TreeSet<>();
        Deque<String> toVisit = new ArrayDeque<>();
        toVisit.add(courseCode);
        while (!toVisit.isEmpty()) {
            for (Set<String> group : groups.getOrDefault(toVisit.poll(), Set.of())) {
                for (String alternative : group) {
                    if (found.add(alternative)) {
                        toVisit.add(alternative);
                    }
                }
            }
        }
        return found;
    }

    /**
     * ON DELETE CASCADE and the clean-up trigger: deletes the groups of the course, removes the course from every
     * other group, and deletes a group left without any course.
     */
    void removeEveryLinkOf(String code) {
        groups.remove(code);
        for (Map.Entry<String, Set<Set<String>>> entry : groups.entrySet()) {
            Set<Set<String>> updated = new LinkedHashSet<>();
            for (Set<String> group : entry.getValue()) {
                Set<String> remaining = new TreeSet<>(group);
                remaining.remove(code);
                if (!remaining.isEmpty()) {
                    updated.add(Set.copyOf(remaining));
                }
            }
            entry.setValue(updated);
        }
        groups.values().removeIf(Set::isEmpty);
    }
}
