package com.yupi.springbootinit.model.dto.recipe;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 批量重新排序步骤
 */
@Data
public class RecipeStepReorderRequest implements Serializable {
    
    /**
     * 菜谱ID
     */
    private Long recipeId;
    
    /**
     * 按新顺序排列的步骤ID列表
     * 数组顺序即为最终的orderIndex顺序 (0..n-1)
     */
    private List<Long> orderedStepIds;
}
