package com.degreeplanner.ui;

import com.degreeplanner.domain.Course;
import com.degreeplanner.domain.Programme;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;

import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.CheckBoxListCell;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;

/**
 * The Programmes screen: the degree programmes on the left; on the right the selected one, with its code, its name
 * and the courses it requires, ticked in the catalogue. The total of credits follows the ticks as they change.
 *
 * <p>It only builds and exposes the controls; {@link ProgrammesController} reacts to them.
 */
public class ProgrammesView {

    private final ListView<Programme> programmes = new ListView<>();
    private final Button newProgramme = new Button("New programme");
    private final TextField code = new TextField();
    private final TextField name = new TextField();
    private final ListView<String> catalogue = new ListView<>();
    /** Course code -> ticked as part of the programme. */
    private final Map<String, BooleanProperty> ticked = new HashMap<>();
    /** Course code -> its line in the catalogue, and its credits for the total. */
    private final Map<String, String> labels = new HashMap<>();
    private final Map<String, Integer> credits = new HashMap<>();
    private final Label total = new Label();
    private final Button save = new Button("Save programme");
    private final Button delete = new Button("Delete programme");
    private final BorderPane root = new BorderPane();

    public ProgrammesView() {
        programmes.setCellFactory(list -> new ListCell<>() {
            @Override
            protected void updateItem(Programme programme, boolean empty) {
                super.updateItem(programme, empty);
                setText(empty || programme == null ? null : programme.code() + "   " + programme.name());
            }
        });
        programmes.setPlaceholder(new Label("No programme yet: fill in the form and save it."));
        programmes.getSelectionModel().selectedItemProperty().addListener((observable, old, programme) -> {
            if (programme != null) {
                fill(programme);
            }
        });
        newProgramme.setMaxWidth(Double.MAX_VALUE);
        newProgramme.setOnAction(event -> {
            programmes.getSelectionModel().clearSelection();
            clearForm();
            code.requestFocus();
        });
        VBox left = new VBox(10, Visuals.screenTitle("Programmes"), programmes, newProgramme);
        left.getStyleClass().add("screen");
        left.setPrefWidth(280);
        VBox.setVgrow(programmes, Priority.ALWAYS);

        code.setPromptText("e.g. BSC-CS");
        name.setPromptText("e.g. Bachelor of Computer Science");
        GridPane identity = new GridPane();
        identity.setHgap(10);
        identity.setVgap(8);
        identity.addRow(0, new Label("Code"), code);
        identity.addRow(1, new Label("Name"), name);
        GridPane.setHgrow(name, Priority.ALWAYS);

        catalogue.setCellFactory(CheckBoxListCell.forListView(courseCode -> ticked.get(courseCode),
                new StringConverter<String>() {
                    @Override
                    public String toString(String courseCode) {
                        return courseCode == null ? "" : labels.getOrDefault(courseCode, courseCode);
                    }

                    @Override
                    public String fromString(String text) {
                        return text;
                    }
                }));
        catalogue.setPlaceholder(new Label("The catalogue is empty: add courses in the Courses tab."));
        total.getStyleClass().add("summary");
        HBox buttons = new HBox(8, save, delete);
        buttons.setAlignment(Pos.CENTER_LEFT);
        VBox editor = new VBox(10, Visuals.sectionTitle("Programme"), identity,
                Visuals.sectionTitle("Courses required to graduate"),
                Visuals.hint("Tick every course a student of this programme must pass."), catalogue, total, buttons);
        editor.getStyleClass().add("screen");
        VBox.setVgrow(catalogue, Priority.ALWAYS);

        root.setLeft(left);
        root.setCenter(editor);
        updateTotal();

        programmes.setId("programmeList");
        code.setId("programmeCode");
        name.setId("programmeName");
        catalogue.setId("programmeCatalogue");
        save.setId("saveProgramme");
        delete.setId("deleteProgramme");
    }

    /** The root node of this screen, placed in a tab by {@link MainView}. */
    public Parent getRoot() {
        return root;
    }

    /** Replaces the list of programmes; the selected one stays selected if it still exists. */
    public void showProgrammes(List<Programme> all) {
        String selected = selectedProgramme().map(Programme::code).orElse(null);
        programmes.getItems().setAll(all);
        all.stream().filter(programme -> programme.code().equals(selected)).findFirst()
                .ifPresent(programme -> programmes.getSelectionModel().select(programme));
    }

    /** Replaces the catalogue of courses to tick; ticks are kept for the courses that still exist. */
    public void showCatalogue(List<Course> courses) {
        Set<String> wasTicked = tickedCourses();
        ticked.clear();
        labels.clear();
        credits.clear();
        for (Course course : courses) {
            BooleanProperty tick = new SimpleBooleanProperty(wasTicked.contains(course.getCode()));
            tick.addListener((observable, old, now) -> updateTotal());
            ticked.put(course.getCode(), tick);
            labels.put(course.getCode(),
                    course.getCode() + "   " + course.getName() + "   " + course.getCredits() + " credits");
            credits.put(course.getCode(), course.getCredits());
        }
        catalogue.getItems().setAll(courses.stream().map(Course::getCode).toList());
        updateTotal();
    }

    /** The programme selected on the left, if any. */
    public Optional<Programme> selectedProgramme() {
        return Optional.ofNullable(programmes.getSelectionModel().getSelectedItem());
    }

    public String enteredCode() {
        return code.getText();
    }

    public String enteredName() {
        return name.getText();
    }

    /** The codes of the courses ticked in the catalogue. */
    public Set<String> tickedCourses() {
        Set<String> codes = new TreeSet<>();
        ticked.forEach((courseCode, isTicked) -> {
            if (isTicked.get()) {
                codes.add(courseCode);
            }
        });
        return codes;
    }

    /** Empties the form, for a new programme. */
    public void clearForm() {
        code.clear();
        name.clear();
        ticked.values().forEach(tick -> tick.set(false));
    }

    public void setOnSave(Runnable action) {
        save.setOnAction(event -> action.run());
    }

    public void setOnDelete(Runnable action) {
        delete.setOnAction(event -> action.run());
    }

    private void fill(Programme programme) {
        code.setText(programme.code());
        name.setText(programme.name());
        ticked.forEach((courseCode, tick) -> tick.set(programme.courseCodes().contains(courseCode)));
    }

    private void updateTotal() {
        Set<String> chosen = tickedCourses();
        int sum = chosen.stream().mapToInt(courseCode -> credits.getOrDefault(courseCode, 0)).sum();
        total.setText(chosen.isEmpty() ? "No course ticked yet."
                : sum + " credits in " + chosen.size() + (chosen.size() == 1 ? " course" : " courses"));
    }
}
