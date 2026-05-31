package com.yupi.springbootinit.model.dto.ai;

import com.yupi.springbootinit.model.entity.RecipeStep;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 菜谱步骤优化请求
 *
 * @author cxw
 */
@Data
public class RecipeStepOptimizeRequest implements Serializable {

    /**
     * 多个菜谱的步骤列表（支持多道菜同时优化）
     */
    private List<RecipeStepGroup> recipeGroups;

    /**
     * 并行限制（如灶台数量，默认2个）
     */
    private Integer parallelLimit = 2;

    /**
     * 优化目标（可选：time/efficiency，默认time）
     */
    private String optimizeTarget = "time";

    private static final long serialVersionUID = 1L;

    /**
     * 菜谱步骤组（一道菜的所有步骤）
     */
    @Data
    public static class RecipeStepGroup implements Serializable {
        /**
         * 菜谱ID
         */
        private String recipeId;

        /**
         * 菜谱名称
         */
        private String recipeName;

        /**
         * 该菜谱的所有步骤
         */
        private List<RecipeStep> steps;

        private static final long serialVersionUID = 1L;
    }
}
