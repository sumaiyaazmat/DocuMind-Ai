
package com.documind.preprocessing;

import java.util.ArrayList;
import java.util.Locale;

public class TextProcessor {

    // Convert text into lowercase and remove punctuation
    public static String cleanText(String text) {

        if (text == null) {
            return "";
        }

        String cleaned = text.toLowerCase(Locale.ROOT);

        cleaned = cleaned.replaceAll("[^a-z0-9\\s]", " ");

        cleaned = cleaned.replaceAll("\\s+", " ");

        return cleaned.trim();
    }

    // Split cleaned text into individual words
    public static ArrayList<String> tokenize(String text) {

        ArrayList<String> words = new ArrayList<>();

        String cleaned = cleanText(text);

        if (cleaned.isEmpty()) {
            return words;
        }

        String[] tokens = cleaned.split("\\s+");

        for (String token : tokens) {

            if (!token.isEmpty()) {
                words.add(token);
            }
        }

        return words;
    }
}

