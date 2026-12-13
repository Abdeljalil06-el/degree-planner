package com.degreeplanner.domain;

import static com.degreeplanner.domain.Term.AUTUMN;
import static com.degreeplanner.domain.Term.SPRING;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * Specification of {@link CalendarTerm}, written test-first in step 18. Autumn 2026 runs from September to
 * December 2026, then comes spring 2027 (February to June 2027), then autumn 2027.
 */
class CalendarTermTest {

    @Test
    void springComesAfterTheAutumnOfThePreviousYear() {
        assertEquals(new CalendarTerm(2027, SPRING), new CalendarTerm(2026, AUTUMN).next());
        assertEquals(new CalendarTerm(2027, AUTUMN), new CalendarTerm(2027, SPRING).next());
    }

    @Test
    void plusCountsTermsForward() {
        CalendarTerm autumn2027 = new CalendarTerm(2027, AUTUMN);

        assertEquals(autumn2027, autumn2027.plus(0));
        assertEquals(new CalendarTerm(2028, SPRING), autumn2027.plus(1));
        assertEquals(new CalendarTerm(2028, AUTUMN), autumn2027.plus(2));
        assertEquals(new CalendarTerm(2029, SPRING), autumn2027.plus(3));
        assertThrows(IllegalArgumentException.class, () -> autumn2027.plus(-1));
    }

    @Test
    void termsUntilCountsTheTermsBetweenTwoTerms() {
        CalendarTerm spring2028 = new CalendarTerm(2028, SPRING);

        assertEquals(1, spring2028.termsUntil(new CalendarTerm(2028, AUTUMN)));
        assertEquals(3, spring2028.termsUntil(new CalendarTerm(2029, AUTUMN)));
        assertEquals(0, spring2028.termsUntil(spring2028));
        assertEquals(-1, spring2028.termsUntil(new CalendarTerm(2027, AUTUMN)));
    }

    @Test
    void termsAreOrderedInTime() {
        assertTrue(new CalendarTerm(2027, SPRING).compareTo(new CalendarTerm(2027, AUTUMN)) < 0);
        assertTrue(new CalendarTerm(2027, AUTUMN).compareTo(new CalendarTerm(2028, SPRING)) < 0);
        assertEquals(0, new CalendarTerm(2027, AUTUMN).compareTo(new CalendarTerm(2027, AUTUMN)));
    }

    @Test
    void readsLikeADate() {
        assertEquals("Autumn 2027", new CalendarTerm(2027, AUTUMN).toString());
        assertEquals("Spring 2028", new CalendarTerm(2028, SPRING).toString());
    }

    @Test
    void needsATerm() {
        assertThrows(NullPointerException.class, () -> new CalendarTerm(2027, null));
    }
}
