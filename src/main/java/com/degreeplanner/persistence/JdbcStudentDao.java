package com.degreeplanner.persistence;

import com.degreeplanner.domain.Student;
import com.degreeplanner.domain.Term;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import javax.sql.DataSource;

/** {@link StudentDao} backed by PostgreSQL through JDBC: the table {@code student}. Tested by {@code JdbcStudentDaoIT}. */
public class JdbcStudentDao implements StudentDao {

    private static final String COLUMNS = "student_number, name, programme_code, start_year, start_term";

    private static final String FIND_ALL = "SELECT " + COLUMNS + " FROM student ORDER BY student_number";

    private static final String FIND_BY_NUMBER = "SELECT " + COLUMNS + " FROM student WHERE student_number = ?";

    private static final String SAVE = """
            INSERT INTO student (student_number, name, programme_code, start_year, start_term) VALUES (?, ?, ?, ?, ?)
            ON CONFLICT (student_number) DO UPDATE SET name = EXCLUDED.name, programme_code = EXCLUDED.programme_code,
                start_year = EXCLUDED.start_year, start_term = EXCLUDED.start_term""";

    /** Their enrolments and plans go with them (ON DELETE CASCADE). */
    private static final String DELETE = "DELETE FROM student WHERE student_number = ?";

    private final DataSource dataSource;

    /** @param dataSource where connections come from; see {@link DatabaseConfig#dataSource()} */
    public JdbcStudentDao(DataSource dataSource) {
        this.dataSource = Objects.requireNonNull(dataSource, "dataSource");
    }

    @Override
    public List<Student> findAll() {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(FIND_ALL);
             ResultSet rows = statement.executeQuery()) {
            List<Student> students = new ArrayList<>();
            while (rows.next()) {
                students.add(toStudent(rows));
            }
            return students;
        } catch (SQLException e) {
            throw new DataAccessException("Could not read the students", e);
        }
    }

    @Override
    public Optional<Student> findByNumber(String number) {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(FIND_BY_NUMBER)) {
            statement.setString(1, number);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next() ? Optional.of(toStudent(rows)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not read student " + number, e);
        }
    }

    @Override
    public void save(Student student) {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(SAVE)) {
            statement.setString(1, student.number());
            statement.setString(2, student.name());
            statement.setString(3, student.programmeCode());
            statement.setInt(4, student.startYear());
            statement.setString(5, student.startTerm().name());
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Could not save student " + student.number(), e);
        }
    }

    @Override
    public void delete(String number) {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(DELETE)) {
            statement.setString(1, number);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Could not delete student " + number, e);
        }
    }

    private static Student toStudent(ResultSet row) throws SQLException {
        return new Student(row.getString("student_number"), row.getString("name"), row.getString("programme_code"),
                row.getInt("start_year"), Term.valueOf(row.getString("start_term")));
    }
}
