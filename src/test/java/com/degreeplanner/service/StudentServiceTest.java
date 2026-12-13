package com.degreeplanner.service;

import static com.degreeplanner.domain.EnrolmentStatus.FAILED;
import static com.degreeplanner.domain.EnrolmentStatus.IN_PROGRESS;
import static com.degreeplanner.domain.EnrolmentStatus.PASSED;
import static com.degreeplanner.domain.Term.AUTUMN;
import static com.degreeplanner.domain.Term.SPRING;
import static com.degreeplanner.testsupport.TestGraphs.guideCourses;
import static com.degreeplanner.testsupport.TestGraphs.guideExample;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.degreeplanner.algorithm.DegreeAudit;
import com.degreeplanner.algorithm.Forecast;
import com.degreeplanner.algorithm.PlanViolation;
import com.degreeplanner.algorithm.Semester;
import com.degreeplanner.algorithm.WhatIfResult;
import com.degreeplanner.algorithm.WhatIfScenario;
import com.degreeplanner.domain.CalendarTerm;
import com.degreeplanner.domain.Course;
import com.degreeplanner.domain.Enrolment;
import com.degreeplanner.domain.PrerequisiteGraph;
import com.degreeplanner.domain.Programme;
import com.degreeplanner.domain.Student;
import com.degreeplanner.domain.StudentPlan;
import com.degreeplanner.testsupport.InMemoryCourseDao;
import com.degreeplanner.testsupport.InMemoryEnrolmentDao;
import com.degreeplanner.testsupport.InMemoryPrerequisiteDao;
import com.degreeplanner.testsupport.InMemoryProgrammeDao;
import com.degreeplanner.testsupport.InMemoryStudentDao;

import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Specification of {@link StudentService}, written test-first in steps 17 to 19. It runs on in-memory fakes of the
 * DAOs, so it needs no database. Every test starts with the guide programme (8 courses, with the prerequisites of
 * the guide example) and one student, S1, who started in autumn 2026.
 */
class StudentServiceTest {

    private InMemoryCourseDao courseDao;
    private InMemoryEnrolmentDao enrolmentDao;
    private InMemoryStudentDao studentDao;
    private StudentService service;

    @BeforeEach
    void startWithTheGuideProgrammeAndOneStudent() {
        courseDao = new InMemoryCourseDao();
        InMemoryPrerequisiteDao prerequisiteDao = new InMemoryPrerequisiteDao(courseDao);
        InMemoryProgrammeDao programmeDao = new InMemoryProgrammeDao(courseDao);
        studentDao = new InMemoryStudentDao(programmeDao);
        enrolmentDao = new InMemoryEnrolmentDao(studentDao, courseDao);
        service = new StudentService(new PlannerService(courseDao, prerequisiteDao), studentDao, programmeDao,
                enrolmentDao);

        guideCourses().values().forEach(courseDao::save);
        PrerequisiteGraph guide = guideExample();
        for (String course : guide.getCourses()) {
            for (Set<String> group : guide.getRequirementGroups(course)) {
                prerequisiteDao.addGroup(course, group);
            }
        }
        programmeDao.save(new Programme("BSC-GUIDE", "Guide programme", guideCourses().keySet()));
        studentDao.save(new Student("S1", "Sara Amrani", "BSC-GUIDE", 2026, AUTUMN));
    }

    // ------------------------------------------------------------------ forecast and "what if" (step 18)

    @Test
    void newStudentIsPlannedFromTheirFirstTerm() {
        Forecast forecast = service.forecast("S1", 18);

        assertEquals(new CalendarTerm(2026, AUTUMN), forecast.firstTerm());
        assertEquals(List.of(
                new Semester(1, AUTUMN, List.of("PROG1", "MATH1", "ENG"), 15),
                new Semester(2, SPRING, List.of("PROG2", "DB", "MATH2"), 18),
                new Semester(3, AUTUMN, List.of("ALGO"), 6),
                new Semester(4, SPRING, List.of("PROJ"), 12)),
                forecast.semesters());
        assertEquals(new CalendarTerm(2028, SPRING), forecast.graduation());
    }

    @Test
    void forecastStartsAfterTheLatestAttempt() {
        recordTheExampleAttempts();

        Forecast forecast = service.forecast("S1", 18);

        assertEquals(new CalendarTerm(2027, AUTUMN), forecast.firstTerm());
        assertEquals(new CalendarTerm(2028, SPRING), forecast.graduation());
    }

    @Test
    void whatIfComparesBeforeAndAfter() {
        recordTheExampleAttempts();

        WhatIfResult result = service.whatIf("S1", 18, new WhatIfScenario(Set.of("PROG2"), Set.of()));

        assertEquals(new CalendarTerm(2028, SPRING), result.before().graduation());
        assertEquals(new CalendarTerm(2028, AUTUMN), result.after().graduation());
        assertEquals(1, result.delay());
    }

    @Test
    void whatIfSavesNothing() {
        recordTheExampleAttempts();
        List<Enrolment> attemptsBefore = enrolmentDao.findByStudent("S1");

        service.whatIf("S1", 18, new WhatIfScenario(Set.of("PROG2"), Set.of("DB")));

        assertEquals(attemptsBefore, enrolmentDao.findByStudent("S1"));
        assertEquals(new CalendarTerm(2028, SPRING), service.forecast("S1", 18).graduation());
    }

    @Test
    void forecastOfAnUnknownStudentIsRefused() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> service.forecast("S9", 18));
        assertTrue(e.getMessage().contains("S9"));
    }

    // ------------------------------------------------------------------ plan validation (step 19)

    @Test
    void savedPlanCountsPassedAndInProgressCoursesAsDone() {
        recordTheExampleAttempts();
        StudentPlan plan = new StudentPlan("S1", 18, 2027, AUTUMN, List.of(
                List.of("ALGO", "DB", "MATH2"),
                List.of("PROJ")));

        assertEquals(List.of(), service.validatePlan(plan));
    }

    @Test
    void savedPlanGetsEveryProblemAtOnce() {
        recordTheExampleAttempts();
        StudentPlan plan = new StudentPlan("S1", 18, 2027, AUTUMN, List.of(
                List.of("PROG2", "ALGO", "MATH2"),   // PROG2 is in progress, so already done
                List.of("PROJ")));                   // DB is missing, and PROJ needs it

        assertEquals(List.of("ALREADY_DONE 1 PROG2", "PREREQUISITE 2 PROJ", "NOT_PLANNED 0 DB"),
                service.validatePlan(plan).stream().map(p -> p.rule() + " " + p.semester() + " " + p.course())
                        .toList());
    }

    @Test
    void courseOutsideTheProgrammeIsUnknownInASavedPlan() {
        courseDao.save(new Course("PHYS", "Physics", 6));   // a course of the curriculum, not of the programme
        StudentPlan plan = new StudentPlan("S1", 18, 2026, AUTUMN, List.of(
                List.of("PROG1", "MATH1", "ENG", "PHYS"),
                List.of("PROG2", "DB", "MATH2"),
                List.of("ALGO"),
                List.of("PROJ")));

        assertEquals(List.of(PlanViolation.Rule.UNKNOWN_COURSE),
                service.validatePlan(plan).stream().map(PlanViolation::rule).toList());
    }

    @Test
    void savedPlanOfAnUnknownStudentIsRefused() {
        StudentPlan plan = new StudentPlan("S9", 18, 2026, AUTUMN, List.of());

        IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> service.validatePlan(plan));
        assertTrue(e.getMessage().contains("S9"));
    }

    /** PROG1, MATH1 and ENG passed in autumn 2026; in spring 2027, PROG2 in progress and DB failed. */
    private void recordTheExampleAttempts() {
        enrolmentDao.save(new Enrolment("S1", "PROG1", 2026, AUTUMN, PASSED));
        enrolmentDao.save(new Enrolment("S1", "MATH1", 2026, AUTUMN, PASSED));
        enrolmentDao.save(new Enrolment("S1", "ENG", 2026, AUTUMN, PASSED));
        enrolmentDao.save(new Enrolment("S1", "PROG2", 2027, SPRING, IN_PROGRESS));
        enrolmentDao.save(new Enrolment("S1", "DB", 2027, SPRING, FAILED));
    }

    // ------------------------------------------------------------------ degree audit (step 17)

    @Test
    void auditUsesTheStudentsProgrammeAndAttempts() {
        enrolmentDao.save(new Enrolment("S1", "PROG1", 2026, AUTUMN, PASSED));
        enrolmentDao.save(new Enrolment("S1", "MATH1", 2026, AUTUMN, PASSED));
        enrolmentDao.save(new Enrolment("S1", "ENG", 2026, AUTUMN, PASSED));
        enrolmentDao.save(new Enrolment("S1", "PROG2", 2027, SPRING, IN_PROGRESS));
        enrolmentDao.save(new Enrolment("S1", "DB", 2027, SPRING, FAILED));

        DegreeAudit audit = service.audit("S1");

        assertEquals(List.of("ENG", "MATH1", "PROG1"), audit.completed());
        assertEquals(List.of("PROG2"), audit.inProgress());
        assertEquals(List.of("ALGO", "DB", "MATH2", "PROJ"), audit.missing());
        assertEquals(List.of("DB"), audit.toRetake());
        assertEquals(15, audit.completedCredits());
        assertEquals(51, audit.totalCredits());
    }

    @Test
    void newStudentHasEverythingMissing() {
        DegreeAudit audit = service.audit("S1");

        assertEquals(8, audit.missing().size());
        assertEquals(0, audit.completedCredits());
    }

    @Test
    void attemptsOfOtherStudentsDoNotCount() {
        studentDao.save(new Student("S2", "Youssef Idrissi", "BSC-GUIDE", 2026, AUTUMN));
        enrolmentDao.save(new Enrolment("S2", "PROG1", 2026, AUTUMN, PASSED));

        assertEquals(List.of(), service.audit("S1").completed());
        assertEquals(List.of("PROG1"), service.audit("S2").completed());
    }

    @Test
    void updatedResultChangesTheAudit() {
        enrolmentDao.save(new Enrolment("S1", "PROG2", 2027, SPRING, IN_PROGRESS));
        enrolmentDao.save(new Enrolment("S1", "PROG2", 2027, SPRING, PASSED));   // same attempt, result known

        DegreeAudit audit = service.audit("S1");

        assertEquals(List.of("PROG2"), audit.completed());
        assertEquals(List.of(), audit.inProgress());
    }

    @Test
    void unknownStudentIsRefused() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> service.audit("S9"));
        assertTrue(e.getMessage().contains("S9"));
    }

    // ------------------------------------------------------------------ students and their results

    @Test
    void studentsAreListedByNumber() {
        service.saveStudent(new Student("S0", "Adam Berrada", "BSC-GUIDE", 2027, SPRING));

        assertEquals(List.of("S0", "S1"), service.findAllStudents().stream().map(Student::number).toList());
    }

    @Test
    void recordedResultIsListedAndCountsInTheAudit() {
        Enrolment passed = new Enrolment("S1", "PROG1", 2026, AUTUMN, PASSED);

        service.recordEnrolment(passed);

        assertEquals(List.of(passed), service.enrolmentsOf("S1"));
        assertEquals(List.of("PROG1"), service.audit("S1").completed());
    }
}
