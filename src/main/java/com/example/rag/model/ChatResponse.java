package com.example.rag.model;

import java.util.List;

public record ChatResponse(
        String answer,
        List<Citation> citations
) {

    public record Citation(
            long documentId,
            String fileName,
            int pageNumber
    ) {
    }
}