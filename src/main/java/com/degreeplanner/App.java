package com.degreeplanner;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

/**
 * The JavaFX entry point. For now it shows a welcome window.
 *
 * <p>Step 10: {@code start} will load {@code config/database.properties}, build the objects with
 * {@link AppContext#create}, and show {@code ui.MainView} with its three screens instead of the welcome window.
 */
public class App extends Application {

    @Override
    public void start(Stage stage){
        Label title=new Label("Welcome to Degree Planner!");
        Label description = new Label(
            "Plan your courses and manage prerequisites."
        );

        Button startButton = new Button("Get Started");

        VBox root = new VBox(15);
        root.getChildren().addAll(title, description, startButton);

        Scene scene=new Scene(root,500,300);

        stage.setTitle("Degree Planner");
        stage.setScene(scene);
        stage.show();
    }

    public static void main(String[] args){
        launch(args);
    }
}
