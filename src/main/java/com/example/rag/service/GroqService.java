package com.example.rag.service;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@Service
public class GroqService {

    private final HttpClient httpClient;
    private final JsonMapper jsonMapper;

    private final String apiKey;
    private final String apiUrl;
    private final String model;
    private final double temperature;

    public GroqService(
            JsonMapper jsonMapper,
            @Value("${groq.api.key}") String apiKey,
            @Value("${groq.api.url}") String apiUrl,
            @Value("${groq.model}") String model,
            @Value("${groq.temperature}") double temperature) {

        this.jsonMapper = jsonMapper;
        this.apiKey = apiKey;
        this.apiUrl = apiUrl;
        this.model = model;
        this.temperature = temperature;

        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(15))
                .build();
    }

    public String generateAnswer(
            String systemPrompt,
            String userPrompt) {

        try {

            // Prepare system and user messages
            List<Map<String, String>> messages = List.of(
                    Map.of(
                            "role", "system",
                            "content", systemPrompt
                    ),
                    Map.of(
                            "role", "user",
                            "content", userPrompt
                    )
            );

            // Prepare request body
            Map<String, Object> requestBody = Map.of(
                    "model", model,
                    "messages", messages,
                    "temperature", temperature
            );

            // Convert Java Map into JSON
            String jsonBody =
                    jsonMapper.writeValueAsString(requestBody);

            // Build HTTP request
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(apiUrl))
                    .timeout(Duration.ofSeconds(60))
                    .header(
                            "Authorization",
                            "Bearer " + apiKey
                    )
                    .header(
                            "Content-Type",
                            "application/json"
                    )
                    .POST(
                            HttpRequest.BodyPublishers
                                    .ofString(jsonBody)
                    )
                    .build();

            // Send request to Groq
            HttpResponse<String> response =
                    httpClient.send(
                            request,
                            HttpResponse.BodyHandlers.ofString()
                    );

            // Check response status
            if (response.statusCode() != 200) {

                throw new IllegalStateException(
                        "Groq API request failed. HTTP status: "
                        + response.statusCode()
                );
            }

            // Parse JSON response
            JsonNode root =
                    jsonMapper.readTree(response.body());

            JsonNode content = root
                    .path("choices")
                    .path(0)
                    .path("message")
                    .path("content");

            // Validate generated answer
            if (!content.isString()
                    || content.asString().isBlank()) {

                throw new IllegalStateException(
                        "Groq returned an empty response");
            }

            return content.asString().strip();

        } catch (InterruptedException e) {

            Thread.currentThread().interrupt();

            throw new IllegalStateException(
                    "Groq request was interrupted", e);

        } catch (IOException e) {

            throw new IllegalStateException(
                    "Unable to communicate with Groq", e);
        }
    }
}