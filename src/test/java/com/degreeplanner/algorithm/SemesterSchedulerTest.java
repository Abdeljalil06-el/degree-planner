package com.degreeplanner.algorithm;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

/**
 * Specification of {@link SemesterScheduler} (docs/guide.pdf, section 2.4), written test-first in step 6.
 *
 * <p>Expected plan for the guide example at 15 credits per semester: [PROG1, MATH1, ENG] 15 credits,
 * [PROG2, DB] 12, [ALGO, MATH2] 12, [PROJ] 12; lower bound max(4, ceil(51 / 15)) = 4. The class is disabled until
 * step 6, so these empty tests are reported as skipped.
 */
@Disabled("Step 6: tests not written yet")
class SemesterSchedulerTest {

    @Test
    void guideExampleAtFifteenCreditsTakesFourSemesters() {
    }

    @Test
    void noSemesterExceedsTheCreditLimit() {
    }

    @Test
    void courseAndItsPrerequisiteAreNeverInTheSameSemester() {
    }

    @Test
    void criticalCoursesAreScheduledFirst() {
    }

    @Test
    void passedCoursesAreNotPlannedAgain() {
    }

    @Test
    void everythingPassedGivesAnEmptyPlan() {
    }

    @Test
    void lowerBoundOfTheGuideExampleIsFour() {
    }

    @Test
    void refusesNonPositiveCreditLimit() {
    }

    @Test
    void refusesCourseLargerThanTheCreditLimit() {
    }

    @Test
    void refusesGraphWithCycle() {
    }
}
