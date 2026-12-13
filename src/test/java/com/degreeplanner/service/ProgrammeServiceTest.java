package com.degreeplanner.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.degreeplanner.domain.Course;
import com.degreeplanner.domain.Programme;
import com.degreeplanner.testsupport.InMemoryCourseDao;
import com.degreeplanner.testsupport.InMemoryPrerequisiteDao;
import com.degreeplanner.testsupport.InMemoryProgrammeDao;

import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Specification of {@link ProgrammeService}, with in-memory fakes instead of PostgreSQL. */
class ProgrammeServiceTest {

    private ProgrammeService service;

    @BeforeEach
    void startWithThreeCoursesAndNoProgramme() {
        InMemoryCourseDao courseDao = new InMemoryCourseDao();
        PlannerService planner = new PlannerService(courseDao, new InMemoryPrerequisiteDao(courseDao));
        service = new ProgrammeService(new InMemoryProgrammeDao(courseDao), planner);
        courseDao.save(new Course("PROG1", "Programming 1", 6));
        courseDao.save(new Course("PROG2", "Programming 2", 6));
        courseDao.save(new Course("PROJ", "Final Project", 12));
    }

    @Test
    void savedProgrammeIsListedWithItsCourses() {
        Programme bachelor = new Programme("BSC", "Bachelor", Set.of("PROG1", "PROG2"));

        service.save(bachelor);

        assertEquals(List.of(bachelor), service.findAll());
    }

    @Test
    void programmeWithAnUnknownCourseIsRefusedAndNothingIsSaved() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> service.save(new Programme("BSC", "Bachelor", Set.of("PROG1", "NOPE"))));

        assertEquals("Unknown course in programme BSC: NOPE", e.getMessage());
        assertTrue(service.findAll().isEmpty());
    }

    @Test
    void savingAgainReplacesTheCourses() {
        service.save(new Programme("BSC", "Bachelor", Set.of("PROG1", "PROG2")));

        service.save(new Programme("BSC", "Bachelor", Set.of("PROJ")));

        assertEquals(Set.of("PROJ"), service.findAll().get(0).courseCodes());
    }

    @Test
    void deletedProgrammeIsGone() {
        service.save(new Programme("BSC", "Bachelor", Set.of("PROG1")));

        service.delete("BSC");

        assertTrue(service.findAll().isEmpty());
    }

    @Test
    void creditsOfAProgrammeAddUpItsCourses() {
        assertEquals(24, service.totalCredits(new Programme("BSC", "Bachelor", Set.of("PROG1", "PROG2", "PROJ"))));
    }
}
