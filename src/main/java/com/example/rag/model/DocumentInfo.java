package com.example.rag.model;

import java.time.LocalDateTime;

public record DocumentInfo(
        long id,
        String fileName,
        int totalChunks,
        LocalDateTime uploadedAt
) {
}