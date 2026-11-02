package com.degreeplanner;

import javax.swing.plaf.LabelUI;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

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
