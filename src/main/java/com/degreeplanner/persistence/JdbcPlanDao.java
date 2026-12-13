package com.degreeplanner.persistence;

import com.degreeplanner.domain.StudentPlan;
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

/**
 * {@link PlanDao} backed by PostgreSQL through JDBC: the tables {@code plan} (one row per plan) and
 * {@code plan_course} (one row per planned course, with its semester and its position in it). A plan is saved in
 * one transaction. Tested by {@code JdbcPlanDaoIT}.
 */
public class JdbcPlanDao implements PlanDao {

    private static final String INSERT_PLAN = """
            INSERT INTO plan (student_number, max_credits_per_semester, first_year, first_term, semester_count)
            VALUES (?, ?, ?, ?, ?)
            RETURNING id""";

    private static final String INSERT_COURSE =
            "INSERT INTO plan_course (plan_id, course_code, semester_number, position) VALUES (?, ?, ?, ?)";

    /** The plan and its courses in order; a LEFT JOIN, so a plan whose semesters are all empty is read too. */
    private static final String SELECT_PLAN = """
            SELECT p.student_number, p.max_credits_per_semester, p.first_year, p.first_term, p.semester_count,
                   pc.course_code, pc.semester_number
            FROM plan p LEFT JOIN plan_course pc ON pc.plan_id = p.id
            """;

    private static final String FIND_BY_ID = SELECT_PLAN + "WHERE p.id = ? ORDER BY pc.semester_number, pc.position";

    /** The plan with the highest id: the ids grow with every new plan. */
    private static final String FIND_LATEST = SELECT_PLAN
            + "WHERE p.id = (SELECT max(id) FROM plan WHERE student_number = ?) ORDER BY pc.semester_number, pc.position";

    /** Its courses go with it (ON DELETE CASCADE). */
    private static final String DELETE = "DELETE FROM plan WHERE id = ?";

    private final DataSource dataSource;

    /** @param dataSource where connections come from; see {@link DatabaseConfig#dataSource()} */
    public JdbcPlanDao(DataSource dataSource) {
        this.dataSource = Objects.requireNonNull(dataSource, "dataSource");
    }

    @Override
    public int save(StudentPlan plan) {
        return Transactions.inTransaction(dataSource, "Could not save the plan of student " + plan.studentNumber(),
                connection -> {
                    int id;
                    try (PreparedStatement insert = connection.prepareStatement(INSERT_PLAN)) {
                        insert.setString(1, plan.studentNumber());
                        insert.setInt(2, plan.maxCreditsPerSemester());
                        insert.setInt(3, plan.firstYear());
                        insert.setString(4, plan.firstTerm().name());
                        insert.setInt(5, plan.semesters().size());
                        try (ResultSet key = insert.executeQuery()) {
                            key.next();
                            id = key.getInt(1);
                        }
                    }
                    try (PreparedStatement insert = connection.prepareStatement(INSERT_COURSE)) {
                        for (int semester = 1; semester <= plan.semesters().size(); semester++) {
                            List<String> courses = plan.semesters().get(semester - 1);
                            for (int position = 1; position <= courses.size(); position++) {
                                insert.setInt(1, id);
                                insert.setString(2, courses.get(position - 1));
                                insert.setInt(3, semester);
                                insert.setInt(4, position);
                                insert.addBatch();
                            }
                        }
                        insert.executeBatch();
                    }
                    return id;
                });
    }

    @Override
    public Optional<StudentPlan> findById(int id) {
        return find(FIND_BY_ID, statement -> statement.setInt(1, id), "Could not read plan " + id);
    }

    @Override
    public Optional<StudentPlan> findLatest(String studentNumber) {
        return find(FIND_LATEST, statement -> statement.setString(1, studentNumber),
                "Could not read the latest plan of student " + studentNumber);
    }

    @Override
    public void delete(int id) {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(DELETE)) {
            statement.setInt(1, id);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Could not delete plan " + id, e);
        }
    }

    /** Sets the parameter of a query. */
    @FunctionalInterface
    private interface Parameter {
        void set(PreparedStatement statement) throws SQLException;
    }

    private Optional<StudentPlan> find(String sql, Parameter parameter, String failure) {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            parameter.set(statement);
            try (ResultSet rows = statement.executeQuery()) {
                return toPlan(rows);
            }
        } catch (SQLException e) {
            throw new DataAccessException(failure, e);
        }
    }

    /** The plan of the rows (all rows belong to the same plan), or empty if there is no row. */
    private static Optional<StudentPlan> toPlan(ResultSet rows) throws SQLException {
        if (!rows.next()) {
            return Optional.empty();
        }
        String student = rows.getString("student_number");
        int maxCredits = rows.getInt("max_credits_per_semester");
        int firstYear = rows.getInt("first_year");
        Term firstTerm = Term.valueOf(rows.getString("first_term"));
        List<List<String>> semesters = new ArrayList<>();
        for (int i = 0; i < rows.getInt("semester_count"); i++) {
            semesters.add(new ArrayList<>());
        }
        do {
            String course = rows.getString("course_code");
            if (course != null) {
                semesters.get(rows.getInt("semester_number") - 1).add(course);
            }
        } while (rows.next());
        return Optional.of(new StudentPlan(student, maxCredits, firstYear, firstTerm, semesters));
    }
}
