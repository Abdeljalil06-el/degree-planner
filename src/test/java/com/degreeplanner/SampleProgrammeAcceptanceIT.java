package com.degreeplanner;

import static com.degreeplanner.domain.Term.AUTUMN;
import static com.degreeplanner.domain.Term.SPRING;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.degreeplanner.algorithm.DegreeAudit;
import com.degreeplanner.algorithm.Forecast;
import com.degreeplanner.algorithm.WhatIfResult;
import com.degreeplanner.algorithm.WhatIfScenario;
import com.degreeplanner.domain.CalendarTerm;
import com.degreeplanner.domain.Enrolment;
import com.degreeplanner.domain.EnrolmentStatus;
import com.degreeplanner.domain.Programme;
import com.degreeplanner.service.ProgrammeService;
import com.degreeplanner.service.StudentService;
import com.degreeplanner.testsupport.TestDatabase;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Acceptance test of the whole application on the sample programme (samples/bsc-computer-science.sql), against a real
 * PostgreSQL: the programme is entered, a plan is made, a course is failed, and the plan and the graduation date
 * follow. It goes through the same services as the screens, built by {@link AppContext} like at start-up.
 */
@Tag("integration")
class SampleProgrammeAcceptanceIT {

    private static final Path SAMPLE = Path.of("samples", "bsc-computer-science.sql");

    /** Omar started in autumn 2026; his first semester is in progress. */
    private static final String OMAR = "S2026031";

    private StudentService students;
    private ProgrammeService programmes;

    @BeforeEach
    void loadTheSampleIntoAnEmptyDatabase() throws SQLException, IOException {
        TestDatabase.deleteAllRows();
        TestDatabase.execute(Files.readString(SAMPLE));
        AppContext context = AppContext.create(TestDatabase.config());
        students = context.studentService();
        programmes = context.programmeService();
    }

    @Test
    void theProgrammeIsEnteredWithItsCoursesAndRequirements() {
        Programme bachelor = programmes.findAll().get(0);

        assertEquals("BSC-CS", bachelor.code());
        assertEquals(31, bachelor.courseCodes().size());
        assertEquals(180, programmes.totalCredits(bachelor), "30 credits per semester over six semesters");
        assertEquals(List.of("S2025014", "S2026031"),
                students.findAllStudents().stream().map(student -> student.number()).toList());
    }

    @Test
    void aPlanIsMadeUntilGraduation() {
        Forecast plan = students.forecast(OMAR, 30);

        assertEquals(new CalendarTerm(2027, SPRING), plan.firstTerm(), "the term after his semester in progress");
        assertEquals(5, plan.semesters().size());
        assertEquals(new CalendarTerm(2029, SPRING), plan.graduation(), "three years after he started");
    }

    @Test
    void failingACourseMovesThePlanAndTheGraduationDate() {
        CalendarTerm before = students.forecast(OMAR, 30).graduation();

        // CS101 is given in autumn only, and CS102 and CS120 need it: failing it costs a whole year.
        students.recordEnrolment(new Enrolment(OMAR, "CS101", 2026, AUTUMN, EnrolmentStatus.FAILED));
        Forecast after = students.forecast(OMAR, 30);

        assertEquals(new CalendarTerm(2029, SPRING), before);
        assertEquals(new CalendarTerm(2030, SPRING), after.graduation());
        assertEquals(new CalendarTerm(2027, AUTUMN), after.completedIn().get("CS101"), "retaken next autumn");
        DegreeAudit audit = students.audit(OMAR);
        assertEquals(List.of("CS101"), audit.toRetake());
    }

    @Test
    void theWhatIfModeAnnouncesWhatFailingActuallyDoes() {
        WhatIfResult announced = students.whatIf(OMAR, 30, new WhatIfScenario(Set.of("CS101"), Set.of()));

        students.recordEnrolment(new Enrolment(OMAR, "CS101", 2026, AUTUMN, EnrolmentStatus.FAILED));

        assertEquals(2, announced.delay(), "two terms: one year later");
        assertEquals(announced.after().graduation(), students.forecast(OMAR, 30).graduation());
    }

    @Test
    void theStudentInTheMiddleOfHerStudiesHasAnAuditAndAPlan() {
        DegreeAudit audit = students.audit("S2025014");

        assertEquals(11, audit.completed().size());
        assertEquals(List.of("CS201", "CS210", "CS220", "CS230"), audit.inProgress());
        assertEquals(List.of("MATH102"), audit.toRetake());
        assertTrue(students.forecast("S2025014", 30).completedIn().containsKey("MATH102"), "Calculus II is planned");
    }

    @Test
    void theSampleRefusesToBeLoadedTwiceAndChangesNothing() {
        SQLException e = assertThrows(SQLException.class, () -> TestDatabase.execute(Files.readString(SAMPLE)));

        assertTrue(e.getMessage().contains("already in this database"), e.getMessage());
        assertEquals(2, students.findAllStudents().size());
    }
}
