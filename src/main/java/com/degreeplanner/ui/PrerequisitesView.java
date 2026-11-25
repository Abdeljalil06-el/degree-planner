package com.degreeplanner.ui;

import com.degreeplanner.domain.PrerequisiteGraph;

import java.util.List;
import java.util.Optional;

import javafx.scene.Parent;

/**
 * The Prerequisites screen (FR2, FR3): two {@code ComboBox}es (course, prerequisite), Add and Remove buttons, and
 * the list of existing links.
 *
 * <p>It only builds and exposes the controls; {@link PrerequisitesController} reacts to them. Step 10 of the build
 * order.
 */
public class PrerequisitesView {

    public PrerequisitesView() {
        // TODO step 10: create the two combo boxes, the two buttons and the list of links
    }

    /** The root node of this screen, placed in a tab by {@link MainView}. */
    public Parent getRoot() {
        throw new UnsupportedOperationException("Not implemented yet (step 10)");
    }

    /** Fills both combo boxes with the course codes. */
    public void showCourseCodes(List<String> codes) {
        throw new UnsupportedOperationException("Not implemented yet (step 10)");
    }

    /** Shows every link of the curriculum, for example "PROG2 requires PROG1". */
    public void showLinks(PrerequisiteGraph graph) {
        throw new UnsupportedOperationException("Not implemented yet (step 10)");
    }

    /** The course chosen in the first combo box: the one that requires the other. */
    public Optional<String> selectedCourse() {
        throw new UnsupportedOperationException("Not implemented yet (step 10)");
    }

    /** The course chosen in the second combo box: the prerequisite. */
    public Optional<String> selectedPrerequisite() {
        throw new UnsupportedOperationException("Not implemented yet (step 10)");
    }

    /** What happens when the user clicks Add. */
    public void setOnAdd(Runnable action) {
        throw new UnsupportedOperationException("Not implemented yet (step 10)");
    }

    /** What happens when the user clicks Remove. */
    public void setOnRemove(Runnable action) {
        throw new UnsupportedOperationException("Not implemented yet (step 10)");
    }
}
