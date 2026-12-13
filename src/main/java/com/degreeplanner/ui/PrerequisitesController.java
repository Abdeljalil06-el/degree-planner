package com.degreeplanner.ui;

import com.degreeplanner.domain.Course;
import com.degreeplanner.domain.PrerequisiteGraph;
import com.degreeplanner.service.CycleDetectedException;
import com.degreeplanner.service.PlannerService;

import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Connects {@link PrerequisitesView} to {@link PlannerService}.
 *
 * <p>When the service refuses a requirement with a {@code CycleDetectedException}, the controller shows the cycle,
 * for example "Cycle: ALGO -> PROG1 -> PROG2 -> ALGO", and nothing is saved. Service calls run through
 * {@link TaskRunner}; switching between courses only reads the graph already loaded.
 */
public class PrerequisitesController {

    /** What the screen shows, read together on the background thread. */
    private record Snapshot(List<Course> courses, PrerequisiteGraph graph) {
    }

    private final PrerequisitesView view;
    private final PlannerService service;
    private final TaskRunner tasks;
    private Snapshot shown = new Snapshot(List.of(), new PrerequisiteGraph());

    public PrerequisitesController(PrerequisitesView view, PlannerService service, TaskRunner tasks) {
        this.view = view;
        this.service = service;
        this.tasks = tasks;
    }

    /** Connects the controls to the methods below and loads the courses once. */
    public void initialize() {
        view.setOnCourseSelected(this::showSelected);
        view.setOnAdd(this::addRequirement);
        view.setOnRemove(this::removeRequirement);
        refresh();
    }

    /** Reloads the courses and their requirements. */
    public void refresh() {
        tasks.run(this::load, this::show, error -> showError("Prerequisites not loaded", error));
    }

    /** Adds a requirement made of the ticked courses: one course is a plain prerequisite, several are "one of". */
    public void addRequirement() {
        Optional<String> course = view.selectedCourse();
        Set<String> alternatives = view.tickedAlternatives();
        if (course.isEmpty() || alternatives.isEmpty()) {
            Dialogs.showError("Requirement not added", "Tick at least one course in the list first.");
            return;
        }
        tasks.run(() -> {
            service.addRequirement(course.get(), alternatives);
            return load();
        }, this::show, error -> showError(
                error instanceof CycleDetectedException ? "Cycle refused" : "Requirement not added", error));
    }

    /** Removes the requirement line of the selected course with exactly these alternatives. */
    public void removeRequirement(Set<String> alternatives) {
        view.selectedCourse().ifPresent(course -> tasks.run(() -> {
            service.removeRequirement(course, alternatives);
            return load();
        }, this::show, error -> showError("Requirement not removed", error)));
    }

    private Snapshot load() {
        return new Snapshot(service.findAllCourses(), service.loadGraph());
    }

    private void show(Snapshot snapshot) {
        shown = snapshot;
        view.showCourses(snapshot.courses());
        showSelected();
    }

    private void showSelected() {
        Optional<String> course = view.selectedCourse().filter(shown.graph().getCourses()::contains);
        if (course.isEmpty()) {
            view.clearRequirements();
            return;
        }
        List<String> others = shown.courses().stream().map(Course::getCode)
                .filter(code -> !code.equals(course.get())).toList();
        view.showRequirements(course.get(), shown.graph().getRequirementGroups(course.get()), others);
    }

    private static void showError(String title, Throwable error) {
        Dialogs.showError(title, ErrorMessages.of(error));
    }
}
