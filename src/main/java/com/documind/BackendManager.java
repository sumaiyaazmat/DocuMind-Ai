
package com.documind;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.concurrent.TimeUnit;

public class BackendManager {

    private static final String BACKEND_DIRECTORY =
            "D:\\DocuMind\\backend";

    private static final String PYTHON_PATH =
            BACKEND_DIRECTORY + "\\.venv\\Scripts\\python.exe";

    private static Process backendProcess;

    private static final String HEALTH_URL =
            "http://127.0.0.1:8000/docs";

    public static void startBackend() throws Exception {

        // Check if backend is already running
        if (isBackendRunning()) {
            System.out.println("Backend is already running.");
            return;
        }

        Path backendPath = Path.of(BACKEND_DIRECTORY);
        Path pythonPath = Path.of(PYTHON_PATH);

        if (!Files.exists(backendPath)) {
            throw new Exception("Backend directory not found.");
        }

        if (!Files.exists(pythonPath)) {
            throw new Exception("Python virtual environment not found.");
        }

        ProcessBuilder builder = new ProcessBuilder(
                PYTHON_PATH,
                "-m",
                "uvicorn",
                "main:app",
                "--host",
                "127.0.0.1",
                "--port",
                "8000"
        );

        builder.directory(backendPath.toFile());

        builder.redirectErrorStream(true);

        backendProcess = builder.start();

        // Print backend logs
        Thread logThread = new Thread(() -> {
            try (BufferedReader reader =
                         new BufferedReader(
                                 new InputStreamReader(
                                         backendProcess.getInputStream()
                                 ))) {

                String line;

                while ((line = reader.readLine()) != null) {
                    System.out.println("[Backend] " + line);
                }

            } catch (Exception error) {
                error.printStackTrace();
            }
        });

        logThread.setDaemon(true);
        logThread.start();

        // Wait for backend startup
        long startTime = System.currentTimeMillis();

        while (System.currentTimeMillis() - startTime < 30000) {

            if (backendProcess != null && !backendProcess.isAlive()) {
                throw new Exception("Backend process stopped unexpectedly.");
            }

            if (isBackendRunning()) {
                System.out.println("DocuMind backend started successfully.");
                return;
            }

            Thread.sleep(500);
        }

        stopBackend();

        throw new Exception("Backend startup timed out.");
    }

    private static boolean isBackendRunning() {

        try {
            HttpURLConnection connection =
                    (HttpURLConnection) new URL(HEALTH_URL)
                            .openConnection();

            connection.setConnectTimeout(1000);
            connection.setReadTimeout(1000);
            connection.setRequestMethod("GET");

            int responseCode = connection.getResponseCode();

            connection.disconnect();

            return responseCode >= 200 && responseCode < 500;

        } catch (Exception error) {
            return false;
        }
    }

    public static void stopBackend() {

        if (backendProcess != null && backendProcess.isAlive()) {
            backendProcess.destroy();

            try {
                if (!backendProcess.waitFor(3, TimeUnit.SECONDS)) {
                    backendProcess.destroyForcibly();
                }
            } catch (InterruptedException error) {
                Thread.currentThread().interrupt();
                backendProcess.destroyForcibly();
            }
        }

        backendProcess = null;
    }
}

