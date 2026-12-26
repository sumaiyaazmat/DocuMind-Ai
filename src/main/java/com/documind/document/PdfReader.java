package com.documind.document;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;

public class PdfReader {

    // Extract text from each page of the PDF
    public static ArrayList<String> extractPages(File file)
            throws IOException {

        ArrayList<String> pages = new ArrayList<>();

        try (PDDocument document = Loader.loadPDF(file)) {

            PDFTextStripper stripper = new PDFTextStripper();

            int totalPages = document.getNumberOfPages();

            for (int page = 1; page <= totalPages; page++) {

                stripper.setStartPage(page);
                stripper.setEndPage(page);

                String text = stripper.getText(document);

                pages.add(text.trim());
            }
        }

        return pages;
    }

    // Extract complete PDF text
    public static String extractFullText(File file)
            throws IOException {

        ArrayList<String> pages = extractPages(file);

        StringBuilder fullText = new StringBuilder();

        for (int i = 0; i < pages.size(); i++) {

            fullText.append("\n--- Page ")
                    .append(i + 1)
                    .append(" ---\n");

            fullText.append(pages.get(i));
            fullText.append("\n");
        }

        return fullText.toString();
    }
}
