package com.degreeplanner.persistence;

import com.degreeplanner.domain.Course;
import com.degreeplanner.domain.Term;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

import javax.sql.DataSource;

/**
 * {@link CourseDao} backed by PostgreSQL through JDBC: the tables {@code course} and {@code course_offering} (the
 * terms in which each course is given).
 *
 * <p>Values are always passed as parameters ({@code ?}), never concatenated into the SQL, which prevents SQL
 * injection. Saving writes the course and its terms in one transaction. Every {@code SQLException} is wrapped in a
 * {@link DataAccessException}. Tested by {@code JdbcCourseDaoIT} against a real database.
 */
public class JdbcCourseDao implements CourseDao {

    /** One row per (course, term); a LEFT JOIN, so a course without any term would still be read. */
    private static final String FIND_ALL = """
            SELECT c.code, c.name, c.credits, o.term
            FROM course c LEFT JOIN course_offering o ON o.course_code = c.code
            ORDER BY c.code, o.term""";

    private static final String FIND_BY_CODE = """
            SELECT c.code, c.name, c.credits, o.term
            FROM course c LEFT JOIN course_offering o ON o.course_code = c.code
            WHERE c.code = ?""";

    /** Insert, or update the existing row with the same code (PostgreSQL "upsert"). */
    private static final String SAVE = """
            INSERT INTO course (code, name, credits) VALUES (?, ?, ?)
            ON CONFLICT (code) DO UPDATE SET name = EXCLUDED.name, credits = EXCLUDED.credits""";

    private static final String DELETE_TERMS = "DELETE FROM course_offering WHERE course_code = ?";

    private static final String INSERT_TERM = "INSERT INTO course_offering (course_code, term) VALUES (?, ?)";

    /** Its terms and requirement groups are deleted by the database itself (ON DELETE CASCADE, migrations). */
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
            return toCourses(rows);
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
                return toCourses(rows).stream().findFirst();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not read course " + code, e);
        }
    }

    /** Inserts or updates the course, then replaces its terms: all in one transaction. */
    @Override
    public void save(Course course) {
        Transactions.inTransaction(dataSource, "Could not save course " + course.getCode(), connection -> {
            try (PreparedStatement upsert = connection.prepareStatement(SAVE)) {
                upsert.setString(1, course.getCode());
                upsert.setString(2, course.getName());
                upsert.setInt(3, course.getCredits());
                upsert.executeUpdate();
            }
            try (PreparedStatement clear = connection.prepareStatement(DELETE_TERMS)) {
                clear.setString(1, course.getCode());
                clear.executeUpdate();
            }
            try (PreparedStatement insert = connection.prepareStatement(INSERT_TERM)) {
                for (Term term : course.getOfferedIn()) {
                    insert.setString(1, course.getCode());
                    insert.setString(2, term.name());
                    insert.addBatch();
                }
                insert.executeBatch();
            }
            return null;
        });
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

    /** One {@link Course} per code, with every term of its rows, in the order of the rows. */
    private static List<Course> toCourses(ResultSet rows) throws SQLException {
        Map<String, CourseRows> byCode = new LinkedHashMap<>();
        while (rows.next()) {
            CourseRows course = byCode.computeIfAbsent(rows.getString("code"), code -> new CourseRows());
            course.name = rows.getString("name");
            course.credits = rows.getInt("credits");
            String term = rows.getString("term");
            if (term != null) {
                course.terms.add(Term.valueOf(term));
            }
        }
        List<Course> courses = new ArrayList<>();
        for (Map.Entry<String, CourseRows> entry : byCode.entrySet()) {
            CourseRows course = entry.getValue();
            if (course.terms.isEmpty()) {
                throw new DataAccessException("Invalid data: course " + entry.getKey() + " is given in no term",
                        null);
            }
            courses.add(new Course(entry.getKey(), course.name, course.credits, course.terms));
        }
        return courses;
    }

    /** The rows of one course while they are read. */
    private static final class CourseRows {
        private String name;
        private int credits;
        private final Set<Term> terms = EnumSet.noneOf(Term.class);
    }
}
