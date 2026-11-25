package com.degreeplanner.ui;

import javafx.scene.Parent;

/**
 * The content of the main window: one tab per screen (Courses, Prerequisites, Plan).
 * {@code App} puts its root node into the {@code Scene}. Step 10 of the build order.
 */
public class MainView {

    /**
     * @param courses       the Courses screen
     * @param prerequisites the Prerequisites screen
     * @param plan          the Plan screen
     */
    public MainView(CoursesView courses, PrerequisitesView prerequisites, PlanView plan) {
        // TODO step 10: build a TabPane with one Tab per screen
    }

    /** The root node to put into the Scene. */
    public Parent getRoot() {
        throw new UnsupportedOperationException("Not implemented yet (step 10)");
    }
}
