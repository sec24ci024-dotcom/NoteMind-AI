package com.example.rag.controller;

import java.util.List;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.example.rag.model.SearchResult;
import com.example.rag.service.RetrievalService;

@RestController
@RequestMapping("/api")
public class SearchController {

    private final RetrievalService retrievalService;

    public SearchController(
            RetrievalService retrievalService) {

        this.retrievalService = retrievalService;
    }

    @GetMapping("/search")
    public ResponseEntity<?> search(
            @RequestParam("question") String question,
            @RequestParam(
                    value = "k",
                    defaultValue = "3") int k) {

        if (question.isBlank() || k < 1 || k > 20) {

            return ResponseEntity.badRequest().body(
                    Map.of(
                        "message",
                        "Provide a question and K between 1 and 20"
                    )
            );
        }

        List<SearchResult> results =
                retrievalService.search(question, k);

        return ResponseEntity.ok(
                Map.of(
                    "question", question,
                    "totalResults", results.size(),
                    "results", results
                )
        );
    }
}