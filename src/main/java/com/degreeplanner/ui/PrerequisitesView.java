package com.degreeplanner.ui;

import com.degreeplanner.domain.PrerequisiteGraph;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.TreeSet;

import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/**
 * The Prerequisites screen (FR2, FR3): two {@code ComboBox}es (course, prerequisite), Add and Remove buttons, and
 * the list of existing links. Clicking a link in the list selects it in the combo boxes, ready to be removed.
 *
 * <p>It only builds and exposes the controls; {@link PrerequisitesController} reacts to them. Step 10 of the build
 * order.
 */
public class PrerequisitesView {

    /** One line of the list: "course requires prerequisite". */
    private record Link(String course, String prerequisite) {
        @Override
        public String toString() {
            return course + " requires " + prerequisite;
        }
    }

    private final ComboBox<String> course = new ComboBox<>();
    private final ComboBox<String> prerequisite = new ComboBox<>();
    private final Button add = new Button("Add link");
    private final Button remove = new Button("Remove link");
    private final ListView<Link> links = new ListView<>();
    private final VBox root;

    public PrerequisitesView() {
        course.setPromptText("Course");
        prerequisite.setPromptText("Prerequisite");
        course.setPrefWidth(160);
        prerequisite.setPrefWidth(160);
        Label requires = new Label("requires");
        HBox form = new HBox(8, course, requires, prerequisite, add, remove);
        form.setAlignment(javafx.geometry.Pos.CENTER_LEFT);

        links.setPlaceholder(new Label("No prerequisite yet."));
        links.getSelectionModel().selectedItemProperty().addListener((observable, old, link) -> {
            if (link != null) {
                course.setValue(link.course());
                prerequisite.setValue(link.prerequisite());
            }
        });

        Label title = new Label("Prerequisites");
        title.getStyleClass().add("screen-title");
        Label hint = new Label("Example: ALGO requires PROG2 means PROG2 must be passed before ALGO. "
                + "A link that would close a cycle is refused, and the cycle is shown.");
        hint.getStyleClass().add("hint");
        hint.setWrapText(true);
        Label listTitle = new Label("Existing links");
        listTitle.getStyleClass().add("section-title");

        root = new VBox(title, form, hint, listTitle, links);
        root.getStyleClass().add("screen");
        VBox.setVgrow(links, Priority.ALWAYS);

        course.setId("courseChoice");
        prerequisite.setId("prerequisiteChoice");
        add.setId("addLink");
        remove.setId("removeLink");
        links.setId("linksList");
    }

    /** The root node of this screen, placed in a tab by {@link MainView}. */
    public Parent getRoot() {
        return root;
    }

    /** Fills both combo boxes with the course codes; a choice is kept if its course still exists. */
    public void showCourseCodes(List<String> codes) {
        refill(course, codes);
        refill(prerequisite, codes);
    }

    /** Shows every link of the curriculum, for example "PROG2 requires PROG1", sorted by course. */
    public void showLinks(PrerequisiteGraph graph) {
        List<Link> all = new ArrayList<>();
        for (String code : new TreeSet<>(graph.getCourses())) {
            for (String required : new TreeSet<>(graph.getPrerequisites(code))) {
                all.add(new Link(code, required));
            }
        }
        links.getItems().setAll(all);
    }

    /** The course chosen in the first combo box: the one that requires the other. */
    public Optional<String> selectedCourse() {
        return Optional.ofNullable(course.getValue());
    }

    /** The course chosen in the second combo box: the prerequisite. */
    public Optional<String> selectedPrerequisite() {
        return Optional.ofNullable(prerequisite.getValue());
    }

    /** What happens when the user clicks Add. */
    public void setOnAdd(Runnable action) {
        add.setOnAction(event -> action.run());
    }

    /** What happens when the user clicks Remove. */
    public void setOnRemove(Runnable action) {
        remove.setOnAction(event -> action.run());
    }

    private static void refill(ComboBox<String> box, List<String> codes) {
        String chosen = box.getValue();
        box.getItems().setAll(codes);
        box.setValue(codes.contains(chosen) ? chosen : null);
    }
}
