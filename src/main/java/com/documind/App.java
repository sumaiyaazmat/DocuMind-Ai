
package com.documind;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

public class App extends Application {

    private Stage primaryStage;

    @Override
    public void start(Stage stage) {

        primaryStage = stage;

        // Show loading screen while backend starts
        Label loadingLabel = new Label(
                "Starting DocuMind Backend..."
        );

        loadingLabel.setStyle(
                "-fx-font-size: 16px;"
                        + "-fx-text-fill: #344E41;"
                        + "-fx-font-weight: bold;"
        );

        ProgressIndicator progressIndicator =
                new ProgressIndicator();

        progressIndicator.setMaxSize(45, 45);

        VBox loadingLayout = new VBox(
                18,
                progressIndicator,
                loadingLabel
        );

        loadingLayout.setAlignment(Pos.CENTER);

        loadingLayout.setStyle(
                "-fx-background-color: #F5F1E8;"
        );

        Scene loadingScene = new Scene(
                loadingLayout,
                850,
                550
        );

        stage.setTitle("DocuMind AI");

        stage.setScene(loadingScene);

        stage.setResizable(true);

        stage.setMinWidth(850);

        stage.setMinHeight(550);

        stage.show();


        // Start backend in background thread
        Thread backendThread = new Thread(() -> {

            try {

                BackendManager.startBackend();

                // Open login screen after backend is ready
                Platform.runLater(() -> {

                    if (!primaryStage.isShowing()) {
                        BackendManager.stopBackend();
                        return;
                    }

                    try {

                        FXMLLoader loader = new FXMLLoader(
                                getClass().getResource(
                                        "/fxml/login.fxml"
                                )
                        );

                        Parent root = loader.load();

                        Scene scene = new Scene(
                                root,
                                850,
                                550
                        );

                        primaryStage.setScene(scene);

                        primaryStage.setTitle(
                                "DocuMind AI - Login"
                        );

                        primaryStage.centerOnScreen();

                    } catch (Exception error) {

                        error.printStackTrace();

                        showStartupError(
                                "Unable to open login screen:\n"
                                        + error.getMessage()
                        );
                    }
                });

            } catch (Exception error) {

                error.printStackTrace();

                Platform.runLater(() -> {

                    if (primaryStage.isShowing()) {

                        showStartupError(
                                "Unable to start DocuMind backend.\n\n"
                                        + error.getMessage()
                        );
                    }

                    BackendManager.stopBackend();
                });
            }

        });

        backendThread.setDaemon(true);

        backendThread.start();
    }


    // Display startup error
    private void showStartupError(String message) {

        Alert alert = new Alert(
                Alert.AlertType.ERROR
        );

        alert.setTitle("DocuMind Startup Error");

        alert.setHeaderText(
                "Backend Startup Failed"
        );

        alert.setContentText(message);

        alert.showAndWait();

        Platform.exit();
    }


    // Stop backend when application closes
    @Override
    public void stop() {

        System.out.println(
                "Closing DocuMind Backend..."
        );

        BackendManager.stopBackend();

        System.out.println(
                "DocuMind Backend stopped."
        );
    }


    public static void main(String[] args) {

        launch(args);
    }
}
