package com.example.rag.service;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.example.rag.model.ChatResponse;
import com.example.rag.model.SearchResult;

import tools.jackson.databind.json.JsonMapper;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.anyString;

@ExtendWith(MockitoExtension.class)
class ChatEvidenceTest {

    @Mock
    private RetrievalService retrievalService;

    @Mock
    private GroqService groqService;

    private ChatService chatService;

    private static final String QUESTION =
            "How does Java support inheritance?";

    private static final String CONTENT =
            "Java supports inheritance using the extends keyword.";

    @BeforeEach
    void setUp() {

        JsonMapper jsonMapper =
                JsonMapper.builder().build();

        chatService = new ChatService(
                retrievalService,
                groqService,
                jsonMapper
        );
    }

    private SearchResult prepareSource() {

        SearchResult source = mock(SearchResult.class);

        when(source.content()).thenReturn(CONTENT);

        when(retrievalService.search(QUESTION, 3))
                .thenReturn(List.of(source));

        return source;
    }

    // Test 1: Valid answer and supporting evidence
    @Test
    void shouldAcceptValidEvidence() {

        SearchResult source = prepareSource();

        when(source.documentId()).thenReturn(1L);
        when(source.fileName()).thenReturn("sample.pdf");
        when(source.pageNumber()).thenReturn(2);

        String aiResponse = """
                {
                  "answer": "Java uses the extends keyword.",
                  "evidence": [
                    {
                      "sourceId": 1,
                      "quote": "Java supports inheritance using the extends keyword."
                    }
                  ]
                }
                """;

        when(groqService.generateAnswer(
                anyString(), anyString()))
                .thenReturn(aiResponse);

        ChatResponse response =
                chatService.askQuestion(QUESTION);

        assertEquals(
                "Java uses the extends keyword.",
                response.answer()
        );

        assertEquals(1, response.citations().size());

        assertEquals(
                "sample.pdf",
                response.citations().getFirst().fileName()
        );

        assertEquals(
                2,
                response.citations().getFirst().pageNumber()
        );
    }

    // Test 2: Fabricated quotation
    @Test
    void shouldRejectFabricatedQuote() {

        prepareSource();

        String aiResponse = """
                {
                  "answer": "Java supports multiple class inheritance.",
                  "evidence": [
                    {
                      "sourceId": 1,
                      "quote": "Java supports multiple class inheritance."
                    }
                  ]
                }
                """;

        when(groqService.generateAnswer(
                anyString(), anyString()))
                .thenReturn(aiResponse);

        ChatResponse response =
                chatService.askQuestion(QUESTION);

        assertEquals("I don't know", response.answer());
        assertTrue(response.citations().isEmpty());
    }

    // Test 3: Nonexistent source ID
    @Test
    void shouldRejectInvalidSourceId() {

        prepareSource();

        String aiResponse = """
                {
                  "answer": "Java uses extends.",
                  "evidence": [
                    {
                      "sourceId": 999,
                      "quote": "Java supports inheritance"
                    }
                  ]
                }
                """;

        when(groqService.generateAnswer(
                anyString(), anyString()))
                .thenReturn(aiResponse);

        ChatResponse response =
                chatService.askQuestion(QUESTION);

        assertEquals("I don't know", response.answer());
        assertTrue(response.citations().isEmpty());
    }

    // Test 4: Malformed JSON
    @Test
    void shouldRejectMalformedJson() {

        prepareSource();

        when(groqService.generateAnswer(
                anyString(), anyString()))
                .thenReturn("This is not valid JSON");

        ChatResponse response =
                chatService.askQuestion(QUESTION);

        assertEquals("I don't know", response.answer());
        assertTrue(response.citations().isEmpty());
    }

    // Test 5: Missing evidence
    @Test
    void shouldRejectAnswerWithoutEvidence() {

        prepareSource();

        String aiResponse = """
                {
                  "answer": "Java uses extends.",
                  "evidence": []
                }
                """;

        when(groqService.generateAnswer(
                anyString(), anyString()))
                .thenReturn(aiResponse);

        ChatResponse response =
                chatService.askQuestion(QUESTION);

        assertEquals("I don't know", response.answer());
        assertTrue(response.citations().isEmpty());
    }
}