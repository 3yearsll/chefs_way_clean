package com.yupi.springbootinit.model.dto.recipe;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 更新菜谱步骤请求
 */
@Data
public class RecipeStepUpdateRequest implements Serializable {
    
    /**
     * 步骤ID
     */
    private Long id;
    
    /**
     * 标题（≤ 50）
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
    private BigDecimal positionX;

    /**
     * 节点Y坐标位置
     */
    private BigDecimal positionY;
    /**
     * 是否可并行（可空）
     */
    private Boolean parallelizable;
}