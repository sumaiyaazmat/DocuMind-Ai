
package com.documind.dsa;

import com.documind.preprocessing.TextProcessor;
import java.util.ArrayList;

public class InvertedIndex {

    private HashTable hashTable;

    public InvertedIndex() {
        hashTable = new HashTable();
    }

    // Build inverted index from PDF pages
    public void buildIndex(ArrayList<String> pages) {

        for (int i = 0; i < pages.size(); i++) {

            int pageNumber = i + 1;

            ArrayList<String> words =
                    TextProcessor.tokenize(pages.get(i));

            for (String word : words) {
                hashTable.insert(word, pageNumber);
            }
        }

        System.out.println("Inverted Index created successfully!");
    }

    // Search word and return matching page numbers
    public ArrayList<Integer> searchWord(String word) {

        return hashTable.getPages(word);
    }

    // Check whether word exists
    public boolean containsWord(String word) {

        return hashTable.contains(word);
    }
}
