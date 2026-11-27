package com.degreeplanner.persistence;

import com.degreeplanner.domain.Course;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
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

    private static final String FIND_ALL = "SELECT code, name, credits FROM course ORDER BY code";

    private static final String FIND_BY_CODE = "SELECT code, name, credits FROM course WHERE code = ?";

    /** Insert, or update the existing row with the same code (PostgreSQL "upsert"), in one atomic statement. */
    private static final String SAVE = """
            INSERT INTO course (code, name, credits) VALUES (?, ?, ?)
            ON CONFLICT (code) DO UPDATE SET name = EXCLUDED.name, credits = EXCLUDED.credits""";

    /** Its prerequisite links are deleted by the database itself (ON DELETE CASCADE, migration V1). */
    private static final String DELETE = "DELETE FROM course WHERE code = ?";

    private final DataSource dataSource;

    /** @param dataSource where connections come from; see {@link DatabaseConfig#dataSource()} */
    public JdbcCourseDao(DataSource dataSource) {
        this.dataSource = Objects.requireNonNull(dataSource, "dataSource");
    }

    @Override
    public List<Course> findAll() {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(FIND_ALL);
             ResultSet rows = statement.executeQuery()) {
            List<Course> courses = new ArrayList<>();
            while (rows.next()) {
                courses.add(toCourse(rows));
            }
            return courses;
        } catch (SQLException e) {
            throw new DataAccessException("Could not read the courses", e);
        }
    }

    @Override
    public Optional<Course> findByCode(String code) {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(FIND_BY_CODE)) {
            statement.setString(1, code);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next() ? Optional.of(toCourse(rows)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not read course " + code, e);
        }
    }

    @Override
    public void save(Course course) {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(SAVE)) {
            statement.setString(1, course.getCode());
            statement.setString(2, course.getName());
            statement.setInt(3, course.getCredits());
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Could not save course " + course.getCode(), e);
        }
    }

    @Override
    public void delete(String code) {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(DELETE)) {
            statement.setString(1, code);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Could not delete course " + code, e);
        }
    }

    /** Builds a {@link Course} from the current row; its constructor checks the values once more. */
    private static Course toCourse(ResultSet row) throws SQLException {
        return new Course(row.getString("code"), row.getString("name"), row.getInt("credits"));
    }
}
