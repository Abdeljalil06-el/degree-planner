package com.degreeplanner.service;

import static com.degreeplanner.domain.Term.AUTUMN;
import static com.degreeplanner.domain.Term.SPRING;
import static com.degreeplanner.testsupport.TestGraphs.guideCourses;
import static com.degreeplanner.testsupport.TestGraphs.guideExample;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.degreeplanner.algorithm.PlanViolation;
import com.degreeplanner.algorithm.Semester;
import com.degreeplanner.domain.Course;
import com.degreeplanner.domain.PrerequisiteGraph;
import com.degreeplanner.testsupport.InMemoryCourseDao;
import com.degreeplanner.testsupport.InMemoryPrerequisiteDao;

import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Specification of {@link PlannerService}, written test-first in step 9.
 *
 * <p>The service is built with {@code InMemoryCourseDao} and {@code InMemoryPrerequisiteDao}
 * (package {@code testsupport}), so these tests need no database. Every test starts from an empty "database";
 * most of them first save the guide example (8 courses, 7 links) through the service.
 */
class PlannerServiceTest {

    private InMemoryCourseDao courseDao;
    private InMemoryPrerequisiteDao prerequisiteDao;
    private PlannerService service;

    @BeforeEach
    void startFromAnEmptyDatabase() {
        courseDao = new InMemoryCourseDao();
        prerequisiteDao = new InMemoryPrerequisiteDao(courseDao);
        service = new PlannerService(courseDao, prerequisiteDao);
    }

    // ------------------------------------------------------------------ courses

    @Test
    void savedCourseIsListed() {
        saveGuideExample();

        List<Course> courses = service.findAllCourses();

        assertEquals(List.of("ALGO", "DB", "ENG", "MATH1", "MATH2", "PROG1", "PROG2", "PROJ"), codesOf(courses));
        Course proj = courses.get(7);
        assertEquals("Final Project", proj.getName());
        assertEquals(12, proj.getCredits());
    }

    @Test
    void savingAnExistingCodeUpdatesTheCourse() {
        service.saveCourse(new Course("ENG", "English", 3));
        service.saveCourse(new Course("ENG", "Academic English", 4));

        List<Course> courses = service.findAllCourses();

        assertEquals(1, courses.size());
        assertEquals("Academic English", courses.get(0).getName());
        assertEquals(4, courses.get(0).getCredits());
    }

    @Test
    void deletingACourseAlsoDeletesItsLinks() {
        saveGuideExample();

        service.deleteCourse("ALGO");

        assertEquals(List.of("DB", "ENG", "MATH1", "MATH2", "PROG1", "PROG2", "PROJ"),
                codesOf(service.findAllCourses()));
        // Gone: ALGO requires PROG2, ALGO requires MATH1, PROJ requires ALGO.
        assertEquals(Map.of(
                "PROG2", Set.of("PROG1"),
                "MATH2", Set.of("MATH1"),
                "DB", Set.of("PROG1"),
                "PROJ", Set.of("DB")), prerequisiteDao.findAll());
    }

    // ------------------------------------------------------------------ prerequisites

    @Test
    void loadedGraphContainsEveryCourseAndLink() {
        saveGuideExample();

        PrerequisiteGraph graph = service.loadGraph();

        PrerequisiteGraph expected = guideExample();
        assertEquals(expected.getCourses(), graph.getCourses());   // ENG too, although it has no link
        for (String course : expected.getCourses()) {
            assertEquals(expected.getPrerequisites(course), graph.getPrerequisites(course),
                    "prerequisites of " + course);
        }
    }

    @Test
    void linkThatKeepsTheGraphAcyclicIsSaved() {
        saveGuideExample();

        service.addPrerequisite("PROJ", "ENG");

        assertEquals(Set.of("ALGO", "DB", "ENG"), prerequisiteDao.findAll().get("PROJ"));
    }

    @Test
    void linkThatClosesACycleIsRefusedAndNothingIsSaved() {
        saveGuideExample();

        assertThrows(CycleDetectedException.class, () -> service.addPrerequisite("PROG1", "ALGO"));

        assertEquals(guideLinks(), prerequisiteDao.findAll());
    }

    @Test
    void refusalCarriesTheCycleAlgoProg1Prog2Algo() {
        saveGuideExample();

        CycleDetectedException refusal = assertThrows(CycleDetectedException.class,
                () -> service.addPrerequisite("PROG1", "ALGO"));

        assertEquals(List.of("ALGO", "PROG1", "PROG2", "ALGO"), refusal.getCycle());
        assertEquals("Cycle: ALGO -> PROG1 -> PROG2 -> ALGO", refusal.getMessage());
    }

    @Test
    void linkToUnknownCourseIsRefused() {
        saveGuideExample();

        assertThrows(IllegalArgumentException.class, () -> service.addPrerequisite("PROJ", "PHYS"));
        assertThrows(IllegalArgumentException.class, () -> service.addPrerequisite("PHYS", "PROG1"));

        assertEquals(guideLinks(), prerequisiteDao.findAll());
    }

    @Test
    void courseCannotRequireItself() {
        saveGuideExample();

        assertThrows(IllegalArgumentException.class, () -> service.addPrerequisite("ALGO", "ALGO"));

        assertEquals(guideLinks(), prerequisiteDao.findAll());
    }

    @Test
    void removedLinkIsNoLongerInTheGraph() {
        saveGuideExample();

        service.removePrerequisite("PROJ", "DB");

        PrerequisiteGraph graph = service.loadGraph();
        assertEquals(Set.of("ALGO"), graph.getPrerequisites("PROJ"));
        assertEquals(Set.of(), graph.getDependents("DB"));
        assertTrue(graph.getCourses().contains("DB"), "only the link is removed, not the course");
    }

    @Test
    void storedOneOfGroupIsLoadedAsOneOf() {
        for (String code : List.of("ALGO", "MATH1", "MATH2", "PROG2")) {
            service.saveCourse(new Course(code, "Course " + code, 6));
        }
        prerequisiteDao.addGroup("ALGO", Set.of("PROG2"));
        prerequisiteDao.addGroup("ALGO", Set.of("MATH1", "MATH2"));

        PrerequisiteGraph graph = service.loadGraph();

        // Loaded as two plain prerequisites, MATH1 and MATH2 would both be required: the group must stay a group.
        assertEquals(List.of(Set.of("MATH1", "MATH2"), Set.of("PROG2")), graph.getRequirementGroups("ALGO"));
    }

    @Test
    void requirementWithAlternativesIsSavedAsOneGroup() {
        saveGuideExample();

        service.addRequirement("PROJ", Set.of("ENG", "MATH2"));

        assertTrue(service.loadGraph().getRequirementGroups("PROJ").contains(Set.of("ENG", "MATH2")));
    }

    @Test
    void requirementClosingACycleThroughAnAlternativeIsRefusedAndNothingIsSaved() {
        saveGuideExample();

        // PROG1 requires ALGO or ENG: through ALGO, PROG1 would have to come after itself.
        assertThrows(CycleDetectedException.class, () -> service.addRequirement("PROG1", Set.of("ALGO", "ENG")));

        assertEquals(List.of(), service.loadGraph().getRequirementGroups("PROG1"));
    }

    @Test
    void removedRequirementIsNoLongerInTheGraph() {
        saveGuideExample();
        service.addRequirement("PROJ", Set.of("ENG", "MATH2"));

        service.removeRequirement("PROJ", Set.of("ENG", "MATH2"));

        assertFalse(service.loadGraph().getRequirementGroups("PROJ").contains(Set.of("ENG", "MATH2")));
    }

    // ------------------------------------------------------------------ analysis

    @Test
    void earliestSemestersComeFromTheSavedCurriculum() {
        saveGuideExample();

        Map<String, Integer> earliest = service.earliestSemesters();

        assertEquals(1, earliest.get("PROG1"));
        assertEquals(2, earliest.get("PROG2"));
        assertEquals(3, earliest.get("ALGO"));
        assertEquals(4, earliest.get("PROJ"));
    }

    @Test
    void courseOrderCriticalPathAndSlackComeFromTheSavedCurriculum() {
        saveGuideExample();

        assertEquals(List.of("ENG", "MATH1", "MATH2", "PROG1", "DB", "PROG2", "ALGO", "PROJ"), service.courseOrder());
        assertEquals(List.of("PROG1", "PROG2", "ALGO", "PROJ"), service.criticalPath());
        assertEquals(Map.of("PROG1", 0, "MATH1", 1, "ENG", 3, "PROG2", 0, "MATH2", 2, "DB", 1, "ALGO", 0, "PROJ", 0),
                service.slack());
    }

    @Test
    void planContainsSemestersCriticalPathAndLowerBound() {
        saveGuideExample();

        DegreePlan plan = service.planDegree(15, Set.of());

        assertEquals(List.of(
                new Semester(1, AUTUMN, List.of("PROG1", "MATH1", "ENG"), 15),
                new Semester(2, SPRING, List.of("PROG2", "DB"), 12),
                new Semester(3, AUTUMN, List.of("ALGO", "MATH2"), 12),
                new Semester(4, SPRING, List.of("PROJ"), 12)), plan.semesters());
        assertEquals(List.of("PROG1", "PROG2", "ALGO", "PROJ"), plan.criticalPath());
        assertEquals(4, plan.lowerBound());
    }

    @Test
    void planSkipsPassedCourses() {
        saveGuideExample();

        DegreePlan plan = service.planDegree(15, Set.of("PROG1", "MATH1", "ENG"));

        assertEquals(List.of(
                new Semester(1, AUTUMN, List.of("PROG2", "DB"), 12),
                new Semester(2, SPRING, List.of("ALGO", "MATH2"), 12),
                new Semester(3, AUTUMN, List.of("PROJ"), 12)), plan.semesters());
        // Left: 36 credits, so ceil(36 / 15) = 3; longest chain left: PROG2 -> ALGO -> PROJ = 3.
        assertEquals(3, plan.lowerBound());
    }

    @Test
    void planCanStartInSpring() {
        // Step 14. The DAOs do not store offering terms yet (step 15), so every course is given in both terms:
        // the same courses, only the terms of the semesters change.
        saveGuideExample();

        DegreePlan plan = service.planDegree(15, Set.of(), SPRING);

        assertEquals(List.of(
                new Semester(1, SPRING, List.of("PROG1", "MATH1", "ENG"), 15),
                new Semester(2, AUTUMN, List.of("PROG2", "DB"), 12),
                new Semester(3, SPRING, List.of("ALGO", "MATH2"), 12),
                new Semester(4, AUTUMN, List.of("PROJ"), 12)), plan.semesters());
        assertEquals(4, plan.lowerBound());
    }

    // ------------------------------------------------------------------ plan validation (step 19)

    @Test
    void validatePlanChecksTheStoredCurriculum() {
        saveGuideExample();
        List<List<String>> valid = List.of(
                List.of("PROG1", "MATH1", "ENG"), List.of("PROG2", "DB", "MATH2"), List.of("ALGO"), List.of("PROJ"));
        List<List<String>> algoDragged = List.of(
                List.of("PROG1", "MATH1", "ENG"), List.of("PROG2", "DB", "MATH2", "ALGO"), List.of(), List.of("PROJ"));

        assertEquals(List.of(), service.validatePlan(18, Set.of(), AUTUMN, valid));
        assertEquals(List.of(PlanViolation.Rule.PREREQUISITE, PlanViolation.Rule.CREDIT_LIMIT),
                service.validatePlan(18, Set.of(), AUTUMN, algoDragged).stream().map(PlanViolation::rule).toList());
    }

    @Test
    void validatePlanCountsPassedCourses() {
        saveGuideExample();
        List<List<String>> rest = List.of(List.of("PROG2", "DB", "MATH2"), List.of("ALGO"), List.of("PROJ"));

        assertEquals(List.of(), service.validatePlan(18, Set.of("PROG1", "MATH1", "ENG"), AUTUMN, rest));
    }

    // ------------------------------------------------------------------ helpers

    /** Saves the guide example through the service: its 8 courses, then its 7 links. */
    private void saveGuideExample() {
        guideCourses().values().forEach(service::saveCourse);
        PrerequisiteGraph example = guideExample();
        for (String course : example.getCourses()) {
            for (String prerequisite : example.getPrerequisites(course)) {
                service.addPrerequisite(course, prerequisite);
            }
        }
    }

    /** The 7 links of the guide example, as {@code PrerequisiteDao.findAll} returns them. */
    private static Map<String, Set<String>> guideLinks() {
        return Map.of(
                "PROG2", Set.of("PROG1"),
                "MATH2", Set.of("MATH1"),
                "DB", Set.of("PROG1"),
                "ALGO", Set.of("MATH1", "PROG2"),
                "PROJ", Set.of("ALGO", "DB"));
    }

    private static List<String> codesOf(List<Course> courses) {
        return courses.stream().map(Course::getCode).toList();
    }
}
