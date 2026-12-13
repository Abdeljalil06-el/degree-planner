package com.degreeplanner.service;

import com.degreeplanner.algorithm.DegreeAudit;
import com.degreeplanner.algorithm.DegreeAuditor;
import com.degreeplanner.domain.Course;
import com.degreeplanner.domain.Programme;
import com.degreeplanner.domain.Student;
import com.degreeplanner.persistence.CourseDao;
import com.degreeplanner.persistence.EnrolmentDao;
import com.degreeplanner.persistence.ProgrammeDao;
import com.degreeplanner.persistence.StudentDao;

import java.util.HashMap;
import java.util.Map;

/**
 * Everything about one student: the degree audit (step 17), later the "what if" mode (step 18) and plan
 * validation (step 19).
 *
 * <p>Like {@link PlannerService}, it reads through the DAOs, which are passed to the constructor (dependency
 * injection), so the tests can use in-memory fakes instead of PostgreSQL. It keeps no copy of the data.
 */
public class StudentService {

    private final CourseDao courseDao;
    private final StudentDao studentDao;
    private final ProgrammeDao programmeDao;
    private final EnrolmentDao enrolmentDao;

    /**
     * @param courseDao    where courses are stored
     * @param studentDao   where students are stored
     * @param programmeDao where programmes and their courses are stored
     * @param enrolmentDao where the students' attempts are stored
     */
    public StudentService(CourseDao courseDao, StudentDao studentDao, ProgrammeDao programmeDao,
                          EnrolmentDao enrolmentDao) {
        this.courseDao = courseDao;
        this.studentDao = studentDao;
        this.programmeDao = programmeDao;
        this.enrolmentDao = enrolmentDao;
    }

    /**
     * The degree audit of a student: the completed, in-progress and missing courses of their programme.
     *
     * @throws IllegalArgumentException if no student has this number
     */
    public DegreeAudit audit(String studentNumber) {
        Student student = studentDao.findByNumber(studentNumber)
                .orElseThrow(() -> new IllegalArgumentException("unknown student: " + studentNumber));
        Programme programme = programmeDao.findByCode(student.programmeCode())
                .orElseThrow(() -> new IllegalStateException(   // the foreign key prevents this
                        "the programme " + student.programmeCode() + " of student " + studentNumber + " is missing"));
        Map<String, Course> courses = new HashMap<>();
        for (Course course : courseDao.findAll()) {
            courses.put(course.getCode(), course);
        }
        return DegreeAuditor.audit(programme, courses, enrolmentDao.findByStudent(studentNumber));
    }
}
