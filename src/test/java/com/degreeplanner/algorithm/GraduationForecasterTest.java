package com.degreeplanner.algorithm;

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

import com.degreeplanner.domain.CalendarTerm;
import com.degreeplanner.domain.Enrolment;
import com.degreeplanner.domain.EnrolmentStatus;
import com.degreeplanner.domain.Programme;
import com.degreeplanner.domain.Student;
import com.degreeplanner.domain.Term;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

/**
 * Specification of {@link GraduationForecaster}, the "what if" mode, written test-first in step 18.
 *
 * <p>Same student as in the audit tests: PROG1, MATH1 and ENG passed in autumn 2026; in spring 2027, PROG2 in
 * progress and DB failed. Their plan starts in autumn 2027, at 18 credits per semester. Before any "what if":
 * [ALGO, DB, MATH2] in autumn 2027, [PROJ] in spring 2028, so they graduate in spring 2028.
 */
class GraduationForecasterTest {

    private static final Programme GUIDE = new Programme("BSC-GUIDE", "Guide programme", guideCourses().keySet());
    private static final CalendarTerm AUTUMN_2026 = new CalendarTerm(2026, AUTUMN);
    private static final CalendarTerm SPRING_2027 = new CalendarTerm(2027, SPRING);
    private static final CalendarTerm AUTUMN_2027 = new CalendarTerm(2027, AUTUMN);
    private static final CalendarTerm SPRING_2028 = new CalendarTerm(2028, SPRING);
    private static final CalendarTerm AUTUMN_2028 = new CalendarTerm(2028, AUTUMN);
    private static final CalendarTerm SPRING_2029 = new CalendarTerm(2029, SPRING);

    // ------------------------------------------------------------------ the plan from today

    @Test
    void forecastPlansWhatIsLeftFromTheFirstTerm() {
        Forecast forecast = forecastOf(exampleAttempts());

        assertEquals(AUTUMN_2027, forecast.firstTerm());
        assertEquals(List.of(
                new Semester(1, AUTUMN, List.of("ALGO", "DB", "MATH2"), 18),
                new Semester(2, SPRING, List.of("PROJ"), 12)),
                forecast.semesters());
        assertEquals(SPRING_2028, forecast.graduation());
    }

    @Test
    void everyCourseHasTheTermItIsCompletedIn() {
        Forecast forecast = forecastOf(exampleAttempts());

        assertEquals(AUTUMN_2026, forecast.completedIn().get("PROG1"));   // passed
        assertEquals(SPRING_2027, forecast.completedIn().get("PROG2"));   // in progress, assumed passed
        assertEquals(AUTUMN_2027, forecast.completedIn().get("DB"));      // failed, planned again
        assertEquals(SPRING_2028, forecast.completedIn().get("PROJ"));    // planned
        assertEquals(GUIDE.courseCodes(), forecast.completedIn().keySet());
    }

    @Test
    void courseIsCompletedInTheTermOfItsLatestAttemptThatIsNotFailed() {
        List<Enrolment> attempts = new ArrayList<>(exampleAttempts());
        attempts.add(attempt("DB", 2027, AUTUMN, PASSED));           // failed in spring 2027, then passed
        attempts.add(attempt("MATH2", 2026, AUTUMN, IN_PROGRESS));   // an old attempt never updated...
        attempts.add(attempt("MATH2", 2027, SPRING, PASSED));        // ...then passed
        attempts.add(attempt("ENG", 2026, SPRING, IN_PROGRESS));     // older than its pass in autumn 2026

        Forecast forecast = GraduationForecaster.forecast(GUIDE, guideExample(), guideCourses(), attempts, 18,
                SPRING_2028);

        assertEquals(AUTUMN_2027, forecast.completedIn().get("DB"));
        assertEquals(SPRING_2027, forecast.completedIn().get("MATH2"));
        assertEquals(AUTUMN_2026, forecast.completedIn().get("ENG"));
    }

    @Test
    void nothingLeftToPlanGraduatesWithTheLastAttempt() {
        List<Enrolment> attempts = new ArrayList<>();
        for (String code : GUIDE.courseCodes()) {
            attempts.add(attempt(code, 2026, AUTUMN, PASSED));
        }
        attempts.add(attempt("PHYS", 2027, AUTUMN, PASSED));   // outside the programme: does not count
        attempts.set(0, attempt("ALGO", 2027, SPRING, IN_PROGRESS));

        Forecast forecast = forecastOf(attempts);

        assertEquals(List.of(), forecast.semesters());
        assertEquals(SPRING_2027, forecast.graduation());
    }

    @Test
    void onlyTheProgrammeIsPlanned() {
        Programme small = new Programme("SMALL", "Small programme", Set.of("ENG", "MATH1", "MATH2"));

        Forecast forecast = GraduationForecaster.forecast(small, guideExample(), guideCourses(), List.of(), 18,
                AUTUMN_2026);

        assertEquals(List.of(
                new Semester(1, AUTUMN, List.of("MATH1", "ENG"), 9),
                new Semester(2, SPRING, List.of("MATH2"), 6)),
                forecast.semesters());
        assertEquals(SPRING_2027, forecast.graduation());
    }

    @Test
    void requirementOutsideTheProgrammeIsRefused() {
        Programme withoutProg1 = new Programme("BAD", "No PROG1", Set.of("PROG2", "ENG"));

        IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> GraduationForecaster
                .forecast(withoutProg1, guideExample(), guideCourses(), List.of(), 18, AUTUMN_2026));
        assertTrue(e.getMessage().contains("PROG2") && e.getMessage().contains("PROG1"), e.getMessage());
    }

    @Test
    void emptyProgrammeHasNoGraduationDate() {
        Programme empty = new Programme("EMPTY", "No courses", Set.of());

        assertThrows(IllegalArgumentException.class, () -> GraduationForecaster
                .forecast(empty, guideExample(), guideCourses(), List.of(), 18, AUTUMN_2026));
    }

    // ------------------------------------------------------------------ the first term of the plan

    @Test
    void planStartsTheTermAfterTheLatestAttempt() {
        Student student = new Student("S1", "Sara Amrani", "BSC-GUIDE", 2026, AUTUMN);
        List<Enrolment> outOfOrder = List.of(
                attempt("PROG2", 2027, SPRING, IN_PROGRESS),
                attempt("PROG1", 2026, AUTUMN, PASSED));

        assertEquals(AUTUMN_2027, GraduationForecaster.firstPlannedTerm(student, outOfOrder));
    }

    @Test
    void newStudentStartsWithTheirFirstTerm() {
        Student student = new Student("S1", "Sara Amrani", "BSC-GUIDE", 2027, SPRING);

        assertEquals(SPRING_2027, GraduationForecaster.firstPlannedTerm(student, List.of()));
    }

    // ------------------------------------------------------------------ what if

    @Test
    void failingACourseInProgressDelaysGraduation() {
        WhatIfResult result = whatIf(new WhatIfScenario(Set.of("PROG2"), Set.of()));

        assertEquals(List.of(
                new Semester(1, AUTUMN, List.of("PROG2", "DB", "MATH2"), 18),
                new Semester(2, SPRING, List.of("ALGO"), 6),
                new Semester(3, AUTUMN, List.of("PROJ"), 12)),
                result.after().semesters());
        assertEquals(SPRING_2028, result.before().graduation());
        assertEquals(AUTUMN_2028, result.after().graduation());
        assertEquals(1, result.delay());
        assertEquals(List.of(
                new WhatIfResult.Move("ALGO", AUTUMN_2027, SPRING_2028),
                new WhatIfResult.Move("PROG2", SPRING_2027, AUTUMN_2027),
                new WhatIfResult.Move("PROJ", SPRING_2028, AUTUMN_2028)),
                result.movedCourses());
    }

    @Test
    void postponingACourseMovesItOneSemesterLater() {
        WhatIfResult result = whatIf(new WhatIfScenario(Set.of(), Set.of("DB")));

        assertEquals(List.of(
                new Semester(1, AUTUMN, List.of("ALGO", "MATH2"), 12),
                new Semester(2, SPRING, List.of("DB"), 6),
                new Semester(3, AUTUMN, List.of("PROJ"), 12)),
                result.after().semesters());
        assertEquals(1, result.delay());
        assertEquals(List.of(
                new WhatIfResult.Move("DB", AUTUMN_2027, SPRING_2028),
                new WhatIfResult.Move("PROJ", SPRING_2028, AUTUMN_2028)),
                result.movedCourses());
    }

    @Test
    void failedCourseCanAlsoBePostponed() {
        // PROG2 failed, and not retaken in autumn 2027 but one semester later: the whole chain moves.
        WhatIfResult result = whatIf(new WhatIfScenario(Set.of("PROG2"), Set.of("PROG2")));

        assertEquals(List.of(
                new Semester(1, AUTUMN, List.of("DB", "MATH2"), 12),
                new Semester(2, SPRING, List.of("PROG2"), 6),
                new Semester(3, AUTUMN, List.of("ALGO"), 6),
                new Semester(4, SPRING, List.of("PROJ"), 12)),
                result.after().semesters());
        assertEquals(SPRING_2029, result.after().graduation());
        assertEquals(2, result.delay());
    }

    @Test
    void emptyScenarioChangesNothing() {
        WhatIfResult result = whatIf(WhatIfScenario.NONE);

        assertEquals(result.before(), result.after());
        assertEquals(0, result.delay());
        assertEquals(List.of(), result.movedCourses());
    }

    @Test
    void onlyACourseInProgressCanBeFailed() {
        for (String notInProgress : List.of("PROG1", "DB", "ALGO", "PHYS")) {   // passed, failed, never taken, other
            IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                    () -> whatIf(new WhatIfScenario(Set.of(notInProgress), Set.of())));
            assertTrue(e.getMessage().contains(notInProgress), e.getMessage());
        }
    }

    @Test
    void onlyAPlannedCourseCanBePostponed() {
        for (String notPlanned : List.of("PROG1", "PROG2", "PHYS")) {   // passed, in progress, outside the programme
            IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                    () -> whatIf(new WhatIfScenario(Set.of(), Set.of(notPlanned))));
            assertTrue(e.getMessage().contains(notPlanned), e.getMessage());
        }
    }

    @Test
    void scenarioListsAreCopiedAndSorted() {
        WhatIfScenario scenario = new WhatIfScenario(Set.of("PROG2", "DB"), Set.of("MATH2", "ALGO"));

        assertEquals(List.of("DB", "PROG2"), List.copyOf(scenario.failed()));
        assertEquals(List.of("ALGO", "MATH2"), List.copyOf(scenario.postponed()));
        assertThrows(UnsupportedOperationException.class, () -> scenario.failed().add("ENG"));
    }

    // ------------------------------------------------------------------ helpers

    private static Forecast forecastOf(List<Enrolment> attempts) {
        return GraduationForecaster.forecast(GUIDE, guideExample(), guideCourses(), attempts, 18, AUTUMN_2027);
    }

    private static WhatIfResult whatIf(WhatIfScenario scenario) {
        return GraduationForecaster.whatIf(GUIDE, guideExample(), guideCourses(), exampleAttempts(), 18,
                AUTUMN_2027, scenario);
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
