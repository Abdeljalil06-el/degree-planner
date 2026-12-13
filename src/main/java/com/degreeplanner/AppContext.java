package com.degreeplanner;

import com.degreeplanner.persistence.DataAccessException;
import com.degreeplanner.persistence.DatabaseConfig;
import com.degreeplanner.persistence.DatabaseMigrator;
import com.degreeplanner.persistence.JdbcCourseDao;
import com.degreeplanner.persistence.JdbcPrerequisiteDao;
import com.degreeplanner.service.PlannerService;

import javax.sql.DataSource;

/**
 * The composition root: the one place where the application's objects are created and connected.
 *
 * <p>It reads the database settings, runs the Flyway migrations, creates the JDBC DAOs and gives them to a
 * {@link PlannerService}: dependency injection by hand, without a framework. {@code App} asks it for the service
 * when it builds the screens. Because the wiring lives here, no other class creates a JDBC DAO, and tests can build
 * a {@code PlannerService} with fake DAOs instead. Step 10 of the build order.
 */
public final class AppContext {

    private final PlannerService plannerService;

    private AppContext(PlannerService plannerService) {
        this.plannerService = plannerService;
    }

    /**
     * Builds the whole object graph: data source, migrations, DAOs and service.
     *
     * @param config where the database is and how to log in
     * @return a context whose service is ready to use
     * @throws DataAccessException if the database cannot be reached or its schema cannot be brought up to date
     */
    public static AppContext create(DatabaseConfig config) {
        DataSource dataSource = config.dataSource();
        DatabaseMigrator.migrate(dataSource); // creates the tables on the first start, then does nothing
        PlannerService service =
                new PlannerService(new JdbcCourseDao(dataSource), new JdbcPrerequisiteDao(dataSource));
        return new AppContext(service);
    }

    /** The service the screens use for every action. */
    public PlannerService plannerService() {
        return plannerService;
    }
}
