package com.degreeplanner.ui;

import com.degreeplanner.service.PlannerService;

/**
 * Connects {@link CoursesView} to {@link PlannerService}: reads the form, calls the service, refreshes the table.
 *
 * <p>Every call to the service runs through {@link TaskRunner}, so a slow database never freezes the window (NFR5).
 * Errors (invalid credits, blank code, database failure) are shown with {@link Dialogs}. Step 10 of the build order.
 */
public class CoursesController {

    private final CoursesView view;
    private final PlannerService service;
    private final TaskRunner tasks;

    public CoursesController(CoursesView view, PlannerService service, TaskRunner tasks) {
        this.view = view;
        this.service = service;
        this.tasks = tasks;
    }

    /** Connects the buttons to the methods below and loads the table once. */
    public void initialize() {
        throw new UnsupportedOperationException("Not implemented yet (step 10)");
    }

    /** Reloads every course from the service and shows it in the table. */
    public void refresh() {
        throw new UnsupportedOperationException("Not implemented yet (step 10)");
    }

    /** Builds a {@code Course} from the form and saves it; invalid input is reported, not saved. */
    public void addCourse() {
        throw new UnsupportedOperationException("Not implemented yet (step 10)");
    }

    /** Deletes the selected course, after asking the user to confirm. */
    public void deleteSelectedCourse() {
        throw new UnsupportedOperationException("Not implemented yet (step 10)");
    }
}
