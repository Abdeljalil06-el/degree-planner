package com.degreeplanner.export;

import static com.degreeplanner.domain.Term.AUTUMN;
import static com.degreeplanner.domain.Term.SPRING;
import static com.degreeplanner.testsupport.TestGraphs.guideCourses;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.degreeplanner.algorithm.Forecast;
import com.degreeplanner.algorithm.Semester;
import com.degreeplanner.domain.CalendarTerm;
import com.degreeplanner.domain.Course;
import com.degreeplanner.service.DegreePlan;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Specification of {@link PlanCsvExporter}, written test-first in step 20: the text of a plan, then the file.
 *
 * <p>The plan is the guide example at 18 credits with ALGO given only in spring: [PROG1, MATH1, ENG] in autumn,
 * [PROG2, DB, MATH2] in spring, nothing in the next autumn, then [ALGO] and [PROJ].
 */
class PlanCsvExporterTest {

    private static final DegreePlan PLAN = new DegreePlan(List.of(
            new Semester(1, AUTUMN, List.of("PROG1", "MATH1", "ENG"), 15),
            new Semester(2, SPRING, List.of("PROG2", "DB", "MATH2"), 18),
            new Semester(3, AUTUMN, List.of(), 0),
            new Semester(4, SPRING, List.of("ALGO"), 6),
            new Semester(5, AUTUMN, List.of("PROJ"), 12)),
            List.of("PROG1", "PROG2", "ALGO", "PROJ"), 5);

    @Test
    void planBecomesOneRowPerCourseAfterAHeader() {
        assertEquals(String.join("\r\n",
                "Semester,Term,Code,Name,Credits",
                "1,Autumn,PROG1,Programming 1,6",
                "1,Autumn,MATH1,Mathematics 1,6",
                "1,Autumn,ENG,English,3",
                "2,Spring,PROG2,Programming 2,6",
                "2,Spring,DB,Databases,6",
                "2,Spring,MATH2,Discrete Mathematics,6",
                "3,Autumn,,,",                       // an empty semester keeps one row
                "4,Spring,ALGO,Algorithms,6",
                "5,Autumn,PROJ,Final Project,12",
                ""),
                PlanCsvExporter.toCsv(PLAN, courses()));
    }

    @Test
    void forecastHasTheYearOfEachTerm() {
        Forecast forecast = new Forecast(new CalendarTerm(2027, AUTUMN), List.of(
                new Semester(1, AUTUMN, List.of("ALGO", "DB", "MATH2"), 18),
                new Semester(2, SPRING, List.of("PROJ"), 12)),
                Map.of("ALGO", new CalendarTerm(2027, AUTUMN), "PROJ", new CalendarTerm(2028, SPRING)));

        assertEquals(String.join("\r\n",
                "Semester,Term,Code,Name,Credits",
                "1,Autumn 2027,ALGO,Algorithms,6",
                "1,Autumn 2027,DB,Databases,6",
                "1,Autumn 2027,MATH2,Discrete Mathematics,6",
                "2,Spring 2028,PROJ,Final Project,12",
                ""),
                PlanCsvExporter.toCsv(forecast, courses()));
    }

    @Test
    void courseNamesAreEscaped() {
        Map<String, Course> courses = guideCourses();
        courses.put("DB", new Course("DB", "Databases, \"SQL\" edition", 6));
        courses.put("ENG", new Course("ENG", "=1+1", 3));

        String csv = PlanCsvExporter.toCsv(PLAN, courses.values());

        assertTrue(csv.contains("2,Spring,DB,\"Databases, \"\"SQL\"\" edition\",6\r\n"), csv);
        assertTrue(csv.contains("1,Autumn,ENG,'=1+1,3\r\n"), csv);
    }

    @Test
    void plannedCourseWithoutCourseObjectIsRefused() {
        Map<String, Course> courses = guideCourses();
        courses.remove("DB");

        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> PlanCsvExporter.toCsv(PLAN, courses.values()));
        assertTrue(e.getMessage().contains("DB"));
    }

    // ------------------------------------------------------------------ the file

    @Test
    void fileIsUtf8WithAByteOrderMark(@TempDir Path folder) throws IOException {
        Path file = folder.resolve("plan.csv");
        String csv = "Code,Name\r\nMATH1,Mathématiques\r\n";

        PlanCsvExporter.write(csv, file);

        byte[] bytes = Files.readAllBytes(file);
        assertArrayEquals(new byte[] {(byte) 0xEF, (byte) 0xBB, (byte) 0xBF}, Arrays.copyOf(bytes, 3));
        assertEquals(csv, new String(bytes, 3, bytes.length - 3, StandardCharsets.UTF_8));
    }

    @Test
    void existingFileIsReplaced(@TempDir Path folder) throws IOException {
        Path file = folder.resolve("plan.csv");
        PlanCsvExporter.write(PlanCsvExporter.toCsv(PLAN, courses()), file);

        PlanCsvExporter.write("Semester\r\n", file);

        byte[] bytes = Files.readAllBytes(file);
        assertEquals("Semester\r\n", new String(bytes, 3, bytes.length - 3, StandardCharsets.UTF_8));
    }

    @Test
    void missingFolderIsReportedAsAnIoError(@TempDir Path folder) {
        Path file = folder.resolve("no-such-folder").resolve("plan.csv");

        assertThrows(IOException.class, () -> PlanCsvExporter.write("Semester\r\n", file));
    }

    private static Collection<Course> courses() {
        return guideCourses().values();
    }
}
