package com.example.rag.repository;

import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import com.example.rag.auth.Accounts;
import com.example.rag.model.DocumentInfo;

@Repository
public class DocumentManagementRepository {

    private final JdbcTemplate jdbcTemplate;

    public DocumentManagementRepository(
            JdbcTemplate jdbcTemplate) {

        this.jdbcTemplate = jdbcTemplate;
    }

    // Retrieve only the logged-in user's documents
    public List<DocumentInfo> findAll() {

        String username = Accounts.owner();

        String sql = """
                SELECT
                    id,
                    file_name,
                    total_chunks,
                    uploaded_at
                FROM documents
                WHERE owner_username = ?
                ORDER BY uploaded_at DESC, id DESC
                """;

        return jdbcTemplate.query(
                sql,
                (rs, rowNum) -> new DocumentInfo(
                        rs.getLong("id"),
                        rs.getString("file_name"),
                        rs.getInt("total_chunks"),
                        rs.getTimestamp("uploaded_at")
                                .toLocalDateTime()
                ),
                username
        );
    }

    // Delete only the logged-in user's document
    public boolean deleteById(long id) {

        String username = Accounts.owner();

        String sql = """
                DELETE FROM documents
                WHERE id = ?
                AND owner_username = ?
                """;

        int affectedRows = jdbcTemplate.update(
                sql,
                id,
                username
        );

        return affectedRows > 0;
    }
}