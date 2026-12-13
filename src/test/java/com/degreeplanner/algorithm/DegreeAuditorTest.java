package com.degreeplanner.algorithm;

import static com.degreeplanner.domain.EnrolmentStatus.FAILED;
import static com.degreeplanner.domain.EnrolmentStatus.IN_PROGRESS;
import static com.degreeplanner.domain.EnrolmentStatus.PASSED;
import static com.degreeplanner.domain.Term.AUTUMN;
import static com.degreeplanner.domain.Term.SPRING;
import static com.degreeplanner.testsupport.TestGraphs.guideCourses;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.degreeplanner.domain.Course;
import com.degreeplanner.domain.Enrolment;
import com.degreeplanner.domain.EnrolmentStatus;
import com.degreeplanner.domain.Programme;
import com.degreeplanner.domain.Term;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

/**
 * Specification of {@link DegreeAuditor}, written test-first in step 17: given the attempts of a student, the
 * expected lists of completed, in-progress and missing courses.
 *
 * <p>The programme is the guide example: 8 courses, 51 credits. The example student passed PROG1, MATH1 and ENG in
 * autumn 2026; in spring 2027 they are taking PROG2 and failed DB.
 */
class DegreeAuditorTest {

    private static final Programme GUIDE = new Programme("BSC-GUIDE", "Guide programme", guideCourses().keySet());

    private static final double SAME = 1e-9;

    @Test
    void exampleStudentIsAuditedCourseByCourse() {
        DegreeAudit audit = DegreeAuditor.audit(GUIDE, guideCourses(), exampleAttempts());

        assertEquals("BSC-GUIDE", audit.programmeCode());
        assertEquals(List.of("ENG", "MATH1", "PROG1"), audit.completed());
        assertEquals(List.of("PROG2"), audit.inProgress());
        assertEquals(List.of("ALGO", "DB", "MATH2", "PROJ"), audit.missing());
        assertEquals(List.of("DB"), audit.toRetake());
    }

    @Test
    void creditsGiveTheProgressBars() {
        DegreeAudit audit = DegreeAuditor.audit(GUIDE, guideCourses(), exampleAttempts());

        assertEquals(15, audit.completedCredits());    // PROG1 6 + MATH1 6 + ENG 3
        assertEquals(6, audit.inProgressCredits());    // PROG2
        assertEquals(51, audit.totalCredits());
        assertEquals(15.0 / 51, audit.completedShare(), SAME);
        assertEquals(6.0 / 51, audit.inProgressShare(), SAME);
        assertFalse(audit.isComplete());
    }

    @Test
    void nothingTakenMeansEverythingMissing() {
        DegreeAudit audit = DegreeAuditor.audit(GUIDE, guideCourses(), List.of());

        assertEquals(List.of(), audit.completed());
        assertEquals(List.of(), audit.inProgress());
        assertEquals(List.of("ALGO", "DB", "ENG", "MATH1", "MATH2", "PROG1", "PROG2", "PROJ"), audit.missing());
        assertEquals(List.of(), audit.toRetake());
        assertEquals(0.0, audit.completedShare(), SAME);
        assertFalse(audit.isComplete());
    }

    @Test
    void everythingPassedIsComplete() {
        List<Enrolment> attempts = new ArrayList<>();
        for (String code : GUIDE.courseCodes()) {
            attempts.add(attempt(code, 2026, AUTUMN, PASSED));
        }

        DegreeAudit audit = DegreeAuditor.audit(GUIDE, guideCourses(), attempts);

        assertTrue(audit.isComplete());
        assertEquals(51, audit.completedCredits());
        assertEquals(1.0, audit.completedShare(), SAME);
        assertEquals(List.of(), audit.missing());
    }

    @Test
    void failedThenRetakenIsInProgress() {
        DegreeAudit audit = DegreeAuditor.audit(GUIDE, guideCourses(), List.of(
                attempt("DB", 2027, SPRING, FAILED),
                attempt("DB", 2027, AUTUMN, IN_PROGRESS)));

        assertEquals(List.of("DB"), audit.inProgress());
        assertEquals(List.of(), audit.toRetake());
    }

    @Test
    void failedThenPassedIsCompleted() {
        DegreeAudit audit = DegreeAuditor.audit(GUIDE, guideCourses(), List.of(
                attempt("DB", 2027, SPRING, FAILED),
                attempt("DB", 2027, AUTUMN, PASSED)));

        assertEquals(List.of("DB"), audit.completed());
        assertEquals(List.of(), audit.toRetake());
    }

    @Test
    void latestAttemptDecidesEvenWhenGivenOutOfOrder() {
        // An old "in progress" that was never updated, then a failure: the failure is more recent.
        DegreeAudit audit = DegreeAuditor.audit(GUIDE, guideCourses(), List.of(
                attempt("DB", 2027, SPRING, FAILED),
                attempt("DB", 2026, AUTUMN, IN_PROGRESS)));

        assertEquals(List.of(), audit.inProgress());
        assertEquals(List.of("DB"), audit.toRetake());
    }

    @Test
    void springComesBeforeAutumnOfTheSameYear() {
        // Spring 2027 runs from February to June, autumn 2027 from September: the autumn attempt is the latest.
        DegreeAudit audit = DegreeAuditor.audit(GUIDE, guideCourses(), List.of(
                attempt("DB", 2027, AUTUMN, FAILED),
                attempt("DB", 2027, SPRING, IN_PROGRESS)));

        assertEquals(List.of("DB"), audit.toRetake());
        assertEquals(List.of(), audit.inProgress());
    }

    @Test
    void coursesOutsideTheProgrammeAreIgnored() {
        // PHYS is not in the programme, and has no Course object here: it is simply not counted.
        DegreeAudit audit = DegreeAuditor.audit(GUIDE, guideCourses(), List.of(
                attempt("PHYS", 2026, AUTUMN, PASSED)));

        assertEquals(List.of(), audit.completed());
        assertEquals(0, audit.completedCredits());
        assertEquals(8, audit.missing().size());
    }

    @Test
    void emptyProgrammeIsComplete() {
        DegreeAudit audit = DegreeAuditor.audit(new Programme("EMPTY", "No courses", Set.of()), Map.of(), List.of());

        assertTrue(audit.isComplete());
        assertEquals(1.0, audit.completedShare(), SAME);
        assertEquals(0.0, audit.inProgressShare(), SAME);
    }

    @Test
    void refusesAttemptsOfSeveralStudents() {
        List<Enrolment> attempts = new ArrayList<>(exampleAttempts());
        attempts.add(new Enrolment("S2", "ALGO", 2027, SPRING, PASSED));

        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> DegreeAuditor.audit(GUIDE, guideCourses(), attempts));
        assertTrue(e.getMessage().contains("S2"));
    }

    @Test
    void refusesProgrammeCourseWithoutCourseObject() {
        Map<String, Course> courses = guideCourses();
        courses.remove("DB");

        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> DegreeAuditor.audit(GUIDE, courses, exampleAttempts()));
        assertTrue(e.getMessage().contains("DB"));
    }

    @Test
    void auditListsAreReadOnly() {
        DegreeAudit audit = DegreeAuditor.audit(GUIDE, guideCourses(), exampleAttempts());

        assertThrows(UnsupportedOperationException.class, () -> audit.missing().add("PHYS"));
        assertThrows(UnsupportedOperationException.class, () -> audit.completed().clear());
    }

    /** PROG1, MATH1 and ENG passed in autumn 2026; in spring 2027, PROG2 in progress and DB failed. */
    private static List<Enrolment> exampleAttempts() {
        return List.of(
                attempt("ENG", 2026, AUTUMN, PASSED),
                attempt("MATH1", 2026, AUTUMN, PASSED),
                attempt("PROG1", 2026, AUTUMN, PASSED),
                attempt("DB", 2027, SPRING, FAILED),
                attempt("PROG2", 2027, SPRING, IN_PROGRESS));
    }

    private static Enrolment attempt(String course, int year, Term term, EnrolmentStatus status) {
        return new Enrolment("S1", course, year, term, status);
    }
}
