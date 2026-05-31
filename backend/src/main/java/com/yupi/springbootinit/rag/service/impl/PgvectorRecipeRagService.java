package com.yupi.springbootinit.rag.service.impl;

import com.pgvector.PGvector;
import com.yupi.springbootinit.rag.config.RagConfig;
import com.yupi.springbootinit.rag.model.RecipePassage;
import com.yupi.springbootinit.rag.model.RecipeVector;
import com.yupi.springbootinit.rag.service.EmbeddingService;
import com.yupi.springbootinit.rag.service.RecipeRagService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import jakarta.annotation.PostConstruct;
import java.sql.Array;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.*;

/**
 * PGVector 实现的菜谱 RAG 服务
 */
@Slf4j
@Service
@ConditionalOnProperty(name = "rag.enabled", havingValue = "true")
public class PgvectorRecipeRagService implements RecipeRagService {

    private final JdbcTemplate jdbcTemplate;
    private final EmbeddingService embeddingService;
    private final RagConfig ragConfig;

    public PgvectorRecipeRagService(
            @Qualifier("pgvectorJdbcTemplate") JdbcTemplate jdbcTemplate,
            EmbeddingService embeddingService,
            RagConfig ragConfig) {
        this.jdbcTemplate = jdbcTemplate;
        this.embeddingService = embeddingService;
        this.ragConfig = ragConfig;
    }

    @PostConstruct
    public void init() {
        log.info("PgvectorRecipeRagService 初始化完成");
        // 注册 PGvector 类型
        try {
            jdbcTemplate.execute("SELECT 1"); // 测试连接
            log.info("PGVector 数据库连接成功");
        } catch (Exception e) {
            log.error("PGVector 数据库连接失败", e);
        }
    }

    @Override
    public List<RecipePassage> search(String query, int topK) {
        log.debug("RAG 搜索: query='{}', topK={}", query, topK);
        
        // 生成查询向量
        float[] queryEmbedding = embeddingService.embed(query);
        
        // 使用余弦相似度搜索
        String sql = """
            SELECT 
                id, recipe_id, recipe_name, chunk_type, step_order_index,
                chunk_text, category, tags, servings, total_time_minutes,
                1 - (embedding <=> ?::vector) as score
            FROM recipe_vectors
            WHERE 1 - (embedding <=> ?::vector) >= ?
            ORDER BY embedding <=> ?::vector
            LIMIT ?
            """;
        
        String vectorStr = arrayToVectorString(queryEmbedding);
        
        return jdbcTemplate.query(sql, 
                new RecipePassageRowMapper(),
                vectorStr, vectorStr, ragConfig.getSearch().getMinScore(), vectorStr, topK);
    }

    @Override
    public List<RecipePassage> search(String query) {
        return search(query, ragConfig.getSearch().getTopK());
    }

    @Override
    public List<RecipePassage> searchByCategory(String query, String category, int topK) {
        log.debug("RAG 按分类搜索: query='{}', category='{}', topK={}", query, category, topK);
        
        float[] queryEmbedding = embeddingService.embed(query);
        
        String sql = """
            SELECT 
                id, recipe_id, recipe_name, chunk_type, step_order_index,
                chunk_text, category, tags, servings, total_time_minutes,
                1 - (embedding <=> ?::vector) as score
            FROM recipe_vectors
            WHERE category = ?
              AND 1 - (embedding <=> ?::vector) >= ?
            ORDER BY embedding <=> ?::vector
            LIMIT ?
            """;
        
        String vectorStr = arrayToVectorString(queryEmbedding);
        
        return jdbcTemplate.query(sql,
                new RecipePassageRowMapper(),
                vectorStr, category, vectorStr, ragConfig.getSearch().getMinScore(), vectorStr, topK);
    }

    @Override
    public List<RecipePassage> searchByUser(String query, Long userId, int topK) {
        log.debug("RAG 按用户搜索: query='{}', userId={}, topK={}", query, userId, topK);
        
        float[] queryEmbedding = embeddingService.embed(query);
        
        String sql = """
            SELECT 
                id, recipe_id, recipe_name, chunk_type, step_order_index,
                chunk_text, category, tags, servings, total_time_minutes,
                1 - (embedding <=> ?::vector) as score
            FROM recipe_vectors
            WHERE user_id = ?
              AND 1 - (embedding <=> ?::vector) >= ?
            ORDER BY embedding <=> ?::vector
            LIMIT ?
            """;
        
        String vectorStr = arrayToVectorString(queryEmbedding);
        
        return jdbcTemplate.query(sql,
                new RecipePassageRowMapper(),
                vectorStr, userId, vectorStr, ragConfig.getSearch().getMinScore(), vectorStr, topK);
    }

    @Override
    @Transactional("pgvectorTransactionManager")
    public void upsert(RecipeVector recipeVector) {
        log.debug("Upsert 向量: recipeId={}, chunkType={}", 
                recipeVector.getRecipeId(), recipeVector.getChunkType());
        
        // 生成 embedding（如果没有）
        if (recipeVector.getEmbedding() == null) {
            recipeVector.setEmbedding(embeddingService.embed(recipeVector.getChunkText()));
        }
        
        String sql = """
            INSERT INTO recipe_vectors 
                (id, recipe_id, recipe_name, chunk_type, step_order_index, 
                 chunk_text, embedding, category, tags, servings, 
                 total_time_minutes, user_id, source, created_at, updated_at)
            VALUES 
                (COALESCE(?::uuid, gen_random_uuid()), ?, ?, ?, ?, 
                 ?, ?::vector, ?, ?::text[], ?, 
                 ?, ?, ?, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
            ON CONFLICT (id) DO UPDATE SET
                recipe_name = EXCLUDED.recipe_name,
                chunk_text = EXCLUDED.chunk_text,
                embedding = EXCLUDED.embedding,
                category = EXCLUDED.category,
                tags = EXCLUDED.tags,
                servings = EXCLUDED.servings,
                total_time_minutes = EXCLUDED.total_time_minutes,
                updated_at = CURRENT_TIMESTAMP
            """;
        
        jdbcTemplate.update(sql,
                recipeVector.getId() != null ? recipeVector.getId().toString() : null,
                recipeVector.getRecipeId(),
                recipeVector.getRecipeName(),
                recipeVector.getChunkType(),
                recipeVector.getStepOrderIndex(),
                recipeVector.getChunkText(),
                arrayToVectorString(recipeVector.getEmbedding()),
                recipeVector.getCategory(),
                recipeVector.getTags() != null ? recipeVector.getTags().toArray(new String[0]) : null,
                recipeVector.getServings(),
                recipeVector.getTotalTimeMinutes(),
                recipeVector.getUserId(),
                recipeVector.getSource());
    }

    @Override
    @Transactional("pgvectorTransactionManager")
    public void bulkUpsert(List<RecipeVector> recipeVectors) {
        log.info("批量 Upsert {} 条向量记录", recipeVectors.size());
        
        for (RecipeVector rv : recipeVectors) {
            upsert(rv);
        }
        
        log.info("批量 Upsert 完成");
    }

    @Override
    @Transactional("pgvectorTransactionManager")
    public int deleteByRecipeId(Long recipeId) {
        log.debug("删除菜谱向量: recipeId={}", recipeId);
        
        String sql = "DELETE FROM recipe_vectors WHERE recipe_id = ?";
        int deleted = jdbcTemplate.update(sql, recipeId);
        
        log.debug("删除了 {} 条向量记录", deleted);
        return deleted;
    }

    @Override
    @Transactional("pgvectorTransactionManager")
    public int deleteByUserId(Long userId) {
        log.debug("删除用户向量: userId={}", userId);
        
        String sql = "DELETE FROM recipe_vectors WHERE user_id = ?";
        int deleted = jdbcTemplate.update(sql, userId);
        
        log.debug("删除了 {} 条向量记录", deleted);
        return deleted;
    }

    @Override
    public boolean existsByRecipeId(Long recipeId) {
        String sql = "SELECT EXISTS(SELECT 1 FROM recipe_vectors WHERE recipe_id = ?)";
        return Boolean.TRUE.equals(jdbcTemplate.queryForObject(sql, Boolean.class, recipeId));
    }

    @Override
    public int countByRecipeId(Long recipeId) {
        String sql = "SELECT COUNT(*) FROM recipe_vectors WHERE recipe_id = ?";
        Integer count = jdbcTemplate.queryForObject(sql, Integer.class, recipeId);
        return count != null ? count : 0;
    }

    @Override
    public long count() {
        String sql = "SELECT COUNT(*) FROM recipe_vectors";
        Long count = jdbcTemplate.queryForObject(sql, Long.class);
        return count != null ? count : 0;
    }

    /**
     * 将 float 数组转换为 PGVector 字符串格式
     */
    private String arrayToVectorString(float[] array) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < array.length; i++) {
            if (i > 0) sb.append(",");
            sb.append(array[i]);
        }
        sb.append("]");
        return sb.toString();
    }

    /**
     * RecipePassage 行映射器
     */
    private static class RecipePassageRowMapper implements RowMapper<RecipePassage> {
        @Override
        public RecipePassage mapRow(ResultSet rs, int rowNum) throws SQLException {
            RecipePassage passage = new RecipePassage();
            
            passage.setId(UUID.fromString(rs.getString("id")));
            passage.setRecipeId(rs.getLong("recipe_id"));
            passage.setRecipeName(rs.getString("recipe_name"));
            passage.setChunkType(rs.getString("chunk_type"));
            
            int stepOrderIndex = rs.getInt("step_order_index");
            passage.setStepOrderIndex(rs.wasNull() ? null : stepOrderIndex);
            
            passage.setChunkText(rs.getString("chunk_text"));
            passage.setScore(rs.getDouble("score"));
            passage.setCategory(rs.getString("category"));
            
            // 处理 PostgreSQL 数组类型
            Array tagsArray = rs.getArray("tags");
            if (tagsArray != null) {
                String[] tags = (String[]) tagsArray.getArray();
                passage.setTags(Arrays.asList(tags));
            }
            
            int servings = rs.getInt("servings");
            passage.setServings(rs.wasNull() ? null : servings);
            
            int totalTime = rs.getInt("total_time_minutes");
            passage.setTotalTimeMinutes(rs.wasNull() ? null : totalTime);
            
            return passage;
        }
    }
}
