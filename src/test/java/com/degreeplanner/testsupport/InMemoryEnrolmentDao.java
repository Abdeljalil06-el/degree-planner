package com.degreeplanner.testsupport;

import com.degreeplanner.domain.Enrolment;
import com.degreeplanner.domain.EnrolmentStatus;
import com.degreeplanner.domain.Term;
import com.degreeplanner.persistence.DataAccessException;
import com.degreeplanner.persistence.EnrolmentDao;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * A fake {@link EnrolmentDao} that keeps the attempts in a list instead of PostgreSQL. Step 17 of the build order.
 *
 * <p>It follows the documented rules of the real DAO: one attempt per student, course, year and term (saving the
 * same attempt again updates its status), attempts come back in chronological order then by course code, an unknown
 * student or course is refused (foreign keys), and a course cannot be passed twice (unique index).
 */
public class InMemoryEnrolmentDao implements EnrolmentDao {

    /** Same order as the real DAO: by year, spring before autumn, then by course code. */
    private static final Comparator<Enrolment> CHRONOLOGICAL = Comparator.comparingInt(Enrolment::year)
            .thenComparing(attempt -> attempt.term() == Term.SPRING ? 0 : 1)
            .thenComparing(Enrolment::courseCode);

    /** The table {@code enrolment}. */
    private final List<Enrolment> attempts = new ArrayList<>();

    private final InMemoryStudentDao students;
    private final InMemoryCourseDao courses;

    /**
     * @param students the student fake of the same "database"; deleting a student there deletes their attempts here
     * @param courses  the course fake of the same "database"
     */
    public InMemoryEnrolmentDao(InMemoryStudentDao students, InMemoryCourseDao courses) {
        this.students = Objects.requireNonNull(students, "students");
        this.courses = Objects.requireNonNull(courses, "courses");
        students.enrolledIn(this);
    }

    @Override
    public List<Enrolment> findByStudent(String studentNumber) {
        return attempts.stream()
                .filter(attempt -> attempt.studentNumber().equals(studentNumber))
                .sorted(CHRONOLOGICAL)
                .toList();
    }

    @Override
    public void save(Enrolment enrolment) {
        String what = "Could not save the enrolment of " + enrolment.studentNumber() + " in " + enrolment.courseCode();
        if (students.findByNumber(enrolment.studentNumber()).isEmpty()) {
            throw new DataAccessException(what,
                    new IllegalArgumentException("foreign key: unknown student " + enrolment.studentNumber()));
        }
        if (courses.findByCode(enrolment.courseCode()).isEmpty()) {
            throw new DataAccessException(what,
                    new IllegalArgumentException("foreign key: unknown course " + enrolment.courseCode()));
        }
        if (enrolment.status() == EnrolmentStatus.PASSED && attempts.stream().anyMatch(attempt ->
                !sameAttempt(attempt, enrolment) && attempt.status() == EnrolmentStatus.PASSED
                        && attempt.studentNumber().equals(enrolment.studentNumber())
                        && attempt.courseCode().equals(enrolment.courseCode()))) {
            throw new DataAccessException(what,
                    new IllegalArgumentException("unique index: the course is already passed"));
        }
        delete(enrolment);
        attempts.add(enrolment);
    }

    @Override
    public void delete(Enrolment enrolment) {
        attempts.removeIf(attempt -> sameAttempt(attempt, enrolment));
    }

    /** ON DELETE CASCADE: called when a student is deleted. */
    void removeEveryAttemptOf(String studentNumber) {
        attempts.removeIf(attempt -> attempt.studentNumber().equals(studentNumber));
    }

    /** Same primary key: student, course, year and term. */
    private static boolean sameAttempt(Enrolment a, Enrolment b) {
        return a.studentNumber().equals(b.studentNumber()) && a.courseCode().equals(b.courseCode())
                && a.year() == b.year() && a.term() == b.term();
    }
}
