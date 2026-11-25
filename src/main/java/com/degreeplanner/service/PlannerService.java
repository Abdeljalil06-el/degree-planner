package com.degreeplanner.service;

import com.degreeplanner.domain.Course;
import com.degreeplanner.domain.PrerequisiteGraph;
import com.degreeplanner.persistence.CourseDao;
import com.degreeplanner.persistence.PrerequisiteDao;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The only class that uses both the database (through the DAOs) and the algorithms. Every screen goes through it.
 *
 * <p>Its most important rule: a prerequisite is saved only if it does not close a cycle. {@link #addPrerequisite}
 * loads the current graph, adds the new link in memory, runs {@code CycleDetector}, and calls the DAO only if no
 * cycle appears (docs/guide.pdf, section 3.5). The DAOs are passed to the constructor (dependency injection), so
 * the tests can use in-memory fakes instead of PostgreSQL. Step 9 of the build order.
 */
public class PlannerService {

    private final CourseDao courseDao;
    private final PrerequisiteDao prerequisiteDao;

    /**
     * @param courseDao       where courses are stored
     * @param prerequisiteDao where prerequisite links are stored
     */
    public PlannerService(CourseDao courseDao, PrerequisiteDao prerequisiteDao) {
        this.courseDao = courseDao;
        this.prerequisiteDao = prerequisiteDao;
    }

    // ------------------------------------------------------------------ courses (FR1)

    /** Every course, ordered by code. */
    public List<Course> findAllCourses() {
        throw new UnsupportedOperationException("Not implemented yet (step 9)");
    }

    /** Saves a new course, or updates the name and credits of an existing one. */
    public void saveCourse(Course course) {
        throw new UnsupportedOperationException("Not implemented yet (step 9)");
    }

    /** Deletes a course together with every prerequisite link that mentions it. */
    public void deleteCourse(String code) {
        throw new UnsupportedOperationException("Not implemented yet (step 9)");
    }

    // ------------------------------------------------------------------ prerequisites (FR2, FR3)

    /** The current curriculum as a graph, built from what the DAOs return. */
    public PrerequisiteGraph loadGraph() {
        throw new UnsupportedOperationException("Not implemented yet (step 9)");
    }

    /**
     * Records "course requires prerequisite", provided the curriculum stays free of cycles.
     *
     * @throws IllegalArgumentException if a course is unknown, or if the course would require itself
     * @throws CycleDetectedException   if the link would close a cycle; nothing is saved
     */
    public void addPrerequisite(String course, String prerequisite) {
        throw new UnsupportedOperationException("Not implemented yet (step 9)");
    }

    /** Removes the link "course requires prerequisite". Removing a link can never create a cycle. */
    public void removePrerequisite(String course, String prerequisite) {
        throw new UnsupportedOperationException("Not implemented yet (step 9)");
    }

    // ------------------------------------------------------------------ analysis (FR4, FR5, FR6)

    /** An order in which all the courses can be taken ({@code TopologicalSorter}). */
    public List<String> courseOrder() {
        throw new UnsupportedOperationException("Not implemented yet (step 9)");
    }

    /** The critical path of the curriculum; its length is the minimum number of semesters. */
    public List<String> criticalPath() {
        throw new UnsupportedOperationException("Not implemented yet (step 9)");
    }

    /** Course code -> slack: how many semesters each course can be postponed without delaying graduation. */
    public Map<String, Integer> slack() {
        throw new UnsupportedOperationException("Not implemented yet (step 9)");
    }

    /**
     * A semester plan for the courses not passed yet, with the critical path and the lower bound.
     *
     * @param maxCreditsPerSemester the credit limit of one semester
     * @param passed                the codes of the courses already passed
     * @throws IllegalArgumentException if the limit is not positive, or if one course alone exceeds it
     */
    public DegreePlan planDegree(int maxCreditsPerSemester, Set<String> passed) {
        throw new UnsupportedOperationException("Not implemented yet (step 9)");
    }
}
