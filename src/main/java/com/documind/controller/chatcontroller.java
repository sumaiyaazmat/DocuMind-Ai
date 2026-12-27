
package com.documind.controller;

import com.documind.document.PdfReader;
import com.documind.dsa.InvertedIndex;
import com.documind.dsa.Trie;
import com.documind.preprocessing.TextProcessor;
import com.documind.service.DocumentSearchService;

import javafx.application.Platform;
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

    // FXML Components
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

    @FXML
    private ScrollPane chatScrollPane;


    // Document Variables
    private File selectedPDF;

    private ArrayList<String> extractedPages =
            new ArrayList<>();

    private InvertedIndex invertedIndex;

    // Trie for Autocomplete
    private Trie trie = new Trie();

    // Search Service
    private DocumentSearchService searchService =
            new DocumentSearchService();


    // Upload PDF
    @FXML
    private void handleBrowsePDF() {

        FileChooser fileChooser = new FileChooser();

        fileChooser.setTitle("Select PDF Document");

        fileChooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter(
                        "PDF Files", "*.pdf"
                )
        );

        File file = fileChooser.showOpenDialog(
                browseButton.getScene().getWindow()
        );

        if (file == null) {
            return;
        }

        try {

            // Extract PDF pages
            ArrayList<String> pages =
                    PdfReader.extractPages(file);

            // Check readable text
            boolean hasText = false;

            for (String page : pages) {

                if (page != null && !page.isBlank()) {
                    hasText = true;
                    break;
                }
            }

            if (!hasText) {

                showAlert(
                        "Invalid PDF",
                        "This PDF does not contain readable text."
                );

                return;
            }

            // Store PDF information
            selectedPDF = file;

            extractedPages = pages;

            // Build Inverted Index
            invertedIndex = new InvertedIndex();

            invertedIndex.buildIndex(extractedPages);


            // Build Trie from PDF words
            trie = new Trie();

            for (String page : extractedPages) {

                ArrayList<String> words =
                        TextProcessor.tokenize(page);

                for (String word : words) {
                    trie.insert(word);
                }
            }


            // Temporary Trie Test
            System.out.println(
                    "Trie Suggestions: " +
                            trie.autocomplete("mach")
            );


            // Update UI
            fileNameLabel.setText(file.getName());

            statusLabel.setText(
                    "PDF uploaded and indexed successfully!"
            );

            questionField.setDisable(false);

            sendButton.setDisable(false);

            removeButton.setDisable(false);

            addSystemMessage(
                    "Your document has been uploaded successfully. " +
                            "You can now ask questions about it."
            );

        } catch (IOException e) {

            showAlert(
                    "Upload Error",
                    "Unable to read PDF: " + e.getMessage()
            );

            e.printStackTrace();
        }
    }


    // Remove PDF
    @FXML
    private void handleRemovePDF() {

        selectedPDF = null;

        extractedPages.clear();

        invertedIndex = null;

        // Reset Trie
        trie = new Trie();

        fileNameLabel.setText("No document selected");

        statusLabel.setText(
                "Upload a PDF to get started."
        );

        questionField.clear();

        questionField.setDisable(true);

        sendButton.setDisable(true);

        removeButton.setDisable(true);

        addSystemMessage(
                "Document removed. Please upload another PDF."
        );
    }


    // Send Question
    @FXML
    private void handleSendMessage() {

        String question = questionField.getText().trim();

        if (question.isEmpty()) {
            return;
        }

        if (selectedPDF == null || invertedIndex == null) {

            showAlert(
                    "No Document",
                    "Please upload a PDF first."
            );

            return;
        }

        // Display user's question
        addUserMessage(question);

        questionField.clear();

        try {

            // Search using Inverted Index, KMP and MaxHeap
            ArrayList<String> results =
                    searchService.search(
                            extractedPages,
                            invertedIndex,
                            question
                    );

            // Display results
            for (String result : results) {

                addResultMessage(result);
            }

        } catch (Exception e) {

            addSystemMessage(
                    "An error occurred while searching the document."
            );

            e.printStackTrace();
        }
    }


    // Display User Message
    private void addUserMessage(String message) {

        Label messageLabel = new Label(message);

        messageLabel.setWrapText(true);

        messageLabel.setMaxWidth(850);

        messageLabel.setStyle(
                "-fx-background-color: #A3B18A;" +
                        "-fx-text-fill: #263A32;" +
                        "-fx-padding: 12;" +
                        "-fx-background-radius: 12;" +
                        "-fx-font-size: 14px;"
        );

        messageContainer.getChildren().add(messageLabel);

        scrollToBottom();
    }


    // Display Search Results
    private void addResultMessage(String message) {

        Label resultLabel = new Label(message);

        resultLabel.setWrapText(true);

        resultLabel.setMaxWidth(850);

        resultLabel.setStyle(
                "-fx-background-color: #F5F1E8;" +
                        "-fx-text-fill: #343A36;" +
                        "-fx-padding: 14;" +
                        "-fx-background-radius: 10;" +
                        "-fx-font-size: 13px;"
        );

        messageContainer.getChildren().add(resultLabel);

        scrollToBottom();
    }


    // Display System Message
    private void addSystemMessage(String message) {

        Label systemLabel = new Label(message);

        systemLabel.setWrapText(true);

        systemLabel.setMaxWidth(850);

        systemLabel.setStyle(
                "-fx-background-color: #FFFFFF;" +
                        "-fx-text-fill: #526052;" +
                        "-fx-padding: 12;" +
                        "-fx-background-radius: 10;" +
                        "-fx-font-size: 13px;"
        );

        messageContainer.getChildren().add(systemLabel);

        scrollToBottom();
    }


    // Scroll Chat to Bottom
    private void scrollToBottom() {

        if (chatScrollPane != null) {

            Platform.runLater(
                    () -> chatScrollPane.setVvalue(1.0)
            );
        }
    }


    // Logout
    @FXML
    private void handleLogout() {

        try {

            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/fxml/login.fxml")
            );

            Parent root = loader.load();

            Stage stage = (Stage) logoutButton
                    .getScene()
                    .getWindow();

            Scene scene = new Scene(root);

            stage.setScene(scene);

            stage.setTitle("DocuMind");

            stage.show();

        } catch (IOException e) {

            showAlert(
                    "Logout Error",
                    "Unable to return to login screen."
            );

            e.printStackTrace();
        }
    }


    // Alert Helper
    private void showAlert(String title, String message) {

        Alert alert = new Alert(
                Alert.AlertType.INFORMATION
        );

        alert.setTitle(title);

        alert.setHeaderText(null);

        alert.setContentText(message);

        alert.showAndWait();
    }
}
