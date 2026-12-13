package com.degreeplanner.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

/** Specification of {@link Inputs}: reading what the user typed in a text field. */
class InputsTest {

    @Test
    void wholeNumberIgnoresSurroundingSpaces() {
        assertEquals(6, Inputs.wholeNumber(" 6 ", "Credits"));
    }

    @Test
    void wholeNumberKeepsTheSignForTheDomainToCheck() {
        // "credits must be positive" is the rule of Course; Inputs only reads the number.
        assertEquals(-3, Inputs.wholeNumber("-3", "Credits"));
    }

    @Test
    void emptyNumberIsReportedAsMissing() {
        IllegalArgumentException e =
                assertThrows(IllegalArgumentException.class, () -> Inputs.wholeNumber("  ", "Credits"));

        assertEquals("Credits is missing", e.getMessage());
    }

    @Test
    void textThatIsNotAWholeNumberIsReported() {
        IllegalArgumentException e =
                assertThrows(IllegalArgumentException.class, () -> Inputs.wholeNumber("2.5", "Credits"));

        assertEquals("Credits must be a whole number, not \"2.5\"", e.getMessage());
    }

    @Test
    void requiredTextIsStripped() {
        assertEquals("PROG1", Inputs.requiredText("  PROG1 ", "Code", 20));
    }

    @Test
    void blankRequiredTextIsReportedAsMissing() {
        IllegalArgumentException e =
                assertThrows(IllegalArgumentException.class, () -> Inputs.requiredText("   ", "Name", 200));

        assertEquals("Name is missing", e.getMessage());
    }

    @Test
    void textLongerThanTheDatabaseColumnIsReported() {
        // course.code is VARCHAR(20) in migration V1: refuse it here with a clear message, not a database error.
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> Inputs.requiredText("ABCDEFGHIJKLMNOPQRSTU", "Code", 20));

        assertEquals("Code is too long: at most 20 characters", e.getMessage());
    }
}
