package com.degreeplanner.ui;

import javafx.scene.Parent;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;

/**
 * The content of the main window: one tab per screen.
 *
 * <p>{@code App} adds the screens with {@link #addScreen}, giving each one what to do when its tab is opened (reload
 * its data), so a course added in one tab appears in the others. It also applies the style sheet of the whole
 * window.
 */
public class MainView {

    private final TabPane tabs = new TabPane();

    public MainView() {
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        tabs.getStylesheets().add(MainView.class.getResource("degree-planner.css").toExternalForm());
    }

    /**
     * Adds a tab.
     *
     * @param title     the text of the tab
     * @param content   the screen
     * @param whenShown what to do each time the tab is opened, usually the controller's {@code refresh}
     */
    public void addScreen(String title, Parent content, Runnable whenShown) {
        Tab tab = new Tab(title, content);
        tab.setId(title.toLowerCase().replace(' ', '-') + "-tab");
        tab.setOnSelectionChanged(event -> {
            if (tab.isSelected()) {
                whenShown.run();
            }
        });
        tabs.getTabs().add(tab);
    }

    /** The root node to put into the Scene. */
    public Parent getRoot() {
        return tabs;
    }
}
