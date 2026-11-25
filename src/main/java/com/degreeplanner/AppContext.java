package com.degreeplanner;

import com.degreeplanner.persistence.DatabaseConfig;
import com.degreeplanner.service.PlannerService;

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
     */
    public static AppContext create(DatabaseConfig config) {
        throw new UnsupportedOperationException("Not implemented yet (step 10)");
    }

    /** The service the screens use for every action. */
    public PlannerService plannerService() {
        return plannerService;
    }
}
