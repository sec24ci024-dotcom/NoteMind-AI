package com.example.rag.security;

import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.simple.SimpleJdbcInsert;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.transaction.annotation.Transactional;

import com.example.rag.auth.Accounts;
import com.example.rag.repository.DocumentManagementRepository;

@SpringBootTest
@Transactional
class DocumentOwnershipTest {

    @Autowired
    private Accounts accounts;

    @Autowired
    private DocumentManagementRepository repository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    // Create a temporary user
    private String createTestUser() {

        String username = UUID.randomUUID()
                .toString()
                .replace("-", "");

        String password = UUID.randomUUID().toString();

        String recoveryCode =
                accounts.register(username, password);

        assertNotNull(recoveryCode);

        return username;
    }

    // Simulate an authenticated user
    private void loginAs(String username) {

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
    }

    // Create a temporary document record
    private long createTestDocument(String owner) {

        SimpleJdbcInsert insert =
                new SimpleJdbcInsert(jdbcTemplate)
                        .withTableName("documents")
                        .usingColumns(
                                "file_name",
                                "total_chunks",
                                "owner_username"
                        )
                        .usingGeneratedKeyColumns("id");

        Number generatedId =
                insert.executeAndReturnKey(
                        Map.of(
                                "file_name", "ownership-test.pdf",
                                "total_chunks", 0,
                                "owner_username", owner
                        )
                );

        return generatedId.longValue();
    }

    // Check whether a document still exists
    private boolean documentExists(long documentId) {

        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM documents WHERE id = ?",
                Integer.class,
                documentId
        );

        return count != null && count > 0;
    }

    // Test 1: Another user cannot delete the document
    @Test
    void shouldPreventDeletingAnotherUsersDocument() {

        // Arrange
        String owner = createTestUser();
        String otherUser = createTestUser();

        long documentId = createTestDocument(owner);

        assertTrue(documentExists(documentId));

        loginAs(otherUser);

        // Act
        boolean deleted =
                repository.deleteById(documentId);

        // Assert
        assertFalse(deleted);

        assertTrue(documentExists(documentId));
    }

    // Test 2: Owner can delete their own document
    @Test
    void shouldAllowOwnerToDeleteDocument() {

        // Arrange
        String owner = createTestUser();

        long documentId = createTestDocument(owner);

        assertTrue(documentExists(documentId));

        loginAs(owner);

        // Act
        boolean deleted =
                repository.deleteById(documentId);

        // Assert
        assertTrue(deleted);

        assertFalse(documentExists(documentId));
    }

    // Remove simulated authentication
    @AfterEach
    void clearAuthentication() {

        SecurityContextHolder.clearContext();
    }
}