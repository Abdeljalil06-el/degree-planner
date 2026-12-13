package com.degreeplanner;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.degreeplanner.domain.Course;
import com.degreeplanner.persistence.DataAccessException;
import com.degreeplanner.persistence.DatabaseConfig;
import com.degreeplanner.service.CycleDetectedException;
import com.degreeplanner.service.PlannerService;
import com.degreeplanner.testsupport.TestDatabase;

import java.sql.SQLException;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Integration tests of {@link AppContext}: the whole chain the application builds at start-up (settings, migration,
 * JDBC DAOs, service) against the test database, written in step 10.
 */
@Tag("integration")
class AppContextIT {

    @BeforeEach
    void startFromEmptyTables() throws SQLException {
        TestDatabase.deleteAllRows();
    }

    @Test
    void createdServiceReadsAndWritesTheDatabase() {
        PlannerService service = AppContext.create(TestDatabase.config()).plannerService();

        service.saveCourse(new Course("PROG1", "Programming 1", 6));

        assertEquals(List.of("PROG1"), service.findAllCourses().stream().map(Course::getCode).toList());
    }

    @Test
    void cycleIsRefusedFromServiceToDatabaseAndNothingIsSaved() {
        PlannerService service = AppContext.create(TestDatabase.config()).plannerService();
        for (String code : List.of("ALGO", "PROG1", "PROG2")) {
            service.saveCourse(new Course(code, "Course " + code, 6));
        }
        service.addPrerequisite("PROG2", "PROG1");
        service.addPrerequisite("ALGO", "PROG2");

        CycleDetectedException e =
                assertThrows(CycleDetectedException.class, () -> service.addPrerequisite("PROG1", "ALGO"));

        assertTrue(e.getCycle().containsAll(List.of("ALGO", "PROG1", "PROG2")), "cycle: " + e.getCycle());
        assertEquals(Set.of(), service.loadGraph().getPrerequisites("PROG1"), "the refused link was not saved");
    }

    @Test
    void unreachableDatabaseIsReportedAsDataAccessException() {
        DatabaseConfig nowhere = new DatabaseConfig("jdbc:postgresql://127.0.0.1:1/none", "nobody", "nothing");

        assertThrows(DataAccessException.class, () -> AppContext.create(nowhere));
    }
}
