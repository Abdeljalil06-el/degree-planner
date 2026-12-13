package com.degreeplanner.domain;

import static com.degreeplanner.domain.Term.AUTUMN;
import static com.degreeplanner.domain.Term.SPRING;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.EnumSet;
import java.util.Set;

import org.junit.jupiter.api.Test;

class CourseTest {

    @Test
    void constructorStoresCodeNameAndCredits() {
        Course course = new Course("INF101", "Introduction to Programming", 6);

        assertEquals("INF101", course.getCode());
        assertEquals("Introduction to Programming", course.getName());
        assertEquals(6, course.getCredits());
    }

    @Test
    void rejectsZeroOrNegativeCredits() {
        assertThrows(IllegalArgumentException.class,
                () -> new Course("INF101", "Introduction to Programming", 0));
        assertThrows(IllegalArgumentException.class,
                () -> new Course("INF101", "Introduction to Programming", -3));
    }

    @Test
    void rejectsMissingCode() {
        assertThrows(IllegalArgumentException.class,
                () -> new Course(null, "Introduction to Programming", 6));
        assertThrows(IllegalArgumentException.class,
                () -> new Course("", "Introduction to Programming", 6));
        assertThrows(IllegalArgumentException.class,
                () -> new Course("   ", "Introduction to Programming", 6));
    }

    // ------------------------------------------------------------------ offering terms (step 14)

    @Test
    void courseIsOfferedInBothTermsByDefault() {
        Course course = new Course("INF101", "Introduction to Programming", 6);

        assertEquals(Set.of(AUTUMN, SPRING), course.getOfferedIn());
        assertTrue(course.isOfferedIn(AUTUMN));
        assertTrue(course.isOfferedIn(SPRING));
    }

    @Test
    void courseCanBeOfferedInOneTermOnly() {
        Course course = new Course("PROJ", "Final Project", 12, Set.of(SPRING));

        assertEquals(Set.of(SPRING), course.getOfferedIn());
        assertFalse(course.isOfferedIn(AUTUMN));
        assertTrue(course.isOfferedIn(SPRING));
    }

    @Test
    void courseMustBeOfferedInAtLeastOneTerm() {
        assertThrows(IllegalArgumentException.class, () -> new Course("PROJ", "Final Project", 12, Set.of()));
        assertThrows(IllegalArgumentException.class, () -> new Course("PROJ", "Final Project", 12, null));
    }

    @Test
    void offeredTermsCannotBeChangedFromOutside() {
        Set<Term> terms = EnumSet.of(AUTUMN);
        Course course = new Course("PROJ", "Final Project", 12, terms);

        terms.add(SPRING);   // changing the caller's set afterwards does not change the course

        assertEquals(Set.of(AUTUMN), course.getOfferedIn());
        assertThrows(UnsupportedOperationException.class, () -> course.getOfferedIn().add(SPRING));
    }
}
