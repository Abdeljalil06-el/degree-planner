package com.degreeplanner.ui;

import com.degreeplanner.domain.Course;
import com.degreeplanner.domain.Term;
import com.degreeplanner.export.PlanCsvExporter;
import com.degreeplanner.service.DegreePlan;
import com.degreeplanner.service.PlannerService;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Connects {@link PlanView} to {@link PlannerService}: makes a plan from the inputs, lets the user move courses, checks
 * the plan after every move with {@code PlanValidator} (through the service), and exports it.
 *
 * <p>Planning and checking run through {@link TaskRunner}. The inputs are read once, when the plan is made, so a
 * moved plan is always checked against the same limit, first term and passed courses.
 */
public class PlanController {

    /** A new plan and the catalogue it was made from, read together on the background thread. */
    private record Made(DegreePlan plan, Map<String, Course> courses) {
    }

    private final PlanView view;
    private final PlannerService service;
    private final TaskRunner tasks;

    private EditablePlan current;
    private DegreePlan made;
    private Map<String, Course> courses = Map.of();
    private int limit;
    private Set<String> passed = Set.of();
    private Term first = Term.AUTUMN;

    public PlanController(PlanView view, PlannerService service, TaskRunner tasks) {
        this.view = view;
        this.service = service;
        this.tasks = tasks;
    }

    /** Connects the controls and loads the list of courses once. */
    public void initialize() {
        view.setOnPlan(this::plan);
        view.setOnMove(this::move);
        view.setOnExportCsv(this::exportCsv);
        view.setOnExportPdf(this::exportPdf);
        refresh();
    }

    /** Reloads the courses shown in the check list, and removes a plan that may no longer match them. */
    public void refresh() {
        tasks.run(service::findAllCourses, all -> {
            view.showCourses(all);
            view.clearPlan();
            current = null;
        }, error -> showError("Courses not loaded", error));
    }

    /** Makes a plan from the current inputs and shows it; invalid input is reported. */
    public void plan() {
        int newLimit;
        try {
            newLimit = Inputs.wholeNumber(view.enteredCreditLimit(), "Credit limit");
        } catch (IllegalArgumentException e) {
            showError("No plan", e);
            return;
        }
        Set<String> newPassed = view.passedCourses();
        Term newFirst = view.startTerm();
        tasks.run(() -> {
            Map<String, Course> catalogue = new HashMap<>();
            service.findAllCourses().forEach(course -> catalogue.put(course.getCode(), course));
            return new Made(service.planDegree(newLimit, newPassed, newFirst), catalogue);
        }, result -> {
            limit = newLimit;
            passed = newPassed;
            first = newFirst;
            made = result.plan();
            courses = result.courses();
            Map<String, Integer> credits = new HashMap<>();
            courses.forEach((code, course) -> credits.put(code, course.getCredits()));
            current = EditablePlan.of(made, credits, first);
            view.showPlan(current, Set.copyOf(made.criticalPath()), made.lowerBound(), false);
            check();
        }, error -> showError("No plan", error));
    }

    /** Moves a dropped course, redraws the plan at once, then checks it in the background. */
    public void move(String course, int semester) {
        if (current == null) {
            return;
        }
        current.move(course, semester);
        view.showPlan(current, Set.copyOf(made.criticalPath()), made.lowerBound(), true);
        check();
    }

    /** Saves the plan as shown as a CSV file chosen by the user. */
    public void exportCsv() {
        if (current == null) {
            Dialogs.showError("Nothing to export", "Make a plan first.");
            return;
        }
        DegreePlan plan = current.toDegreePlan(made.criticalPath(), made.lowerBound());
        List<Course> catalogue = List.copyOf(courses.values());
        view.chooseCsvFile().ifPresent(file -> tasks.run(() -> {
            try {
                PlanCsvExporter.write(PlanCsvExporter.toCsv(plan, catalogue), file);
            } catch (IOException e) {
                throw new UncheckedIOException("Could not write " + file, e);   // shown in the error dialog
            }
            return file;
        }, (Path saved) -> Dialogs.showInfo("Plan exported", "The plan was saved to " + saved + "."),
                error -> showError("Plan not exported", error)));
    }

    /** Prints the plan; choosing a PDF printer in the dialog exports a PDF. */
    public void exportPdf() {
        if (current == null) {
            Dialogs.showError("Nothing to export", "Make a plan first.");
            return;
        }
        switch (view.printPlan()) {
            case NO_PRINTER -> Dialogs.showError("Plan not exported", "No printer is installed. On Windows, add "
                    + "Microsoft Print to PDF in Settings, Printers and scanners, then try again.");
            case FAILED -> Dialogs.showError("Plan not exported", "The printer refused the page. Try another printer.");
            default -> { }   // printed, or cancelled by the user: nothing to say
        }
    }

    /** Checks the plan as it is now against every rule, in the background. */
    private void check() {
        List<List<String>> semesters = current.semesters();
        int checkedLimit = limit;
        Set<String> checkedPassed = passed;
        Term checkedFirst = first;
        tasks.run(() -> service.validatePlan(checkedLimit, checkedPassed, checkedFirst, semesters),
                view::showViolations, error -> showError("Plan not checked", error));
    }

    private static void showError(String title, Throwable error) {
        Dialogs.showError(title, ErrorMessages.of(error));
    }
}
