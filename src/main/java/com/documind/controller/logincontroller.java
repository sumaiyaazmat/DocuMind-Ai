
package com.documind.controller;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

import java.io.IOException;

public class logincontroller {

    @FXML
    private TextField usernameField;

    @FXML
    private PasswordField passwordField;

    @FXML
    private void handleLogin() {

        String username = usernameField.getText().trim();
        String password = passwordField.getText();

        // Check empty fields
        if (username.isEmpty() || password.isEmpty()) {

            Alert alert = new Alert(Alert.AlertType.WARNING);
            alert.setTitle("Login Required");
            alert.setHeaderText(null);
            alert.setContentText("Please enter username and password.");
            alert.showAndWait();

            return;
        }

        try {

            // Load Chat Screen
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/fxml/chat.fxml")
            );

            Parent root = loader.load();

            // Get current window
            Stage stage = (Stage) usernameField.getScene().getWindow();

            // Create new scene
            Scene scene = new Scene(root, 950, 650);

            stage.setScene(scene);
            stage.setTitle("DocuMind AI - Chat");
            stage.centerOnScreen();

           }
//        catch (IOException e) {
//
//            e.printStackTrace();
//
//            Alert alert = new Alert(Alert.AlertType.ERROR);
//            alert.setTitle("Error");
//            alert.setHeaderText("Unable to open Chat Screen");
//            alert.setContentText(e.getMessage());
//            alert.showAndWait();
//        }

catch (Exception e) {

                e.printStackTrace();

                String errorDetails = e.toString();

                if (e.getCause() != null) {
                    errorDetails += "\n\nCause: " + e.getCause().toString();
                }

                Alert alert = new Alert(Alert.AlertType.ERROR);
                alert.setTitle("Chat Screen Error");
                alert.setHeaderText("Unable to open Chat Screen");
                alert.setContentText(errorDetails);
                alert.getDialogPane().setPrefWidth(550);
                alert.showAndWait();
            }

        }
}
