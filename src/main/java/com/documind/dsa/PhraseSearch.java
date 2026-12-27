
package com.documind.dsa;

import com.documind.preprocessing.TextProcessor;

import java.util.ArrayList;

public class PhraseSearch {

    // Search exact sequence of words in PDF pages
    public ArrayList<String> search(
            ArrayList<String> pages,
            String phrase) {

        ArrayList<String> results = new ArrayList<>();

        // Convert search phrase into words
        ArrayList<String> phraseWords =
                TextProcessor.tokenize(phrase);

        if (phraseWords.isEmpty()) {
            return results;
        }

        // Search page by page
        for (int i = 0; i < pages.size(); i++) {

            int pageNumber = i + 1;

            String pageText = pages.get(i);

            // Divide page into lines
            String[] lines = pageText.split("\\R");

            // Search line by line
            for (int j = 0; j < lines.length; j++) {

                String originalLine = lines[j];

                ArrayList<String> lineWords =
                        TextProcessor.tokenize(originalLine);

                // Check exact consecutive word sequence
                if (containsPhrase(lineWords, phraseWords)) {

                    String result =
                            "Page " + pageNumber +
                                    " | Line " + (j + 1) +
                                    "\n" + originalLine.trim();

                    results.add(result);
                }
            }
        }

        return results;
    }


    // Check whether phrase exists in a line
    private boolean containsPhrase(
            ArrayList<String> lineWords,
            ArrayList<String> phraseWords) {

        int lineSize = lineWords.size();
        int phraseSize = phraseWords.size();

        if (phraseSize > lineSize) {
            return false;
        }

        for (int i = 0; i <= lineSize - phraseSize; i++) {

            boolean match = true;

            for (int j = 0; j < phraseSize; j++) {

                if (!lineWords.get(i + j)
                        .equals(phraseWords.get(j))) {

                    match = false;
                    break;
                }
            }

            if (match) {
                return true;
            }
        }

        return false;
    }
}

