package com.yupi.springbootinit.model.dto.recipe;

import lombok.Data;

import java.io.Serializable;

/**
 * 单个步骤的“保存（新建/更新）”项
 * - 不包含 orderIndex，服务端以数组顺序为准（0..n-1）
 */
@Data
public class RecipeStepUpsertItem implements Serializable {

    /**
     * 步骤 ID（为空表示新建）
     */
    private Long id;

    /**
     * 标题（必填，≤ 50）
     */
    private String title;

    /**
     * 备注（≤ 500）
     */
    private String note;

    /**
     * 预计分钟（0–999，可空）
     */
    private Integer estMinutes;
    // RecipeStep.java 添加字段
    /**
     * 节点X坐标位置
     */
    private Double positionX;

    /**
     * 节点Y坐标位置
     */
    private Double positionY;

    /**
     * 是否可并行（可空）
     */
    private Boolean parallelizable;
}


