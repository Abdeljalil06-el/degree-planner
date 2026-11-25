package com.degreeplanner.ui;

import com.degreeplanner.service.PlannerService;

/**
 * Connects {@link PlanView} to {@link PlannerService}: reads the credit limit and the passed courses, asks the
 * service for a {@code DegreePlan}, and shows it. Planning runs through {@link TaskRunner}. Step 10 of the build
 * order.
 */
public class PlanController {

    private final PlanView view;
    private final PlannerService service;
    private final TaskRunner tasks;

    public PlanController(PlanView view, PlannerService service, TaskRunner tasks) {
        this.view = view;
        this.service = service;
        this.tasks = tasks;
    }

    /** Connects the Plan button and loads the list of courses once. */
    public void initialize() {
        throw new UnsupportedOperationException("Not implemented yet (step 10)");
    }

    /** Reloads the courses shown in the check list. */
    public void refresh() {
        throw new UnsupportedOperationException("Not implemented yet (step 10)");
    }

    /** Builds a plan from the current inputs and shows it; invalid input is reported. */
    public void plan() {
        throw new UnsupportedOperationException("Not implemented yet (step 10)");
    }
}
