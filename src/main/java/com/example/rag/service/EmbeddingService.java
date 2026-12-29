package com.example.rag.service;

import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.stereotype.Service;

@Service
public class EmbeddingService {

    private final EmbeddingModel embeddingModel;

    public EmbeddingService(EmbeddingModel embeddingModel) {
        this.embeddingModel = embeddingModel;
    }

    public float[] generateEmbedding(String text) {

        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException(
                    "Text cannot be empty");
        }

        float[] vector = embeddingModel.embed(text);

        if (vector.length != 768) {
            throw new IllegalStateException(
                    "Unexpected embedding dimension: "
                    + vector.length);
        }

        return vector;
    }
}