package com.example.rag.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.springframework.ai.document.Document;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.example.rag.model.EmbeddedChunk;
import com.example.rag.repository.DocumentRepository;

@Service
public class PdfIngestionService {

    private final PdfProcessingService pdfProcessingService;
    private final EmbeddingService embeddingService;
    private final DocumentRepository documentRepository;
    private final String embeddingModel;

    public PdfIngestionService(
            PdfProcessingService pdfProcessingService,
            EmbeddingService embeddingService,
            DocumentRepository documentRepository,
            @Value("${spring.ai.ollama.embedding.model}")
            String embeddingModel) {

        this.pdfProcessingService = pdfProcessingService;
        this.embeddingService = embeddingService;
        this.documentRepository = documentRepository;
        this.embeddingModel = embeddingModel;
    }

    public Map<String, Object> ingestPdf(MultipartFile file) {

        // Step 1: Extract and chunk PDF
        List<Document> chunks =
                pdfProcessingService.processPdf(file);

        if (chunks.isEmpty()) {
            throw new IllegalArgumentException(
                    "No readable text found in PDF");
        }

        String fileName = file.getOriginalFilename();

        if (fileName == null || fileName.length() > 255) {
            throw new IllegalArgumentException(
                    "Invalid or excessively long filename");
        }

        // Step 2: Prepare embedded chunks
        List<EmbeddedChunk> embeddedChunks =
                new ArrayList<>();

        // Step 3: Generate embeddings
        for (Document chunk : chunks) {

            String content = chunk.getText();

            Map<String, Object> metadata =
                    chunk.getMetadata();

            int pageNumber = Integer.parseInt(
                    metadata.get("page_number").toString());

            int chunkIndex = Integer.parseInt(
                    metadata.get("chunkIndex").toString());

            float[] vector =
                    embeddingService.generateEmbedding(content);

            EmbeddedChunk embeddedChunk =
                    new EmbeddedChunk(
                            pageNumber,
                            chunkIndex,
                            content,
                            vector
                    );

            embeddedChunks.add(embeddedChunk);
        }

        // Step 4: Save everything in MySQL
        long documentId =
                documentRepository.saveDocument(
                        fileName,
                        embeddedChunks,
                        embeddingModel
                );

        // Step 5: Return the result
        return Map.of(
                "message", "PDF embedded and stored successfully",
                "documentId", documentId,
                "fileName", fileName,
                "totalChunks", embeddedChunks.size(),
                "embeddingModel", embeddingModel,
                "dimensions", embeddedChunks.getFirst()
                        .embedding().length
        );
    }
}