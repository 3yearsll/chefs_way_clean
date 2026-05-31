package com.yupi.springbootinit.model.dto.recipeingredients;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 添加菜谱食材请求
 */
@Data
public class RecipeIngredientAddRequest implements Serializable {

    /**
     * 菜谱ID
     */
    private Long recipeId;

    /**
     * 食材ID
     */
    private Long ingredientId;

    /**
     * 用量
     */
    private BigDecimal quantity;

    /**
     * 单位
     */
    private String unit;

    /**
     * 食材分类
     */
    private String category;

    private static final long serialVersionUID = 1L;
}