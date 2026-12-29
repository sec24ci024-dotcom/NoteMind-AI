package com.example.rag.repository;

import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import com.example.rag.auth.Accounts;
import com.example.rag.model.StoredChunk;

import tools.jackson.databind.json.JsonMapper;

@Repository
public class RetrievalRepository {

    private final JdbcTemplate jdbcTemplate;
    private final JsonMapper jsonMapper;

    public RetrievalRepository(
            JdbcTemplate jdbcTemplate,
            JsonMapper jsonMapper) {

        this.jdbcTemplate = jdbcTemplate;
        this.jsonMapper = jsonMapper;
    }

    public List<StoredChunk> findAllByEmbeddingModel(
            String embeddingModel) {

        // Get the authenticated username
        String username = Accounts.owner();

        String sql = """
                SELECT
                    dc.id AS chunk_id,
                    dc.document_id,
                    d.file_name,
                    dc.page_number,
                    dc.chunk_index,
                    dc.content,
                    dc.embedding
                FROM document_chunks dc
                INNER JOIN documents d
                    ON dc.document_id = d.id
                WHERE dc.embedding_model = ?
                AND d.owner_username = ?
                ORDER BY dc.id
                """;

        return jdbcTemplate.query(
                sql,
                (rs, rowNum) -> {

                    String embeddingJson =
                            rs.getString("embedding");

                    float[] vector =
                            jsonMapper.readValue(
                                    embeddingJson,
                                    float[].class
                            );

                    return new StoredChunk(
                            rs.getLong("chunk_id"),
                            rs.getLong("document_id"),
                            rs.getString("file_name"),
                            rs.getInt("page_number"),
                            rs.getInt("chunk_index"),
                            rs.getString("content"),
                            vector
                    );
                },
                embeddingModel,
                username
        );
    }
}