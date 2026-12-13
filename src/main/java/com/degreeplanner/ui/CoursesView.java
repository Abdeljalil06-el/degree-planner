package com.degreeplanner.ui;

import com.degreeplanner.domain.Course;
import com.degreeplanner.domain.Term;

import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/**
 * The Courses screen (FR1): a {@code TableView} of courses (code, name, credits, the terms they are given in), a
 * form to enter or edit a course, and Save, New and Delete buttons. Selecting a row copies the course into the form,
 * so it can be edited; saving a code that already exists updates that course.
 *
 * <p>It only builds and exposes the controls; it never calls the service. {@link CoursesController} reacts to the
 * buttons (Passive View).
 */
public class CoursesView {

    private final TableView<Course> table = new TableView<>();
    private final TextField code = new TextField();
    private final TextField name = new TextField();
    private final TextField credits = new TextField();
    private final CheckBox autumn = new CheckBox("Autumn");
    private final CheckBox spring = new CheckBox("Spring");
    private final Button save = new Button("Save");
    private final Button newCourse = new Button("New");
    private final Button delete = new Button("Delete");
    private final VBox root;

    public CoursesView() {
        TableColumn<Course, String> codeColumn = new TableColumn<>("Code");
        codeColumn.setCellValueFactory(row -> new ReadOnlyStringWrapper(row.getValue().getCode()));
        TableColumn<Course, String> nameColumn = new TableColumn<>("Name");
        nameColumn.setCellValueFactory(row -> new ReadOnlyStringWrapper(row.getValue().getName()));
        TableColumn<Course, Integer> creditsColumn = new TableColumn<>("Credits");
        creditsColumn.setCellValueFactory(row -> new ReadOnlyObjectWrapper<>(row.getValue().getCredits()));
        TableColumn<Course, Set<Term>> termsColumn = new TableColumn<>("Given in");
        termsColumn.setCellValueFactory(row -> new ReadOnlyObjectWrapper<>(row.getValue().getOfferedIn()));
        termsColumn.setCellFactory(column -> new TableCell<>() {
            @Override
            protected void updateItem(Set<Term> terms, boolean empty) {
                super.updateItem(terms, empty);
                setText(null);
                if (empty || terms == null) {
                    setGraphic(null);
                } else if (terms.size() == Term.values().length) {
                    setGraphic(new Label("both terms"));
                } else {
                    setGraphic(Visuals.termBadge(terms.iterator().next()));
                }
            }
        });
        codeColumn.setMaxWidth(1500);
        creditsColumn.setMaxWidth(900);
        termsColumn.setMaxWidth(1300);
        table.getColumns().add(codeColumn);
        table.getColumns().add(nameColumn);
        table.getColumns().add(creditsColumn);
        table.getColumns().add(termsColumn);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        table.setPlaceholder(new Label("No course yet: fill in the form below and click Save."));
        table.getSelectionModel().selectedItemProperty().addListener((observable, old, course) -> {
            if (course != null) {
                code.setText(course.getCode());
                name.setText(course.getName());
                credits.setText(String.valueOf(course.getCredits()));
                autumn.setSelected(course.isOfferedIn(Term.AUTUMN));
                spring.setSelected(course.isOfferedIn(Term.SPRING));
            }
        });

        code.setPromptText("Code, e.g. PROG1");
        name.setPromptText("Name, e.g. Programming 1");
        credits.setPromptText("Credits, e.g. 6");
        code.setPrefColumnCount(9);
        credits.setPrefColumnCount(7);
        autumn.setSelected(true);
        spring.setSelected(true);
        newCourse.setOnAction(event -> {
            table.getSelectionModel().clearSelection();
            clearForm();
            code.requestFocus();
        });
        HBox terms = new HBox(10, new Label("Given in"), autumn, spring);
        terms.setAlignment(Pos.CENTER_LEFT);
        HBox form = new HBox(8, code, name, credits, terms, save, newCourse, delete);
        form.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(name, Priority.ALWAYS);

        root = new VBox(Visuals.screenTitle("Courses"), table, form,
                Visuals.hint("Select a row to edit it: saving an existing code updates the course. "
                        + "Untick a term when the course is only given in the other one. "
                        + "Deleting a course also deletes its requirements."));
        root.getStyleClass().add("screen");
        VBox.setVgrow(table, Priority.ALWAYS);

        table.setId("coursesTable");
        code.setId("courseCode");
        name.setId("courseName");
        credits.setId("courseCredits");
        autumn.setId("courseAutumn");
        spring.setId("courseSpring");
        save.setId("saveCourse");
        delete.setId("deleteCourse");
    }

    /** The root node of this screen, placed in a tab by {@link MainView}. */
    public Parent getRoot() {
        return root;
    }

    /** Replaces the rows of the table. */
    public void showCourses(List<Course> courses) {
        table.getItems().setAll(courses);
    }

    /** The course selected in the table, if any. */
    public Optional<Course> selectedCourse() {
        return Optional.ofNullable(table.getSelectionModel().getSelectedItem());
    }

    /** The code typed in the form. */
    public String enteredCode() {
        return code.getText();
    }

    /** The name typed in the form. */
    public String enteredName() {
        return name.getText();
    }

    /** The credits typed in the form, as text: the controller parses and validates them. */
    public String enteredCredits() {
        return credits.getText();
    }

    /** The terms ticked in the form; empty if none is ticked. */
    public Set<Term> enteredTerms() {
        Set<Term> terms = EnumSet.noneOf(Term.class);
        if (autumn.isSelected()) {
            terms.add(Term.AUTUMN);
        }
        if (spring.isSelected()) {
            terms.add(Term.SPRING);
        }
        return terms;
    }

    /** Empties the form after a course was saved or deleted; a new course is given in both terms. */
    public void clearForm() {
        code.clear();
        name.clear();
        credits.clear();
        autumn.setSelected(true);
        spring.setSelected(true);
    }

    /** What happens when the user clicks Save, or presses Enter in the form. */
    public void setOnSave(Runnable action) {
        save.setOnAction(event -> action.run());
        code.setOnAction(event -> action.run());
        name.setOnAction(event -> action.run());
        credits.setOnAction(event -> action.run());
    }

    /** What happens when the user clicks Delete. */
    public void setOnDelete(Runnable action) {
        delete.setOnAction(event -> action.run());
    }
}
