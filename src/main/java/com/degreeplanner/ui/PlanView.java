package com.degreeplanner.ui;

import com.degreeplanner.domain.Course;
import com.degreeplanner.service.DegreePlan;

import java.util.List;
import java.util.Set;

import javafx.scene.Parent;

/**
 * The Plan screen (FR5, FR6): a {@code Spinner} for the maximum credits per semester, a check list of the courses
 * already passed, and a Plan button. The result shows one column per semester, the critical courses highlighted in
 * red, and the lower bound on the number of semesters.
 *
 * <p>It only builds and exposes the controls; {@link PlanController} reacts to them. Step 10 of the build order.
 */
public class PlanView {

    public PlanView() {
        // TODO step 10: create the spinner, the check list, the button and the area that shows the semesters
    }

    /** The root node of this screen, placed in a tab by {@link MainView}. */
    public Parent getRoot() {
        throw new UnsupportedOperationException("Not implemented yet (step 10)");
    }

    /** Fills the check list of passed courses. */
    public void showCourses(List<Course> courses) {
        throw new UnsupportedOperationException("Not implemented yet (step 10)");
    }

    /** The value of the credit-limit spinner. */
    public int maxCreditsPerSemester() {
        throw new UnsupportedOperationException("Not implemented yet (step 10)");
    }

    /** The codes of the courses ticked as already passed. */
    public Set<String> passedCourses() {
        throw new UnsupportedOperationException("Not implemented yet (step 10)");
    }

    /** Shows the semesters, highlights the critical courses and displays the lower bound. */
    public void showPlan(DegreePlan plan) {
        throw new UnsupportedOperationException("Not implemented yet (step 10)");
    }

    /** What happens when the user clicks Plan. */
    public void setOnPlan(Runnable action) {
        throw new UnsupportedOperationException("Not implemented yet (step 10)");
    }
}
