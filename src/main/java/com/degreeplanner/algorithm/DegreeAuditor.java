package com.degreeplanner.algorithm;

import com.degreeplanner.domain.Course;
import com.degreeplanner.domain.Enrolment;
import com.degreeplanner.domain.EnrolmentStatus;
import com.degreeplanner.domain.Programme;
import com.degreeplanner.domain.Term;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * The degree audit: which courses of a programme a student has completed, is taking, and still needs.
 *
 * <p>It is made of set operations over the student's attempts. A course passed in any attempt is completed.
 * Otherwise the latest attempt decides: in progress, or failed (then the course is missing and has to be retaken).
 * A course never attempted is missing too. Attempts at courses outside the programme are ignored. "One of"
 * prerequisites play no part: they decide when a course can be taken, not whether the programme requires it.
 *
 * <p>Step 17 of the build order.
 */
public final class DegreeAuditor {

    /** Oldest attempt first: by year, and spring (February to June) before autumn (September to December). */
    private static final Comparator<Enrolment> CHRONOLOGICAL = Comparator.comparingInt(Enrolment::year)
            .thenComparing(attempt -> attempt.term() == Term.SPRING ? 0 : 1);

    /** Private: every method is static. */
    private DegreeAuditor() {
    }

    /**
     * Audits one student.
     *
     * @param programme the student's programme: its courses are the requirements
     * @param courses   course code -> course, giving the credits of every course of the programme
     * @param attempts  every enrolment of the student, in any order
     * @return the completed, in-progress and missing courses, with their credits
     * @throws IllegalArgumentException if the attempts belong to several students, or if a course of the programme
     *                                  has no {@link Course} in {@code courses}
     */
    public static DegreeAudit audit(Programme programme, Map<String, Course> courses, List<Enrolment> attempts) {
        Set<String> students = new TreeSet<>();
        for (Enrolment attempt : attempts) {
            students.add(attempt.studentNumber());
        }
        if (students.size() > 1) {
            throw new IllegalArgumentException("the attempts of one student are needed, but got students " + students);
        }

        // Replay the attempts in time order: each one overwrites the status of the one before.
        List<Enrolment> inOrder = new ArrayList<>(attempts);
        inOrder.sort(CHRONOLOGICAL);
        Set<String> passed = new HashSet<>();
        Map<String, EnrolmentStatus> latest = new HashMap<>();
        for (Enrolment attempt : inOrder) {
            if (attempt.status() == EnrolmentStatus.PASSED) {
                passed.add(attempt.courseCode());
            }
            latest.put(attempt.courseCode(), attempt.status());
        }

        List<String> completed = new ArrayList<>();
        List<String> inProgress = new ArrayList<>();
        List<String> missing = new ArrayList<>();
        List<String> toRetake = new ArrayList<>();
        int completedCredits = 0;
        int inProgressCredits = 0;
        int totalCredits = 0;
        for (String code : programme.courseCodes()) {   // sorted by code
            int credits = creditsOf(courses, code);
            totalCredits += credits;
            if (passed.contains(code)) {
                completed.add(code);
                completedCredits += credits;
            } else if (latest.get(code) == EnrolmentStatus.IN_PROGRESS) {
                inProgress.add(code);
                inProgressCredits += credits;
            } else {
                missing.add(code);
                if (latest.get(code) == EnrolmentStatus.FAILED) {
                    toRetake.add(code);
                }
            }
        }
        return new DegreeAudit(programme.code(), completed, inProgress, missing, toRetake,
                completedCredits, inProgressCredits, totalCredits);
    }

    private static int creditsOf(Map<String, Course> courses, String code) {
        Course course = courses.get(code);
        if (course == null) {
            throw new IllegalArgumentException("no Course object, so no credits, for " + code);
        }
        return course.getCredits();
    }
}
