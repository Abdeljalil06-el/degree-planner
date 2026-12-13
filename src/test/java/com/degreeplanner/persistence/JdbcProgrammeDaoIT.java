package com.degreeplanner.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.degreeplanner.domain.Course;
import com.degreeplanner.domain.Programme;
import com.degreeplanner.domain.Student;
import com.degreeplanner.domain.Term;
import com.degreeplanner.testsupport.TestDatabase;

import java.sql.SQLException;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/** Integration tests of {@link JdbcProgrammeDao} against a real PostgreSQL database. */
@Tag("integration")
class JdbcProgrammeDaoIT {

    private final CourseDao courses = new JdbcCourseDao(TestDatabase.dataSource());
    private final ProgrammeDao programmes = new JdbcProgrammeDao(TestDatabase.dataSource());
    private final StudentDao students = new JdbcStudentDao(TestDatabase.dataSource());

    @BeforeEach
    void startWithThreeCoursesAndNoProgramme() throws SQLException {
        TestDatabase.deleteAllRows();
        for (String code : List.of("MATH1", "PROG1", "PROG2")) {
            courses.save(new Course(code, "Course " + code, 6));
        }
    }

    @Test
    void savedProgrammeIsFoundWithItsCourses() {
        Programme bachelor = new Programme("BSC-CS", "Bachelor of Computer Science", Set.of("PROG1", "PROG2"));

        programmes.save(bachelor);

        assertEquals(bachelor, programmes.findByCode("BSC-CS").orElseThrow());
    }

    @Test
    void unknownCodeIsNotFound() {
        assertTrue(programmes.findByCode("NOPE").isEmpty());
    }

    @Test
    void findAllReturnsProgrammesOrderedByCodeEvenWithoutCourses() {
        programmes.save(new Programme("MSC", "Master", Set.of()));
        programmes.save(new Programme("BSC", "Bachelor", Set.of("MATH1")));

        assertEquals(List.of(new Programme("BSC", "Bachelor", Set.of("MATH1")), new Programme("MSC", "Master", Set.of())),
                programmes.findAll());
    }

    @Test
    void savingAgainUpdatesTheNameAndReplacesTheCourses() {
        programmes.save(new Programme("BSC", "Bachelor", Set.of("PROG1", "PROG2")));

        programmes.save(new Programme("BSC", "Bachelor of Science", Set.of("MATH1")));

        assertEquals(List.of(new Programme("BSC", "Bachelor of Science", Set.of("MATH1"))), programmes.findAll());
    }

    @Test
    void programmeWithAnUnknownCourseIsRefusedAndNothingIsSaved() {
        assertThrows(DataAccessException.class,
                () -> programmes.save(new Programme("BSC", "Bachelor", Set.of("PROG1", "NOPE"))));

        assertTrue(programmes.findAll().isEmpty(), "the programme row was rolled back with its courses");
    }

    @Test
    void deletingAProgrammeKeepsItsCourses() {
        programmes.save(new Programme("BSC", "Bachelor", Set.of("PROG1")));

        programmes.delete("BSC");

        assertTrue(programmes.findAll().isEmpty());
        assertTrue(courses.findByCode("PROG1").isPresent());
    }

    @Test
    void deletingACourseRemovesItFromTheProgrammes() {
        programmes.save(new Programme("BSC", "Bachelor", Set.of("PROG1", "PROG2")));

        courses.delete("PROG1");

        assertEquals(Set.of("PROG2"), programmes.findByCode("BSC").orElseThrow().courseCodes());
    }

    @Test
    void programmeFollowedByStudentsCannotBeDeleted() {
        programmes.save(new Programme("BSC", "Bachelor", Set.of("PROG1")));
        students.save(new Student("S1", "Amina", "BSC", 2026, Term.AUTUMN));

        assertThrows(DataAccessException.class, () -> programmes.delete("BSC"));

        assertTrue(programmes.findByCode("BSC").isPresent());
    }
}
