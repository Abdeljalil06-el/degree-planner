package com.degreeplanner.export;

import com.degreeplanner.algorithm.Forecast;
import com.degreeplanner.algorithm.Semester;
import com.degreeplanner.domain.Course;
import com.degreeplanner.domain.Term;
import com.degreeplanner.service.DegreePlan;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * Exports a plan to a CSV file that opens in Excel or LibreOffice. Step 20 of the build order.
 *
 * <p>One row per course after a header row: semester, term, code, name, credits. An empty semester (the student
 * waits for a term) keeps one row with no course, so it does not disappear. The file is written in UTF-8 and
 * starts with a byte order mark, so Excel reads accents correctly. The escaping is done by {@link Csv}.
 */
public final class PlanCsvExporter {

    /** The first row of every file. */
    public static final List<String> HEADER = List.of("Semester", "Term", "Code", "Name", "Credits");

    /** The UTF-8 byte order mark, EF BB BF: without it Excel reads UTF-8 as another encoding. */
    private static final byte[] BYTE_ORDER_MARK = {(byte) 0xEF, (byte) 0xBB, (byte) 0xBF};

    /** Private: every method is static. */
    private PlanCsvExporter() {
    }

    /**
     * The CSV text of a plan of the Plan screen; the term column says "Autumn" or "Spring".
     *
     * @param plan    the plan
     * @param courses the courses, giving the name and credits of every planned course
     * @throws IllegalArgumentException if a planned course is not among {@code courses}
     */
    public static String toCsv(DegreePlan plan, Collection<Course> courses) {
        return toCsv(plan.semesters(), semester -> label(semester.term()), courses);
    }

    /**
     * The CSV text of the plan of a student (step 18); the term column has the year, for example "Autumn 2027".
     *
     * @param forecast the plan of the student
     * @param courses  the courses, giving the name and credits of every planned course
     * @throws IllegalArgumentException if a planned course is not among {@code courses}
     */
    public static String toCsv(Forecast forecast, Collection<Course> courses) {
        return toCsv(forecast.semesters(), semester -> forecast.firstTerm().plus(semester.number() - 1).toString(),
                courses);
    }

    /**
     * Writes the text to the file in UTF-8, after the byte order mark. An existing file is replaced.
     *
     * @throws IOException if the file cannot be written, for example when its folder does not exist
     */
    public static void write(String csv, Path file) throws IOException {
        try (OutputStream out = Files.newOutputStream(file)) {   // creates the file, or empties it
            out.write(BYTE_ORDER_MARK);
            out.write(csv.getBytes(StandardCharsets.UTF_8));
        }
    }

    private static String toCsv(List<Semester> semesters, Function<Semester, String> termOf,
                                Collection<Course> courses) {
        Map<String, Course> byCode = new HashMap<>();
        for (Course course : courses) {
            byCode.put(course.getCode(), course);
        }

        StringBuilder csv = new StringBuilder(Csv.row(HEADER));
        for (Semester semester : semesters) {
            String number = String.valueOf(semester.number());
            String term = termOf.apply(semester);
            if (semester.courses().isEmpty()) {
                csv.append(Csv.row(List.of(number, term, "", "", "")));
            }
            for (String code : semester.courses()) {
                Course course = byCode.get(code);
                if (course == null) {
                    throw new IllegalArgumentException("no Course object, so no name or credits, for " + code);
                }
                csv.append(Csv.row(List.of(number, term, code, course.getName(),
                        String.valueOf(course.getCredits()))));
            }
        }
        return csv.toString();
    }

    /** "Autumn" or "Spring". */
    private static String label(Term term) {
        return term == Term.AUTUMN ? "Autumn" : "Spring";
    }
}
