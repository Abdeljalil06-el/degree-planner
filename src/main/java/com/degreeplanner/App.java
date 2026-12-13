package com.degreeplanner;

import com.degreeplanner.persistence.DatabaseConfig;
import com.degreeplanner.service.PlannerService;
import com.degreeplanner.service.ProgrammeService;
import com.degreeplanner.service.StudentService;
import com.degreeplanner.ui.AnalysisController;
import com.degreeplanner.ui.AnalysisView;
import com.degreeplanner.ui.CoursesController;
import com.degreeplanner.ui.CoursesView;
import com.degreeplanner.ui.Dialogs;
import com.degreeplanner.ui.ErrorMessages;
import com.degreeplanner.ui.MainView;
import com.degreeplanner.ui.MapController;
import com.degreeplanner.ui.MapView;
import com.degreeplanner.ui.PlanController;
import com.degreeplanner.ui.PlanView;
import com.degreeplanner.ui.PrerequisitesController;
import com.degreeplanner.ui.PrerequisitesView;
import com.degreeplanner.ui.ProgrammesController;
import com.degreeplanner.ui.ProgrammesView;
import com.degreeplanner.ui.StudentsController;
import com.degreeplanner.ui.StudentsView;
import com.degreeplanner.ui.TaskRunner;

import java.nio.file.Files;
import java.nio.file.Path;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.stage.Stage;

/**
 * The JavaFX entry point.
 *
 * <p>{@link #start} reads the database settings (see {@link Settings}), builds the objects with {@link AppContext#create}
 * (which also brings the database schema up to date), then shows the screens. If the settings are missing or
 * the database cannot be reached, it explains the problem in a dialog and closes, instead of crashing (FR8).
 * Run it with {@code mvn javafx:run}.
 */
public class App extends Application {


    private TaskRunner tasks;

    @Override
    public void start(Stage stage) {
        Path settings = Settings.locate(Path.of("").toAbsolutePath(), Path.of(System.getProperty("user.home")));
        if (!Files.isRegularFile(settings)) {
            Dialogs.showError("Degree Planner cannot start", Settings.missingMessage(settings));
            Platform.exit();
            return;
        }
        AppContext context;
        try {
            context = AppContext.create(DatabaseConfig.load(settings));
        } catch (RuntimeException e) { // settings file missing or wrong, database stopped, migration failed
            Dialogs.showError("Degree Planner cannot start", ErrorMessages.of(e));
            Platform.exit();
            return;
        }
        tasks = new TaskRunner();

        MainView main = buildScreens(context.plannerService(), context.programmeService(), context.studentService(),
                tasks);
        stage.setTitle("Degree Planner");
        stage.setScene(new Scene(main.getRoot(), 1180, 720));
        stage.setMinWidth(900);
        stage.setMinHeight(560);
        stage.show();
    }

    /**
     * Creates the screens and their controllers, and reloads each screen when its tab is opened. Separate from
     * {@link #start} so the screens can also be built around services that use fake DAOs.
     */
    static MainView buildScreens(PlannerService planner, ProgrammeService programmes, StudentService students,
                                 TaskRunner tasks) {
        MainView main = new MainView();

        CoursesView coursesView = new CoursesView();
        CoursesController courses = new CoursesController(coursesView, planner, tasks);
        courses.initialize();
        main.addScreen("Courses", coursesView.getRoot(), courses::refresh);

        PrerequisitesView prerequisitesView = new PrerequisitesView();
        PrerequisitesController prerequisites = new PrerequisitesController(prerequisitesView, planner, tasks);
        prerequisites.initialize();
        main.addScreen("Prerequisites", prerequisitesView.getRoot(), prerequisites::refresh);

        ProgrammesView programmesView = new ProgrammesView();
        ProgrammesController programmeEditor = new ProgrammesController(programmesView, programmes, planner, tasks);
        programmeEditor.initialize();
        main.addScreen("Programmes", programmesView.getRoot(), programmeEditor::refresh);

        MapView mapView = new MapView();
        MapController map = new MapController(mapView, planner, tasks);
        map.initialize();
        main.addScreen("Map", mapView.getRoot(), map::refresh);

        AnalysisView analysisView = new AnalysisView();
        AnalysisController analysis = new AnalysisController(analysisView, planner, tasks);
        analysis.initialize();
        main.addScreen("Analysis", analysisView.getRoot(), analysis::refresh);

        PlanView planView = new PlanView();
        PlanController plan = new PlanController(planView, planner, tasks);
        plan.initialize();
        main.addScreen("Plan", planView.getRoot(), plan::refresh);

        StudentsView studentsView = new StudentsView();
        StudentsController studentScreen =
                new StudentsController(studentsView, students, programmes, planner, tasks);
        studentScreen.initialize();
        main.addScreen("Students", studentsView.getRoot(), studentScreen::refresh);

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
