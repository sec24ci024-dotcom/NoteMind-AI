package com.example.rag.controller;

import java.util.Arrays;
import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.rag.service.EmbeddingService;

@RestController
public class EmbeddingController {

    private final EmbeddingService embeddingService;

    public EmbeddingController(
            EmbeddingService embeddingService) {

        this.embeddingService = embeddingService;
    }

    @GetMapping("/api/embedding/test")
    public Map<String, Object> testEmbedding() {

        String text =
                "Java supports object oriented programming";

        float[] vector =
                embeddingService.generateEmbedding(text);

        return Map.of(
                "message", "Embedding generated successfully",
                "inputText", text,
                "dimensions", vector.length,
                "first10Values", Arrays.copyOf(vector, 10)
        );
    }
}