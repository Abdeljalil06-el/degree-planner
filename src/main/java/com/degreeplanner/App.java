package com.degreeplanner;

import com.degreeplanner.persistence.DatabaseConfig;
import com.degreeplanner.service.PlannerService;
import com.degreeplanner.ui.AnalysisController;
import com.degreeplanner.ui.AnalysisView;
import com.degreeplanner.ui.CoursesController;
import com.degreeplanner.ui.CoursesView;
import com.degreeplanner.ui.Dialogs;
import com.degreeplanner.ui.ErrorMessages;
import com.degreeplanner.ui.MainView;
import com.degreeplanner.ui.PlanController;
import com.degreeplanner.ui.PlanView;
import com.degreeplanner.ui.PrerequisitesController;
import com.degreeplanner.ui.PrerequisitesView;
import com.degreeplanner.ui.TaskRunner;

import java.nio.file.Path;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.stage.Stage;

/**
 * The JavaFX entry point.
 *
 * <p>{@link #start} reads {@code config/database.properties}, builds the objects with {@link AppContext#create}
 * (which also brings the database schema up to date), then shows the four screens. If the settings are missing or
 * the database cannot be reached, it explains the problem in a dialog and closes, instead of crashing (FR8).
 * Run it with {@code mvn javafx:run}. Step 10 of the build order.
 */
public class App extends Application {

    /** The database settings, relative to the folder the application is started from (the project folder). */
    private static final Path SETTINGS = Path.of("config", "database.properties");

    private TaskRunner tasks;

    @Override
    public void start(Stage stage) {
        PlannerService service;
        try {
            service = AppContext.create(DatabaseConfig.load(SETTINGS)).plannerService();
        } catch (RuntimeException e) { // settings file missing or wrong, database stopped, migration failed
            Dialogs.showError("Degree Planner cannot start", ErrorMessages.of(e));
            Platform.exit();
            return;
        }
        tasks = new TaskRunner();

        stage.setTitle("Degree Planner");
        stage.setScene(new Scene(buildScreens(service, tasks).getRoot(), 1100, 680));
        stage.setMinWidth(800);
        stage.setMinHeight(500);
        stage.show();
    }

    /**
     * Creates the four screens and their controllers, and reloads each screen when its tab is opened. Separate from
     * {@link #start} so the screens can also be built around a service that uses fake DAOs.
     */
    static MainView buildScreens(PlannerService service, TaskRunner tasks) {
        CoursesView coursesView = new CoursesView();
        PrerequisitesView prerequisitesView = new PrerequisitesView();
        AnalysisView analysisView = new AnalysisView();
        PlanView planView = new PlanView();

        CoursesController courses = new CoursesController(coursesView, service, tasks);
        PrerequisitesController prerequisites = new PrerequisitesController(prerequisitesView, service, tasks);
        AnalysisController analysis = new AnalysisController(analysisView, service, tasks);
        PlanController plan = new PlanController(planView, service, tasks);
        courses.initialize();
        prerequisites.initialize();
        analysis.initialize();
        plan.initialize();

        MainView main = new MainView(coursesView, prerequisitesView, analysisView, planView);
        main.setOnCoursesShown(courses::refresh);
        main.setOnPrerequisitesShown(prerequisites::refresh);
        main.setOnAnalysisShown(analysis::refresh);
        main.setOnPlanShown(plan::refresh);
        return main;
    }

    /** Called by JavaFX when the window closes: stops the background thread. */
    @Override
    public void stop() {
        if (tasks != null) {
            tasks.shutdown();
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
