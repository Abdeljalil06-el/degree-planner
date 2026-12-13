package com.degreeplanner.algorithm;

import com.degreeplanner.domain.CalendarTerm;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * The plan of a student from now to graduation, with real dates: the result of {@link GraduationForecaster}.
 * Step 18 of the build order.
 *
 * @param firstTerm   the term of semester 1 of the plan
 * @param semesters   the planned semesters; semester {@code n} is in {@code firstTerm.plus(n - 1)}; copied and
 *                    read-only
 * @param completedIn every course of the programme -> the term it is (or will be) completed in: passed courses
 *                    in the term they were passed, courses in progress in the current term (assumed passed),
 *                    planned courses in their semester; copied, read-only, sorted by code
 */
public record Forecast(CalendarTerm firstTerm, List<Semester> semesters, Map<String, CalendarTerm> completedIn) {

    /** @throws IllegalArgumentException if no course is given: a programme without courses has no graduation */
    public Forecast {
        semesters = List.copyOf(semesters);
        completedIn = Collections.unmodifiableMap(new TreeMap<>(completedIn));
        if (completedIn.isEmpty()) {
            throw new IllegalArgumentException("the programme has no courses, so there is no graduation date");
        }
    }

    /** The term the last course of the programme is completed in. */
    public CalendarTerm graduation() {
        return Collections.max(completedIn.values());
    }
}
