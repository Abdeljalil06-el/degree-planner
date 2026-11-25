package com.degreeplanner.ui;

import com.degreeplanner.domain.Course;

import java.util.List;
import java.util.Optional;

import javafx.scene.Parent;

/**
 * The Courses screen (FR1): a {@code TableView} of courses (code, name, credits), a form to enter a new course,
 * and Add and Delete buttons.
 *
 * <p>It only builds and exposes the controls; it never calls the service. {@link CoursesController} reacts to the
 * buttons. Step 10 of the build order.
 */
public class CoursesView {

    public CoursesView() {
        // TODO step 10: create the table, the three form fields and the two buttons
    }

    /** The root node of this screen, placed in a tab by {@link MainView}. */
    public Parent getRoot() {
        throw new UnsupportedOperationException("Not implemented yet (step 10)");
    }

    /** Replaces the rows of the table. */
    public void showCourses(List<Course> courses) {
        throw new UnsupportedOperationException("Not implemented yet (step 10)");
    }

    /** The course selected in the table, if any. */
    public Optional<Course> selectedCourse() {
        throw new UnsupportedOperationException("Not implemented yet (step 10)");
    }

    /** The code typed in the form. */
    public String enteredCode() {
        throw new UnsupportedOperationException("Not implemented yet (step 10)");
    }

    /** The name typed in the form. */
    public String enteredName() {
        throw new UnsupportedOperationException("Not implemented yet (step 10)");
    }

    /** The credits typed in the form, as text: the controller parses and validates them. */
    public String enteredCredits() {
        throw new UnsupportedOperationException("Not implemented yet (step 10)");
    }

    /** Empties the form after a course was saved. */
    public void clearForm() {
        throw new UnsupportedOperationException("Not implemented yet (step 10)");
    }

    /** What happens when the user clicks Add. */
    public void setOnAdd(Runnable action) {
        throw new UnsupportedOperationException("Not implemented yet (step 10)");
    }

    /** What happens when the user clicks Delete. */
    public void setOnDelete(Runnable action) {
        throw new UnsupportedOperationException("Not implemented yet (step 10)");
    }
}
