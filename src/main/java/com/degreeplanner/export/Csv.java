package com.degreeplanner.export;

import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * The rules of a CSV file (RFC 4180), so any spreadsheet reads it back exactly. Step 20 of the build order.
 *
 * <ul>
 *   <li>Fields are separated by commas, and every line ends with CRLF.</li>
 *   <li>A field containing a comma, a double quote or a line break is put between double quotes, and each double
 *       quote inside it is doubled: {@code Databases, "SQL"} becomes {@code "Databases, ""SQL"""}.</li>
 *   <li>Protection against "CSV injection": a spreadsheet runs a cell starting with {@code =}, {@code +},
 *       {@code -}, {@code @}, a tab or a carriage return as a formula, so such a field gets an apostrophe in front
 *       and is shown as text.</li>
 * </ul>
 */
public final class Csv {

    /** The end of every line: carriage return then line feed, as RFC 4180 says. */
    public static final String LINE_END = "\r\n";

    /** The first characters that make a spreadsheet read a cell as a formula. */
    private static final String FORMULA_STARTS = "=+-@\t\r";

    /** Private: every method is static. */
    private Csv() {
    }

    /** One field, escaped: protected against formulas, then quoted if it contains a separator or a quote. */
    public static String field(String value) {
        Objects.requireNonNull(value, "value");
        String text = value;
        if (!text.isEmpty() && FORMULA_STARTS.indexOf(text.charAt(0)) >= 0) {
            text = "'" + text;
        }
        if (text.contains(",") || text.contains("\"") || text.contains("\n") || text.contains("\r")) {
            return "\"" + text.replace("\"", "\"\"") + "\"";
        }
        return text;
    }

    /** One line: the fields escaped, separated by commas, and the line end. */
    public static String row(List<String> fields) {
        return fields.stream().map(Csv::field).collect(Collectors.joining(",")) + LINE_END;
    }
}
