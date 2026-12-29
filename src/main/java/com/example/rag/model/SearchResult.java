package com.example.rag.model;

public record SearchResult(
        long chunkId,
        long documentId,
        String fileName,
        int pageNumber,
        int chunkIndex,
        String content,
        double similarity
) {
}