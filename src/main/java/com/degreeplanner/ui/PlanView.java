package com.degreeplanner.ui;

import com.degreeplanner.algorithm.PlanViolation;
import com.degreeplanner.domain.Course;
import com.degreeplanner.domain.Term;

import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.BiConsumer;

import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.geometry.Pos;
import javafx.print.PageLayout;
import javafx.print.PrinterJob;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ChoiceBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.control.cell.CheckBoxListCell;
import javafx.scene.input.ClipboardContent;
import javafx.scene.input.Dragboard;
import javafx.scene.input.TransferMode;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Circle;
import javafx.scene.transform.Scale;
import javafx.stage.FileChooser;
import javafx.util.StringConverter;

/**
 * The Plan screen (FR6): a credit limit, the term of the first semester and the courses already passed; then the
 * plan, one card per semester. Course chips can be dragged to another semester, or to the last card to take them
 * later: every move is checked again, and the courses and semesters that break a rule are outlined in red, with the
 * problems listed below. The plan can be exported as CSV, or printed, for example to a PDF printer.
 *
 * <p>It only builds and exposes the controls; {@link PlanController} decides what happens.
 */
public class PlanView {

    /** What happened when the user asked to print the plan. */
    public enum PrintOutcome { PRINTED, CANCELLED, NO_PRINTER, FAILED }

    private static final String START_MESSAGE =
            "Choose a credit limit and the first term, tick the courses already passed, then make a plan.";

    private final TextField creditLimit = new TextField("30");
    private final ChoiceBox<Term> startTerm = new ChoiceBox<>();
    private final ListView<String> passed = new ListView<>();
    /** Course code -> ticked as passed; kept across refreshes for the courses that still exist. */
    private final Map<String, BooleanProperty> ticked = new HashMap<>();
    /** Course code -> text of its line in the check list. */
    private final Map<String, String> labels = new HashMap<>();
    private final Button planButton = new Button("Make a plan");
    private final Label summary = new Label(START_MESSAGE);
    private final HBox semesters = new HBox(12);
    private final VBox problems = new VBox(4);
    private final Button exportCsv = new Button("Export CSV");
    private final Button exportPdf = new Button("Export PDF");
    private final BorderPane root = new BorderPane();

    /** What is drawn now, kept to mark problems and to print. */
    private EditablePlan shown;
    private Set<String> critical = Set.of();
    private final Map<String, Label> chips = new HashMap<>();
    private final Map<Integer, VBox> cards = new HashMap<>();
    private List<PlanViolation> violations = List.of();
    private BiConsumer<String, Integer> onMove = (course, semester) -> { };

    public PlanView() {
        passed.setCellFactory(CheckBoxListCell.forListView(ticked::get, new StringConverter<String>() {
            @Override
            public String toString(String code) {
                return code == null ? "" : labels.getOrDefault(code, code);
            }

            @Override
            public String fromString(String text) {
                return text;
            }
        }));
        passed.setPlaceholder(new Label("No course yet."));
        startTerm.getItems().setAll(Term.AUTUMN, Term.SPRING);
        startTerm.setValue(Term.AUTUMN);
        startTerm.setConverter(new StringConverter<Term>() {
            @Override
            public String toString(Term term) {
                return term == null ? "" : term == Term.AUTUMN ? "Autumn" : "Spring";
            }

            @Override
            public Term fromString(String text) {
                return "Spring".equals(text) ? Term.SPRING : Term.AUTUMN;
            }
        });
        planButton.setMaxWidth(Double.MAX_VALUE);
        planButton.setDefaultButton(false);
        creditLimit.setPrefColumnCount(6);

        VBox inputs = new VBox(8, Visuals.screenTitle("Plan"), Visuals.sectionTitle("Credit limit per semester"),
                creditLimit, Visuals.sectionTitle("First semester"), startTerm,
                Visuals.sectionTitle("Courses already passed"), passed, planButton);
        inputs.getStyleClass().add("screen");
        inputs.setPrefWidth(320);
        VBox.setVgrow(passed, Priority.ALWAYS);

        summary.getStyleClass().add("summary");
        summary.setWrapText(true);
        Circle dot = new Circle(6);
        dot.getStyleClass().add("legend-dot");
        HBox legend = new HBox(6, dot, Visuals.hint("critical course. Drag a course to another semester to change the "
                + "plan; every move is checked."));
        legend.setAlignment(Pos.CENTER_LEFT);
        semesters.setAlignment(Pos.TOP_LEFT);
        ScrollPane scroll = new ScrollPane(semesters);
        scroll.getStyleClass().add("plan-scroll");
        HBox exports = new HBox(8, exportCsv, exportPdf,
                Visuals.hint("Export PDF opens the print dialog: choose a PDF printer such as Microsoft Print to PDF."));
        exports.setAlignment(Pos.CENTER_LEFT);
        VBox result = new VBox(10, summary, legend, scroll, problems, exports);
        result.getStyleClass().add("screen");
        VBox.setVgrow(scroll, Priority.ALWAYS);

        root.setLeft(inputs);
        root.setCenter(result);
        setExportsEnabled(false);

        creditLimit.setId("creditLimit");
        startTerm.setId("startTerm");
        passed.setId("passedCourses");
        planButton.setId("planButton");
        summary.setId("planSummary");
        semesters.setId("planSemesters");
    }

    /** The root node of this screen, placed in a tab by {@link MainView}. */
    public Parent getRoot() {
        return root;
    }

    /** Fills the check list of passed courses; a ticked course stays ticked if it still exists. */
    public void showCourses(List<Course> courses) {
        Map<String, BooleanProperty> previous = new HashMap<>(ticked);
        ticked.clear();
        labels.clear();
        List<String> codes = new ArrayList<>();
        for (Course course : courses) {
            String code = course.getCode();
            BooleanProperty wasTicked = previous.get(code);
            ticked.put(code, new SimpleBooleanProperty(wasTicked != null && wasTicked.get()));
            labels.put(code, code + "  " + course.getName() + "  (" + course.getCredits() + " credits)");
            codes.add(code);
        }
        passed.getItems().setAll(codes);
    }

    /** The credit limit typed by the user, as text: the controller parses and validates it. */
    public String enteredCreditLimit() {
        return creditLimit.getText();
    }

    /** The term of the first semester of the plan. */
    public Term startTerm() {
        return startTerm.getValue();
    }

    /** The codes of the courses ticked as already passed. */
    public Set<String> passedCourses() {
        Set<String> codes = new TreeSet<>();
        ticked.forEach((code, isTicked) -> {
            if (isTicked.get()) {
                codes.add(code);
            }
        });
        return codes;
    }

    /**
     * Draws the plan: one card per semester with its term and credits, a chip per course (orange when critical)
     * that can be dragged, and a last card to drop a course into a new semester.
     *
     * @param plan       the plan to draw
     * @param critical   the courses of the critical path
     * @param lowerBound no plan can need fewer semesters
     * @param edited     true once the user has moved a course
     */
    public void showPlan(EditablePlan plan, Set<String> critical, int lowerBound, boolean edited) {
        shown = plan;
        this.critical = Set.copyOf(critical);
        chips.clear();
        cards.clear();
        semesters.getChildren().clear();
        for (int number = 1; number <= plan.semesterCount(); number++) {
            VBox card = card(plan, number, true);
            cards.put(number, card);
            acceptDrops(card, number);
            semesters.getChildren().add(card);
        }
        VBox later = new VBox(6, styled(new Label("New semester"), "semester-title"),
                Visuals.hint("Drop a course here to take it later."));
        later.getStyleClass().add("semester");
        later.setPrefWidth(150);
        acceptDrops(later, plan.semesterCount() + 1);
        semesters.getChildren().add(later);
        summary.setText(describe(plan.semesterCount(), lowerBound, edited));
        setExportsEnabled(plan.semesterCount() > 0);
    }

    /** Outlines what breaks a rule, and lists every problem; says so when the plan follows every rule. */
    public void showViolations(List<PlanViolation> found) {
        violations = List.copyOf(found);
        chips.values().forEach(chip -> chip.getStyleClass().remove("invalid"));
        chips.values().forEach(chip -> chip.setTooltip(null));
        cards.values().forEach(card -> card.getStyleClass().remove("over-limit"));
        problems.getChildren().clear();
        Map<String, List<String>> byCourse = new HashMap<>();
        for (PlanViolation violation : violations) {
            if (violation.rule() == PlanViolation.Rule.CREDIT_LIMIT && cards.containsKey(violation.semester())) {
                cards.get(violation.semester()).getStyleClass().add("over-limit");
            }
            if (!violation.course().isEmpty()) {
                byCourse.computeIfAbsent(violation.course(), course -> new ArrayList<>()).add(violation.message());
            }
            Label line = new Label(violation.message());
            line.getStyleClass().add("error-text");
            line.setWrapText(true);
            problems.getChildren().add(line);
        }
        byCourse.forEach((course, messages) -> {
            Label chip = chips.get(course);
            if (chip != null) {
                chip.getStyleClass().add("invalid");
                chip.setTooltip(new Tooltip(String.join("\n", messages)));
            }
        });
        problems.getChildren().add(0, Visuals.sectionTitle(violations.isEmpty()
                ? "The plan follows every rule."
                : violations.size() + (violations.size() == 1 ? " problem" : " problems") + " to fix"));
    }

    /** Removes the plan shown, for example after the curriculum changed. */
    public void clearPlan() {
        shown = null;
        semesters.getChildren().clear();
        problems.getChildren().clear();
        summary.setText(START_MESSAGE);
        setExportsEnabled(false);
    }

    /** Asks where to save the CSV file; empty if the user cancels. */
    public Optional<Path> chooseCsvFile() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Export the plan as CSV");
        chooser.setInitialFileName("degree-plan.csv");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV files", "*.csv"));
        return Optional.ofNullable(chooser.showSaveDialog(root.getScene().getWindow())).map(java.io.File::toPath);
    }

    /**
     * Prints the plan on one page, through the print dialog of the system: choosing a PDF printer exports a PDF.
     * The page is built apart from the screen, without the controls, and shrunk to fit if needed.
     */
    public PrintOutcome printPlan() {
        PrinterJob job = PrinterJob.createPrinterJob();
        if (job == null) {
            return PrintOutcome.NO_PRINTER;
        }
        if (!job.showPrintDialog(root.getScene().getWindow())) {
            job.cancelJob();
            return PrintOutcome.CANCELLED;
        }
        Parent page = printablePage();
        PageLayout layout = job.getJobSettings().getPageLayout();
        double scale = Math.min(1, Math.min(layout.getPrintableWidth() / page.prefWidth(-1),
                layout.getPrintableHeight() / page.prefHeight(-1)));
        page.getTransforms().add(new Scale(scale, scale));
        if (job.printPage(layout, page)) {
            job.endJob();
            return PrintOutcome.PRINTED;
        }
        job.cancelJob();
        return PrintOutcome.FAILED;
    }

    /** What is printed: the title, the date, the summary, the semesters and the problems. */
    Parent printablePage() {
        VBox page = new VBox(12);
        page.getStyleClass().add("screen");
        page.setStyle("-fx-background-color: white;");
        page.getChildren().addAll(Visuals.screenTitle("Degree plan"),
                Visuals.hint("Printed on " + LocalDate.now() + ". Credit limit: " + creditLimit.getText()
                        + " credits per semester."), new Label(summary.getText()));
        HBox row = new HBox(12);
        if (shown != null) {
            for (int number = 1; number <= shown.semesterCount(); number++) {
                row.getChildren().add(card(shown, number, false));
            }
        }
        page.getChildren().add(row);
        for (PlanViolation violation : violations) {
            Label line = new Label(violation.message());
            line.getStyleClass().add("error-text");
            page.getChildren().add(line);
        }
        page.getStylesheets().add(PlanView.class.getResource("degree-planner.css").toExternalForm());
        new Scene(page);   // gives the page its own scene, so its style sheet applies
        page.applyCss();
        page.layout();
        return page;
    }

    /** What happens when the user clicks Make a plan, or presses Enter in the credit-limit field. */
    public void setOnPlan(Runnable action) {
        planButton.setOnAction(event -> action.run());
        creditLimit.setOnAction(event -> action.run());
    }

    /** What happens when a course is dropped on a semester: it receives the course and the semester number. */
    public void setOnMove(BiConsumer<String, Integer> action) {
        onMove = action;
    }

    public void setOnExportCsv(Runnable action) {
        exportCsv.setOnAction(event -> action.run());
    }

    public void setOnExportPdf(Runnable action) {
        exportPdf.setOnAction(event -> action.run());
    }

    /** One semester card: title, term, credits, then a chip per course; draggable chips on the screen only. */
    private VBox card(EditablePlan plan, int number, boolean draggable) {
        HBox title = new HBox(8, styled(new Label("Semester " + number), "semester-title"),
                Visuals.termBadge(plan.termOf(number)));
        title.setAlignment(Pos.CENTER_LEFT);
        VBox card = new VBox(title, styled(new Label(plan.creditsOf(number) + " credits"), "semester-credits"));
        card.getStyleClass().add("semester");
        for (String code : plan.semesters().get(number - 1)) {
            Label chip = styled(new Label(code), "course-chip");
            if (critical.contains(code)) {
                chip.getStyleClass().add("critical");
            }
            chip.setMaxWidth(Double.MAX_VALUE);
            if (draggable) {
                makeDraggable(chip, code);
                chips.put(code, chip);
            }
            card.getChildren().add(chip);
        }
        if (draggable) {
            card.setId("semester-" + number);
        }
        return card;
    }

    private static void makeDraggable(Label chip, String code) {
        chip.getStyleClass().add("draggable");
        chip.setOnDragDetected(event -> {
            Dragboard board = chip.startDragAndDrop(TransferMode.MOVE);
            ClipboardContent content = new ClipboardContent();
            content.putString(code);
            board.setContent(content);
            board.setDragView(chip.snapshot(null, null));
            event.consume();
        });
    }

    private void acceptDrops(VBox card, int number) {
        card.setOnDragOver(event -> {
            if (event.getDragboard().hasString()) {
                event.acceptTransferModes(TransferMode.MOVE);
            }
            event.consume();
        });
        card.setOnDragEntered(event -> card.getStyleClass().add("drop-target"));
        card.setOnDragExited(event -> card.getStyleClass().remove("drop-target"));
        card.setOnDragDropped(event -> {
            String course = event.getDragboard().getString();
            event.setDropCompleted(course != null);
            event.consume();
            if (course != null) {
                onMove.accept(course, number);
            }
        });
    }

    private void setExportsEnabled(boolean enabled) {
        exportCsv.setDisable(!enabled);
        exportPdf.setDisable(!enabled);
    }

    private static String describe(int planned, int lowerBound, boolean edited) {
        if (planned == 0) {
            return "Nothing left to plan: every course is already passed.";
        }
        String text = "Plan: " + planned + (planned == 1 ? " semester" : " semesters") + ". Lower bound: "
                + lowerBound + ". ";
        if (edited) {
            return text + "You changed the plan by hand: the problems below are checked after every move.";
        }
        return planned == lowerBound ? text + "No plan can be shorter."
                : text + "No plan can be shorter than " + lowerBound + " semesters; this one may not be the shortest.";
    }

    private static Label styled(Label label, String styleClass) {
        label.getStyleClass().add(styleClass);
        return label;
    }
}
