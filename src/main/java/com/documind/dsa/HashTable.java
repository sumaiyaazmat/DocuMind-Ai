
package com.documind.dsa;

import java.util.ArrayList;

public class HashTable {

    private static final int SIZE = 1009;
    private Entry[] table;

    public HashTable() {
        table = new Entry[SIZE];
    }

    // Node for storing words
    private static class Entry {
        String word;
        PageNode pages;
        Entry next;

        Entry(String word) {
            this.word = word;
            this.pages = null;
            this.next = null;
        }
    }

    // Linked List node for page numbers
    private static class PageNode {
        int pageNumber;
        PageNode next;

        PageNode(int pageNumber) {
            this.pageNumber = pageNumber;
            this.next = null;
        }
    }

    // Hash Function
    private int hashFunction(String word) {

        int hash = 0;

        for (int i = 0; i < word.length(); i++) {
            hash = (hash * 31 + word.charAt(i)) % SIZE;
        }

        return hash;
    }

    // Insert word and its page number
    public void insert(String word, int pageNumber) {

        if (word == null || word.isBlank()) {
            return;
        }

        word = word.toLowerCase();

        int index = hashFunction(word);

        Entry current = table[index];

        while (current != null) {

            if (current.word.equals(word)) {
                addPage(current, pageNumber);
                return;
            }

            current = current.next;
        }

        Entry newEntry = new Entry(word);

        addPage(newEntry, pageNumber);

        newEntry.next = table[index];
        table[index] = newEntry;
    }

    // Add page number to linked list
    private void addPage(Entry entry, int pageNumber) {

        PageNode current = entry.pages;

        while (current != null) {

            if (current.pageNumber == pageNumber) {
                return;
            }

            current = current.next;
        }

        PageNode newPage = new PageNode(pageNumber);

        newPage.next = entry.pages;
        entry.pages = newPage;
    }

    // Search and print page numbers
    public void search(String word) {

        ArrayList<Integer> pages = getPages(word);

        if (pages.isEmpty()) {
            System.out.println(word + " not found.");
            return;
        }

        System.out.println(word + " found on pages: " + pages);
    }

    // NEW METHOD: Return matching page numbers
    public ArrayList<Integer> getPages(String word) {

        ArrayList<Integer> result = new ArrayList<>();

        if (word == null || word.isBlank()) {
            return result;
        }

        word = word.toLowerCase();

        int index = hashFunction(word);

        Entry current = table[index];

        while (current != null) {

            if (current.word.equals(word)) {

                PageNode page = current.pages;

                while (page != null) {
                    result.add(page.pageNumber);
                    page = page.next;
                }

                return result;
            }

            current = current.next;
        }

        return result;
    }

    // Check whether word exists
    public boolean contains(String word) {

        if (word == null || word.isBlank()) {
            return false;
        }

        word = word.toLowerCase();

        int index = hashFunction(word);

        Entry current = table[index];

        while (current != null) {

            if (current.word.equals(word)) {
                return true;
            }

            current = current.next;
        }

        return false;
    }
}
