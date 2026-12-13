package com.degreeplanner.algorithm;

import java.util.List;

/**
 * Where a student stands in their programme: the result of {@link DegreeAuditor#audit}. Step 17 of the build order.
 *
 * @param programmeCode     the programme audited
 * @param completed         the courses of the programme the student passed; sorted by code
 * @param inProgress        the courses the student is taking now (latest attempt in progress); sorted by code
 * @param missing           every other course of the programme: never taken, or failed in the latest attempt;
 *                          sorted by code
 * @param toRetake          the missing courses whose latest attempt was failed; sorted by code
 * @param completedCredits  the credits of the completed courses
 * @param inProgressCredits the credits of the courses in progress
 * @param totalCredits      the credits of the whole programme
 */
public record DegreeAudit(String programmeCode, List<String> completed, List<String> inProgress,
                          List<String> missing, List<String> toRetake,
                          int completedCredits, int inProgressCredits, int totalCredits) {

    /** The lists are copied and read-only. */
    public DegreeAudit {
        completed = List.copyOf(completed);
        inProgress = List.copyOf(inProgress);
        missing = List.copyOf(missing);
        toRetake = List.copyOf(toRetake);
    }

    /** The share of the programme's credits already earned, from 0 to 1: the first progress bar. */
    public double completedShare() {
        return totalCredits == 0 ? 1.0 : (double) completedCredits / totalCredits;
    }

    /** The share of the programme's credits being earned now, from 0 to 1: the second progress bar. */
    public double inProgressShare() {
        return totalCredits == 0 ? 0.0 : (double) inProgressCredits / totalCredits;
    }

    /** True when every course of the programme is passed: nothing in progress, nothing missing. */
    public boolean isComplete() {
        return inProgress.isEmpty() && missing.isEmpty();
    }
}
