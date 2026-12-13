package com.degreeplanner.export;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;

import org.junit.jupiter.api.Test;

/**
 * Specification of {@link Csv}, written test-first in step 20: the escaping rules of RFC 4180, and the protection
 * against formulas.
 */
class CsvTest {

    @Test
    void plainFieldIsUnchanged() {
        assertEquals("PROG1", Csv.field("PROG1"));
        assertEquals("Programming 1", Csv.field("Programming 1"));
        assertEquals("Mathématiques", Csv.field("Mathématiques"));
    }

    @Test
    void emptyFieldStaysEmpty() {
        assertEquals("", Csv.field(""));
    }

    @Test
    void fieldWithACommaIsQuoted() {
        assertEquals("\"Databases, SQL\"", Csv.field("Databases, SQL"));
    }

    @Test
    void quoteInsideAFieldIsDoubled() {
        assertEquals("\"The \"\"SQL\"\" course\"", Csv.field("The \"SQL\" course"));
    }

    @Test
    void fieldWithALineBreakIsQuoted() {
        assertEquals("\"two\nlines\"", Csv.field("two\nlines"));
        assertEquals("\"two\r\nlines\"", Csv.field("two\r\nlines"));
        assertEquals("\"two\rlines\"", Csv.field("two\rlines"));
    }

    @Test
    void fieldThatLooksLikeAFormulaGetsAnApostrophe() {
        assertEquals("'=1+1", Csv.field("=1+1"));
        assertEquals("'+1", Csv.field("+1"));
        assertEquals("'-1", Csv.field("-1"));
        assertEquals("'@SUM(A1)", Csv.field("@SUM(A1)"));
        assertEquals("'\tTab", Csv.field("\tTab"));
        assertEquals("1+1", Csv.field("1+1"));   // only the first character matters
    }

    @Test
    void formulaWithACommaOrQuotesIsProtectedThenQuoted() {
        assertEquals("\"'=SUM(A1,B1)\"", Csv.field("=SUM(A1,B1)"));
        assertEquals("\"'=HYPERLINK(\"\"http://x\"\")\"", Csv.field("=HYPERLINK(\"http://x\")"));
    }

    @Test
    void nullIsRefused() {
        assertThrows(NullPointerException.class, () -> Csv.field(null));
    }

    @Test
    void rowJoinsTheFieldsAndEndsTheLine() {
        assertEquals("1,Autumn,\"Databases, SQL\",,6\r\n", Csv.row(List.of("1", "Autumn", "Databases, SQL", "", "6")));
    }
}
