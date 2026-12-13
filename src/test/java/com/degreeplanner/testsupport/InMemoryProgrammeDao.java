package com.degreeplanner.testsupport;

import com.degreeplanner.domain.Programme;
import com.degreeplanner.persistence.DataAccessException;
import com.degreeplanner.persistence.ProgrammeDao;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeMap;

/**
 * A fake {@link ProgrammeDao} that keeps programmes in a map instead of PostgreSQL. Step 17 of the build order.
 *
 * <p>It follows the documented rules of the real DAO: programmes come back ordered by code, saving an existing code
 * replaces its name and course list, a programme naming an unknown course is refused (foreign key), and a programme
 * that students follow cannot be deleted. Build it with the course fake of the same "database"; an
 * {@link InMemoryStudentDao} built on it connects itself, for the delete rule.
 */
public class InMemoryProgrammeDao implements ProgrammeDao {

    /** The tables {@code programme} and {@code programme_course}: code -> programme, sorted by code. */
    private final Map<String, Programme> programmes = new TreeMap<>();

    private final InMemoryCourseDao courses;

    /** The students of the same "database", once an {@link InMemoryStudentDao} is built on this fake. */
    private InMemoryStudentDao students;

    public InMemoryProgrammeDao(InMemoryCourseDao courses) {
        this.courses = Objects.requireNonNull(courses, "courses");
    }

    @Override
    public List<Programme> findAll() {
        return List.copyOf(programmes.values());
    }

    @Override
    public Optional<Programme> findByCode(String code) {
        return Optional.ofNullable(programmes.get(code));
    }

    @Override
    public void save(Programme programme) {
        for (String course : programme.courseCodes()) {
            if (courses.findByCode(course).isEmpty()) {
                throw new DataAccessException("Could not save the programme " + programme.code(),
                        new IllegalArgumentException("foreign key: unknown course " + course));
            }
        }
        programmes.put(programme.code(), programme);
    }

    @Override
    public void delete(String code) {
        if (students != null && students.anyFollows(code)) {
            throw new DataAccessException("Could not delete the programme " + code,
                    new IllegalStateException("foreign key: students still follow it"));
        }
        programmes.remove(code);
    }

    /** Called by the {@link InMemoryStudentDao} constructor. */
    void followedBy(InMemoryStudentDao students) {
        this.students = students;
    }
}
