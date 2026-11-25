package com.degreeplanner.persistence;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

/**
 * Specification of {@link DatabaseConfig#load}, written test-first in step 7. It reads small properties files
 * created in a JUnit {@code @TempDir}, so it needs no database. Disabled until step 7.
 */
@Disabled("Step 7: tests not written yet")
class DatabaseConfigTest {

    @Test
    void readsUrlUserAndPasswordFromThePropertiesFile() {
    }

    @Test
    void missingFileIsReportedClearly() {
    }

    @Test
    void missingKeyIsReportedClearly() {
    }

    @Test
    void toStringDoesNotRevealThePassword() {
    }
}
