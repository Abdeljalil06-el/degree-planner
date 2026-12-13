package com.degreeplanner.domain;

import java.util.Objects;

/**
 * A student, enrolled in one programme from a given term.
 *
 * @param number        identifies the student; not blank
 * @param name          the student's full name; not blank
 * @param programmeCode the programme the student follows
 * @param startYear     the calendar year of the student's first term, for example 2026 for autumn 2026
 * @param startTerm     the student's first term
 */
public record Student(String number, String name, String programmeCode, int startYear, Term startTerm) {

    public Student {
        if (number == null || number.isBlank()) {
            throw new IllegalArgumentException("a student number must not be blank");
        }
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("a student name must not be blank: " + number);
        }
        if (programmeCode == null || programmeCode.isBlank()) {
            throw new IllegalArgumentException("a student must follow a programme: " + number);
        }
        Objects.requireNonNull(startTerm, "startTerm");
    }
}
