package com.degreeplanner.persistence;

import com.degreeplanner.domain.Programme;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;

import javax.sql.DataSource;

/**
 * {@link ProgrammeDao} backed by PostgreSQL through JDBC: the tables {@code programme} and {@code programme_course}.
 * Saving writes the programme and its list of courses in one transaction. Tested by {@code JdbcProgrammeDaoIT}.
 */
public class JdbcProgrammeDao implements ProgrammeDao {

    /** One row per (programme, course); a LEFT JOIN, so a programme without courses is read too. */
    private static final String FIND_ALL = """
            SELECT p.code, p.name, pc.course_code
            FROM programme p LEFT JOIN programme_course pc ON pc.programme_code = p.code
            ORDER BY p.code""";

    private static final String FIND_BY_CODE = """
            SELECT p.code, p.name, pc.course_code
            FROM programme p LEFT JOIN programme_course pc ON pc.programme_code = p.code
            WHERE p.code = ?""";

    private static final String SAVE = """
            INSERT INTO programme (code, name) VALUES (?, ?)
            ON CONFLICT (code) DO UPDATE SET name = EXCLUDED.name""";

    private static final String DELETE_COURSES = "DELETE FROM programme_course WHERE programme_code = ?";

    private static final String INSERT_COURSE = "INSERT INTO programme_course (programme_code, course_code) VALUES (?, ?)";

    /** Its list of courses goes with it (ON DELETE CASCADE); refused while students follow it (ON DELETE RESTRICT). */
    private static final String DELETE = "DELETE FROM programme WHERE code = ?";

    private final DataSource dataSource;

    /** @param dataSource where connections come from; see {@link DatabaseConfig#dataSource()} */
    public JdbcProgrammeDao(DataSource dataSource) {
        this.dataSource = Objects.requireNonNull(dataSource, "dataSource");
    }

    @Override
    public List<Programme> findAll() {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(FIND_ALL);
             ResultSet rows = statement.executeQuery()) {
            return toProgrammes(rows);
        } catch (SQLException e) {
            throw new DataAccessException("Could not read the programmes", e);
        }
    }

    @Override
    public Optional<Programme> findByCode(String code) {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(FIND_BY_CODE)) {
            statement.setString(1, code);
            try (ResultSet rows = statement.executeQuery()) {
                return toProgrammes(rows).stream().findFirst();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not read programme " + code, e);
        }
    }

    @Override
    public void save(Programme programme) {
        Transactions.inTransaction(dataSource, "Could not save programme " + programme.code(), connection -> {
            try (PreparedStatement upsert = connection.prepareStatement(SAVE)) {
                upsert.setString(1, programme.code());
                upsert.setString(2, programme.name());
                upsert.executeUpdate();
            }
            try (PreparedStatement clear = connection.prepareStatement(DELETE_COURSES)) {
                clear.setString(1, programme.code());
                clear.executeUpdate();
            }
            try (PreparedStatement insert = connection.prepareStatement(INSERT_COURSE)) {
                for (String course : programme.courseCodes()) {
                    insert.setString(1, programme.code());
                    insert.setString(2, course);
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
            throw new DataAccessException("Could not delete programme " + code, e);
        }
    }

    /** One {@link Programme} per code, with every course of its rows, in the order of the rows. */
    private static List<Programme> toProgrammes(ResultSet rows) throws SQLException {
        Map<String, String> names = new LinkedHashMap<>();
        Map<String, Set<String>> courses = new LinkedHashMap<>();
        while (rows.next()) {
            String code = rows.getString("code");
            names.put(code, rows.getString("name"));
            Set<String> itsCourses = courses.computeIfAbsent(code, key -> new TreeSet<>());
            String course = rows.getString("course_code");
            if (course != null) {
                itsCourses.add(course);
            }
        }
        List<Programme> programmes = new ArrayList<>();
        names.forEach((code, name) -> programmes.add(new Programme(code, name, courses.get(code))));
        return programmes;
    }
}
