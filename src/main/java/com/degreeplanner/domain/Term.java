package com.degreeplanner.domain;

import java.util.Objects;

/**
 * The two terms of the academic year. Every course is given in one or both of them ({@link Course#getOfferedIn}),
 * and a plan alternates between them: its first semester is in the term the student starts, the second in the
 * other term, and so on. Step 14 of the build order.
 */
public enum Term {
    AUTUMN,
    SPRING;

    /** The term that comes after this one. */
    public Term next() {
        return this == AUTUMN ? SPRING : AUTUMN;
    }

    /**
     * The term of a semester of a plan: odd semesters are in the first term, even ones in the other.
     *
     * @param number the semester, numbered from 1
     * @param first  the term of semester 1
     * @throws IllegalArgumentException if {@code number} is below 1
     */
    public static Term ofSemester(int number, Term first) {
        Objects.requireNonNull(first, "first");
        if (number < 1) {
            throw new IllegalArgumentException("semesters are numbered from 1, but got " + number);
        }
        return number % 2 == 1 ? first : first.next();
    }
}
