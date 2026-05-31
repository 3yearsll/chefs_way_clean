package com.yupi.springbootinit.model.dto.recipe;

import lombok.Data;

import java.io.Serializable;

/**
 * 移动单个步骤到新位置
 */
@Data
public class RecipeStepMoveRequest implements Serializable {
    
    /**
     * 菜谱ID
     */
    private Long recipeId;
    
    /**
     * 要移动的步骤ID
     */
    private Long stepId;
    
    /**
     * 目标位置索引 (0-based)
     * 如果为null，表示移动到末尾
     */
    private Integer targetIndex;
}
