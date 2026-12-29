package com.example.rag.repository;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.transaction.annotation.Transactional;

import com.example.rag.auth.Accounts;
import com.example.rag.model.EmbeddedChunk;

@SpringBootTest
@Transactional
class DocumentBatchTest {

    @Autowired
    private DocumentRepository documentRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private Accounts accounts;

    // Create and authenticate a temporary user
    private String createAndLoginUser() {

        String username = UUID.randomUUID()
                .toString()
                .replace("-", "");

        String password = UUID.randomUUID().toString();

        String recoveryCode =
                accounts.register(username, password);

        assertNotNull(recoveryCode);

        UserDetails user =
                accounts.loadUserByUsername(username);

        TestingAuthenticationToken authentication =
                new TestingAuthenticationToken(
                        user,
                        null,
                        "ROLE_USER"
                );

        var context =
                SecurityContextHolder.createEmptyContext();

        context.setAuthentication(authentication);

        SecurityContextHolder.setContext(context);

        return username;
    }

    // Generate artificial document chunks
    private List<EmbeddedChunk> generateChunks(int count) {

        List<EmbeddedChunk> chunks = new ArrayList<>();

        for (int i = 0; i < count; i++) {

            float[] embedding = new float[768];

            embedding[0] = 1.0f;
            embedding[1] = i;

            EmbeddedChunk chunk = new EmbeddedChunk(
                    (i / 10) + 1,
                    i % 10,
                    "Sample content for chunk " + i,
                    embedding
            );

            chunks.add(chunk);
        }

        return chunks;
    }

    @ParameterizedTest(
        name = "Should correctly store {0} chunks"
    )
    @ValueSource(ints = {99, 100, 101, 200, 250})
    void shouldStoreAllChunks(int chunkCount) {

        // Arrange
        String username = createAndLoginUser();

        List<EmbeddedChunk> chunks =
                generateChunks(chunkCount);

        // Act
        long documentId =
                documentRepository.saveDocument(
                        "boundary-test.pdf",
                        chunks,
                        "embeddinggemma"
                );

        // Verify generated document ID
        assertTrue(documentId > 0);

        // Verify document ownership
        String storedOwner = jdbcTemplate.queryForObject(
                """
                SELECT owner_username
                FROM documents
                WHERE id = ?
                """,
                String.class,
                documentId
        );

        assertEquals(username, storedOwner);

        // Verify document metadata
        Integer expectedChunks = jdbcTemplate.queryForObject(
                """
                SELECT total_chunks
                FROM documents
                WHERE id = ?
                """,
                Integer.class,
                documentId
        );

        assertEquals(chunkCount, expectedChunks);

        // Verify actual stored chunk count
        Integer actualChunks = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM document_chunks
                WHERE document_id = ?
                """,
                Integer.class,
                documentId
        );

        assertEquals(chunkCount, actualChunks);

        // Verify embedding dimensions
        Integer invalidEmbeddings =
                jdbcTemplate.queryForObject(
                        """
                        SELECT COUNT(*)
                        FROM document_chunks
                        WHERE document_id = ?
                        AND JSON_LENGTH(embedding) <> 768
                        """,
                        Integer.class,
                        documentId
                );

        assertEquals(0, invalidEmbeddings);

        // Verify chunk order and content
        List<String> storedContents =
                jdbcTemplate.queryForList(
                        """
                        SELECT content
                        FROM document_chunks
                        WHERE document_id = ?
                        ORDER BY page_number, chunk_index
                        """,
                        String.class,
                        documentId
                );

        for (int i = 0; i < chunkCount; i++) {

            assertEquals(
                    "Sample content for chunk " + i,
                    storedContents.get(i)
            );
        }
    }

    @AfterEach
    void clearAuthentication() {

        SecurityContextHolder.clearContext();
    }
}