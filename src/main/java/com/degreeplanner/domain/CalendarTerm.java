package com.degreeplanner.domain;

import java.util.Objects;

/**
 * One term of one year, such as autumn 2027: what a graduation date is made of. Step 18 of the build order.
 *
 * <p>Autumn 2026 runs from September to December 2026, spring 2027 from February to June 2027, so the terms go
 * autumn 2026, spring 2027, autumn 2027, spring 2028... In time order, spring comes before autumn of the same year.
 *
 * @param year the calendar year the term is in
 * @param term autumn or spring
 */
public record CalendarTerm(int year, Term term) implements Comparable<CalendarTerm> {

    public CalendarTerm {
        Objects.requireNonNull(term, "term");
    }

    /** The term that comes after this one: spring of the next year after an autumn, autumn after a spring. */
    public CalendarTerm next() {
        return plus(1);
    }

    /**
     * The term {@code count} terms later.
     *
     * @throws IllegalArgumentException if {@code count} is negative
     */
    public CalendarTerm plus(int count) {
        if (count < 0) {
            throw new IllegalArgumentException("can only count forward, but got " + count);
        }
        return fromIndex(index() + count);
    }

    /** How many terms from this one to {@code later}: 1 to the next term, negative if {@code later} is earlier. */
    public int termsUntil(CalendarTerm later) {
        return later.index() - index();
    }

    @Override
    public int compareTo(CalendarTerm other) {
        return Integer.compare(index(), other.index());
    }

    /** For example "Autumn 2027". */
    @Override
    public String toString() {
        return (term == Term.AUTUMN ? "Autumn " : "Spring ") + year;
    }

    /** Numbers the terms in time order: spring of year y is 2y, autumn of year y is 2y + 1. */
    private int index() {
        return 2 * year + (term == Term.SPRING ? 0 : 1);
    }

    private static CalendarTerm fromIndex(int index) {
        return new CalendarTerm(Math.floorDiv(index, 2), Math.floorMod(index, 2) == 0 ? Term.SPRING : Term.AUTUMN);
    }
}
