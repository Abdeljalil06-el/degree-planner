package com.degreeplanner.ui;

import com.degreeplanner.algorithm.DegreeAudit;
import com.degreeplanner.algorithm.Forecast;
import com.degreeplanner.algorithm.WhatIfResult;
import com.degreeplanner.domain.Course;
import com.degreeplanner.domain.Enrolment;
import com.degreeplanner.domain.EnrolmentStatus;
import com.degreeplanner.domain.Programme;
import com.degreeplanner.domain.Student;
import com.degreeplanner.domain.Term;

import java.time.LocalDate;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;

import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ChoiceBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.control.TitledPane;
import javafx.scene.control.cell.CheckBoxListCell;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;

/**
 * The Students screen: the students on the left; in the middle the audit of the selected one (two progress bars,
 * the courses completed, in progress, to retake and missing, the expected graduation term, the results recorded); on
 * the right the "what if" panel, which shows how failing or postponing courses moves the graduation term.
 *
 * <p>It only builds and exposes the controls; {@link StudentsController} loads the data and runs the scenarios.
 */
public class StudentsView {

    private final ListView<Student> students = new ListView<>();
    private final TextField newNumber = new TextField();
    private final TextField newName = new TextField();
    private final ChoiceBox<Programme> newProgramme = new ChoiceBox<>();
    private final TextField newStartYear = new TextField(String.valueOf(LocalDate.now().getYear()));
    private final ChoiceBox<Term> newStartTerm = termChoice();
    private final Button addStudent = new Button("Add student");

    private final Label name = Visuals.screenTitle("");
    private final Label programme = Visuals.hint("");
    private final ProgressBar completedBar = new ProgressBar(0);
    private final ProgressBar inProgressBar = new ProgressBar(0);
    private final Label completedText = new Label();
    private final Label inProgressText = new Label();
    private final VBox courseGroups = new VBox(10);
    private final Label graduation = new Label();
    private final Label graduationNote = Visuals.hint("");
    private final TextField creditLimit = new TextField("30");
    private final Button update = new Button("Update");
    private final VBox history = new VBox(4);
    private final ChoiceBox<String> resultCourse = new ChoiceBox<>();
    private final TextField resultYear = new TextField(String.valueOf(LocalDate.now().getYear()));
    private final ChoiceBox<Term> resultTerm = termChoice();
    private final ChoiceBox<EnrolmentStatus> resultStatus = new ChoiceBox<>();
    private final Button recordResult = new Button("Save result");
    private final VBox audit;
    private final ScrollPane auditScroll;

    private final ListView<String> failCandidates = new ListView<>();
    private final ListView<String> postponeCandidates = new ListView<>();
    private final Map<String, BooleanProperty> failTicks = new HashMap<>();
    private final Map<String, BooleanProperty> postponeTicks = new HashMap<>();
    private final Button runWhatIf = new Button("Show the effect");
    private final Label beforeTerm = new Label();
    private final Label afterTerm = new Label();
    private final Label delay = new Label();
    private final VBox moved = new VBox(4);

    private final BorderPane root = new BorderPane();
    private final Label empty = Visuals.hint("Select a student on the left, or add one.");
    private Map<String, Course> catalogue = Map.of();

    public StudentsView() {
        students.setCellFactory(list -> new ListCell<>() {
            @Override
            protected void updateItem(Student student, boolean emptyCell) {
                super.updateItem(student, emptyCell);
                setText(emptyCell || student == null ? null : student.number() + "   " + student.name());
            }
        });
        students.setPlaceholder(new Label("No student yet: add one below."));
        newNumber.setPromptText("Number, e.g. S1");
        newName.setPromptText("Full name");
        newProgramme.setConverter(new StringConverter<Programme>() {
            @Override
            public String toString(Programme value) {
                return value == null ? "" : value.code();
            }

            @Override
            public Programme fromString(String text) {
                return null;
            }
        });
        GridPane form = new GridPane();
        form.setHgap(8);
        form.setVgap(6);
        form.addRow(0, new Label("Number"), newNumber);
        form.addRow(1, new Label("Name"), newName);
        form.addRow(2, new Label("Programme"), newProgramme);
        form.addRow(3, new Label("Started"), new HBox(6, newStartTerm, newStartYear));
        form.add(addStudent, 1, 4);
        newStartYear.setPrefColumnCount(5);
        TitledPane newStudent = new TitledPane("Add a student", form);
        newStudent.setExpanded(false);
        VBox left = new VBox(10, Visuals.screenTitle("Students"), students, newStudent);
        left.getStyleClass().add("screen");
        left.setPrefWidth(270);
        VBox.setVgrow(students, Priority.ALWAYS);

        completedBar.getStyleClass().add("progress-completed");
        inProgressBar.getStyleClass().add("progress-in-progress");
        completedBar.setMaxWidth(Double.MAX_VALUE);
        inProgressBar.setMaxWidth(Double.MAX_VALUE);
        graduation.getStyleClass().add("big-number");
        creditLimit.setPrefColumnCount(4);
        HBox limit = new HBox(8, new Label("Credit limit per semester"), creditLimit, update);
        limit.setAlignment(Pos.CENTER_LEFT);
        resultStatus.getItems().setAll(EnrolmentStatus.values());
        resultStatus.setValue(EnrolmentStatus.PASSED);
        resultStatus.setConverter(new StringConverter<EnrolmentStatus>() {
            @Override
            public String toString(EnrolmentStatus status) {
                return status == null ? "" : switch (status) {
                    case PASSED -> "Passed";
                    case FAILED -> "Failed";
                    case IN_PROGRESS -> "In progress";
                };
            }

            @Override
            public EnrolmentStatus fromString(String text) {
                return null;
            }
        });
        resultYear.setPrefColumnCount(5);
        HBox result = new HBox(6, resultCourse, resultTerm, resultYear, resultStatus, recordResult);
        result.setAlignment(Pos.CENTER_LEFT);

        audit = new VBox(12, name, programme,
                completedText, completedBar, inProgressText, inProgressBar,
                courseGroups,
                Visuals.sectionTitle("Expected graduation"), graduation, graduationNote, limit,
                Visuals.sectionTitle("Record a result"), result,
                Visuals.sectionTitle("Results so far"), history);
        audit.getStyleClass().add("screen");
        auditScroll = new ScrollPane(audit);
        auditScroll.setFitToWidth(true);
        auditScroll.getStyleClass().add("plan-scroll");

        failCandidates.setCellFactory(CheckBoxListCell.forListView(failTicks::get, plainText()));
        postponeCandidates.setCellFactory(CheckBoxListCell.forListView(postponeTicks::get, plainText()));
        failCandidates.setPrefHeight(110);
        postponeCandidates.setPrefHeight(150);
        failCandidates.setPlaceholder(new Label("Nothing in progress."));
        postponeCandidates.setPlaceholder(new Label("Nothing left to plan."));
        beforeTerm.getStyleClass().add("big-number");
        afterTerm.getStyleClass().add("big-number");
        VBox terms = new VBox(6, labelled("Now", beforeTerm), labelled("If it happens", afterTerm));
        delay.getStyleClass().add("summary");
        delay.setWrapText(true);
        VBox whatIf = new VBox(10, Visuals.sectionTitle("What if"),
                Visuals.hint("Tick what might happen, then see how the graduation term moves. Nothing is saved."),
                new Label("The student fails"), failCandidates, new Label("The student postpones"),
                postponeCandidates, runWhatIf, terms, delay, moved);
        whatIf.getStyleClass().addAll("screen");
        whatIf.setPrefWidth(340);
        VBox whatIfPanel = new VBox(whatIf);
        whatIfPanel.getStyleClass().add("panel");
        ScrollPane whatIfScroll = new ScrollPane(whatIfPanel);
        whatIfScroll.setFitToWidth(true);
        whatIfScroll.getStyleClass().add("plan-scroll");
        whatIfScroll.setPrefWidth(370);

        root.setLeft(left);
        root.setCenter(auditScroll);
        root.setRight(whatIfScroll);
        clearStudent();

        students.setId("studentList");
        failCandidates.setId("whatIfFails");
        postponeCandidates.setId("whatIfPostpones");
        runWhatIf.setId("runWhatIf");
        graduation.setId("graduationTerm");
    }

    /** The root node of this screen, placed in a tab by {@link MainView}. */
    public Parent getRoot() {
        return root;
    }

    /** Replaces the list of students; the selected one stays selected if they still exist. */
    public void showStudents(List<Student> all) {
        String selected = selectedStudent().map(Student::number).orElse(null);
        students.getItems().setAll(all);
        all.stream().filter(student -> student.number().equals(selected)).findFirst()
                .ifPresent(student -> students.getSelectionModel().select(student));
    }

    /** The programmes a new student can follow. */
    public void showProgrammes(List<Programme> programmes) {
        newProgramme.getItems().setAll(programmes);
        if (newProgramme.getValue() == null && !programmes.isEmpty()) {
            newProgramme.setValue(programmes.get(0));
        }
    }

    public Optional<Student> selectedStudent() {
        return Optional.ofNullable(students.getSelectionModel().getSelectedItem());
    }

    /** Selects the student with this number, if listed. */
    public void select(String number) {
        students.getItems().stream().filter(student -> student.number().equals(number)).findFirst()
                .ifPresent(student -> students.getSelectionModel().select(student));
    }

    public void setOnStudentSelected(Runnable action) {
        students.getSelectionModel().selectedItemProperty().addListener((observable, old, now) -> action.run());
    }

    /**
     * Shows the audit of a student.
     *
     * @param student         the student
     * @param audit           where they stand in their programme
     * @param results         every attempt, in chronological order
     * @param courses         the catalogue, for names, credits and terms
     * @param forecast        their plan until graduation, or null if it cannot be made
     * @param forecastProblem why there is no forecast, when {@code forecast} is null
     */
    public void showStudent(Student student, DegreeAudit audit, List<Enrolment> results, Map<String, Course> courses,
                            Forecast forecast, String forecastProblem) {
        catalogue = Map.copyOf(courses);
        root.setCenter(auditScroll);
        name.setText(student.name());
        programme.setText("Student " + student.number() + ", programme " + student.programmeCode() + ", started in "
                + (student.startTerm() == Term.AUTUMN ? "autumn " : "spring ") + student.startYear() + ".");
        completedBar.setProgress(audit.completedShare());
        inProgressBar.setProgress(audit.inProgressShare());
        completedText.setText("Completed: " + audit.completedCredits() + " of " + audit.totalCredits() + " credits");
        inProgressText.setText("In progress: " + audit.inProgressCredits() + " credits");

        courseGroups.getChildren().setAll(group("Completed", audit.completed()), group("In progress",
                audit.inProgress()), group("To retake", audit.toRetake()), group("Still missing",
                audit.missing().stream().filter(code -> !audit.toRetake().contains(code)).toList()));

        if (audit.isComplete()) {
            graduation.setText("Graduated");
            graduationNote.setText("Every course of the programme is passed.");
        } else if (forecast == null) {
            graduation.setText("Unknown");
            graduationNote.setText(forecastProblem);
        } else {
            graduation.setText(forecast.graduation().toString());
            graduationNote.setText("If every course in progress is passed and the plan is followed, from "
                    + forecast.firstTerm() + ", " + forecast.semesters().size()
                    + (forecast.semesters().size() == 1 ? " semester" : " semesters") + " to go.");
        }

        resultCourse.getItems().setAll(new TreeSet<>(courses.keySet()));
        if (!audit.missing().isEmpty() || !audit.inProgress().isEmpty()) {
            resultCourse.setValue(audit.inProgress().isEmpty() ? audit.missing().get(0) : audit.inProgress().get(0));
        }
        history.getChildren().clear();
        if (results.isEmpty()) {
            history.getChildren().add(Visuals.hint("No result yet."));
        }
        for (Enrolment result : results) {
            history.getChildren().add(new Label((result.term() == Term.AUTUMN ? "Autumn " : "Spring ") + result.year()
                    + "   " + result.courseCode() + "   " + resultStatus.getConverter().toString(result.status())));
        }

        fillTicks(failCandidates, failTicks, audit.inProgress());
        fillTicks(postponeCandidates, postponeTicks, audit.missing());
        beforeTerm.setText(forecast == null ? "" : forecast.graduation().toString());
        afterTerm.setText("");
        afterTerm.getStyleClass().remove("later");
        delay.setText("");
        moved.getChildren().clear();
        runWhatIf.setDisable(forecast == null);
    }

    /** No student selected. */
    public void clearStudent() {
        VBox placeholder = new VBox(empty);
        placeholder.getStyleClass().add("screen");
        root.setCenter(placeholder);
        fillTicks(failCandidates, failTicks, List.of());
        fillTicks(postponeCandidates, postponeTicks, List.of());
        beforeTerm.setText("");
        afterTerm.setText("");
        delay.setText("");
        moved.getChildren().clear();
        runWhatIf.setDisable(true);
    }

    /** Shows the graduation term before and after the scenario, and the courses that move. */
    public void showWhatIf(WhatIfResult result) {
        beforeTerm.setText(result.before().graduation().toString());
        afterTerm.setText(result.after().graduation().toString());
        afterTerm.getStyleClass().remove("later");
        int terms = result.delay();
        if (terms > 0) {
            afterTerm.getStyleClass().add("later");
            delay.setText("Graduation moves " + terms + (terms == 1 ? " term" : " terms") + " later.");
        } else if (terms == 0) {
            delay.setText("The graduation term does not change.");
        } else {
            delay.setText("Graduation even comes " + (-terms) + (terms == -1 ? " term" : " terms") + " earlier.");
        }
        moved.getChildren().clear();
        List<WhatIfResult.Move> moves = result.movedCourses();
        if (!moves.isEmpty()) {
            moved.getChildren().add(Visuals.sectionTitle("Courses that move"));
        }
        for (WhatIfResult.Move move : moves) {
            moved.getChildren().add(new Label(move.course() + ": " + move.before() + " to " + move.after()));
        }
    }

    public String enteredCreditLimit() {
        return creditLimit.getText();
    }

    public Set<String> failed() {
        return ticked(failTicks);
    }

    public Set<String> postponed() {
        return ticked(postponeTicks);
    }

    public Optional<String> resultCourse() {
        return Optional.ofNullable(resultCourse.getValue());
    }

    public String resultYear() {
        return resultYear.getText();
    }

    public Term resultTerm() {
        return resultTerm.getValue();
    }

    public EnrolmentStatus resultStatus() {
        return resultStatus.getValue();
    }

    public String newNumber() {
        return newNumber.getText();
    }

    public String newName() {
        return newName.getText();
    }

    public Optional<Programme> newProgramme() {
        return Optional.ofNullable(newProgramme.getValue());
    }

    public String newStartYear() {
        return newStartYear.getText();
    }

    public Term newStartTerm() {
        return newStartTerm.getValue();
    }

    public void clearNewStudent() {
        newNumber.clear();
        newName.clear();
    }

    public void setOnUpdate(Runnable action) {
        update.setOnAction(event -> action.run());
        creditLimit.setOnAction(event -> action.run());
    }

    public void setOnWhatIf(Runnable action) {
        runWhatIf.setOnAction(event -> action.run());
    }

    public void setOnRecordResult(Runnable action) {
        recordResult.setOnAction(event -> action.run());
    }

    public void setOnAddStudent(Runnable action) {
        addStudent.setOnAction(event -> action.run());
    }

    /** "Completed" and a row of stations; "none" when the list is empty. */
    private Node group(String title, List<String> codes) {
        FlowPane stations = new FlowPane(6, 6);
        for (String code : codes) {
            Course course = catalogue.get(code);
            stations.getChildren().add(Visuals.station(code,
                    course == null ? EnumSet.allOf(Term.class) : course.getOfferedIn()));
        }
        if (codes.isEmpty()) {
            stations.getChildren().add(Visuals.hint("none"));
        }
        VBox box = new VBox(4, Visuals.sectionTitle(title + " (" + codes.size() + ")"), stations);
        return box;
    }

    private static void fillTicks(ListView<String> list, Map<String, BooleanProperty> ticks, List<String> codes) {
        ticks.clear();
        codes.forEach(code -> ticks.put(code, new SimpleBooleanProperty(false)));
        list.getItems().setAll(codes);
    }

    private static Set<String> ticked(Map<String, BooleanProperty> ticks) {
        Set<String> codes = new TreeSet<>();
        ticks.forEach((code, tick) -> {
            if (tick.get()) {
                codes.add(code);
            }
        });
        return codes;
    }

    private static VBox labelled(String caption, Label value) {
        return new VBox(2, Visuals.hint(caption), value);
    }

    private static ChoiceBox<Term> termChoice() {
        ChoiceBox<Term> choice = new ChoiceBox<>();
        choice.getItems().setAll(Term.AUTUMN, Term.SPRING);
        choice.setValue(LocalDate.now().getMonthValue() >= 8 ? Term.AUTUMN : Term.SPRING);
        choice.setConverter(new StringConverter<Term>() {
            @Override
            public String toString(Term term) {
                return term == null ? "" : term == Term.AUTUMN ? "Autumn" : "Spring";
            }

            @Override
            public Term fromString(String text) {
                return "Spring".equals(text) ? Term.SPRING : Term.AUTUMN;
            }
        });
        return choice;
    }

    private static StringConverter<String> plainText() {
        return new StringConverter<>() {
            @Override
            public String toString(String code) {
                return code;
            }

            @Override
            public String fromString(String text) {
                return text;
            }
        };
    }
}
