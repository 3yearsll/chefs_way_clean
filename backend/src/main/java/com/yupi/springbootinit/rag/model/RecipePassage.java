package com.yupi.springbootinit.rag.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.UUID;

/**
 * 菜谱段落搜索结果
 * RAG 搜索返回的结果对象
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RecipePassage {

    /**
     * 向量记录 ID
     */
    private UUID id;

    /**
     * MySQL 菜谱 ID
     */
    private Long recipeId;

    /**
     * 菜谱名称
     */
    private String recipeName;

    /**
     * 分片类型
     */
    private String chunkType;

    /**
     * 步骤顺序
     */
    private Integer stepOrderIndex;

    /**
     * 文本内容
     */
    private String chunkText;

    /**
     * 相似度分数 (0-1, 越高越相似)
     */
    private Double score;

    /**
     * 菜谱分类
     */
    private String category;

    /**
     * 标签列表
     */
    private List<String> tags;

    /**
     * 人份数
     */
    private Integer servings;

    /**
     * 总耗时（分钟）
     */
    private Integer totalTimeMinutes;
}
