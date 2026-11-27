package com.degreeplanner.persistence;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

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

    private static final String FIND_ALL = "SELECT course_code, prerequisite_code FROM prerequisite";

    /**
     * A link that already exists is skipped (invariant I3: the links form a set). ON CONFLICT only covers the
     * primary key: an unknown course (foreign key) or a self-loop (CHECK) is still refused.
     */
    private static final String ADD = """
            INSERT INTO prerequisite (course_code, prerequisite_code) VALUES (?, ?)
            ON CONFLICT (course_code, prerequisite_code) DO NOTHING""";

    private static final String REMOVE = "DELETE FROM prerequisite WHERE course_code = ? AND prerequisite_code = ?";

    private final DataSource dataSource;

    /** @param dataSource where connections come from; see {@link DatabaseConfig#dataSource()} */
    public JdbcPrerequisiteDao(DataSource dataSource) {
        this.dataSource = Objects.requireNonNull(dataSource, "dataSource");
    }

    /** Sorted maps and sets ({@code TreeMap}, {@code TreeSet}): the same data always comes back in the same order. */
    @Override
    public Map<String, Set<String>> findAll() {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(FIND_ALL);
             ResultSet rows = statement.executeQuery()) {
            Map<String, Set<String>> links = new TreeMap<>();
            while (rows.next()) {
                String course = rows.getString("course_code");
                String prerequisite = rows.getString("prerequisite_code");
                links.computeIfAbsent(course, key -> new TreeSet<>()).add(prerequisite);
            }
            return links;
        } catch (SQLException e) {
            throw new DataAccessException("Could not read the prerequisite links", e);
        }
    }

    @Override
    public void add(String courseCode, String prerequisiteCode) {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(ADD)) {
            statement.setString(1, courseCode);
            statement.setString(2, prerequisiteCode);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException(
                    "Could not save the link: " + courseCode + " requires " + prerequisiteCode, e);
        }
    }

    @Override
    public void remove(String courseCode, String prerequisiteCode) {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(REMOVE)) {
            statement.setString(1, courseCode);
            statement.setString(2, prerequisiteCode);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException(
                    "Could not remove the link: " + courseCode + " requires " + prerequisiteCode, e);
        }
    }
}
