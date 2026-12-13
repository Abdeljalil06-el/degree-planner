package com.degreeplanner.domain;

import static com.degreeplanner.domain.Term.AUTUMN;
import static com.degreeplanner.domain.Term.SPRING;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

/** Specification of {@link Term}, written test-first in step 14. */
class TermTest {

    @Test
    void theTwoTermsFollowEachOther() {
        assertEquals(SPRING, AUTUMN.next());
        assertEquals(AUTUMN, SPRING.next());
    }

    @Test
    void semestersAlternateStartingWithTheFirstTerm() {
        assertEquals(AUTUMN, Term.ofSemester(1, AUTUMN));
        assertEquals(SPRING, Term.ofSemester(2, AUTUMN));
        assertEquals(AUTUMN, Term.ofSemester(3, AUTUMN));

        assertEquals(SPRING, Term.ofSemester(1, SPRING));
        assertEquals(AUTUMN, Term.ofSemester(2, SPRING));
        assertEquals(SPRING, Term.ofSemester(5, SPRING));
    }

    @Test
    void semesterNumbersStartAtOne() {
        assertThrows(IllegalArgumentException.class, () -> Term.ofSemester(0, AUTUMN));
        assertThrows(IllegalArgumentException.class, () -> Term.ofSemester(-1, SPRING));
    }
}
