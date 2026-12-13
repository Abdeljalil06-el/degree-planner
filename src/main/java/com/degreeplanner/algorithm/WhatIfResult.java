package com.degreeplanner.algorithm;

import com.degreeplanner.domain.CalendarTerm;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * The answer to a "what if" question: the plan before and after, side by side. Step 18 of the build order.
 *
 * @param before the plan as it is
 * @param after  the plan if the scenario happens
 */
public record WhatIfResult(Forecast before, Forecast after) {

    /**
     * One course completed in another term after the change.
     *
     * @param course the course
     * @param before the term it was completed in before
     * @param after  the term it is completed in after
     */
    public record Move(String course, CalendarTerm before, CalendarTerm after) {
    }

    /**
     * How many terms later the student graduates: 0 if the date does not change. The scheduler is a heuristic, so
     * in rare cases it can even be negative.
     */
    public int delay() {
        return before.graduation().termsUntil(after.graduation());
    }

    /** The courses completed in another term after the change, sorted by code. */
    public List<Move> movedCourses() {
        List<Move> moves = new ArrayList<>();
        for (Map.Entry<String, CalendarTerm> entry : after.completedIn().entrySet()) {   // sorted by code
            CalendarTerm termBefore = before.completedIn().get(entry.getKey());
            if (!entry.getValue().equals(termBefore)) {
                moves.add(new Move(entry.getKey(), termBefore, entry.getValue()));
            }
        }
        return List.copyOf(moves);
    }
}
