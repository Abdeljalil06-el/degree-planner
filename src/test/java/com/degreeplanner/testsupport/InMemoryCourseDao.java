package com.degreeplanner.testsupport;

import com.degreeplanner.domain.Course;
import com.degreeplanner.persistence.CourseDao;

import java.util.List;
import java.util.Optional;

/**
 * A fake {@link CourseDao} that keeps courses in a map instead of PostgreSQL.
 *
 * <p>It lets {@code PlannerServiceTest} run in milliseconds without a database, and lets a test check what was
 * saved. It must behave like the real DAO (including deleting a course's links), otherwise the service tests prove
 * nothing. Step 9 of the build order.
 */
public class InMemoryCourseDao implements CourseDao {

    @Override
    public List<Course> findAll() {
        throw new UnsupportedOperationException("Not implemented yet (step 9)");
    }

    @Override
    public Optional<Course> findByCode(String code) {
        throw new UnsupportedOperationException("Not implemented yet (step 9)");
    }

    @Override
    public void save(Course course) {
        throw new UnsupportedOperationException("Not implemented yet (step 9)");
    }

    @Override
    public void delete(String code) {
        throw new UnsupportedOperationException("Not implemented yet (step 9)");
    }
}
