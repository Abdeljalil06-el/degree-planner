package com.degreeplanner.ui;

import com.degreeplanner.service.PlannerService;

import java.util.Set;

/**
 * Connects {@link PlanView} to {@link PlannerService}: reads the credit limit and the passed courses, asks the
 * service for a {@code DegreePlan}, and shows it. Planning runs through {@link TaskRunner}.
 *
 * <p>The limit is read on the JavaFX thread (it must be a whole number); its rules (positive, at least the credits
 * of every course) are checked by {@code SemesterScheduler} and reported in a dialog. Step 10 of the build order.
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
        view.setOnPlan(this::plan);
        refresh();
    }

    /** Reloads the courses shown in the check list, and removes a plan that may no longer match them. */
    public void refresh() {
        tasks.run(service::findAllCourses, courses -> {
            view.showCourses(courses);
            view.clearPlan();
        }, error -> showError("Courses not loaded", error));
    }

    /** Builds a plan from the current inputs and shows it; invalid input is reported. */
    public void plan() {
        int limit;
        try {
            limit = Inputs.wholeNumber(view.enteredCreditLimit(), "Credit limit");
        } catch (IllegalArgumentException e) {
            showError("No plan", e);
            return;
        }
        Set<String> passed = view.passedCourses();
        tasks.run(() -> service.planDegree(limit, passed), view::showPlan, error -> showError("No plan", error));
    }

    private static void showError(String title, Throwable error) {
        Dialogs.showError(title, ErrorMessages.of(error));
    }
}
