
package com.documind.document;

import com.documind.dsa.InvertedIndex;
import com.documind.dsa.Trie;
import com.documind.preprocessing.TextProcessor;

import java.io.File;
import java.util.ArrayList;

public class DocumentData {

    private File file;
    private ArrayList<String> sections;

    private InvertedIndex invertedIndex;
    private Trie trie;

    public DocumentData(File file, ArrayList<String> sections) {

        this.file = file;
        this.sections = sections;

        this.invertedIndex = new InvertedIndex();
        this.trie = new Trie();

        buildDSA();
    }

    private void buildDSA() {

        // Build Inverted Index
        invertedIndex.buildIndex(sections);

        // Build Trie
        for (String section : sections) {

            ArrayList<String> words =
                    TextProcessor.tokenize(section);

            for (String word : words) {
                trie.insert(word);
            }
        }
    }

    public File getFile() {
        return file;
    }

    public String getFileName() {
        return file.getName();
    }

    public ArrayList<String> getSections() {
        return sections;
    }

    public InvertedIndex getInvertedIndex() {
        return invertedIndex;
    }

    public Trie getTrie() {
        return trie;
    }
}

