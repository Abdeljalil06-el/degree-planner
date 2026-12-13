package com.degreeplanner.ui;

import com.degreeplanner.domain.Course;
import com.degreeplanner.service.PlannerService;

import java.util.Optional;

/**
 * Connects {@link CoursesView} to {@link PlannerService}: reads the form, calls the service, refreshes the table.
 *
 * <p>The form is checked on the JavaFX thread, before anything is sent (missing fields, credits that are not a
 * number, a code longer than the database column). Every call to the service runs through {@link TaskRunner}, so a
 * slow database never freezes the window (NFR5). Errors are shown with {@link Dialogs}.
 */
public class CoursesController {

    /** Sizes of the columns course.code and course.name (migration V1). */
    private static final int CODE_LENGTH = 20;
    private static final int NAME_LENGTH = 200;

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
        view.setOnSave(this::saveCourse);
        view.setOnDelete(this::deleteSelectedCourse);
        refresh();
    }

    /** Reloads every course from the service and shows it in the table. */
    public void refresh() {
        tasks.run(service::findAllCourses, view::showCourses, error -> showError("Courses not loaded", error));
    }

    /**
     * Builds a {@code Course} from the form, with the terms ticked, and saves it (new code: added; existing code:
     * updated).
     */
    public void saveCourse() {
        Course course;
        try {
            if (view.enteredTerms().isEmpty()) {
                throw new IllegalArgumentException("Tick at least one term: autumn, spring or both");
            }
            course = new Course(
                    Inputs.requiredText(view.enteredCode(), "Code", CODE_LENGTH),
                    Inputs.requiredText(view.enteredName(), "Name", NAME_LENGTH),
                    Inputs.wholeNumber(view.enteredCredits(), "Credits"),
                    view.enteredTerms());
        } catch (IllegalArgumentException e) { // the form, or a rule of Course (credits > 0)
            showError("Course not saved", e);
            return;
        }
        tasks.run(() -> {
            service.saveCourse(course);
            return service.findAllCourses();
        }, courses -> {
            view.showCourses(courses);
            view.clearForm();
        }, error -> showError("Course not saved", error));
    }

    /** Deletes the selected course, after asking the user to confirm. */
    public void deleteSelectedCourse() {
        Optional<Course> selected = view.selectedCourse();
        if (selected.isEmpty()) {
            Dialogs.showError("No course selected", "Select a course in the table first.");
            return;
        }
        String code = selected.get().getCode();
        if (!Dialogs.confirm("Delete " + code, "Delete " + code + " and every prerequisite link that mentions it?")) {
            return;
        }
        tasks.run(() -> {
            service.deleteCourse(code);
            return service.findAllCourses();
        }, courses -> {
            view.showCourses(courses);
            view.clearForm();
        }, error -> {
            if (ErrorMessages.isStillInUse(error)) {
                Dialogs.showError("Course not deleted", "Students have results in " + code
                        + ", and results are never deleted. The course stays in the catalogue.");
            } else {
                showError("Course not deleted", error);
            }
        });
    }

    private static void showError(String title, Throwable error) {
        Dialogs.showError(title, ErrorMessages.of(error));
    }
}
