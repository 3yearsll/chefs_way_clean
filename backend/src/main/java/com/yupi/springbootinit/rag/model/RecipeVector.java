package com.yupi.springbootinit.rag.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

/**
 * 菜谱向量实体类
 * 用于存储到 PGVector 的向量数据
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RecipeVector {

    /**
     * 主键 UUID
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
     * 分片类型: title, intro, ingredients, step, full
     */
    private String chunkType;

    /**
     * 步骤顺序（仅当 chunkType=step 时使用）
     */
    private Integer stepOrderIndex;

    /**
     * 文本内容
     */
    private String chunkText;

    /**
     * 向量嵌入 (1536 维度)
     */
    private float[] embedding;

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

    /**
     * 用户 ID
     */
    private Long userId;

    /**
     * 数据来源
     */
    @Builder.Default
    private String source = "mysql";

    /**
     * 创建时间
     */
    private OffsetDateTime createdAt;

    /**
     * 更新时间
     */
    private OffsetDateTime updatedAt;
}
