package com.degreeplanner.testsupport;

import com.degreeplanner.domain.Student;
import com.degreeplanner.persistence.DataAccessException;
import com.degreeplanner.persistence.StudentDao;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeMap;

/**
 * A fake {@link StudentDao} that keeps students in a map instead of PostgreSQL. Step 17 of the build order.
 *
 * <p>It follows the documented rules of the real DAO: students come back ordered by number, saving an existing
 * number updates the student, an unknown programme is refused (foreign key), and deleting a student deletes their
 * enrolments (ON DELETE CASCADE) once an {@link InMemoryEnrolmentDao} is built on this fake.
 */
public class InMemoryStudentDao implements StudentDao {

    /** The table {@code student}: number -> student, sorted by number. */
    private final Map<String, Student> students = new TreeMap<>();

    private final InMemoryProgrammeDao programmes;

    /** The enrolments of the same "database", once an {@link InMemoryEnrolmentDao} is built on this fake. */
    private InMemoryEnrolmentDao enrolments;

    /** @param programmes the programme fake of the same "database"; it is told about this fake */
    public InMemoryStudentDao(InMemoryProgrammeDao programmes) {
        this.programmes = Objects.requireNonNull(programmes, "programmes");
        programmes.followedBy(this);
    }

    @Override
    public List<Student> findAll() {
        return List.copyOf(students.values());
    }

    @Override
    public Optional<Student> findByNumber(String number) {
        return Optional.ofNullable(students.get(number));
    }

    @Override
    public void save(Student student) {
        if (programmes.findByCode(student.programmeCode()).isEmpty()) {
            throw new DataAccessException("Could not save the student " + student.number(),
                    new IllegalArgumentException("foreign key: unknown programme " + student.programmeCode()));
        }
        students.put(student.number(), student);
    }

    @Override
    public void delete(String number) {
        if (students.remove(number) != null && enrolments != null) {
            enrolments.removeEveryAttemptOf(number);
        }
    }

    /** True when at least one student follows this programme. */
    boolean anyFollows(String programmeCode) {
        return students.values().stream().anyMatch(student -> student.programmeCode().equals(programmeCode));
    }

    /** Called by the {@link InMemoryEnrolmentDao} constructor. */
    void enrolledIn(InMemoryEnrolmentDao enrolments) {
        this.enrolments = enrolments;
    }
}
