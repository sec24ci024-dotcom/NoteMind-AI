package com.example.rag.model;

public record EmbeddedChunk(
        int pageNumber,
        int chunkIndex,
        String content,
        float[] embedding
) {
}