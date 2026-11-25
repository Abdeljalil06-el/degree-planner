package com.degreeplanner.ui;

import com.degreeplanner.service.PlannerService;

/**
 * Connects {@link PrerequisitesView} to {@link PlannerService}.
 *
 * <p>When the service refuses a link with a {@code CycleDetectedException}, the controller shows the cycle to the
 * user, for example "Cycle: ALGO -> PROG1 -> PROG2 -> ALGO", and nothing is saved. Service calls run through
 * {@link TaskRunner}. Step 10 of the build order.
 */
public class PrerequisitesController {

    private final PrerequisitesView view;
    private final PlannerService service;
    private final TaskRunner tasks;

    public PrerequisitesController(PrerequisitesView view, PlannerService service, TaskRunner tasks) {
        this.view = view;
        this.service = service;
        this.tasks = tasks;
    }

    /** Connects the buttons to the methods below and loads the courses and links once. */
    public void initialize() {
        throw new UnsupportedOperationException("Not implemented yet (step 10)");
    }

    /** Reloads the course codes and the links from the service. */
    public void refresh() {
        throw new UnsupportedOperationException("Not implemented yet (step 10)");
    }

    /** Adds the link chosen in the combo boxes; shows the cycle if the service refuses it. */
    public void addPrerequisite() {
        throw new UnsupportedOperationException("Not implemented yet (step 10)");
    }

    /** Removes the link chosen in the combo boxes. */
    public void removePrerequisite() {
        throw new UnsupportedOperationException("Not implemented yet (step 10)");
    }
}
