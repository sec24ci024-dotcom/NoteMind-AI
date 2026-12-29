package com.example.rag.controller;

import java.util.List;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.rag.model.DocumentInfo;
import com.example.rag.repository.DocumentManagementRepository;

@RestController
@RequestMapping("/api/documents")
public class DocumentController {

    private final DocumentManagementRepository
            documentManagementRepository;

    public DocumentController(
            DocumentManagementRepository
                    documentManagementRepository) {

        this.documentManagementRepository =
                documentManagementRepository;
    }

    // Retrieve all documents
    @GetMapping
    public ResponseEntity<List<DocumentInfo>>
            getAllDocuments() {

        List<DocumentInfo> documents =
                documentManagementRepository.findAll();

        return ResponseEntity.ok(documents);
    }

    // Delete a document
    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteDocument(
            @PathVariable("id") long id) {

        if (id <= 0) {

            return ResponseEntity.badRequest().body(
                    Map.of(
                            "message",
                            "Invalid document ID"
                    )
            );
        }

        boolean deleted =
                documentManagementRepository.deleteById(id);

        if (!deleted) {

            return ResponseEntity.status(404).body(
                    Map.of(
                            "message",
                            "Document not found"
                    )
            );
        }

        return ResponseEntity.ok(
                Map.of(
                        "message",
                        "Document deleted successfully",
                        "documentId",
                        id
                )
        );
    }
}