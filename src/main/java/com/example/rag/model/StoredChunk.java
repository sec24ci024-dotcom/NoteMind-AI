package com.example.rag.model;

public record StoredChunk(
        long chunkId,
        long documentId,
        String fileName,
        int pageNumber,
        int chunkIndex,
        String content,
        float[] embedding
) {
}