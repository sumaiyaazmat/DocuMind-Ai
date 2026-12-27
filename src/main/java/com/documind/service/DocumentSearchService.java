
package com.documind.service;

import com.documind.dsa.InvertedIndex;
import com.documind.dsa.KMPAlgorithm;
import com.documind.dsa.MaxHeap;
import com.documind.preprocessing.TextProcessor;

import java.util.ArrayList;

public class DocumentSearchService {

    private KMPAlgorithm kmp;

    public DocumentSearchService() {
        kmp = new KMPAlgorithm();
    }

    public ArrayList<String> search(
            ArrayList<String> pages,
            InvertedIndex invertedIndex,
            String question) {

        ArrayList<String> results = new ArrayList<>();

        // Step 1: Tokenize user's question
        ArrayList<String> queryWords =
                TextProcessor.tokenize(question);

        if (queryWords.isEmpty()) {
            results.add("Please enter a valid search question.");
            return results;
        }

        // Step 2: Find candidate pages using Inverted Index
        ArrayList<Integer> candidatePages = new ArrayList<>();

        for (String word : queryWords) {

            ArrayList<Integer> matchingPages =
                    invertedIndex.searchWord(word);

            for (int pageNumber : matchingPages) {

                if (!candidatePages.contains(pageNumber)) {
                    candidatePages.add(pageNumber);
                }
            }
        }

        if (candidatePages.isEmpty()) {
            results.add("No relevant information found in this PDF.");
            return results;
        }

        // Step 3: Calculate relevance score and insert into MaxHeap
        MaxHeap maxHeap = new MaxHeap();

        for (int pageNumber : candidatePages) {

            String pageText = pages.get(pageNumber - 1);

            // Count keyword frequency
            ArrayList<String> pageWords =
                    TextProcessor.tokenize(pageText);

            int keywordScore = 0;

            for (String queryWord : queryWords) {

                for (String pageWord : pageWords) {

                    if (queryWord.equals(pageWord)) {
                        keywordScore++;
                    }
                }
            }

            // Count exact phrase occurrences using KMP
            int phraseOccurrences =
                    countPhraseOccurrences(pageText, question);

            // Give extra weight to exact phrase matches
            int finalScore =
                    keywordScore + (phraseOccurrences * 5);

            maxHeap.insert(pageNumber, finalScore);
        }

        // Step 4: Extract pages in descending score order
        while (!maxHeap.isEmpty()) {

            MaxHeap.HeapNode node = maxHeap.extractMax();

            int pageNumber = node.getPageNumber();
            int score = node.getScore();

            String pageText = pages.get(pageNumber - 1);

            String content =
                    getMatchingLines(pageText, question);

            // If exact phrase is not found, show full page text
            if (content.isBlank()) {
                content = pageText.trim();
            }

            String result =
                    "Page " + pageNumber +
                            " | Relevance Score: " + score +
                            "\n" + content;

            results.add(result);
        }

        return results;
    }

    // Count exact phrase occurrences using KMP
    private int countPhraseOccurrences(
            String pageText,
            String phrase) {

        String cleanPhrase = TextProcessor.cleanText(phrase);

        if (cleanPhrase.isEmpty()) {
            return 0;
        }

        String pattern = " " + cleanPhrase + " ";

        int totalOccurrences = 0;

        String[] lines = pageText.split("\\R");

        for (String line : lines) {

            String cleanLine = TextProcessor.cleanText(line);

            String text = " " + cleanLine + " ";

            ArrayList<Integer> positions =
                    kmp.search(text, pattern);

            totalOccurrences += positions.size();
        }

        return totalOccurrences;
    }

    // Return only the lines containing the exact phrase
    private String getMatchingLines(
            String pageText,
            String phrase) {

        String cleanPhrase = TextProcessor.cleanText(phrase);

        if (cleanPhrase.isEmpty()) {
            return "";
        }

        String pattern = " " + cleanPhrase + " ";

        StringBuilder matchingLines = new StringBuilder();

        String[] lines = pageText.split("\\R");

        for (int i = 0; i < lines.length; i++) {

            String cleanLine = TextProcessor.cleanText(lines[i]);

            String text = " " + cleanLine + " ";

            ArrayList<Integer> positions =
                    kmp.search(text, pattern);

            if (!positions.isEmpty()) {

                matchingLines.append("Line ")
                        .append(i + 1)
                        .append(": ")
                        .append(lines[i].trim())
                        .append("\n");
            }
        }

        return matchingLines.toString();
    }
}

