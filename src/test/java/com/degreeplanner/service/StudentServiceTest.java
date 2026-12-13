package com.degreeplanner.service;

import static com.degreeplanner.domain.EnrolmentStatus.FAILED;
import static com.degreeplanner.domain.EnrolmentStatus.IN_PROGRESS;
import static com.degreeplanner.domain.EnrolmentStatus.PASSED;
import static com.degreeplanner.domain.Term.AUTUMN;
import static com.degreeplanner.domain.Term.SPRING;
import static com.degreeplanner.testsupport.TestGraphs.guideCourses;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.degreeplanner.algorithm.DegreeAudit;
import com.degreeplanner.domain.Enrolment;
import com.degreeplanner.domain.Programme;
import com.degreeplanner.domain.Student;
import com.degreeplanner.testsupport.InMemoryCourseDao;
import com.degreeplanner.testsupport.InMemoryEnrolmentDao;
import com.degreeplanner.testsupport.InMemoryProgrammeDao;
import com.degreeplanner.testsupport.InMemoryStudentDao;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Specification of {@link StudentService}, written test-first in step 17. It runs on in-memory fakes of the DAOs,
 * so it needs no database. Every test starts with the guide programme (8 courses) and one student, S1.
 */
class StudentServiceTest {

    private InMemoryEnrolmentDao enrolmentDao;
    private InMemoryStudentDao studentDao;
    private StudentService service;

    @BeforeEach
    void startWithTheGuideProgrammeAndOneStudent() {
        InMemoryCourseDao courseDao = new InMemoryCourseDao();
        InMemoryProgrammeDao programmeDao = new InMemoryProgrammeDao(courseDao);
        studentDao = new InMemoryStudentDao(programmeDao);
        enrolmentDao = new InMemoryEnrolmentDao(studentDao, courseDao);
        service = new StudentService(courseDao, studentDao, programmeDao, enrolmentDao);

        guideCourses().values().forEach(courseDao::save);
        programmeDao.save(new Programme("BSC-GUIDE", "Guide programme", guideCourses().keySet()));
        studentDao.save(new Student("S1", "Sara Amrani", "BSC-GUIDE", 2026, AUTUMN));
    }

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
}
