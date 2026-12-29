
package com.documind.document;

import org.apache.poi.xwpf.usermodel.*;
import org.apache.poi.xslf.usermodel.*;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;

public class DocumentReader {

    public static ArrayList<String> extractSections(File file)
            throws IOException {

        if (file == null || !file.exists()) {
            throw new IOException("File does not exist.");
        }

        String fileName = file.getName().toLowerCase();

        if (fileName.endsWith(".pdf")) {
            return PdfReader.extractPages(file);
        }

        if (fileName.endsWith(".docx")) {
            return extractDocx(file);
        }

        if (fileName.endsWith(".pptx")) {
            return extractPptx(file);
        }

        if (fileName.endsWith(".txt")) {
            return extractTxt(file);
        }

        throw new IOException("Unsupported file format.");
    }

    // Extract DOCX paragraphs
    private static ArrayList<String> extractDocx(File file)
            throws IOException {

        ArrayList<String> sections = new ArrayList<>();

        try (FileInputStream input = new FileInputStream(file);
             XWPFDocument document = new XWPFDocument(input)) {

            int paragraphNumber = 1;

            for (XWPFParagraph paragraph : document.getParagraphs()) {

                String text = paragraph.getText().trim();

                if (!text.isEmpty()) {
                    sections.add(text);
                    paragraphNumber++;
                }
            }
        }

        return sections;
    }

    // Extract PPTX slides
    private static ArrayList<String> extractPptx(File file)
            throws IOException {

        ArrayList<String> sections = new ArrayList<>();

        try (FileInputStream input = new FileInputStream(file);
             XMLSlideShow presentation = new XMLSlideShow(input)) {

            int slideNumber = 1;

            for (XSLFSlide slide : presentation.getSlides()) {

                StringBuilder slideText = new StringBuilder();

                for (XSLFShape shape : slide.getShapes()) {

                    if (shape instanceof XSLFTextShape) {

                        XSLFTextShape textShape =
                                (XSLFTextShape) shape;

                        String text = textShape.getText();

                        if (text != null && !text.trim().isEmpty()) {
                            slideText.append(text).append(" ");
                        }
                    }
                }

                sections.add(
                        "Slide " + slideNumber + ": " +
                                slideText.toString().trim()
                );

                slideNumber++;
            }
        }

        return sections;
    }

    // Extract TXT
    private static ArrayList<String> extractTxt(File file)
            throws IOException {

        ArrayList<String> sections = new ArrayList<>();

        for (String line : Files.readAllLines(
                file.toPath(), StandardCharsets.UTF_8)) {

            if (!line.trim().isEmpty()) {
                sections.add(line.trim());
            }
        }

        return sections;
    }
}
