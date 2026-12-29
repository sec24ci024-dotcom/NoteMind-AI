package com.example.rag.controller;

import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.rag.model.ChatRequest;
import com.example.rag.model.ChatResponse;
import com.example.rag.service.ChatService;

@RestController
@RequestMapping("/api")
public class ChatController {

    private static final Logger logger =
            LoggerFactory.getLogger(ChatController.class);

    private final ChatService chatService;

    public ChatController(ChatService chatService) {
        this.chatService = chatService;
    }

    @PostMapping("/chat")
    public ResponseEntity<?> chat(
            @RequestBody ChatRequest request) {

        // Validate question
        if (request.question() == null
                || request.question().isBlank()) {

            return ResponseEntity.badRequest().body(
                    Map.of(
                            "message",
                            "Question cannot be empty"
                    )
            );
        }

        // Limit question length
        if (request.question().length() > 1000) {

            return ResponseEntity.badRequest().body(
                    Map.of(
                            "message",
                            "Question cannot exceed 1000 characters"
                    )
            );
        }

        try {

            ChatResponse response =
                    chatService.askQuestion(
                            request.question().strip()
                    );

            return ResponseEntity.ok(response);

        } catch (IllegalStateException e) {

            logger.error(
                    "Chat service failure: {}",
                    e.getClass().getSimpleName()
            );

            return ResponseEntity.status(
                    HttpStatus.BAD_GATEWAY
            ).body(
                    Map.of(
                            "message",
                            "Unable to generate an answer right now"
                    )
            );

        } catch (Exception e) {

            logger.error(
                    "Unexpected chat error: {}",
                    e.getClass().getSimpleName()
            );

            return ResponseEntity.status(
                    HttpStatus.INTERNAL_SERVER_ERROR
            ).body(
                    Map.of(
                            "message",
                            "An unexpected error occurred"
                    )
            );
        }
    }
}