package com.example.rag.service;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.example.rag.model.ChatResponse;

import tools.jackson.databind.json.JsonMapper;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.anyString;

@ExtendWith(MockitoExtension.class)
class ChatServiceTest {

    @Mock
    private RetrievalService retrievalService;

    @Mock
    private GroqService groqService;

    @Mock
    private JsonMapper jsonMapper;

    @InjectMocks
    private ChatService chatService;

    // Test 1: Reject null questions
    @Test
    void shouldRejectNullQuestion() {

        IllegalArgumentException exception =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> chatService.askQuestion(null)
                );

        assertEquals(
                "Question cannot be empty",
                exception.getMessage()
        );

        verifyNoInteractions(
                retrievalService,
                groqService,
                jsonMapper
        );
    }

    // Test 2: Reject blank questions
    @Test
    void shouldRejectBlankQuestion() {

        IllegalArgumentException exception =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> chatService.askQuestion("   ")
                );

        assertEquals(
                "Question cannot be empty",
                exception.getMessage()
        );

        verifyNoInteractions(
                retrievalService,
                groqService,
                jsonMapper
        );
    }

    // Test 3: No relevant documents found
    @Test
    void shouldReturnUnknownWhenNoResultsFound() {

        // Arrange
        String question = "What is the capital of France?";

        when(retrievalService.search(question, 3))
                .thenReturn(List.of());

        // Act
        ChatResponse response =
                chatService.askQuestion(question);

        // Assert
        assertEquals(
                "I don't know",
                response.answer()
        );

        assertTrue(response.citations().isEmpty());

        verify(retrievalService).search(question, 3);

        verify(groqService, never())
                .generateAnswer(anyString(), anyString());

        verifyNoInteractions(jsonMapper);
    }
}