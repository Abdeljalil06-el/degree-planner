package com.degreeplanner;

import com.degreeplanner.persistence.DataAccessException;
import com.degreeplanner.persistence.DatabaseConfig;
import com.degreeplanner.persistence.DatabaseMigrator;
import com.degreeplanner.persistence.JdbcCourseDao;
import com.degreeplanner.persistence.JdbcEnrolmentDao;
import com.degreeplanner.persistence.JdbcPrerequisiteDao;
import com.degreeplanner.persistence.JdbcProgrammeDao;
import com.degreeplanner.persistence.JdbcStudentDao;
import com.degreeplanner.service.PlannerService;
import com.degreeplanner.service.ProgrammeService;
import com.degreeplanner.service.StudentService;

import javax.sql.DataSource;

/**
 * The composition root: the one place where the application's objects are created and connected.
 *
 * <p>It reads the database settings, runs the Flyway migrations, creates the JDBC DAOs and gives them to the
 * services: dependency injection by hand, without a framework. {@code App} asks it for the services when it builds
 * the screens. Because the wiring lives here, no other class creates a JDBC DAO, and tests can build the services
 * with fake DAOs instead.
 */
public final class AppContext {

    private final PlannerService plannerService;
    private final ProgrammeService programmeService;
    private final StudentService studentService;

    private AppContext(PlannerService plannerService, ProgrammeService programmeService,
                       StudentService studentService) {
        this.plannerService = plannerService;
        this.programmeService = programmeService;
        this.studentService = studentService;
    }

    /**
     * Builds the whole object graph: data source, migrations, DAOs and services.
     *
     * @param config where the database is and how to log in
     * @return a context whose services are ready to use
     * @throws DataAccessException if the database cannot be reached or its schema cannot be brought up to date
     */
    public static AppContext create(DatabaseConfig config) {
        DataSource dataSource = config.dataSource();
        DatabaseMigrator.migrate(dataSource); // creates or upgrades the tables, then does nothing
        PlannerService planner =
                new PlannerService(new JdbcCourseDao(dataSource), new JdbcPrerequisiteDao(dataSource));
        JdbcProgrammeDao programmeDao = new JdbcProgrammeDao(dataSource);
        return new AppContext(planner,
                new ProgrammeService(programmeDao, planner),
                new StudentService(planner, new JdbcStudentDao(dataSource), programmeDao,
                        new JdbcEnrolmentDao(dataSource)));
    }

    /** The courses, their requirements, and the plans and analyses made from them. */
    public PlannerService plannerService() {
        return plannerService;
    }

    /** The degree programmes. */
    public ProgrammeService programmeService() {
        return programmeService;
    }

    /** The students: their audit, their forecast and the "what if" mode. */
    public StudentService studentService() {
        return studentService;
    }
}
