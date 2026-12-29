
package com.example.rag.service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.springframework.ai.document.Document;
import org.springframework.ai.reader.pdf.PagePdfDocumentReader;
import org.springframework.ai.reader.pdf.config.PdfDocumentReaderConfig;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class PdfProcessingService {

    private static final int CHUNK_SIZE = 1000;
    private static final int CHUNK_OVERLAP = 200;

    public List<Document> extractPages(MultipartFile file) {

        if (file.isEmpty()) {
            throw new IllegalArgumentException(
                    "Uploaded file is empty");
        }

        String fileName = file.getOriginalFilename();

        if (fileName == null ||
                !fileName.toLowerCase(Locale.ROOT).endsWith(".pdf")) {
            throw new IllegalArgumentException(
                    "Only PDF files are allowed");
        }

        PdfDocumentReaderConfig config =
                PdfDocumentReaderConfig.builder()
                        .withPagesPerDocument(1)
                        .withPageTopMargin(0)
                        .withPageBottomMargin(0)
                        .build();

        PagePdfDocumentReader reader =
                new PagePdfDocumentReader(
                        file.getResource(), config);

        return reader.read();
    }

    public List<Document> processPdf(MultipartFile file) {

        List<Document> pages = extractPages(file);

        List<Document> chunks = new ArrayList<>();

        for (Document page : pages) {

            String text = page.getText();

            if (text == null || text.isBlank()) {
                continue;
            }

            // Normalize excessive horizontal whitespace
            text = text.replaceAll("[\\t\\x0B\\f\\r ]+", " ")
                    .replaceAll("\\n{3,}", "\n\n")
                    .strip();

            int start = 0;
            int chunkIndex = 0;

            while (start < text.length()) {

                int end = Math.min(
                        start + CHUNK_SIZE,
                        text.length());

                String chunkText =
                        text.substring(start, end);

                Map<String, Object> metadata =
                        new HashMap<>(page.getMetadata());

                metadata.put("fileName",
                        file.getOriginalFilename());

                metadata.put("chunkIndex", chunkIndex);

                Document chunk =
                        new Document(chunkText, metadata);

                chunks.add(chunk);

                chunkIndex++;

                if (end == text.length()) {
                    break;
                }

                start = end - CHUNK_OVERLAP;
            }
        }

        return chunks;
    }
}
