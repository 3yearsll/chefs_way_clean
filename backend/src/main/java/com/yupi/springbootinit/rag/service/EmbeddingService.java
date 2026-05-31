package com.yupi.springbootinit.rag.service;

import com.yupi.springbootinit.rag.config.RagConfig;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.embedding.EmbeddingResponse;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Embedding 服务
 * 使用 DashScope text-embedding-v2 模型生成向量嵌入
 */
@Slf4j
@Service
@ConditionalOnProperty(name = "rag.enabled", havingValue = "true")
public class EmbeddingService {

    private final EmbeddingModel embeddingModel;
    private final RagConfig ragConfig;

    public EmbeddingService(EmbeddingModel embeddingModel, RagConfig ragConfig) {
        this.embeddingModel = embeddingModel;
        this.ragConfig = ragConfig;
        log.info("EmbeddingService 初始化完成，使用模型: {}, 维度: {}", 
                ragConfig.getEmbedding().getModel(), 
                ragConfig.getEmbedding().getDimension());
    }

    /**
     * 生成单个文本的向量嵌入
     *
     * @param text 文本内容
     * @return 向量数组
     */
    public float[] embed(String text) {
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException("Text cannot be null or blank");
        }
        
        log.debug("生成 embedding: text length = {}", text.length());
        return embeddingModel.embed(text);
    }

    /**
     * 批量生成文本的向量嵌入
     *
     * @param texts 文本列表
     * @return 向量列表
     */
    public List<float[]> embedBatch(List<String> texts) {
        if (texts == null || texts.isEmpty()) {
            throw new IllegalArgumentException("Texts cannot be null or empty");
        }
        
        log.debug("批量生成 embedding: {} 条文本", texts.size());
        return embeddingModel.embed(texts);
    }

    /**
     * 生成向量并返回完整响应（包含元数据）
     *
     * @param texts 文本列表
     * @return 完整的 EmbeddingResponse
     */
    public EmbeddingResponse embedWithMetadata(List<String> texts) {
        if (texts == null || texts.isEmpty()) {
            throw new IllegalArgumentException("Texts cannot be null or empty");
        }
        
        return embeddingModel.embedForResponse(texts);
    }

    /**
     * 计算两个向量之间的余弦相似度
     *
     * @param embedding1 第一个向量
     * @param embedding2 第二个向量
     * @return 相似度分数 (-1 到 1，越大越相似)
     */
    public double cosineSimilarity(float[] embedding1, float[] embedding2) {
        if (embedding1.length != embedding2.length) {
            throw new IllegalArgumentException("Embeddings must have same dimension");
        }
        
        double dotProduct = 0.0;
        double norm1 = 0.0;
        double norm2 = 0.0;

        for (int i = 0; i < embedding1.length; i++) {
            dotProduct += embedding1[i] * embedding2[i];
            norm1 += embedding1[i] * embedding1[i];
            norm2 += embedding2[i] * embedding2[i];
        }

        if (norm1 == 0 || norm2 == 0) {
            return 0.0;
        }

        return dotProduct / (Math.sqrt(norm1) * Math.sqrt(norm2));
    }

    /**
     * 获取向量维度
     *
     * @return 维度数
     */
    public int getDimension() {
        return ragConfig.getEmbedding().getDimension();
    }
}
