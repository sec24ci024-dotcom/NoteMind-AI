package com.example.rag.repository;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.simple.SimpleJdbcInsert;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import com.example.rag.auth.Accounts;
import com.example.rag.model.EmbeddedChunk;

import tools.jackson.databind.json.JsonMapper;

@Repository
public class DocumentRepository {

    private static final int BATCH_SIZE = 100;
    private static final int EMBEDDING_DIMENSION = 768;

    private final JdbcTemplate jdbcTemplate;
    private final JsonMapper jsonMapper;
    private final SimpleJdbcInsert documentInsert;

    public DocumentRepository(
            JdbcTemplate jdbcTemplate,
            JsonMapper jsonMapper) {

        this.jdbcTemplate = jdbcTemplate;
        this.jsonMapper = jsonMapper;

        this.documentInsert = new SimpleJdbcInsert(jdbcTemplate)
                .withTableName("documents")
                .usingColumns(
                        "file_name",
                        "total_chunks",
                        "owner_username"
                )
                .usingGeneratedKeyColumns("id");
    }

    @Transactional
    public long saveDocument(
            String fileName,
            List<EmbeddedChunk> chunks,
            String embeddingModel) {

        if (chunks == null || chunks.isEmpty()) {
            throw new IllegalArgumentException(
                    "Cannot save an empty document");
        }

        String username = Accounts.owner();

        Number generatedId =
                documentInsert.executeAndReturnKey(
                        Map.of(
                                "file_name", fileName,
                                "total_chunks", chunks.size(),
                                "owner_username", username
                        )
                );

        long documentId = generatedId.longValue();

        String sql = """
                INSERT INTO document_chunks (
                    document_id,
                    page_number,
                    chunk_index,
                    content,
                    embedding,
                    embedding_model
                )
                VALUES (?, ?, ?, ?, ?, ?)
                """;

        List<Object[]> batchArgs =
                new ArrayList<>(BATCH_SIZE);

        for (EmbeddedChunk chunk : chunks) {

            float[] vector = chunk.embedding();

            if (vector == null
                    || vector.length != EMBEDDING_DIMENSION) {

                throw new IllegalArgumentException(
                        "Invalid embedding dimensions");
            }

            String embeddingJson =
                    jsonMapper.writeValueAsString(vector);

            batchArgs.add(new Object[] {
                    documentId,
                    chunk.pageNumber(),
                    chunk.chunkIndex(),
                    chunk.content(),
                    embeddingJson,
                    embeddingModel
            });

            // Insert every 100 chunks
            if (batchArgs.size() == BATCH_SIZE) {

                jdbcTemplate.batchUpdate(sql, batchArgs);

                batchArgs.clear();
            }
        }

        // Insert remaining chunks
        if (!batchArgs.isEmpty()) {
            jdbcTemplate.batchUpdate(sql, batchArgs);
        }

        return documentId;
    }
}