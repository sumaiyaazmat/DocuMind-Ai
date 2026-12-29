
package com.documind.controller;

import com.documind.document.DocumentData;
import com.documind.document.DocumentReader;
import com.documind.service.DocumentSearchService;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import javafx.concurrent.Task;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import javafx.geometry.Insets;
import javafx.geometry.Pos;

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
    private Label userLabel;

    @FXML
    private VBox messageContainer;

    @FXML
    private ScrollPane chatScrollPane;

    @FXML
    private ListView<DocumentData> documentListView;


    // Multiple uploaded documents
    private final ObservableList<DocumentData> documents =
            FXCollections.observableArrayList();

    private DocumentData selectedDocument;

    // DSA Search Service
    private final DocumentSearchService searchService =
            new DocumentSearchService();


    // HTTP Client
    private final HttpClient httpClient =
            HttpClient.newBuilder()
                    .connectTimeout(Duration.ofSeconds(10))
                    .build();

    private final ObjectMapper objectMapper =
            new ObjectMapper();

    private static final String API_URL =
            "http://127.0.0.1:8000/ask";


    // Changes whenever selected document changes.
    // Prevents an old AI response from appearing in a new chat.
    private int conversationVersion = 0;

    private boolean requestInProgress = false;


    // Initialize
    @FXML
    public void initialize() {

        documentListView.setItems(documents);

        // Display document names in ListView
        documentListView.setCellFactory(list -> new ListCell<>() {

            @Override
            protected void updateItem(DocumentData document,
                                      boolean empty) {

                super.updateItem(document, empty);

                if (empty || document == null) {
                    setText(null);
                } else {
                    setText(
                            document.getFileName()
                                    + "  |  "
                                    + document.getSections().size()
                                    + " sections"
                    );
                }
            }
        });


        // Document selection listener
        documentListView.getSelectionModel()
                .selectedItemProperty()
                .addListener((observable, oldDocument, newDocument) -> {

                    if (oldDocument != newDocument) {
                        selectedDocument = newDocument;

                        // New document means new chat
                        startNewDocumentChat(newDocument);
                    }
                });


        updateSelectionUI();
    }


    // Set registered user's name
    public void setUserName(String fullName) {

        if (userLabel != null) {

            if (fullName == null || fullName.trim().isEmpty()) {
                userLabel.setText("Welcome");
            } else {
                userLabel.setText("Welcome, " + fullName);
            }
        }
    }


    // Start a separate chat for selected document
    private void startNewDocumentChat(DocumentData document) {

        // Increase version to invalidate previous pending answers
        conversationVersion++;

        // Clear previous conversation
        messageContainer.getChildren().clear();

        if (document == null) {

            fileNameLabel.setText("No document selected");

            addSystemMessage(
                    "Select a document to start asking questions."
            );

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

        updateSelectionUI();
    }


    // Browse and upload multiple files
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

        // Multiple file selection enabled
        java.util.List<File> selectedFiles =
                fileChooser.showOpenMultipleDialog(stage);

        if (selectedFiles == null || selectedFiles.isEmpty()) {
            return;
        }

        int uploadedCount = 0;

        for (File file : selectedFiles) {

            try {

                // Avoid uploading the same file twice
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


                // Create document object and build its DSA structures
                DocumentData document =
                        new DocumentData(file, sections);


                // Add document to ListView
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

            // Automatically select first document if none is selected
            if (selectedDocument == null) {

                documentListView.getSelectionModel()
                        .selectFirst();

            } else {

                updateSelectionUI();
            }

            statusLabel.setText(
                    uploadedCount + " document(s) uploaded successfully."
            );
        }

        updateSelectionUI();
    }


    // Update selected document information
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


    // Remove selected document
    @FXML
    private void handleRemovePDF() {

        DocumentData document = selectedDocument;

        if (document == null) {
            return;
        }

        int selectedIndex =
                documentListView.getSelectionModel()
                        .getSelectedIndex();

        documents.remove(document);

        selectedDocument = null;

        // Clear the current chat
        conversationVersion++;

        messageContainer.getChildren().clear();

        if (!documents.isEmpty()) {

            int nextIndex = Math.min(
                    selectedIndex,
                    documents.size() - 1
            );

            documentListView.getSelectionModel()
                    .select(nextIndex);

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
    }


    // Send question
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


        // Capture current document and conversation version
        DocumentData currentDocument = selectedDocument;

        int currentVersion = conversationVersion;


        questionField.clear();

        addUserMessage(question);


        // DSA-based document search
        ArrayList<String> searchResults =
                searchService.search(
                        currentDocument.getSections(),
                        currentDocument.getInvertedIndex(),
                        question,
                        currentDocument.getFile()
                );


        if (searchResults == null || searchResults.isEmpty()
                || searchResults.get(0)
                .startsWith("No relevant information found")) {

            addSystemMessage(
                    "No relevant information found in "
                            + currentDocument.getFileName()
                            + " for this question."
            );

            return;
        }


        // Build context from ranked DSA results
        StringBuilder contextBuilder = new StringBuilder();

        for (String result : searchResults) {

            contextBuilder.append(result)
                    .append("\n\n");
        }

        String context = contextBuilder.toString();


        // Start AI request in background
        requestAIAnswer(
                question,
                context,
                currentDocument,
                currentVersion
        );
    }


    // Send question and retrieved context to FastAPI
    private void requestAIAnswer(
            String question,
            String context,
            DocumentData currentDocument,
            int currentVersion) {

        requestInProgress = true;

        setBusy(true);

        addSystemMessage("Finding an answer...");


        Task<String> aiTask = new Task<>() {

            @Override
            protected String call() throws Exception {

                return getAIAnswer(question, context);
            }
        };


        aiTask.setOnSucceeded(event -> {

            requestInProgress = false;

            // Ignore response if user switched documents
            if (currentVersion != conversationVersion) {
                setBusy(false);
                return;
            }

            setBusy(false);

            String answer = aiTask.getValue();

            addAIAnswer(
                    answer,
                    currentDocument.getFileName()
            );

        });


        aiTask.setOnFailed(event -> {

            requestInProgress = false;

            if (currentVersion != conversationVersion) {
                setBusy(false);
                return;
            }

            setBusy(false);

            Throwable error = aiTask.getException();

            error.printStackTrace();

            addSystemMessage(
                    "Unable to get AI answer. "
                            + "Please check whether the backend is running."
            );
        });


        Thread thread = new Thread(aiTask);

        thread.setDaemon(true);

        thread.start();
    }


    // FastAPI request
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


    // User message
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


    // AI answer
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


    // System message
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


    // Scroll to latest message
    private void scrollToBottom() {

        javafx.application.Platform.runLater(() -> {

            chatScrollPane.layout();

            chatScrollPane.setVvalue(1.0);
        });
    }


    // Disable input while AI is processing
    private void setBusy(boolean busy) {

        requestInProgress = busy;

        updateSelectionUI();

        if (busy) {

            statusLabel.setText("DocuMind is preparing your answer...");

        } else if (selectedDocument != null) {

            statusLabel.setText(
                    selectedDocument.getFileName()
                            + " is ready for questions."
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


    // Alert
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
