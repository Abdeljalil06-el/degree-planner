package com.degreeplanner.algorithm;

import com.degreeplanner.domain.CalendarTerm;
import com.degreeplanner.domain.Course;
import com.degreeplanner.domain.Enrolment;
import com.degreeplanner.domain.EnrolmentStatus;
import com.degreeplanner.domain.PrerequisiteGraph;
import com.degreeplanner.domain.Programme;
import com.degreeplanner.domain.Student;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * The plan of a student until graduation, and the "what if" mode: fail or postpone courses, then compare the new
 * plan and graduation date with the old ones. Step 18 of the build order.
 *
 * <p>Nothing new is computed here: the degree audit (step 17) says which courses are done, the scheduler (steps 6
 * and 14) plans the others, and a "what if" changes the input of the scheduler and runs it again. The steps:
 * <ol>
 *   <li>audit: courses passed are done; courses in progress are assumed passed, unless the scenario fails them;</li>
 *   <li>plan the other courses of the programme, from the first term, on the graph of the programme only;</li>
 *   <li>postponed courses: each one may not start before the semester after the one it had in step 2, and the
 *       scheduler runs again with that rule;</li>
 *   <li>turn semester numbers into terms: semester {@code n} is in {@code first.plus(n - 1)}.</li>
 * </ol>
 * Nothing is saved: a "what if" is only a simulation.
 */
public final class GraduationForecaster {

    /** Private: every method is static. */
    private GraduationForecaster() {
    }

    /**
     * The term the plan of a student starts in: the term after their latest attempt, or their first term if they
     * have no attempt yet. It does not read the clock, so the result only depends on the data.
     */
    public static CalendarTerm firstPlannedTerm(Student student, List<Enrolment> attempts) {
        CalendarTerm latest = null;
        for (Enrolment attempt : attempts) {
            CalendarTerm term = new CalendarTerm(attempt.year(), attempt.term());
            if (latest == null || term.compareTo(latest) > 0) {
                latest = term;
            }
        }
        return latest == null ? new CalendarTerm(student.startYear(), student.startTerm()) : latest.next();
    }

    /**
     * The plan of the student as it is.
     *
     * @param programme             the student's programme: the courses to complete
     * @param graph                 the prerequisite graph of all courses
     * @param courses               course code -> course, giving credits and offering terms
     * @param attempts              every enrolment of the student
     * @param maxCreditsPerSemester the credit limit of one semester
     * @param first                 the term of semester 1 of the plan, see {@link #firstPlannedTerm}
     * @throws IllegalArgumentException if the programme has no courses, if a course of the programme requires
     *                                  courses outside of it, or for the reasons of {@link DegreeAuditor#audit} and
     *                                  {@link SemesterScheduler#schedule}
     */
    public static Forecast forecast(Programme programme, PrerequisiteGraph graph, Map<String, Course> courses,
                                    List<Enrolment> attempts, int maxCreditsPerSemester, CalendarTerm first) {
        return forecast(programme, graph, courses, attempts, maxCreditsPerSemester, first, WhatIfScenario.NONE);
    }

    /**
     * The plan as it is and the plan if the scenario happens, side by side. The parameters are those of
     * {@link #forecast}.
     *
     * @throws IllegalArgumentException if a failed course is not in progress, or if a postponed course is not
     *                                  still to plan; and for the reasons of {@link #forecast}
     */
    public static WhatIfResult whatIf(Programme programme, PrerequisiteGraph graph, Map<String, Course> courses,
                                      List<Enrolment> attempts, int maxCreditsPerSemester, CalendarTerm first,
                                      WhatIfScenario scenario) {
        return new WhatIfResult(
                forecast(programme, graph, courses, attempts, maxCreditsPerSemester, first),
                forecast(programme, graph, courses, attempts, maxCreditsPerSemester, first, scenario));
    }

    private static Forecast forecast(Programme programme, PrerequisiteGraph graph, Map<String, Course> courses,
                                     List<Enrolment> attempts, int maxCreditsPerSemester, CalendarTerm first,
                                     WhatIfScenario scenario) {
        // (1) what is done: passed, or in progress and not failed by the scenario
        DegreeAudit audit = DegreeAuditor.audit(programme, courses, attempts);
        for (String course : scenario.failed()) {
            if (!audit.inProgress().contains(course)) {
                throw new IllegalArgumentException(course + " is not in progress, so it cannot be failed");
            }
        }
        Set<String> done = new TreeSet<>(audit.completed());
        done.addAll(audit.inProgress());
        done.removeAll(scenario.failed());

        // (2) plan the rest of the programme
        PrerequisiteGraph programmeGraph = graph.restrictedTo(programme.courseCodes());
        List<Semester> plan = SemesterScheduler.schedule(programmeGraph, courses, maxCreditsPerSemester, done,
                first.term());

        // (3) a postponed course may not start before the semester after the one it just got
        if (!scenario.postponed().isEmpty()) {
            Map<String, Integer> semesterOf = new HashMap<>();
            for (Semester semester : plan) {
                semester.courses().forEach(course -> semesterOf.put(course, semester.number()));
            }
            Map<String, Integer> notBefore = new HashMap<>();
            for (String course : scenario.postponed()) {
                if (!semesterOf.containsKey(course)) {
                    throw new IllegalArgumentException(course + " is not planned, so it cannot be postponed");
                }
                notBefore.put(course, semesterOf.get(course) + 1);
            }
            plan = SemesterScheduler.schedule(programmeGraph, courses, maxCreditsPerSemester, done, first.term(),
                    notBefore);
        }

        // (4) the term each course is completed in: its passing (or current) attempt, or its planned semester
        Map<String, CalendarTerm> completedIn = new TreeMap<>();
        for (Enrolment attempt : attempts) {
            if (done.contains(attempt.courseCode()) && attempt.status() != EnrolmentStatus.FAILED) {
                completedIn.merge(attempt.courseCode(), new CalendarTerm(attempt.year(), attempt.term()),
                        (a, b) -> a.compareTo(b) >= 0 ? a : b);
            }
        }
        for (Semester semester : plan) {
            for (String course : semester.courses()) {
                completedIn.put(course, first.plus(semester.number() - 1));
            }
        }
        return new Forecast(first, plan, completedIn);
    }
}
