package com.degreeplanner.service;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

/**
 * Specification of {@link PlannerService}, written test-first in step 9.
 *
 * <p>The service is built with {@code InMemoryCourseDao} and {@code InMemoryPrerequisiteDao}
 * (package {@code testsupport}), so these tests need no database. The class is disabled until step 9, so these
 * empty tests are reported as skipped.
 */
@Disabled("Step 9: tests not written yet")
class PlannerServiceTest {

    @Test
    void savedCourseIsListed() {
    }

    @Test
    void deletingACourseAlsoDeletesItsLinks() {
    }

    @Test
    void loadedGraphContainsEveryCourseAndLink() {
    }

    @Test
    void linkThatKeepsTheGraphAcyclicIsSaved() {
    }

    @Test
    void linkThatClosesACycleIsRefusedAndNothingIsSaved() {
    }

    @Test
    void refusalCarriesTheCycleAlgoProg1Prog2Algo() {
    }

    @Test
    void linkToUnknownCourseIsRefused() {
    }

    @Test
    void removedLinkIsNoLongerInTheGraph() {
    }

    @Test
    void planContainsSemestersCriticalPathAndLowerBound() {
    }
}
