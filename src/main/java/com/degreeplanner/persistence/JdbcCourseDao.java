package com.degreeplanner.persistence;

import com.degreeplanner.domain.Course;

import java.util.List;
import java.util.Optional;

import javax.sql.DataSource;

/**
 * {@link CourseDao} backed by PostgreSQL through JDBC.
 *
 * <p>Every method takes a connection from the {@link DataSource}, runs one {@code PreparedStatement} and closes
 * both with try-with-resources. Values are always passed as parameters ({@code ?}), never concatenated into the
 * SQL, which prevents SQL injection. A {@code SQLException} is wrapped in a {@link DataAccessException}.
 * Step 8 of the build order; tested by {@code JdbcCourseDaoIT} against a real database.
 */
public class JdbcCourseDao implements CourseDao {

    private final DataSource dataSource;

    /** @param dataSource where connections come from; see {@link DatabaseConfig#dataSource()} */
    public JdbcCourseDao(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public List<Course> findAll() {
        throw new UnsupportedOperationException("Not implemented yet (step 8)");
    }

    @Override
    public Optional<Course> findByCode(String code) {
        throw new UnsupportedOperationException("Not implemented yet (step 8)");
    }

    @Override
    public void save(Course course) {
        throw new UnsupportedOperationException("Not implemented yet (step 8)");
    }

    @Override
    public void delete(String code) {
        throw new UnsupportedOperationException("Not implemented yet (step 8)");
    }
}
