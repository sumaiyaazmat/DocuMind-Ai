
package com.documind.controller;

import com.documind.document.PdfReader;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;

public class chatcontroller {

    @FXML
    private Button logoutButton;

    @FXML
    private Button browseButton;

    @FXML
    private Button removeButton;

    @FXML
    private Button sendButton;

    @FXML
    private TextField questionField;

    @FXML
    private Label fileNameLabel;

    @FXML
    private Label statusLabel;

    @FXML
    private VBox messageContainer;

    // Selected PDF file
    private File selectedPDF;

    // Extracted text of every PDF page
    private ArrayList<String> extractedPages = new ArrayList<>();


    // ==========================================
    // 1. UPLOAD AND READ PDF
    // ==========================================

    @FXML
    private void handleBrowsePDF() {

        FileChooser fileChooser = new FileChooser();

        fileChooser.setTitle("Select PDF Document");

        fileChooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter(
                        "PDF Files", "*.pdf"
                )
        );

        Stage stage = (Stage) browseButton.getScene().getWindow();

        File file = fileChooser.showOpenDialog(stage);

        if (file != null) {

            try {

                // Extract text from PDF
                ArrayList<String> pages =
                        PdfReader.extractPages(file);

                // Check if PDF contains readable text
                boolean hasText = false;

                for (String page : pages) {

                    if (!page.isBlank()) {

                        hasText = true;
                        break;
                    }
                }

                if (!hasText) {

                    selectedPDF = null;
                    extractedPages.clear();

                    fileNameLabel.setText("No document selected");

                    statusLabel.setText(
                            "No readable text found in this PDF."
                    );

                    questionField.setDisable(true);
                    sendButton.setDisable(true);
                    removeButton.setDisable(true);

                    showAlert(
                            Alert.AlertType.WARNING,
                            "Empty PDF",
                            "This PDF does not contain readable text. " +
                                    "It may be a scanned document."
                    );

                    return;
                }

                // Save selected file and extracted pages
                selectedPDF = file;
                extractedPages = pages;
                for (int i = 0; i < extractedPages.size(); i++) {

                    System.out.println("PAGE " + (i + 1));

                    System.out.println(extractedPages.get(i));

                    System.out.println("----------------------");
                }

                // Update UI
                fileNameLabel.setText(file.getName());

                statusLabel.setText(
                        "PDF processed successfully! Total pages: "
                                + extractedPages.size()
                );

                removeButton.setDisable(false);
                questionField.setDisable(false);
                sendButton.setDisable(false);

                // Clear previous conversation
                messageContainer.getChildren().clear();

                Label welcomeMessage = new Label(
                        "Your document is ready! Ask any question " +
                                "about your uploaded PDF."
                );

                welcomeMessage.setWrapText(true);
                welcomeMessage.getStyleClass().add("empty-message");

                messageContainer.getChildren().add(welcomeMessage);

            } catch (IOException e) {

                e.printStackTrace();

                showAlert(
                        Alert.AlertType.ERROR,
                        "PDF Error",
                        "Unable to read PDF: " + e.getMessage()
                );
            }
        }
    }


    // ==========================================
    // 2. REMOVE PDF
    // ==========================================

    @FXML
    private void handleRemovePDF() {

        selectedPDF = null;

        extractedPages.clear();

        fileNameLabel.setText("No document selected");

        statusLabel.setText(
                "Please upload a PDF to begin."
        );

        removeButton.setDisable(true);

        questionField.clear();
        questionField.setDisable(true);

        sendButton.setDisable(true);

        messageContainer.getChildren().clear();

        Label emptyMessage = new Label(
                "Your document conversation will appear here."
        );

        emptyMessage.setWrapText(true);
        emptyMessage.getStyleClass().add("empty-message");

        messageContainer.getChildren().add(emptyMessage);
    }


    // ==========================================
    // 3. SEND QUESTION
    // ==========================================

    @FXML
    private void handleSendMessage() {

        String question = questionField.getText().trim();

        if (question.isEmpty()) {
            return;
        }

        if (selectedPDF == null || extractedPages.isEmpty()) {

            statusLabel.setText(
                    "Please upload a PDF first."
            );

            return;
        }

        // Remove initial empty message
        if (messageContainer.getChildren().size() == 1
                && messageContainer.getChildren().get(0)
                instanceof Label) {

            Label firstLabel =
                    (Label) messageContainer.getChildren().get(0);

            if (firstLabel.getStyleClass().contains("empty-message")) {

                messageContainer.getChildren().clear();
            }
        }

        // Display user's question
        Label userMessage = new Label(
                "You: " + question
        );

        userMessage.setWrapText(true);
        userMessage.setMaxWidth(570);

        userMessage.setStyle(
                "-fx-background-color: #E8EDE2;" +
                        "-fx-padding: 12px;" +
                        "-fx-background-radius: 10px;" +
                        "-fx-text-fill: #263A32;" +
                        "-fx-font-size: 13px;"
        );

        messageContainer.getChildren().add(userMessage);


        // Temporary AI response
        Label aiMessage = new Label(
                "DocuMind AI: Your question has been received. " +
                        "Your PDF contains " + extractedPages.size() +
                        " pages. The AI question-answering backend " +
                        "will be connected in the next stage."
        );

        aiMessage.setWrapText(true);
        aiMessage.setMaxWidth(570);

        aiMessage.setStyle(
                "-fx-background-color: #F5F1E8;" +
                        "-fx-padding: 12px;" +
                        "-fx-background-radius: 10px;" +
                        "-fx-text-fill: #343A36;" +
                        "-fx-font-size: 13px;"
        );

        messageContainer.getChildren().add(aiMessage);

        questionField.clear();
    }


    // ==========================================
    // 4. LOGOUT
    // ==========================================

    @FXML
    private void handleLogout() {

        try {

            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/fxml/login.fxml")
            );

            Parent root = loader.load();

            Stage stage = (Stage) logoutButton.getScene().getWindow();

            Scene scene = new Scene(root, 850, 550);

            stage.setScene(scene);

            stage.setTitle("DocuMind AI - Login");

            stage.centerOnScreen();

        } catch (IOException e) {

            e.printStackTrace();

            showAlert(
                    Alert.AlertType.ERROR,
                    "Logout Error",
                    "Unable to open login screen."
            );
        }
    }


    // ==========================================
    // 5. ALERT METHOD
    // ==========================================

    private void showAlert(
            Alert.AlertType type,
            String title,
            String message) {

        Alert alert = new Alert(type);

        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);

        alert.showAndWait();
    }

}
