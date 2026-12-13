package com.degreeplanner.ui;

import com.degreeplanner.algorithm.Semester;
import com.degreeplanner.domain.Course;
import com.degreeplanner.service.DegreePlan;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.CheckBoxListCell;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Circle;
import javafx.util.StringConverter;

/**
 * The Plan screen (FR6): a field for the maximum credits per semester, a check list of the courses already passed,
 * and a Plan button. The result shows one column per semester, the critical courses highlighted, and the lower bound
 * on the number of semesters.
 *
 * <p>It only builds and exposes the controls; {@link PlanController} reacts to them. Step 10 of the build order.
 */
public class PlanView {

    private static final String START_MESSAGE =
            "Choose a credit limit, tick the courses already passed, then click Plan.";

    private final TextField creditLimit = new TextField("30");
    private final ListView<String> passed = new ListView<>();
    /** Course code -> ticked as passed; kept across refreshes for the courses that still exist. */
    private final Map<String, BooleanProperty> ticked = new HashMap<>();
    /** Course code -> text of its line in the check list. */
    private final Map<String, String> labels = new HashMap<>();
    private final Button planButton = new Button("Plan");
    private final Label summary = new Label(START_MESSAGE);
    private final HBox semesters = new HBox(12);
    private final BorderPane root = new BorderPane();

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
        planButton.setMaxWidth(Double.MAX_VALUE);
        creditLimit.setPrefColumnCount(6);

        Label title = new Label("Plan");
        title.getStyleClass().add("screen-title");
        VBox inputs = new VBox(8, title, sectionTitle("Credit limit per semester"), creditLimit,
                sectionTitle("Courses already passed"), passed, planButton);
        inputs.getStyleClass().add("screen");
        inputs.setPrefWidth(340);
        VBox.setVgrow(passed, Priority.ALWAYS);

        summary.getStyleClass().add("summary");
        summary.setWrapText(true);
        Circle dot = new Circle(6);
        dot.getStyleClass().add("legend-dot");
        Label legendText = new Label("critical course: delaying it delays graduation");
        legendText.getStyleClass().add("hint");
        HBox legend = new HBox(6, dot, legendText);
        legend.setAlignment(Pos.CENTER_LEFT);
        semesters.setAlignment(Pos.TOP_LEFT);
        ScrollPane scroll = new ScrollPane(semesters);
        scroll.getStyleClass().add("plan-scroll");
        VBox result = new VBox(10, summary, legend, scroll);
        result.getStyleClass().add("screen");
        VBox.setVgrow(scroll, Priority.ALWAYS);

        root.setLeft(inputs);
        root.setCenter(result);

        creditLimit.setId("creditLimit");
        passed.setId("passedCourses");
        planButton.setId("planButton");
        summary.setId("planSummary");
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

    /** Shows the semesters, highlights the critical courses and displays the lower bound. */
    public void showPlan(DegreePlan plan) {
        Set<String> critical = new HashSet<>(plan.criticalPath());
        semesters.getChildren().clear();
        for (Semester semester : plan.semesters()) {
            Label name = new Label("Semester " + semester.number());
            name.getStyleClass().add("semester-title");
            Label credits = new Label(semester.totalCredits() + " credits");
            credits.getStyleClass().add("semester-credits");
            VBox card = new VBox(name, credits);
            card.getStyleClass().add("semester");
            for (String code : semester.courses()) {
                Label chip = new Label(code);
                chip.getStyleClass().add("course-chip");
                if (critical.contains(code)) {
                    chip.getStyleClass().add("critical");
                }
                chip.setMaxWidth(Double.MAX_VALUE);
                card.getChildren().add(chip);
            }
            semesters.getChildren().add(card);
        }
        summary.setText(describe(plan));
    }

    /** Removes the plan shown, for example after the curriculum changed. */
    public void clearPlan() {
        semesters.getChildren().clear();
        summary.setText(START_MESSAGE);
    }

    /** What happens when the user clicks Plan, or presses Enter in the credit-limit field. */
    public void setOnPlan(Runnable action) {
        planButton.setOnAction(event -> action.run());
        creditLimit.setOnAction(event -> action.run());
    }

    private static String describe(DegreePlan plan) {
        int planned = plan.semesters().size();
        if (planned == 0) {
            return "Nothing left to plan: every course is already passed.";
        }
        String text = "Plan: " + planned + (planned == 1 ? " semester" : " semesters")
                + ". Lower bound: " + plan.lowerBound() + ". ";
        if (planned == plan.lowerBound()) {
            return text + "No plan can be shorter.";
        }
        return text + "No plan can be shorter than " + plan.lowerBound() + " semesters; this one may not be the"
                + " shortest possible.";
    }

    private static Label sectionTitle(String text) {
        Label label = new Label(text);
        label.getStyleClass().add("section-title");
        return label;
    }
}
