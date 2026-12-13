package com.degreeplanner.persistence;

import com.degreeplanner.domain.Enrolment;
import com.degreeplanner.domain.EnrolmentStatus;
import com.degreeplanner.domain.Term;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import javax.sql.DataSource;

/**
 * {@link EnrolmentDao} backed by PostgreSQL through JDBC: the table {@code enrolment}. A partial unique index refuses
 * a course passed twice by the same student. Tested by {@code JdbcEnrolmentDaoIT}.
 */
public class JdbcEnrolmentDao implements EnrolmentDao {

    /** Chronological: by year, spring (February) before autumn (September) in the same year, then by course. */
    private static final String FIND_BY_STUDENT = """
            SELECT student_number, course_code, year, term, status
            FROM enrolment
            WHERE student_number = ?
            ORDER BY year, CASE term WHEN 'SPRING' THEN 1 ELSE 2 END, course_code""";

    /** One row per attempt: saving the same attempt again only changes its status. */
    private static final String SAVE = """
            INSERT INTO enrolment (student_number, course_code, year, term, status) VALUES (?, ?, ?, ?, ?)
            ON CONFLICT (student_number, course_code, year, term) DO UPDATE SET status = EXCLUDED.status""";

    private static final String DELETE =
            "DELETE FROM enrolment WHERE student_number = ? AND course_code = ? AND year = ? AND term = ?";

    private final DataSource dataSource;

    /** @param dataSource where connections come from; see {@link DatabaseConfig#dataSource()} */
    public JdbcEnrolmentDao(DataSource dataSource) {
        this.dataSource = Objects.requireNonNull(dataSource, "dataSource");
    }

    @Override
    public List<Enrolment> findByStudent(String studentNumber) {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(FIND_BY_STUDENT)) {
            statement.setString(1, studentNumber);
            try (ResultSet rows = statement.executeQuery()) {
                List<Enrolment> enrolments = new ArrayList<>();
                while (rows.next()) {
                    enrolments.add(new Enrolment(rows.getString("student_number"), rows.getString("course_code"),
                            rows.getInt("year"), Term.valueOf(rows.getString("term")),
                            EnrolmentStatus.valueOf(rows.getString("status"))));
                }
                return enrolments;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not read the enrolments of student " + studentNumber, e);
        }
    }

    @Override
    public void save(Enrolment enrolment) {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(SAVE)) {
            setKey(statement, enrolment);
            statement.setString(5, enrolment.status().name());
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Could not save the enrolment: " + describe(enrolment), e);
        }
    }

    @Override
    public void delete(Enrolment enrolment) {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(DELETE)) {
            setKey(statement, enrolment);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Could not delete the enrolment: " + describe(enrolment), e);
        }
    }

    /** Parameters 1 to 4: what identifies one attempt. */
    private static void setKey(PreparedStatement statement, Enrolment enrolment) throws SQLException {
        statement.setString(1, enrolment.studentNumber());
        statement.setString(2, enrolment.courseCode());
        statement.setInt(3, enrolment.year());
        statement.setString(4, enrolment.term().name());
    }

    /** "S1 in PROG1, AUTUMN 2026". */
    private static String describe(Enrolment enrolment) {
        return enrolment.studentNumber() + " in " + enrolment.courseCode() + ", " + enrolment.term() + " "
                + enrolment.year();
    }
}
