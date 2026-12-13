package com.degreeplanner.service;

import com.degreeplanner.domain.Course;
import com.degreeplanner.domain.Programme;
import com.degreeplanner.persistence.ProgrammeDao;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeSet;

/**
 * The degree programmes and the courses each one requires: what the Programmes screen reads and changes.
 *
 * <p>The courses come from the {@link PlannerService}, so the catalogue is read in one place only. Like the other
 * services, it receives its DAO in the constructor, so the tests use an in-memory fake.
 */
public class ProgrammeService {

    private final ProgrammeDao programmeDao;
    private final PlannerService planner;

    /**
     * @param programmeDao where programmes are stored
     * @param planner      gives the course catalogue
     */
    public ProgrammeService(ProgrammeDao programmeDao, PlannerService planner) {
        this.programmeDao = Objects.requireNonNull(programmeDao, "programmeDao");
        this.planner = Objects.requireNonNull(planner, "planner");
    }

    /** Every programme with its courses, ordered by code. */
    public List<Programme> findAll() {
        return programmeDao.findAll();
    }

    /**
     * Saves a new programme, or replaces the name and the courses of an existing one.
     *
     * @throws IllegalArgumentException if a course is not in the catalogue; nothing is saved
     */
    public void save(Programme programme) {
        Map<String, Course> catalogue = catalogue();
        for (String code : new TreeSet<>(programme.courseCodes())) {
            if (!catalogue.containsKey(code)) {
                throw new IllegalArgumentException("Unknown course in programme " + programme.code() + ": " + code);
            }
        }
        programmeDao.save(programme);
    }

    /** Deletes the programme (not its courses). The database refuses it while students follow the programme. */
    public void delete(String code) {
        programmeDao.delete(code);
    }

    /** The credits a student earns by passing every course of the programme. */
    public int totalCredits(Programme programme) {
        Map<String, Course> catalogue = catalogue();
        int total = 0;
        for (String code : programme.courseCodes()) {
            Course course = catalogue.get(code);
            if (course != null) {
                total += course.getCredits();
            }
        }
        return total;
    }

    private Map<String, Course> catalogue() {
        Map<String, Course> courses = new HashMap<>();
        for (Course course : planner.findAllCourses()) {
            courses.put(course.getCode(), course);
        }
        return courses;
    }
}
