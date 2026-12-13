package com.degreeplanner.service;

import com.degreeplanner.algorithm.DegreeAudit;
import com.degreeplanner.algorithm.DegreeAuditor;
import com.degreeplanner.algorithm.Forecast;
import com.degreeplanner.algorithm.GraduationForecaster;
import com.degreeplanner.algorithm.PlanValidator;
import com.degreeplanner.algorithm.PlanViolation;
import com.degreeplanner.algorithm.WhatIfResult;
import com.degreeplanner.algorithm.WhatIfScenario;
import com.degreeplanner.domain.CalendarTerm;
import com.degreeplanner.domain.Course;
import com.degreeplanner.domain.Enrolment;
import com.degreeplanner.domain.Programme;
import com.degreeplanner.domain.Student;
import com.degreeplanner.domain.StudentPlan;
import com.degreeplanner.persistence.EnrolmentDao;
import com.degreeplanner.persistence.ProgrammeDao;
import com.degreeplanner.persistence.StudentDao;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * Everything about one student: the degree audit (step 17), the plan until graduation and the "what if" mode
 * (step 18), and the validation of a saved plan (step 19).
 *
 * <p>Like {@link PlannerService}, it reads through objects passed to the constructor (dependency injection), so
 * the tests can use in-memory fakes instead of PostgreSQL. The courses and the prerequisite graph come from the
 * {@link PlannerService}, so they are loaded in one place only. It keeps no copy of the data and saves nothing.
 */
public class StudentService {

    private final PlannerService planner;
    private final StudentDao studentDao;
    private final ProgrammeDao programmeDao;
    private final EnrolmentDao enrolmentDao;

    /**
     * @param planner      gives the courses and the prerequisite graph
     * @param studentDao   where students are stored
     * @param programmeDao where programmes and their courses are stored
     * @param enrolmentDao where the students' attempts are stored
     */
    public StudentService(PlannerService planner, StudentDao studentDao, ProgrammeDao programmeDao,
                          EnrolmentDao enrolmentDao) {
        this.planner = planner;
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
        StudentRecord record = load(studentNumber);
        return DegreeAuditor.audit(record.programme(), coursesByCode(), record.attempts());
    }

    /**
     * The plan of a student until graduation, from the term after their latest attempt.
     *
     * @throws IllegalArgumentException if no student has this number, or if the plan cannot be made (see
     *                                  {@link GraduationForecaster#forecast})
     */
    public Forecast forecast(String studentNumber, int maxCreditsPerSemester) {
        StudentRecord record = load(studentNumber);
        return GraduationForecaster.forecast(record.programme(), planner.loadGraph(), coursesByCode(),
                record.attempts(), maxCreditsPerSemester, record.firstPlannedTerm());
    }

    /**
     * The plan of a student as it is and if the scenario happens, side by side. Nothing is saved.
     *
     * @throws IllegalArgumentException if no student has this number, or if the scenario does not fit the student
     *                                  (see {@link GraduationForecaster#whatIf})
     */
    public WhatIfResult whatIf(String studentNumber, int maxCreditsPerSemester, WhatIfScenario scenario) {
        StudentRecord record = load(studentNumber);
        return GraduationForecaster.whatIf(record.programme(), planner.loadGraph(), coursesByCode(),
                record.attempts(), maxCreditsPerSemester, record.firstPlannedTerm(), scenario);
    }

    /**
     * Every problem of a plan of a student, for example one changed by dragging courses. The courses to plan are
     * those of the student's programme; passed courses and courses in progress count as done. Nothing is saved.
     *
     * @return the problems in reading order; empty if the plan is valid
     * @throws IllegalArgumentException if no student has the plan's student number, or if a course of the programme
     *                                  requires courses outside of it
     */
    public List<PlanViolation> validatePlan(StudentPlan plan) {
        StudentRecord record = load(plan.studentNumber());
        Map<String, Course> courses = coursesByCode();
        DegreeAudit audit = DegreeAuditor.audit(record.programme(), courses, record.attempts());
        Set<String> done = new TreeSet<>(audit.completed());
        done.addAll(audit.inProgress());
        return PlanValidator.validate(planner.loadGraph().restrictedTo(record.programme().courseCodes()), courses,
                plan.maxCreditsPerSemester(), done, plan.firstTerm(), plan.semesters());
    }

    /** Every student, ordered by number. */
    public List<Student> findAllStudents() {
        return studentDao.findAll();
    }

    /** Saves a new student, or updates one with the same number. The database refuses an unknown programme. */
    public void saveStudent(Student student) {
        studentDao.save(student);
    }

    /** Every attempt of the student, in chronological order. */
    public List<Enrolment> enrolmentsOf(String studentNumber) {
        return enrolmentDao.findByStudent(studentNumber);
    }

    /**
     * Records a result: a new attempt, or the new status of the same attempt (same course, year and term). The
     * database refuses a course passed a second time.
     */
    public void recordEnrolment(Enrolment enrolment) {
        enrolmentDao.save(enrolment);
    }

    /** What is stored about one student. */
    private record StudentRecord(Student student, Programme programme, List<Enrolment> attempts) {

        CalendarTerm firstPlannedTerm() {
            return GraduationForecaster.firstPlannedTerm(student, attempts);
        }
    }

    private StudentRecord load(String studentNumber) {
        Student student = studentDao.findByNumber(studentNumber)
                .orElseThrow(() -> new IllegalArgumentException("unknown student: " + studentNumber));
        Programme programme = programmeDao.findByCode(student.programmeCode())
                .orElseThrow(() -> new IllegalStateException(   // the foreign key prevents this
                        "the programme " + student.programmeCode() + " of student " + studentNumber + " is missing"));
        return new StudentRecord(student, programme, enrolmentDao.findByStudent(studentNumber));
    }

    private Map<String, Course> coursesByCode() {
        Map<String, Course> courses = new HashMap<>();
        for (Course course : planner.findAllCourses()) {
            courses.put(course.getCode(), course);
        }
        return courses;
    }
}
