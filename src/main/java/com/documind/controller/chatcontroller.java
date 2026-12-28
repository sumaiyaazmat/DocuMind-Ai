
package com.documind.controller;

import com.documind.document.PdfReader;
import com.documind.dsa.InvertedIndex;
import com.documind.dsa.Trie;
import com.documind.preprocessing.TextProcessor;
import com.documind.service.DocumentSearchService;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import javafx.application.Platform;
import javafx.concurrent.Task;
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
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Map;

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

    @FXML
    private ScrollPane chatScrollPane;


    // Document Variables

    private File selectedPDF;

    private ArrayList<String> extractedPages = new ArrayList<>();

    private InvertedIndex invertedIndex;

    private Trie trie = new Trie();

    private DocumentSearchService searchService =
            new DocumentSearchService();


    // HTTP Client for Python Backend

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    private final ObjectMapper objectMapper = new ObjectMapper();

    private static final String API_URL =
            "http://127.0.0.1:8000/ask";

    @FXML
    private Label userLabel;

    public void setUserName(String name) {
        userLabel.setText("Welcome, " + name);
    }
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

            ArrayList<String> pages =
                    PdfReader.extractPages(file);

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

            selectedPDF = file;

            extractedPages = pages;

            // Build Inverted Index

            invertedIndex = new InvertedIndex();

            invertedIndex.buildIndex(extractedPages);


            // Build Trie

            trie = new Trie();

            for (String page : extractedPages) {

                ArrayList<String> words =
                        TextProcessor.tokenize(page);

                for (String word : words) {
                    trie.insert(word);
                }
            }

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

        addUserMessage(question);

        questionField.clear();

        // Prevent multiple requests

        sendButton.setDisable(true);

        questionField.setDisable(true);

        statusLabel.setText("Generating AI answer...");

        try {

            // Retrieve relevant PDF content using DSA

            ArrayList<String> results =
                    searchService.search(
                            extractedPages,
                            invertedIndex,
                            question
                    );

            if (results.isEmpty()) {

                addSystemMessage(
                        "No relevant information was found " +
                                "in the uploaded document."
                );

                sendButton.setDisable(false);

                questionField.setDisable(false);

                statusLabel.setText("Ready");

                return;
            }

            // Prepare context for Llama

            StringBuilder contextBuilder = new StringBuilder();

            for (String result : results) {

                contextBuilder.append(result);
                contextBuilder.append("\n\n");
            }

            String context = contextBuilder.toString();

            // Call Python API in background

            Task<String> aiTask = new Task<>() {

                @Override
                protected String call() throws Exception {

                    return getAIAnswer(question, context);
                }
            };


            aiTask.setOnSucceeded(event -> {

                String answer = aiTask.getValue();

                addResultMessage(answer);

                // Display retrieved sources and page references

                addSystemMessage(
                        "Retrieved document sources:\n\n" + context
                );

                sendButton.setDisable(false);

                questionField.setDisable(false);

                statusLabel.setText("Ready");

                questionField.requestFocus();
            });


            aiTask.setOnFailed(event -> {

                Throwable error = aiTask.getException();

                addSystemMessage(
                        "Unable to generate AI answer: " +
                                error.getMessage()
                );

                sendButton.setDisable(false);

                questionField.setDisable(false);

                statusLabel.setText("AI request failed");

                error.printStackTrace();
            });


            Thread thread = new Thread(aiTask);

            thread.setDaemon(true);

            thread.start();

        } catch (Exception e) {

            addSystemMessage(
                    "An error occurred while retrieving document content."
            );

            sendButton.setDisable(false);

            questionField.setDisable(false);

            statusLabel.setText("Search failed");

            e.printStackTrace();
        }
    }


    // Connect Java with FastAPI and Ollama

    private String getAIAnswer(
            String question,
            String context
    ) throws Exception {

        // Create JSON request body

        String requestBody = objectMapper.writeValueAsString(
                Map.of(
                        "question", question,
                        "context", context
                )
        );

        // Create HTTP request

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(API_URL))
                .header("Content-Type", "application/json")
                .timeout(Duration.ofSeconds(180))
                .POST(
                        HttpRequest.BodyPublishers.ofString(requestBody)
                )
                .build();

        // Send request to Python backend

        HttpResponse<String> response = httpClient.send(
                request,
                HttpResponse.BodyHandlers.ofString()
        );

        if (response.statusCode() != 200) {

            throw new IOException(
                    "Backend Error (" +
                            response.statusCode() +
                            "): " + response.body()
            );
        }

        // Read JSON response

        JsonNode jsonResponse =
                objectMapper.readTree(response.body());

        JsonNode answerNode = jsonResponse.get("answer");

        if (answerNode == null || answerNode.isNull()) {

            throw new IOException(
                    "AI answer was not received from backend."
            );
        }

        return answerNode.asText();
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


    // Display AI Answer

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
