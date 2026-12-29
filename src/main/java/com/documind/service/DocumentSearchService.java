
package com.documind.service;

import com.documind.dsa.InvertedIndex;
import com.documind.dsa.KMPAlgorithm;
import com.documind.dsa.MaxHeap;
import com.documind.preprocessing.TextProcessor;

import java.io.File;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.Set;

public class DocumentSearchService {

    private final KMPAlgorithm kmpAlgorithm =
            new KMPAlgorithm();

    public ArrayList<String> search(
            ArrayList<String> sections,
            InvertedIndex invertedIndex,
            String question,
            File documentFile) {

        ArrayList<String> results = new ArrayList<>();

        // Step 1: Validate input
        if (sections == null || sections.isEmpty()
                || invertedIndex == null
                || question == null
                || question.trim().isEmpty()) {

            results.add("No relevant information found.");
            return results;
        }

        // Step 2: Tokenize question
        ArrayList<String> queryWords =
                TextProcessor.tokenize(question);

        if (queryWords.isEmpty()) {
            results.add("No relevant information found.");
            return results;
        }

        // Step 3: Retrieve candidate sections
        // using Inverted Index
        Set<Integer> candidateSections =
                new LinkedHashSet<>();

        for (String word : queryWords) {

            ArrayList<Integer> matchingSections =
                    invertedIndex.searchWord(word);

            if (matchingSections != null) {
                candidateSections.addAll(matchingSections);
            }
        }

        if (candidateSections.isEmpty()) {
            results.add("No relevant information found.");
            return results;
        }

        // Step 4: Initialize Max Heap
        MaxHeap maxHeap = new MaxHeap();

        // Step 5: Detect document reference type
        String extension = "";

        if (documentFile != null) {

            String name = documentFile.getName();

            int dotIndex = name.lastIndexOf('.');

            if (dotIndex != -1) {
                extension = name.substring(dotIndex + 1)
                        .toLowerCase();
            }
        }

        String referenceType;

        switch (extension) {

            case "pdf":
                referenceType = "Page";
                break;

            case "pptx":
                referenceType = "Slide";
                break;

            default:
                referenceType = "Section";
                break;
        }

        // Step 6: Clean question for phrase matching
        String cleanedQuestion =
                TextProcessor.cleanText(question);

        // Step 7: Calculate relevance score
        for (int sectionNumber : candidateSections) {

            int index = sectionNumber - 1;

            if (index < 0 || index >= sections.size()) {
                continue;
            }

            String content = sections.get(index);

            if (content == null || content.trim().isEmpty()) {
                continue;
            }

            String cleanedContent =
                    TextProcessor.cleanText(content);

            int score = 0;

            // Keyword frequency scoring
            for (String word : queryWords) {

                score += countWordFrequency(
                        cleanedContent,
                        word
                );
            }

            // KMP exact phrase matching
            if (!cleanedQuestion.isEmpty()) {

                ArrayList<Integer> phrasePositions =
                        kmpAlgorithm.search(
                                cleanedContent,
                                cleanedQuestion
                        );

                int phraseMatches = phrasePositions.size();

                score += phraseMatches * 5;
            }

            // Insert section number and score
            if (score > 0) {

                maxHeap.insert(sectionNumber, score);
            }
        }

        // Step 8: Extract ranked results
        while (!maxHeap.isEmpty()) {

            MaxHeap.HeapNode node =
                    maxHeap.extractMax();

            if (node == null) {
                break;
            }

            int sectionNumber = node.getPageNumber();

            int score = node.getScore();

            int index = sectionNumber - 1;

            if (index < 0 || index >= sections.size()) {
                continue;
            }

            String content = sections.get(index);

            String result =
                    referenceType + " " + sectionNumber
                            + " | Relevance Score: " + score
                            + "\n\n"
                            + content;

            results.add(result);
        }

        // Step 9: Return result
        if (results.isEmpty()) {

            results.add("No relevant information found.");
        }

        return results;
    }

    // Count exact keyword frequency
    private int countWordFrequency(
            String content,
            String word) {

        if (content == null || word == null
                || word.isEmpty()) {

            return 0;
        }

        String[] words = content.split("\\s+");

        int count = 0;

        for (String currentWord : words) {

            if (currentWord.equals(word)) {
                count++;
            }
        }

        return count;
    }
}
