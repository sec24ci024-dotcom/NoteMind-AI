package com.example.rag.security;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.junit.jupiter.api.Assertions.assertEquals;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

@SpringBootTest(
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT
)
class SecurityIntegrationTest {

    @LocalServerPort
    private int port;

    private final HttpClient client =
            HttpClient.newHttpClient();

    private int getStatus(String endpoint) throws Exception {

        String url = "http://127.0.0.1:"
                + port + endpoint;

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .GET()
                .build();

        HttpResponse<String> response =
                client.send(
                        request,
                        HttpResponse.BodyHandlers.ofString()
                );

        return response.statusCode();
    }

    @Test
    void shouldAllowLoginPage() throws Exception {

        int status = getStatus("/login.html");

        assertEquals(200, status);
    }

    @Test
    void shouldRejectUnauthenticatedDocumentAccess()
            throws Exception {

        int status = getStatus("/api/documents");

        assertEquals(401, status);
    }

    @Test
    void shouldRejectUnauthenticatedProfileAccess()
            throws Exception {

        int status = getStatus("/api/me");

        assertEquals(401, status);
    }
}