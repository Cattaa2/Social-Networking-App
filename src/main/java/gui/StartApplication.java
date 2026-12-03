package gui;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;
import javafx.scene.control.Label;

public class StartApplication extends Application {
    @Override
    public void start(Stage primaryStage) {
        Label label = new Label("JavaFX functioneaza!");
        Scene scene = new Scene(new StackPane(label), 400, 250);

        primaryStage.setTitle("retea socializare");
        primaryStage.setScene(scene);
        primaryStage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
