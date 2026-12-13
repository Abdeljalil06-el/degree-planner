package com.degreeplanner.service;

import com.degreeplanner.algorithm.CriticalPathCalculator;
import com.degreeplanner.algorithm.CycleDetector;
import com.degreeplanner.algorithm.PlanValidator;
import com.degreeplanner.algorithm.PlanViolation;
import com.degreeplanner.algorithm.Semester;
import com.degreeplanner.algorithm.SemesterScheduler;
import com.degreeplanner.algorithm.TopologicalSorter;
import com.degreeplanner.domain.Course;
import com.degreeplanner.domain.PrerequisiteGraph;
import com.degreeplanner.domain.Term;
import com.degreeplanner.persistence.CourseDao;
import com.degreeplanner.persistence.PrerequisiteDao;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * The only class that uses both the database (through the DAOs) and the algorithms. Every screen goes through it.
 *
 * <p>Its most important rule: a prerequisite is saved only if it does not close a cycle. {@link #addPrerequisite}
 * loads the current graph, adds the new link in memory, runs {@code CycleDetector}, and calls the DAO only if no
 * cycle appears (docs/guide.pdf, section 3.5). The DAOs are passed to the constructor (dependency injection), so
 * the tests can use in-memory fakes instead of PostgreSQL. Step 9 of the build order.
 *
 * <p>The service keeps no copy of the data: every method reads the current state through the DAOs, so what it
 * returns always matches what is stored. Errors of the DAOs ({@code DataAccessException}) pass through unchanged.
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
        return courseDao.findAll();
    }

    /** Saves a new course, or updates the name and credits of an existing one. */
    public void saveCourse(Course course) {
        courseDao.save(course);
    }

    /** Deletes a course together with every prerequisite link that mentions it. */
    public void deleteCourse(String code) {
        courseDao.delete(code);   // the links go with it: ON DELETE CASCADE
    }

    // ------------------------------------------------------------------ prerequisites (FR2, FR3)

    /**
     * The current curriculum as a graph, built from what the DAOs return. Every stored requirement group becomes a
     * "one of" group of the graph; a group of one course is a plain prerequisite.
     */
    public PrerequisiteGraph loadGraph() {
        PrerequisiteGraph graph = new PrerequisiteGraph();
        for (Course course : courseDao.findAll()) {
            graph.addCourse(course.getCode());
        }
        for (Map.Entry<String, Set<Set<String>>> entry : prerequisiteDao.findAllGroups().entrySet()) {
            for (Set<String> group : entry.getValue()) {
                graph.addOneOf(entry.getKey(), group);
            }
        }
        return graph;
    }

    /**
     * Records "course requires prerequisite", provided the curriculum stays free of cycles.
     *
     * @throws IllegalArgumentException if a course is unknown, or if the course would require itself
     * @throws CycleDetectedException   if the link would close a cycle; nothing is saved
     */
    public void addPrerequisite(String course, String prerequisite) {
        // 1. Load the curriculum as it is stored now.
        PrerequisiteGraph graph = loadGraph();

        // 2. Try the new link on this copy only. PrerequisiteGraph refuses an unknown course or a self-loop.
        graph.addPrerequisite(course, prerequisite);

        // 3. A cycle in the copy means the link is refused, and the database was never touched.
        Optional<List<String>> cycle = CycleDetector.findCycle(graph);
        if (cycle.isPresent()) {
            throw new CycleDetectedException(cycle.get());
        }

        // 4. No cycle: save the link.
        prerequisiteDao.add(course, prerequisite);
    }

    /** Removes the link "course requires prerequisite". Removing a link can never create a cycle. */
    public void removePrerequisite(String course, String prerequisite) {
        prerequisiteDao.remove(course, prerequisite);
    }

    /**
     * Records "course requires one of these alternatives", provided the curriculum stays free of cycles. One
     * alternative is a plain prerequisite. Same checks as {@link #addPrerequisite}: every alternative counts as an
     * arrow, so a cycle through any of them is refused.
     *
     * @throws IllegalArgumentException if a course is unknown, if there is no alternative, or if the course would
     *                                  require itself
     * @throws CycleDetectedException   if the requirement would close a cycle; nothing is saved
     */
    public void addRequirement(String course, Set<String> alternatives) {
        PrerequisiteGraph graph = loadGraph();
        graph.addOneOf(course, alternatives);
        Optional<List<String>> cycle = CycleDetector.findCycle(graph);
        if (cycle.isPresent()) {
            throw new CycleDetectedException(cycle.get());
        }
        prerequisiteDao.addGroup(course, alternatives);
    }

    /** Removes the requirement of the course with exactly these alternatives. It can never create a cycle. */
    public void removeRequirement(String course, Set<String> alternatives) {
        prerequisiteDao.removeGroup(course, alternatives);
    }

    // ------------------------------------------------------------------ analysis (FR4, FR5, FR6)

    /** An order in which all the courses can be taken ({@code TopologicalSorter}). */
    public List<String> courseOrder() {
        return TopologicalSorter.sort(loadGraph());
    }

    /**
     * Course code -> the earliest semester it can be taken in, without a credit limit (from 1). The Map screen draws
     * one column per semester.
     */
    public Map<String, Integer> earliestSemesters() {
        return CriticalPathCalculator.earliestSemesters(loadGraph());
    }

    /** The critical path of the curriculum; its length is the minimum number of semesters. */
    public List<String> criticalPath() {
        return CriticalPathCalculator.criticalPath(loadGraph());
    }

    /** Course code -> slack: how many semesters each course can be postponed without delaying graduation. */
    public Map<String, Integer> slack() {
        return CriticalPathCalculator.slack(loadGraph());
    }

    /**
     * A semester plan for the courses not passed yet, with the critical path and the lower bound.
     *
     * <p>The critical path is the one of the whole curriculum, as in the guide; the UI highlights the critical
     * courses that appear in the plan.
     *
     * @param maxCreditsPerSemester the credit limit of one semester
     * @param passed                the codes of the courses already passed
     * @throws IllegalArgumentException if the limit is not positive, or if one course alone exceeds it
     */
    public DegreePlan planDegree(int maxCreditsPerSemester, Set<String> passed) {
        return planDegree(maxCreditsPerSemester, passed, Term.AUTUMN);
    }

    /**
     * Same as {@link #planDegree(int, Set)}, with the term of the first semester chosen by the student (step 14).
     *
     * @param first the term of semester 1; the plan then alternates between autumn and spring
     */
    public DegreePlan planDegree(int maxCreditsPerSemester, Set<String> passed, Term first) {
        // One graph for all three results, so the plan, the path and the bound describe the same curriculum.
        PrerequisiteGraph graph = loadGraph();
        Map<String, Course> courses = coursesByCode();

        List<Semester> semesters = SemesterScheduler.schedule(graph, courses, maxCreditsPerSemester, passed, first);
        List<String> criticalPath = CriticalPathCalculator.criticalPath(graph);
        int lowerBound = SemesterScheduler.lowerBound(graph, courses, maxCreditsPerSemester, passed, first);
        return new DegreePlan(semesters, criticalPath, lowerBound);
    }

    /**
     * Every problem of a plan of the whole curriculum, for example one the user changed by dragging courses
     * (step 19). Nothing is saved.
     *
     * @param maxCreditsPerSemester the credit limit of one semester
     * @param passed                the codes of the courses already passed
     * @param first                 the term of semester 1
     * @param semesters             the course codes of each semester, in order
     * @return the problems in reading order; empty if the plan is valid
     * @throws IllegalArgumentException if the limit is not positive
     */
    public List<PlanViolation> validatePlan(int maxCreditsPerSemester, Set<String> passed, Term first,
                                            List<List<String>> semesters) {
        return PlanValidator.validate(loadGraph(), coursesByCode(), maxCreditsPerSemester, passed, first, semesters);
    }

    private Map<String, Course> coursesByCode() {
        Map<String, Course> courses = new HashMap<>();
        for (Course course : courseDao.findAll()) {
            courses.put(course.getCode(), course);
        }
        return courses;
    }
}
