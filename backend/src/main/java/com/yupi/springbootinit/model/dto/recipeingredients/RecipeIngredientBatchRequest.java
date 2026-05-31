package com.yupi.springbootinit.model.dto.recipeingredients;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 批量添加菜谱食材请求
 */
@Data
public class RecipeIngredientBatchRequest implements Serializable {

    /**
     * 菜谱ID
     */
    private Long recipeId;

    /**
     * 食材列表
     */
    private List<RecipeIngredientAddRequest> ingredients;

    private static final long serialVersionUID = 1L;
}