package com.degreeplanner.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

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
}
