package com.degreeplanner.ui;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.scene.Parent;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/**
 * The Analysis screen (FR4, FR5), assuming no credit limit: the minimum number of semesters, the critical path, an
 * order in which every course can be taken, and the slack of every course. Critical courses (slack 0) are
 * highlighted. It has no input: {@link AnalysisController} reloads it each time the tab is opened. Step 10 of the
 * build order.
 */
public class AnalysisView {

    /** One row of the slack table. */
    private record SlackRow(String code, int slack) {
    }

    private final Label minimum = new Label();
    private final Label criticalPath = new Label();
    private final ListView<String> order = new ListView<>();
    private final TableView<SlackRow> slack = new TableView<>();
    private final VBox root;

    public AnalysisView() {
        minimum.getStyleClass().add("summary");
        criticalPath.setWrapText(true);

        order.setPlaceholder(new Label("No course yet."));
        VBox orderBox = new VBox(6, sectionTitle("A valid course order"),
                hint("Every course comes after all its prerequisites."), order);
        VBox.setVgrow(order, Priority.ALWAYS);

        TableColumn<SlackRow, String> codeColumn = new TableColumn<>("Course");
        codeColumn.setCellValueFactory(row -> new ReadOnlyStringWrapper(row.getValue().code()));
        TableColumn<SlackRow, Integer> slackColumn = new TableColumn<>("Slack (semesters)");
        slackColumn.setCellValueFactory(row -> new ReadOnlyObjectWrapper<>(row.getValue().slack()));
        TableColumn<SlackRow, String> statusColumn = new TableColumn<>("Status");
        statusColumn.setCellValueFactory(row ->
                new ReadOnlyStringWrapper(row.getValue().slack() == 0 ? "critical" : "can wait"));
        slack.getColumns().add(codeColumn);
        slack.getColumns().add(slackColumn);
        slack.getColumns().add(statusColumn);
        slack.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        slack.setPlaceholder(new Label("No course yet."));
        slack.setRowFactory(table -> new TableRow<>() {
            @Override
            protected void updateItem(SlackRow row, boolean empty) {
                super.updateItem(row, empty);
                getStyleClass().remove("critical");
                if (!empty && row != null && row.slack() == 0) {
                    getStyleClass().add("critical");
                }
            }
        });
        VBox slackBox = new VBox(6, sectionTitle("Slack of each course"),
                hint("How many semesters a course can be postponed without delaying graduation."), slack);
        VBox.setVgrow(slack, Priority.ALWAYS);

        HBox columns = new HBox(16, orderBox, slackBox);
        HBox.setHgrow(orderBox, Priority.ALWAYS);
        HBox.setHgrow(slackBox, Priority.ALWAYS);
        orderBox.setPrefWidth(300);
        slackBox.setPrefWidth(400);

        Label title = new Label("Analysis");
        title.getStyleClass().add("screen-title");
        root = new VBox(title, minimum, criticalPath, columns);
        root.getStyleClass().add("screen");
        VBox.setVgrow(columns, Priority.ALWAYS);

        minimum.setId("minimumSemesters");
        criticalPath.setId("criticalPath");
        order.setId("courseOrder");
        slack.setId("slackTable");
    }

    /** The root node of this screen, placed in a tab by {@link MainView}. */
    public Parent getRoot() {
        return root;
    }

    /**
     * @param courseOrder  an order in which every course can be taken
     * @param path         the critical path; its length is the minimum number of semesters
     * @param slackByCode  course code -> slack
     */
    public void showAnalysis(List<String> courseOrder, List<String> path, Map<String, Integer> slackByCode) {
        if (courseOrder.isEmpty()) {
            minimum.setText("No course yet: add courses in the Courses tab.");
            criticalPath.setText("");
        } else {
            minimum.setText("Minimum duration, without a credit limit: " + path.size()
                    + (path.size() == 1 ? " semester" : " semesters"));
            criticalPath.setText("Critical path: " + String.join(" → ", path)
                    + ". Delaying any of these courses delays graduation.");
        }
        List<String> numbered = new ArrayList<>();
        for (int i = 0; i < courseOrder.size(); i++) {
            numbered.add((i + 1) + ".  " + courseOrder.get(i));
        }
        order.getItems().setAll(numbered);
        List<SlackRow> rows = new ArrayList<>();
        new TreeMap<>(slackByCode).forEach((code, value) -> rows.add(new SlackRow(code, value)));
        slack.getItems().setAll(rows);
    }

    private static Label sectionTitle(String text) {
        Label label = new Label(text);
        label.getStyleClass().add("section-title");
        return label;
    }

    private static Label hint(String text) {
        Label label = new Label(text);
        label.getStyleClass().add("hint");
        label.setWrapText(true);
        return label;
    }
}
