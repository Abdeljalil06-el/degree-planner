package com.degreeplanner.persistence;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

import javax.sql.DataSource;

/**
 * {@link PrerequisiteDao} backed by PostgreSQL through JDBC: the tables {@code prerequisite_group} (which course a
 * group belongs to) and {@code prerequisite_option} (the alternatives of each group).
 *
 * <p>A group and its alternatives are written in one transaction. The database is the last guard behind the Java
 * checks: foreign keys refuse an unknown course, a trigger refuses a course among its own alternatives, and another
 * trigger deletes a group left without alternatives when a course is deleted. Every {@code SQLException} is wrapped
 * in a {@link DataAccessException}. Tested by {@code JdbcPrerequisiteDaoIT} against a real database.
 */
public class JdbcPrerequisiteDao implements PrerequisiteDao {

    private static final String FIND_ALL_GROUPS = """
            SELECT g.id, g.course_code, o.option_code
            FROM prerequisite_group g JOIN prerequisite_option o ON o.group_id = g.id
            ORDER BY g.course_code, g.id""";

    private static final String FIND_GROUPS_OF = """
            SELECT g.id, o.option_code
            FROM prerequisite_group g JOIN prerequisite_option o ON o.group_id = g.id
            WHERE g.course_code = ?
            ORDER BY g.id""";

    private static final String INSERT_GROUP = "INSERT INTO prerequisite_group (course_code) VALUES (?) RETURNING id";

    private static final String INSERT_OPTION = "INSERT INTO prerequisite_option (group_id, option_code) VALUES (?, ?)";

    /** Its alternatives go with it (ON DELETE CASCADE). */
    private static final String DELETE_GROUP = "DELETE FROM prerequisite_group WHERE id = ?";

    /**
     * Starts from the alternatives of the course, then adds the alternatives of every course found, until nothing
     * new appears. UNION (not UNION ALL) drops the courses already found, so the query ends even on a cycle.
     */
    private static final String FIND_ALL_REQUIREMENTS = """
            WITH RECURSIVE needed (code) AS (
                SELECT o.option_code
                FROM prerequisite_group g JOIN prerequisite_option o ON o.group_id = g.id
                WHERE g.course_code = ?
              UNION
                SELECT o.option_code
                FROM needed n
                JOIN prerequisite_group g ON g.course_code = n.code
                JOIN prerequisite_option o ON o.group_id = g.id
            )
            SELECT code FROM needed ORDER BY code""";

    private final DataSource dataSource;

    /** @param dataSource where connections come from; see {@link DatabaseConfig#dataSource()} */
    public JdbcPrerequisiteDao(DataSource dataSource) {
        this.dataSource = Objects.requireNonNull(dataSource, "dataSource");
    }

    @Override
    public Map<String, Set<Set<String>>> findAllGroups() {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(FIND_ALL_GROUPS);
             ResultSet rows = statement.executeQuery()) {
            Map<String, Map<Integer, Set<String>>> byCourse = new TreeMap<>();
            while (rows.next()) {
                byCourse.computeIfAbsent(rows.getString("course_code"), course -> new LinkedHashMap<>())
                        .computeIfAbsent(rows.getInt("id"), id -> new TreeSet<>())
                        .add(rows.getString("option_code"));
            }
            Map<String, Set<Set<String>>> groups = new TreeMap<>();
            byCourse.forEach((course, itsGroups) -> groups.put(course, new LinkedHashSet<>(itsGroups.values())));
            return groups;
        } catch (SQLException e) {
            throw new DataAccessException("Could not read the prerequisites", e);
        }
    }

    @Override
    public void addGroup(String courseCode, Set<String> alternatives) {
        if (alternatives.isEmpty()) {
            throw new IllegalArgumentException("a requirement group needs at least one course: " + courseCode);
        }
        Set<String> sorted = new TreeSet<>(alternatives);
        Transactions.inTransaction(dataSource, "Could not save the requirement: " + describe(courseCode, sorted),
                connection -> {
                    if (groupsOf(connection, courseCode).containsValue(sorted)) {
                        return null; // already recorded: a course's groups form a set
                    }
                    int groupId;
                    try (PreparedStatement insert = connection.prepareStatement(INSERT_GROUP)) {
                        insert.setString(1, courseCode);
                        try (ResultSet key = insert.executeQuery()) {
                            key.next();
                            groupId = key.getInt(1);
                        }
                    }
                    try (PreparedStatement insert = connection.prepareStatement(INSERT_OPTION)) {
                        for (String alternative : sorted) {
                            insert.setInt(1, groupId);
                            insert.setString(2, alternative);
                            insert.addBatch();
                        }
                        insert.executeBatch();
                    }
                    return null;
                });
    }

    @Override
    public void removeGroup(String courseCode, Set<String> alternatives) {
        Set<String> sorted = new TreeSet<>(alternatives);
        Transactions.inTransaction(dataSource, "Could not remove the requirement: " + describe(courseCode, sorted),
                connection -> {
                    for (Map.Entry<Integer, Set<String>> group : groupsOf(connection, courseCode).entrySet()) {
                        if (group.getValue().equals(sorted)) {
                            try (PreparedStatement delete = connection.prepareStatement(DELETE_GROUP)) {
                                delete.setInt(1, group.getKey());
                                delete.executeUpdate();
                            }
                        }
                    }
                    return null;
                });
    }

    @Override
    public Set<String> findAllRequirementsOf(String courseCode) {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(FIND_ALL_REQUIREMENTS)) {
            statement.setString(1, courseCode);
            try (ResultSet rows = statement.executeQuery()) {
                Set<String> needed = new TreeSet<>();
                while (rows.next()) {
                    needed.add(rows.getString("code"));
                }
                return needed;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not read the requirements of " + courseCode, e);
        }
    }

    /** The groups of one course: group id -> its alternatives, read on the connection of the transaction. */
    private static Map<Integer, Set<String>> groupsOf(Connection connection, String courseCode) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(FIND_GROUPS_OF)) {
            statement.setString(1, courseCode);
            try (ResultSet rows = statement.executeQuery()) {
                Map<Integer, Set<String>> groups = new LinkedHashMap<>();
                while (rows.next()) {
                    groups.computeIfAbsent(rows.getInt("id"), id -> new TreeSet<>()).add(rows.getString("option_code"));
                }
                return groups;
            }
        }
    }

    /** "PROG2 requires PROG1", or "ALGO requires one of MATH1, MATH2". */
    private static String describe(String courseCode, Set<String> alternatives) {
        return alternatives.size() == 1
                ? courseCode + " requires " + alternatives.iterator().next()
                : courseCode + " requires one of " + String.join(", ", alternatives);
    }
}
