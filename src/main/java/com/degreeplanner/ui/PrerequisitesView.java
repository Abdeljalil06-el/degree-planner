package com.degreeplanner.ui;

import com.degreeplanner.domain.Course;
import com.degreeplanner.domain.Term;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Consumer;

import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.cell.CheckBoxListCell;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;

/**
 * The Prerequisites screen (FR2, FR3): on the left the courses; on the right what the selected course needs, one
 * line per requirement group ("MATH1 or MATH2"), and a check list to add a requirement. Ticking one course makes a
 * plain prerequisite; ticking several makes a "one of" requirement.
 *
 * <p>It only builds and exposes the controls; {@link PrerequisitesController} reacts to them.
 */
public class PrerequisitesView {

    private final ListView<Course> courses = new ListView<>();
    private final Label heading = Visuals.sectionTitle("");
    private final Label rule = Visuals.hint("");
    private final VBox requirements = new VBox(8);
    private final ListView<String> candidates = new ListView<>();
    /** Course code -> ticked in the check list of new alternatives. */
    private final Map<String, BooleanProperty> ticked = new HashMap<>();
    /** Course code -> the terms it is given in, to draw its station. */
    private final Map<String, Set<Term>> terms = new HashMap<>();
    private final Button add = new Button("Add requirement");
    private final BorderPane root = new BorderPane();
    private Consumer<Set<String>> onRemove = group -> { };

    public PrerequisitesView() {
        courses.setCellFactory(list -> new ListCell<>() {
            @Override
            protected void updateItem(Course course, boolean empty) {
                super.updateItem(course, empty);
                setText(empty || course == null ? null : course.getCode() + "   " + course.getName());
            }
        });
        courses.setPlaceholder(new Label("No course yet: add some in the Courses tab."));
        VBox left = new VBox(10, Visuals.screenTitle("Prerequisites"), courses);
        left.getStyleClass().add("screen");
        left.setPrefWidth(280);
        VBox.setVgrow(courses, Priority.ALWAYS);

        candidates.setCellFactory(CheckBoxListCell.forListView(code -> ticked.get(code),
                new StringConverter<String>() {
                    @Override
                    public String toString(String code) {
                        return code;
                    }

                    @Override
                    public String fromString(String text) {
                        return text;
                    }
                }));
        candidates.setPrefHeight(220);
        ScrollPane groups = new ScrollPane(requirements);
        groups.setFitToWidth(true);
        groups.getStyleClass().add("plan-scroll");
        VBox editor = new VBox(10, heading, rule, groups, Visuals.sectionTitle("Add a requirement"),
                Visuals.hint("Tick one course for a plain prerequisite. Tick several when any one of them is enough: "
                        + "a student then needs one course of the line, not all of them."),
                candidates, add);
        editor.getStyleClass().add("screen");
        VBox.setVgrow(groups, Priority.ALWAYS);

        root.setLeft(left);
        root.setCenter(editor);

        courses.setId("prerequisiteCourses");
        candidates.setId("requirementCandidates");
        add.setId("addRequirement");
        clearRequirements();
    }

    /** The root node of this screen, placed in a tab by {@link MainView}. */
    public Parent getRoot() {
        return root;
    }

    /** Replaces the list of courses; the selected course stays selected if it still exists. */
    public void showCourses(List<Course> all) {
        String selected = selectedCourse().orElse(null);
        terms.clear();
        all.forEach(course -> terms.put(course.getCode(), course.getOfferedIn()));
        courses.getItems().setAll(all);
        all.stream().filter(course -> course.getCode().equals(selected)).findFirst()
                .ifPresent(course -> courses.getSelectionModel().select(course));
    }

    /** The course whose requirements are shown, if any. */
    public Optional<String> selectedCourse() {
        return Optional.ofNullable(courses.getSelectionModel().getSelectedItem()).map(Course::getCode);
    }

    /** What happens when another course is selected on the left. */
    public void setOnCourseSelected(Runnable action) {
        courses.getSelectionModel().selectedItemProperty().addListener((observable, old, course) -> action.run());
    }

    /**
     * Shows what the course needs, one line per group, and the courses that can be added as alternatives.
     *
     * @param course     the selected course
     * @param groups     its requirement groups
     * @param candidates every other course, for the check list
     */
    public void showRequirements(String course, List<Set<String>> groups, List<String> candidates) {
        heading.setText(course + " needs");
        rule.setText(groups.isEmpty()
                ? "Nothing: " + course + " can be taken from the first semester."
                : "Every line below is needed. Within a line, one course is enough.");
        requirements.getChildren().clear();
        for (Set<String> group : groups) {
            requirements.getChildren().add(groupLine(group));
        }
        ticked.clear();
        candidates.forEach(code -> ticked.put(code, new SimpleBooleanProperty(false)));
        this.candidates.getItems().setAll(candidates);
        add.setDisable(false);
    }

    /** No course selected: nothing to show or add. */
    public void clearRequirements() {
        heading.setText("Choose a course");
        rule.setText("Select a course on the left to see what it needs and to add requirements.");
        requirements.getChildren().clear();
        candidates.getItems().clear();
        add.setDisable(true);
    }

    /** The courses ticked in the check list. */
    public Set<String> tickedAlternatives() {
        Set<String> codes = new TreeSet<>();
        ticked.forEach((code, isTicked) -> {
            if (isTicked.get()) {
                codes.add(code);
            }
        });
        return codes;
    }

    /** What happens when the user clicks Add requirement. */
    public void setOnAdd(Runnable action) {
        add.setOnAction(event -> action.run());
    }

    /** What happens when the user removes a requirement: it receives the alternatives of that line. */
    public void setOnRemove(Consumer<Set<String>> action) {
        onRemove = action;
    }

    /** "MATH1 or MATH2   [Remove]". */
    private HBox groupLine(Set<String> group) {
        HBox line = new HBox(8);
        line.getStyleClass().add("panel");
        line.setAlignment(Pos.CENTER_LEFT);
        boolean first = true;
        for (String code : new TreeSet<>(group)) {
            if (!first) {
                Label or = new Label("or");
                or.getStyleClass().add("or-word");
                line.getChildren().add(or);
            }
            line.getChildren().add(Visuals.station(code, terms.getOrDefault(code, EnumSet.allOf(Term.class))));
            first = false;
        }
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Button remove = new Button("Remove");
        remove.setOnAction(event -> onRemove.accept(group));
        line.getChildren().addAll(spacer, remove);
        return line;
    }
}
