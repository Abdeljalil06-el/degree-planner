package com.degreeplanner.algorithm;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

/**
 * Specification of {@link CriticalPathCalculator} (docs/guide.pdf, section 2.3), written test-first in step 5.
 *
 * <p>Each method names one behaviour to specify. The class is disabled until step 5, so these empty tests are
 * reported as skipped instead of passing for the wrong reason. Expected values for the guide example:
 * earliest ENG 1, MATH1 1, MATH2 2, PROG1 1, DB 2, PROG2 2, ALGO 3, PROJ 4; critical path PROG1, PROG2, ALGO, PROJ;
 * slack ENG 3, MATH2 2, MATH1 1, DB 1, critical courses 0.
 */
@Disabled("Step 5: tests not written yet")
class CriticalPathCalculatorTest {

    @Test
    void courseWithoutPrerequisitesCanBeTakenInSemesterOne() {
    }

    @Test
    void courseComesOneSemesterAfterItsLatestPrerequisite() {
    }

    @Test
    void earliestSemestersOfTheGuideExample() {
    }

    @Test
    void tailsOfTheGuideExample() {
    }

    @Test
    void criticalPathOfTheGuideExampleIsProg1Prog2AlgoProj() {
    }

    @Test
    void criticalCoursesHaveNoSlack() {
    }

    @Test
    void engHasSlackThreeInTheGuideExample() {
    }

    @Test
    void emptyGraphHasEmptyCriticalPath() {
    }

    @Test
    void refusesGraphWithCycle() {
    }
}
