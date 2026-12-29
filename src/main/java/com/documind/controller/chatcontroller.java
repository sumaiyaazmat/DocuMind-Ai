
package com.documind.controller;

import com.documind.document.DocumentData;
import com.documind.document.DocumentReader;
import com.documind.service.DocumentSearchService;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.TilePane;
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
import java.util.HashMap;
import java.util.Map;


public class chatcontroller {

    // =====================================
    // FXML COMPONENTS
    // =====================================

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
    private Label userLabel;

    @FXML
    private VBox messageContainer;

    @FXML
    private ScrollPane chatScrollPane;

    @FXML
    private TilePane documentChipsPane;

    @FXML
    private ScrollPane documentChipsScrollPane;


    // =====================================
    // MULTIPLE DOCUMENTS
    // =====================================

    private final ObservableList<DocumentData> documents =
            FXCollections.observableArrayList();

    private DocumentData selectedDocument;


    // =====================================
    // DSA SEARCH SERVICE
    // =====================================

    private final DocumentSearchService searchService =
            new DocumentSearchService();


    // =====================================
    // HTTP CLIENT
    // =====================================

    private final HttpClient httpClient =
            HttpClient.newBuilder()
                    .connectTimeout(Duration.ofSeconds(10))
                    .build();

    private final ObjectMapper objectMapper =
            new ObjectMapper();

    private static final String API_URL =
            "http://127.0.0.1:8000/ask";


    // =====================================
    // CONVERSATION MANAGEMENT
    // =====================================

    private int conversationVersion = 0;

    private boolean requestInProgress = false;


    // =====================================
    // INITIALIZE
    // =====================================

    @FXML
    public void initialize() {

        updateDocumentChips();

        updateSelectionUI();
    }


    // =====================================
    // UPDATE DOCUMENT CHIPS
    // =====================================

    private void updateDocumentChips() {

        documentChipsPane.getChildren().clear();

        for (DocumentData document : documents) {

            Button documentButton = new Button(
                    document.getFileName()
            );

            documentButton.getStyleClass().add("document-chip");

            documentButton.setTooltip(
                    new Tooltip(
                            document.getFileName()
                                    + " | "
                                    + document.getSections().size()
                                    + " sections"
                    )
            );

            if (selectedDocument == document) {

                documentButton.getStyleClass()
                        .add("selected-document-chip");
            }

            documentButton.setOnAction(event -> {

                if (selectedDocument != document) {

                    selectedDocument = document;

                    startNewDocumentChat(document);

                }

                updateDocumentChips();
                updateSelectionUI();
            });

            documentChipsPane.getChildren().add(documentButton);
        }
    }


    // =====================================
    // SET USER NAME
    // =====================================

    public void setUserName(String fullName) {

        if (userLabel != null) {

            if (fullName == null || fullName.trim().isEmpty()) {

                userLabel.setText("Welcome");

            } else {

                userLabel.setText("Welcome, " + fullName);
            }
        }
    }


    // =====================================
    // START NEW DOCUMENT CHAT
    // =====================================

    private void startNewDocumentChat(DocumentData document) {

        conversationVersion++;

        // Clear previous conversation
        messageContainer.getChildren().clear();

        if (document == null) {

            fileNameLabel.setText("No document selected");

            addSystemMessage(
                    "Select a document to start asking questions."
            );

            updateDocumentChips();
            updateSelectionUI();

            return;
        }

        fileNameLabel.setText(
                "Selected: " + document.getFileName()
        );

        addSystemMessage(
                "You are now chatting with: "
                        + document.getFileName()
                        + "\nAsk questions about this document."
        );

        statusLabel.setText(
                document.getFileName() + " is ready for questions."
        );

        updateDocumentChips();
        updateSelectionUI();
    }


    // =====================================
    // BROWSE AND UPLOAD DOCUMENTS
    // =====================================

    @FXML
    private void handleBrowsePDF() {

        FileChooser fileChooser = new FileChooser();

        fileChooser.setTitle("Select Documents");

        fileChooser.getExtensionFilters().addAll(

                new FileChooser.ExtensionFilter(
                        "Supported Documents",
                        "*.pdf",
                        "*.docx",
                        "*.pptx",
                        "*.txt"
                ),

                new FileChooser.ExtensionFilter(
                        "PDF Files",
                        "*.pdf"
                ),

                new FileChooser.ExtensionFilter(
                        "Word Documents",
                        "*.docx"
                ),

                new FileChooser.ExtensionFilter(
                        "PowerPoint Files",
                        "*.pptx"
                ),

                new FileChooser.ExtensionFilter(
                        "Text Files",
                        "*.txt"
                )
        );


        Stage stage = (Stage) browseButton
                .getScene()
                .getWindow();


        // Multiple file selection
        java.util.List<File> selectedFiles =
                fileChooser.showOpenMultipleDialog(stage);


        if (selectedFiles == null || selectedFiles.isEmpty()) {

            return;
        }


        int uploadedCount = 0;


        for (File file : selectedFiles) {

            try {

                // Prevent duplicate uploads
                boolean alreadyUploaded = documents.stream()
                        .anyMatch(document ->
                                document.getFile().getAbsolutePath()
                                        .equalsIgnoreCase(
                                                file.getAbsolutePath()
                                        )
                        );


                if (alreadyUploaded) {

                    addSystemMessage(
                            file.getName() + " is already uploaded."
                    );

                    continue;
                }


                // Extract document content
                ArrayList<String> sections =
                        DocumentReader.extractSections(file);


                if (sections == null || sections.isEmpty()) {

                    addSystemMessage(
                            "No readable content found in "
                                    + file.getName()
                    );

                    continue;
                }


                // Create document and build DSA structures
                DocumentData document =
                        new DocumentData(file, sections);


                documents.add(document);

                uploadedCount++;


            } catch (Exception error) {

                error.printStackTrace();

                addSystemMessage(
                        "Unable to upload "
                                + file.getName()
                                + ": "
                                + error.getMessage()
                );
            }
        }


        if (uploadedCount > 0) {

            updateDocumentChips();

            // Automatically select first document
            if (selectedDocument == null && !documents.isEmpty()) {

                selectedDocument = documents.get(0);

                startNewDocumentChat(selectedDocument);

            } else {

                updateSelectionUI();
            }

            statusLabel.setText(
                    uploadedCount + " document(s) uploaded successfully."
            );
        }

        updateDocumentChips();
        updateSelectionUI();
    }


    // =====================================
    // UPDATE SELECTION UI
    // =====================================

    private void updateSelectionUI() {

        boolean hasDocument = selectedDocument != null;

        removeButton.setDisable(!hasDocument);

        sendButton.setDisable(
                !hasDocument || requestInProgress
        );

        questionField.setDisable(
                !hasDocument || requestInProgress
        );

        browseButton.setDisable(false);
    }


    // =====================================
    // REMOVE SELECTED DOCUMENT
    // =====================================

    @FXML
    private void handleRemovePDF() {

        DocumentData document = selectedDocument;

        if (document == null) {

            return;
        }


        int selectedIndex = documents.indexOf(document);


        documents.remove(document);

        selectedDocument = null;

        conversationVersion++;


        // Clear current chat
        messageContainer.getChildren().clear();


        if (!documents.isEmpty()) {

            int nextIndex = Math.min(
                    selectedIndex,
                    documents.size() - 1
            );

            selectedDocument = documents.get(nextIndex);

            startNewDocumentChat(selectedDocument);

        } else {

            fileNameLabel.setText("No document selected");

            statusLabel.setText(
                    "Upload a document to start asking questions."
            );

            addSystemMessage(
                    "Document removed. Upload another document to continue."
            );

            updateSelectionUI();
        }

        updateDocumentChips();
        updateSelectionUI();
    }


    // =====================================
    // SEND QUESTION
    // =====================================

    @FXML
    private void handleSendMessage() {

        if (requestInProgress) {

            return;
        }


        String question = questionField.getText().trim();


        if (question.isEmpty()) {

            return;
        }


        if (selectedDocument == null) {

            showAlert(
                    "No Document Selected",
                    "Please select a document first."
            );

            return;
        }


        // Capture selected document and conversation version
        DocumentData currentDocument = selectedDocument;

        int currentVersion = conversationVersion;


        questionField.clear();

        addUserMessage(question);


        // =====================================
        // DSA-BASED DOCUMENT SEARCH
        // =====================================

        ArrayList<String> searchResults;

        try {

            searchResults = searchService.search(
                    currentDocument.getSections(),
                    currentDocument.getInvertedIndex(),
                    question,
                    currentDocument.getFile()
            );

        } catch (Exception error) {

            error.printStackTrace();

            addSystemMessage(
                    "An error occurred while searching the document."
            );

            return;
        }


        // Check search results
        if (searchResults == null
                || searchResults.isEmpty()
                || searchResults.get(0)
                .startsWith("No relevant information found")) {

            addSystemMessage(
                    "No relevant information found in "
                            + currentDocument.getFileName()
                            + " for this question."
            );

            return;
        }


        // =====================================
        // BUILD AI CONTEXT
        // =====================================

        // Complete ranked content goes to AI.
        // Full content is NOT displayed in chat.

        StringBuilder contextBuilder = new StringBuilder();


        for (String result : searchResults) {

            contextBuilder.append(result)
                    .append("\n\n");
        }


        String context = contextBuilder.toString();


        // =====================================
        // REQUEST AI ANSWER
        // =====================================

        requestAIAnswer(
                question,
                context,
                currentDocument,
                currentVersion,
                searchResults
        );
    }


    // =====================================
    // REQUEST AI ANSWER
    // =====================================

    private void requestAIAnswer(
            String question,
            String context,
            DocumentData currentDocument,
            int currentVersion,
            ArrayList<String> searchResults) {


        requestInProgress = true;

        setBusy(true);

        addSystemMessage("Finding an answer...");


        Task<String> aiTask = new Task<>() {

            @Override
            protected String call() throws Exception {

                return getAIAnswer(question, context);
            }
        };


        // AI request successful
        aiTask.setOnSucceeded(event -> {

            requestInProgress = false;


            // Ignore old document response
            if (currentVersion != conversationVersion) {

                updateSelectionUI();

                return;
            }


            setBusy(false);

            String answer = aiTask.getValue();


            // FIRST: Display AI answer
            addAIAnswer(
                    answer,
                    currentDocument.getFileName()
            );


            // SECOND: Display only top 3 relevant pages
            addDSAResults(searchResults);
        });


        // AI request failed
        aiTask.setOnFailed(event -> {

            requestInProgress = false;


            if (currentVersion != conversationVersion) {

                updateSelectionUI();

                return;
            }


            setBusy(false);

            Throwable error = aiTask.getException();

            error.printStackTrace();


            addSystemMessage(
                    "Unable to get AI answer. "
                            + "Please check whether the backend and AI model are running."
            );
        });


        Thread thread = new Thread(aiTask);

        thread.setDaemon(true);

        thread.start();
    }


    // =====================================
    // DISPLAY TOP 3 DSA RESULTS
    // =====================================

    private void addDSAResults(
            ArrayList<String> searchResults) {


        Label heading = new Label("Relevant Pages");

        heading.setStyle(
                "-fx-font-size: 12px;"
                        + "-fx-font-weight: bold;"
                        + "-fx-text-fill: #71816F;"
        );


        VBox resultsBox = new VBox(8);

        resultsBox.setPadding(new Insets(10));

        resultsBox.setMaxWidth(350);

        resultsBox.setStyle(
                "-fx-background-color: #F5F6F2;"
                        + "-fx-background-radius: 10px;"
        );


        resultsBox.getChildren().add(heading);


        // Show maximum 3 results
        int limit = Math.min(3, searchResults.size());


        for (int i = 0; i < limit; i++) {

            String result = searchResults.get(i);


            // Extract only first line:
            // Page 3 | Relevance Score: 18

            String[] lines = result.split("\\R", 2);

            String resultHeader = lines[0];

            String[] parts = resultHeader.split("\\|", 2);


            String pageReference = parts[0].trim();

            String score = "N/A";


            if (parts.length > 1) {

                score = parts[1]
                        .replace("Relevance Score:", "")
                        .trim();
            }


            // Rank and page number
            Label pageLabel = new Label(
                    "Rank " + (i + 1) + "  |  " + pageReference
            );

            pageLabel.setStyle(
                    "-fx-text-fill: #344E41;"
                            + "-fx-font-size: 12px;"
                            + "-fx-font-weight: bold;"
            );


            // Relevance score
            Label scoreLabel = new Label(
                    "Score: " + score
            );

            scoreLabel.setStyle(
                    "-fx-text-fill: #71816F;"
                            + "-fx-font-size: 11px;"
            );


            HBox row = new HBox(
                    15,
                    pageLabel,
                    scoreLabel
            );

            row.setAlignment(Pos.CENTER_LEFT);

            resultsBox.getChildren().add(row);
        }


        HBox container = new HBox(resultsBox);

        container.setAlignment(Pos.CENTER_LEFT);

        container.setPadding(
                new Insets(5, 40, 5, 5)
        );


        messageContainer.getChildren().add(container);

        scrollToBottom();
    }


    // =====================================
    // FASTAPI REQUEST
    // =====================================

    private String getAIAnswer(
            String question,
            String context) throws Exception {


        Map<String, String> requestData = new HashMap<>();

        requestData.put("question", question);

        requestData.put("context", context);


        String requestBody =
                objectMapper.writeValueAsString(requestData);


        HttpRequest request = HttpRequest.newBuilder()

                .uri(URI.create(API_URL))

                .timeout(Duration.ofSeconds(120))

                .header(
                        "Content-Type",
                        "application/json"
                )

                .POST(
                        HttpRequest.BodyPublishers.ofString(requestBody)
                )

                .build();


        HttpResponse<String> response =
                httpClient.send(
                        request,
                        HttpResponse.BodyHandlers.ofString()
                );


        if (response.statusCode() < 200
                || response.statusCode() >= 300) {

            throw new IOException(
                    "Backend error: HTTP "
                            + response.statusCode()
                            + " - "
                            + response.body()
            );
        }


        JsonNode jsonResponse =
                objectMapper.readTree(response.body());


        JsonNode answerNode =
                jsonResponse.get("answer");


        if (answerNode == null || answerNode.isNull()) {

            throw new IOException(
                    "Answer field not found in backend response."
            );
        }


        return answerNode.asText();
    }


    // =====================================
    // USER MESSAGE
    // =====================================

    private void addUserMessage(String message) {

        Label label = new Label(message);

        label.setWrapText(true);

        label.setMaxWidth(600);

        label.setStyle(
                "-fx-background-color: #DDE5D3;"
                        + "-fx-text-fill: #263A32;"
                        + "-fx-padding: 12px;"
                        + "-fx-background-radius: 12px;"
                        + "-fx-font-size: 13px;"
        );


        HBox container = new HBox(label);

        container.setAlignment(Pos.CENTER_RIGHT);

        container.setPadding(
                new Insets(5, 5, 5, 40)
        );


        messageContainer.getChildren().add(container);

        scrollToBottom();
    }


    // =====================================
    // AI ANSWER
    // =====================================

    private void addAIAnswer(
            String answer,
            String documentName) {


        Label sourceLabel = new Label(
                "Source: " + documentName
        );

        sourceLabel.setStyle(
                "-fx-text-fill: #71816F;"
                        + "-fx-font-size: 11px;"
        );


        Label answerLabel = new Label(answer);

        answerLabel.setWrapText(true);

        answerLabel.setMaxWidth(650);

        answerLabel.setStyle(
                "-fx-background-color: #F1F3ED;"
                        + "-fx-text-fill: #344E41;"
                        + "-fx-padding: 14px;"
                        + "-fx-background-radius: 12px;"
                        + "-fx-font-size: 13px;"
        );


        VBox answerBox = new VBox(
                6,
                sourceLabel,
                answerLabel
        );

        answerBox.setMaxWidth(700);


        HBox container = new HBox(answerBox);

        container.setAlignment(Pos.CENTER_LEFT);

        container.setPadding(
                new Insets(5, 40, 5, 5)
        );


        messageContainer.getChildren().add(container);

        scrollToBottom();
    }


    // =====================================
    // SYSTEM MESSAGE
    // =====================================

    private void addSystemMessage(String message) {

        Label label = new Label(message);

        label.setWrapText(true);

        label.setMaxWidth(700);

        label.setStyle(
                "-fx-text-fill: #71816F;"
                        + "-fx-font-size: 12px;"
                        + "-fx-padding: 8px;"
                        + "-fx-background-color: #F5F6F2;"
                        + "-fx-background-radius: 8px;"
        );


        HBox container = new HBox(label);

        container.setAlignment(Pos.CENTER);

        container.setPadding(
                new Insets(5, 10, 5, 10)
        );


        messageContainer.getChildren().add(container);

        scrollToBottom();
    }


    // =====================================
    // SCROLL TO BOTTOM
    // =====================================

    private void scrollToBottom() {

        Platform.runLater(() -> {

            chatScrollPane.layout();

            chatScrollPane.setVvalue(1.0);
        });
    }


    // =====================================
    // BUSY STATE
    // =====================================

    private void setBusy(boolean busy) {

        requestInProgress = busy;

        updateSelectionUI();


        if (busy) {

            statusLabel.setText(
                    "DocuMind is preparing your answer..."
            );

        } else if (selectedDocument != null) {

            statusLabel.setText(
                    selectedDocument.getFileName()
                            + " is ready for questions."
            );
        }
    }


    // =====================================
    // LOGOUT
    // =====================================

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

            stage.setTitle("DocuMind AI - Login");

            stage.centerOnScreen();


        } catch (Exception error) {

            error.printStackTrace();

            showAlert(
                    "Logout Error",
                    error.getMessage()
            );
        }
    }


    // =====================================
    // ALERT
    // =====================================

    private void showAlert(
            String title,
            String message) {

        Alert alert = new Alert(
                Alert.AlertType.INFORMATION
        );

        alert.setTitle(title);

        alert.setHeaderText(null);

        alert.setContentText(message);

        alert.showAndWait();
    }
}
