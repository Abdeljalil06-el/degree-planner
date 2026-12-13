package com.degreeplanner.ui;

import com.degreeplanner.domain.PrerequisiteGraph;
import com.degreeplanner.service.CycleDetectedException;
import com.degreeplanner.service.PlannerService;

import java.util.ArrayList;
import java.util.Optional;
import java.util.TreeSet;

/**
 * Connects {@link PrerequisitesView} to {@link PlannerService}.
 *
 * <p>When the service refuses a link with a {@code CycleDetectedException}, the controller shows the cycle to the
 * user, for example "Cycle: ALGO -> PROG1 -> PROG2 -> ALGO", and nothing is saved. A self-loop or an unknown course
 * is refused by {@code PrerequisiteGraph} with an {@code IllegalArgumentException}, shown the same way. Service
 * calls run through {@link TaskRunner}. Step 10 of the build order.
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
        view.setOnAdd(this::addPrerequisite);
        view.setOnRemove(this::removePrerequisite);
        refresh();
    }

    /** Reloads the course codes and the links from the service. */
    public void refresh() {
        tasks.run(service::loadGraph, this::show, error -> showError("Prerequisites not loaded", error));
    }

    /** Adds the link chosen in the combo boxes; shows the cycle if the service refuses it. */
    public void addPrerequisite() {
        Optional<String> course = view.selectedCourse();
        Optional<String> prerequisite = view.selectedPrerequisite();
        if (course.isEmpty() || prerequisite.isEmpty()) {
            Dialogs.showError("Link not added", "Choose a course and its prerequisite first.");
            return;
        }
        tasks.run(() -> {
            service.addPrerequisite(course.get(), prerequisite.get());
            return service.loadGraph();
        }, this::show, error -> showError(
                error instanceof CycleDetectedException ? "Cycle refused" : "Link not added", error));
    }

    /** Removes the link chosen in the combo boxes; says so if there is no such link. */
    public void removePrerequisite() {
        Optional<String> course = view.selectedCourse();
        Optional<String> prerequisite = view.selectedPrerequisite();
        if (course.isEmpty() || prerequisite.isEmpty()) {
            Dialogs.showError("Link not removed", "Choose the link to remove: click it in the list.");
            return;
        }
        tasks.run(() -> {
            if (!service.loadGraph().getPrerequisites(course.get()).contains(prerequisite.get())) {
                throw new IllegalArgumentException(
                        course.get() + " does not require " + prerequisite.get() + ": there is no link to remove");
            }
            service.removePrerequisite(course.get(), prerequisite.get());
            return service.loadGraph();
        }, this::show, error -> showError("Link not removed", error));
    }

    private void show(PrerequisiteGraph graph) {
        view.showCourseCodes(new ArrayList<>(new TreeSet<>(graph.getCourses())));
        view.showLinks(graph);
    }

    private static void showError(String title, Throwable error) {
        Dialogs.showError(title, ErrorMessages.of(error));
    }
}
