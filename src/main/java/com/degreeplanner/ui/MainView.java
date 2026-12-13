package com.degreeplanner.ui;

import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;

/**
 * The content of the main window: one tab per screen (Courses, Prerequisites, Analysis, Plan).
 *
 * <p>{@code App} puts its root node into the {@code Scene}, and uses the {@code setOn...Shown} methods to reload a
 * screen each time its tab is opened, so a course added in one tab appears in the others. Step 10 of the build
 * order.
 */
public class MainView {

    private final TabPane tabs = new TabPane();
    private final Tab coursesTab;
    private final Tab prerequisitesTab;
    private final Tab analysisTab;
    private final Tab planTab;

    /**
     * @param courses       the Courses screen
     * @param prerequisites the Prerequisites screen
     * @param analysis      the Analysis screen
     * @param plan          the Plan screen
     */
    public MainView(CoursesView courses, PrerequisitesView prerequisites, AnalysisView analysis, PlanView plan) {
        coursesTab = tab("Courses", courses.getRoot());
        prerequisitesTab = tab("Prerequisites", prerequisites.getRoot());
        analysisTab = tab("Analysis", analysis.getRoot());
        planTab = tab("Plan", plan.getRoot());
        tabs.getTabs().addAll(coursesTab, prerequisitesTab, analysisTab, planTab);
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        tabs.getStylesheets().add(MainView.class.getResource("degree-planner.css").toExternalForm());
    }

    /** The root node to put into the Scene. */
    public Parent getRoot() {
        return tabs;
    }

    /** What happens each time the Courses tab is opened. */
    public void setOnCoursesShown(Runnable action) {
        whenSelected(coursesTab, action);
    }

    /** What happens each time the Prerequisites tab is opened. */
    public void setOnPrerequisitesShown(Runnable action) {
        whenSelected(prerequisitesTab, action);
    }

    /** What happens each time the Analysis tab is opened. */
    public void setOnAnalysisShown(Runnable action) {
        whenSelected(analysisTab, action);
    }

    /** What happens each time the Plan tab is opened. */
    public void setOnPlanShown(Runnable action) {
        whenSelected(planTab, action);
    }

    private static Tab tab(String title, Node content) {
        Tab tab = new Tab(title, content);
        tab.setId(title.toLowerCase() + "Tab");
        return tab;
    }

    private static void whenSelected(Tab tab, Runnable action) {
        tab.setOnSelectionChanged(event -> {
            if (tab.isSelected()) {
                action.run();
            }
        });
    }
}
