package com.yupi.springbootinit.rag.service;

import com.yupi.springbootinit.rag.model.RecipePassage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

/**
 * RAG 增强服务
 * 提供 RAG 检索结果用于 AI 生成的上下文增强
 */
@Slf4j
@Service
@ConditionalOnProperty(name = "rag.enabled", havingValue = "true")
public class RagEnhancedService {

    private final RecipeRagService recipeRagService;

    public RagEnhancedService(RecipeRagService recipeRagService) {
        this.recipeRagService = recipeRagService;
    }

    /**
     * 构建 RAG 上下文
     * 用于增强 AI 提示词
     *
     * @param query 用户查询
     * @param topK  返回结果数量
     * @return 格式化的上下文字符串
     */
    public String buildContext(String query, int topK) {
        List<RecipePassage> passages = recipeRagService.search(query, topK);
        
        if (passages.isEmpty()) {
            log.debug("RAG 搜索无结果: query='{}'", query);
            return "";
        }
        
        log.debug("RAG 搜索返回 {} 条结果", passages.size());
        
        return passages.stream()
                .map(this::formatPassage)
                .collect(Collectors.joining("\n---\n"));
    }

    /**
     * 构建 RAG 上下文（使用默认 topK）
     */
    public String buildContext(String query) {
        return buildContext(query, 5);
    }

    /**
     * 构建完整的 AI 提示词（带 RAG 上下文）
     *
     * @param userQuery      用户问题
     * @param systemTemplate 系统提示模板（包含 {context} 占位符）
     * @return 完整的提示词
     */
    public String buildPromptWithRag(String userQuery, String systemTemplate) {
        String context = buildContext(userQuery);
        
        if (context.isEmpty()) {
            // 无上下文时，移除上下文相关的提示
            return systemTemplate
                    .replace("{context}", "无相关参考资料")
                    .replace("{query}", userQuery);
        }
        
        return systemTemplate
                .replace("{context}", context)
                .replace("{query}", userQuery);
    }

    /**
     * 格式化单个段落
     */
    private String formatPassage(RecipePassage passage) {
        StringBuilder sb = new StringBuilder();
        
        sb.append("【").append(passage.getRecipeName()).append("】");
        
        if (passage.getChunkType() != null) {
            switch (passage.getChunkType()) {
                case "step":
                    sb.append(" 步骤").append(passage.getStepOrderIndex() + 1);
                    break;
                case "ingredients":
                    sb.append(" 食材");
                    break;
                case "intro":
                    sb.append(" 简介");
                    break;
                default:
                    break;
            }
        }
        
        sb.append("\n").append(passage.getChunkText());
        
        // 添加元数据
        if (passage.getCategory() != null) {
            sb.append("\n分类: ").append(passage.getCategory());
        }
        if (passage.getTotalTimeMinutes() != null) {
            sb.append(" | 耗时: ").append(passage.getTotalTimeMinutes()).append("分钟");
        }
        if (passage.getScore() != null) {
            sb.append(" | 相关度: ").append(String.format("%.2f", passage.getScore()));
        }
        
        return sb.toString();
    }

    /**
     * 检查是否有相关内容
     */
    public boolean hasRelevantContent(String query) {
        List<RecipePassage> passages = recipeRagService.search(query, 1);
        return !passages.isEmpty();
    }

    /**
     * 获取相关菜谱 ID 列表
     */
    public List<Long> getRelevantRecipeIds(String query, int topK) {
        return recipeRagService.search(query, topK).stream()
                .map(RecipePassage::getRecipeId)
                .distinct()
                .collect(Collectors.toList());
    }
}
