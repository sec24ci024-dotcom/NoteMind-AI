package com.example.rag.service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.PriorityQueue;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.example.rag.model.SearchResult;
import com.example.rag.model.StoredChunk;
import com.example.rag.repository.RetrievalRepository;
import com.example.rag.util.CosineSimilarity;

@Service
public class RetrievalService {

    private final EmbeddingService embeddingService;

    private final RetrievalRepository retrievalRepository;

    private final String embeddingModel;

    private final double similarityThreshold;

    public RetrievalService(
            EmbeddingService embeddingService,
            RetrievalRepository retrievalRepository,
            @Value("${spring.ai.ollama.embedding.model}")
            String embeddingModel,
            @Value("${rag.similarity.threshold}")
            double similarityThreshold) {

        this.embeddingService = embeddingService;
        this.retrievalRepository = retrievalRepository;
        this.embeddingModel = embeddingModel;
        this.similarityThreshold = similarityThreshold;
    }

    public List<SearchResult> search(
            String question, int k) {

        // Validate question
        if (question == null || question.isBlank()) {
            throw new IllegalArgumentException(
                    "Question cannot be empty");
        }

        // Validate K
        if (k <= 0 || k > 20) {
            throw new IllegalArgumentException(
                    "K must be between 1 and 20");
        }

        // Generate question embedding
        float[] questionVector =
                embeddingService.generateEmbedding(
                        question.strip());

        // Retrieve stored chunks
        List<StoredChunk> chunks =
                retrievalRepository.findAllByEmbeddingModel(
                        embeddingModel);

        // Create min-heap
        PriorityQueue<SearchResult> minHeap =
                new PriorityQueue<>(
                        Comparator.comparingDouble(
                                SearchResult::similarity)
                );

        for (StoredChunk chunk : chunks) {

            double score = CosineSimilarity.calculate(
                    questionVector,
                    chunk.embedding()
            );

            // Ignore irrelevant chunks
            if (score < similarityThreshold) {
                continue;
            }

            SearchResult result = new SearchResult(
                    chunk.chunkId(),
                    chunk.documentId(),
                    chunk.fileName(),
                    chunk.pageNumber(),
                    chunk.chunkIndex(),
                    chunk.content(),
                    score
            );

            minHeap.offer(result);

            // Maintain heap size K
            if (minHeap.size() > k) {
                minHeap.poll();
            }
        }

        // Convert heap into list
        List<SearchResult> results =
                new ArrayList<>(minHeap);

        // Sort by descending similarity
        results.sort(
                Comparator.comparingDouble(
                        SearchResult::similarity
                ).reversed()
        );

        return results;
    }
}