
package com.documind.dsa;

import java.util.ArrayList;

public class Trie {

    private static class TrieNode {

        TrieNode[] children;
        boolean isEndOfWord;

        TrieNode() {
            children = new TrieNode[26];
            isEndOfWord = false;
        }
    }

    private TrieNode root;

    public Trie() {
        root = new TrieNode();
    }

    // Insert a word into Trie
    public void insert(String word) {

        if (word == null || word.isBlank()) {
            return;
        }

        word = word.toLowerCase();

        TrieNode current = root;

        for (int i = 0; i < word.length(); i++) {

            char ch = word.charAt(i);

            if (ch < 'a' || ch > 'z') {
                return;
            }

            int index = ch - 'a';

            if (current.children[index] == null) {
                current.children[index] = new TrieNode();
            }

            current = current.children[index];
        }

        current.isEndOfWord = true;
    }

    // Search for an exact word
    public boolean search(String word) {

        if (word == null || word.isBlank()) {
            return false;
        }

        TrieNode node = findNode(word.toLowerCase());

        return node != null && node.isEndOfWord;
    }

    // Find node corresponding to a prefix
    private TrieNode findNode(String prefix) {

        TrieNode current = root;

        for (int i = 0; i < prefix.length(); i++) {

            char ch = prefix.charAt(i);

            if (ch < 'a' || ch > 'z') {
                return null;
            }

            int index = ch - 'a';

            if (current.children[index] == null) {
                return null;
            }

            current = current.children[index];
        }

        return current;
    }

    // Get autocomplete suggestions
    public ArrayList<String> autocomplete(String prefix) {

        ArrayList<String> suggestions = new ArrayList<>();

        if (prefix == null || prefix.isBlank()) {
            return suggestions;
        }

        prefix = prefix.toLowerCase();

        TrieNode node = findNode(prefix);

        if (node == null) {
            return suggestions;
        }

        collectWords(node, prefix, suggestions);

        return suggestions;
    }

    // Collect all words starting with the given prefix
    private void collectWords(
            TrieNode node,
            String word,
            ArrayList<String> suggestions) {

        if (node.isEndOfWord) {
            suggestions.add(word);
        }

        for (int i = 0; i < 26; i++) {

            if (node.children[i] != null) {

                char ch = (char) ('a' + i);

                collectWords(
                        node.children[i],
                        word + ch,
                        suggestions
                );
            }
        }
    }
}

