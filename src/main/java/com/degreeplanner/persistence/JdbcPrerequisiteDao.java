package com.degreeplanner.persistence;

import java.util.Map;
import java.util.Set;

import javax.sql.DataSource;

/**
 * {@link PrerequisiteDao} backed by PostgreSQL through JDBC.
 *
 * <p>Same rules as {@link JdbcCourseDao}: one {@code PreparedStatement} per method, try-with-resources, and every
 * {@code SQLException} wrapped in a {@link DataAccessException}. The database constraints (foreign keys, primary
 * key, {@code CHECK (course_code <> prerequisite_code)}) are the last guard behind the checks done in Java.
 * Step 8 of the build order; tested by {@code JdbcPrerequisiteDaoIT} against a real database.
 */
public class JdbcPrerequisiteDao implements PrerequisiteDao {

    private final DataSource dataSource;

    /** @param dataSource where connections come from; see {@link DatabaseConfig#dataSource()} */
    public JdbcPrerequisiteDao(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public Map<String, Set<String>> findAll() {
        throw new UnsupportedOperationException("Not implemented yet (step 8)");
    }

    @Override
    public void add(String courseCode, String prerequisiteCode) {
        throw new UnsupportedOperationException("Not implemented yet (step 8)");
    }

    @Override
    public void remove(String courseCode, String prerequisiteCode) {
        throw new UnsupportedOperationException("Not implemented yet (step 8)");
    }
}
