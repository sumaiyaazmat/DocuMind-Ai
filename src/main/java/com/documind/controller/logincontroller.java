
package com.documind.controller;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class logincontroller {

    // Backend URL
    private static final String API_URL = "http://127.0.0.1:8000";

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    // ---------------- LOGIN FIELDS ----------------

    @FXML
    private TextField usernameField;

    @FXML
    private PasswordField passwordField;

    @FXML
    private Button loginButton;

    @FXML
    private Label loginMessage;

    // ---------------- SIGNUP FIELDS ----------------

    @FXML
    private TextField fullNameField;

    @FXML
    private TextField signupEmailField;

    @FXML
    private PasswordField signupPasswordField;

    @FXML
    private PasswordField confirmPasswordField;

    @FXML
    private Button signupButton;

    @FXML
    private Label signupMessage;

    // ---------------- FORMS ----------------

    @FXML
    private VBox loginForm;

    @FXML
    private VBox signupForm;


    // ---------------- FORM SWITCHING ----------------

    @FXML
    private void showSignup() {

        loginForm.setVisible(false);
        loginForm.setManaged(false);

        signupForm.setVisible(true);
        signupForm.setManaged(true);

        loginMessage.setText("");
        signupMessage.setText("");
    }


    @FXML
    private void showLogin() {

        signupForm.setVisible(false);
        signupForm.setManaged(false);

        loginForm.setVisible(true);
        loginForm.setManaged(true);

        signupMessage.setText("");
        loginMessage.setText("");
    }


    // ---------------- SIGNUP ----------------

    @FXML
    private void handleSignup() {

        String name = fullNameField.getText().trim();
        String email = signupEmailField.getText().trim();
        String password = signupPasswordField.getText();
        String confirmPassword = confirmPasswordField.getText();

        // Empty field validation
        if (name.isEmpty() || email.isEmpty()
                || password.isEmpty() || confirmPassword.isEmpty()) {

            showMessage(
                    signupMessage,
                    "Please fill in all fields.",
                    false
            );

            return;
        }

        // Password length validation
        if (password.length() < 8) {

            showMessage(
                    signupMessage,
                    "Password must contain at least 8 characters.",
                    false
            );

            return;
        }

        // Confirm password validation
        if (!password.equals(confirmPassword)) {

            showMessage(
                    signupMessage,
                    "Passwords do not match.",
                    false
            );

            return;
        }

        // Signup JSON
        String json = "{"
                + "\"full_name\":\"" + escapeJson(name) + "\","
                + "\"email\":\"" + escapeJson(email) + "\","
                + "\"password\":\"" + escapeJson(password) + "\""
                + "}";

        signupButton.setDisable(true);
        signupButton.setText("Creating Account...");

        sendRequest("/signup", json)
                .thenAccept(response -> Platform.runLater(() -> {

                    signupButton.setDisable(false);
                    signupButton.setText("Create Account");

                    if (response.statusCode() == 200) {

                        usernameField.setText(email);
                        passwordField.clear();

                        fullNameField.clear();
                        signupEmailField.clear();
                        signupPasswordField.clear();
                        confirmPasswordField.clear();

                        showLogin();

                        showMessage(
                                loginMessage,
                                "Account created successfully! Please login.",
                                true
                        );

                    } else {

                        showMessage(
                                signupMessage,
                                extractError(response.body()),
                                false
                        );
                    }

                }))
                .exceptionally(error -> {

                    Platform.runLater(() -> {

                        signupButton.setDisable(false);
                        signupButton.setText("Create Account");

                        showMessage(
                                signupMessage,
                                "Cannot connect to DocuMind backend.",
                                false
                        );
                    });

                    return null;
                });
    }


    // ---------------- LOGIN ----------------

    @FXML
    private void handleLogin() {

        String email = usernameField.getText().trim();
        String password = passwordField.getText();

        if (email.isEmpty() || password.isEmpty()) {

            showMessage(
                    loginMessage,
                    "Please enter email and password.",
                    false
            );

            return;
        }

        // Login JSON
        String json = "{"
                + "\"email\":\"" + escapeJson(email) + "\","
                + "\"password\":\"" + escapeJson(password) + "\""
                + "}";

        loginButton.setDisable(true);
        loginButton.setText("Logging in...");

        sendRequest("/login", json)
                .thenAccept(response -> Platform.runLater(() -> {

                    loginButton.setDisable(false);
                    loginButton.setText("Login");

                    if (response.statusCode() == 200) {

                        // Get registered user's name from backend
                        String fullName = extractJsonValue(
                                response.body(),
                                "full_name"
                        );

                        if (fullName == null || fullName.isBlank()) {
                            fullName = "User";
                        }

                        // Open chat with registered user's name
                        openChatScreen(fullName);

                    } else {

                        showMessage(
                                loginMessage,
                                extractError(response.body()),
                                false
                        );
                    }

                }))
                .exceptionally(error -> {

                    Platform.runLater(() -> {

                        loginButton.setDisable(false);
                        loginButton.setText("Login");

                        showMessage(
                                loginMessage,
                                "Cannot connect to DocuMind backend. "
                                        + "Please start the server.",
                                false
                        );
                    });

                    return null;
                });
    }


    // ---------------- HTTP REQUEST ----------------

    private CompletableFuture<HttpResponse<String>> sendRequest(
            String endpoint,
            String json) {

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(API_URL + endpoint))
                .timeout(Duration.ofSeconds(30))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json))
                .build();

        return CompletableFuture.supplyAsync(() -> {

            try {

                return httpClient.send(
                        request,
                        HttpResponse.BodyHandlers.ofString()
                );

            } catch (Exception error) {

                throw new RuntimeException(error);
            }
        });
    }


    // ---------------- JSON HELPERS ----------------

    private String escapeJson(String value) {

        return value
                .replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }


    private String extractError(String response) {

        String detail = extractJsonValue(response, "detail");

        if (detail != null) {
            return detail;
        }

        return "Something went wrong. Please try again.";
    }


    private String extractJsonValue(String json, String key) {

        Pattern pattern = Pattern.compile(
                "\"" + Pattern.quote(key)
                        + "\"\\s*:\\s*\"((?:\\\\.|[^\"\\\\])*)\""
        );

        Matcher matcher = pattern.matcher(json);

        if (matcher.find()) {

            return matcher.group(1)
                    .replace("\\\"", "\"")
                    .replace("\\\\", "\\")
                    .replace("\\n", "\n")
                    .replace("\\r", "\r")
                    .replace("\\t", "\t");
        }

        return null;
    }


    // ---------------- MESSAGE DISPLAY ----------------

    private void showMessage(
            Label label,
            String message,
            boolean success) {

        label.setText(message);

        if (success) {

            label.setStyle("-fx-text-fill: #405B49;");

        } else {

            label.setStyle("-fx-text-fill: #B23A48;");
        }
    }


    // ---------------- OPEN CHAT SCREEN ----------------

    private void openChatScreen(String fullName) {

        try {

            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/fxml/chat.fxml")
            );

            Parent root = loader.load();

            // Pass registered name to Chat Controller
            Object controller = loader.getController();

            if (controller instanceof chatcontroller) {

                ((chatcontroller) controller).setUserName(fullName);
            }

            Stage stage = (Stage) usernameField
                    .getScene()
                    .getWindow();

            Scene scene = new Scene(root, 950, 650);

            stage.setScene(scene);
            stage.setTitle("DocuMind AI - Chat");
            stage.centerOnScreen();

        } catch (IOException error) {

            error.printStackTrace();

            Alert alert = new Alert(Alert.AlertType.ERROR);

            alert.setTitle("Chat Screen Error");
            alert.setHeaderText("Unable to open Chat Screen");
            alert.setContentText(error.getMessage());

            alert.showAndWait();
        }
    }

}
