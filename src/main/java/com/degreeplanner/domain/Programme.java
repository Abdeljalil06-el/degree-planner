package com.degreeplanner.domain;

import java.util.Collections;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;

/**
 * A degree programme, for example a three-year bachelor: its name and the courses a student must pass to graduate.
 *
 * @param code        identifies the programme, for example {@code BSC-CS}; not blank
 * @param name        its full name; not blank
 * @param courseCodes the codes of its courses; copied, read-only, sorted
 */
public record Programme(String code, String name, Set<String> courseCodes) {

    public Programme {
        if (code == null || code.isBlank()) {
            throw new IllegalArgumentException("a programme code must not be blank");
        }
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("a programme name must not be blank: " + code);
        }
        Objects.requireNonNull(courseCodes, "courseCodes");
        courseCodes = Collections.unmodifiableSet(new TreeSet<>(courseCodes));
    }
}
