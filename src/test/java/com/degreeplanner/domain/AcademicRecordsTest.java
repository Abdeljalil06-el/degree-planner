package com.degreeplanner.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

/**
 * Specification of the records stored for programmes, students, enrolments and plans: they refuse incomplete data,
 * and they copy their collections, so changing the list given to them afterwards changes nothing.
 */
class AcademicRecordsTest {

    @Test
    void programmeNeedsACodeAndAName() {
        assertThrows(IllegalArgumentException.class, () -> new Programme(" ", "Bachelor", Set.of()));
        assertThrows(IllegalArgumentException.class, () -> new Programme("BSC", "", Set.of()));
    }

    @Test
    void programmeKeepsItsOwnSortedCopyOfTheCourses() {
        Set<String> courses = new HashSet<>(Set.of("PROG2", "MATH1"));
        Programme programme = new Programme("BSC", "Bachelor", courses);

        courses.add("ENG");

        assertEquals(List.of("MATH1", "PROG2"), List.copyOf(programme.courseCodes()));
        assertThrows(UnsupportedOperationException.class, () -> programme.courseCodes().add("ENG"));
    }

    @Test
    void studentNeedsANumberANameAProgrammeAndAStartTerm() {
        assertThrows(IllegalArgumentException.class, () -> new Student("", "Amina", "BSC", 2026, Term.AUTUMN));
        assertThrows(IllegalArgumentException.class, () -> new Student("S1", " ", "BSC", 2026, Term.AUTUMN));
        assertThrows(IllegalArgumentException.class, () -> new Student("S1", "Amina", null, 2026, Term.AUTUMN));
        assertThrows(NullPointerException.class, () -> new Student("S1", "Amina", "BSC", 2026, null));
    }

    @Test
    void enrolmentNeedsAStudentACourseATermAndAStatus() {
        assertThrows(IllegalArgumentException.class,
                () -> new Enrolment(" ", "PROG1", 2026, Term.AUTUMN, EnrolmentStatus.PASSED));
        assertThrows(IllegalArgumentException.class,
                () -> new Enrolment("S1", "", 2026, Term.AUTUMN, EnrolmentStatus.PASSED));
        assertThrows(NullPointerException.class, () -> new Enrolment("S1", "PROG1", 2026, null, EnrolmentStatus.PASSED));
        assertThrows(NullPointerException.class, () -> new Enrolment("S1", "PROG1", 2026, Term.AUTUMN, null));
    }

    @Test
    void planNeedsAStudentAPositiveCreditLimitAndAFirstTerm() {
        assertThrows(IllegalArgumentException.class, () -> new StudentPlan(" ", 30, 2026, Term.AUTUMN, List.of()));
        assertThrows(IllegalArgumentException.class, () -> new StudentPlan("S1", 0, 2026, Term.AUTUMN, List.of()));
        assertThrows(NullPointerException.class, () -> new StudentPlan("S1", 30, 2026, null, List.of()));
    }

    @Test
    void planKeepsItsOwnCopyOfTheSemesters() {
        List<String> firstSemester = new ArrayList<>(List.of("PROG1"));
        StudentPlan plan = new StudentPlan("S1", 30, 2026, Term.AUTUMN, List.of(firstSemester));

        firstSemester.add("MATH1");

        assertEquals(List.of(List.of("PROG1")), plan.semesters());
    }
}
