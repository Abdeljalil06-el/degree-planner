package com.degreeplanner.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.degreeplanner.persistence.DataAccessException;
import com.degreeplanner.service.CycleDetectedException;

import java.sql.SQLException;
import java.util.List;

import org.junit.jupiter.api.Test;

/** Specification of {@link ErrorMessages}: what the user reads in an error dialog. */
class ErrorMessagesTest {

    @Test
    void cycleIsShownInOrderAndSaysNothingWasSaved() {
        String message = ErrorMessages.of(new CycleDetectedException(List.of("ALGO", "PROG1", "PROG2", "ALGO")));

        assertTrue(message.startsWith("Cycle: ALGO -> PROG1 -> PROG2 -> ALGO"), message);
        assertTrue(message.contains("not saved"), message);
    }

    @Test
    void invalidInputMessageStartsWithACapitalLetter() {
        String message = ErrorMessages.of(new IllegalArgumentException("credits must be positive, but was 0"));

        assertEquals("Credits must be positive, but was 0", message);
    }

    @Test
    void databaseErrorAddsTheMessageOfTheDatabase() {
        SQLException cause = new SQLException("ERROR: value too long for type character varying(20)");

        String message = ErrorMessages.of(new DataAccessException("Could not save course X", cause));

        assertEquals("Could not save course X.\n\nDatabase message: ERROR: value too long for type character"
                + " varying(20)", message);
    }

    @Test
    void unexpectedErrorWithoutMessageIsNamed() {
        assertEquals("Unexpected error: NullPointerException", ErrorMessages.of(new NullPointerException()));
    }

    @Test
    void deletionRefusedBecauseTheRowIsStillUsedIsRecognised() {
        SQLException stillUsed = new SQLException("update or delete violates foreign key constraint", "23503");

        assertTrue(ErrorMessages.isStillInUse(new DataAccessException("Could not delete programme BSC", stillUsed)));
        assertFalse(ErrorMessages.isStillInUse(new DataAccessException("Could not read", new SQLException("down"))));
        assertFalse(ErrorMessages.isStillInUse(new IllegalArgumentException("not a database error")));
    }
}
