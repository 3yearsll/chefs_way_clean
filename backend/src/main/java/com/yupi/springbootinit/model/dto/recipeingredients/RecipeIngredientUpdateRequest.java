package com.yupi.springbootinit.model.dto.recipeingredients;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 更新菜谱食材请求
 */
@Data
public class RecipeIngredientUpdateRequest implements Serializable {

    /**
     * id
     */
    private Long id;

//    /**
//     * ingredientId
//     */
//    private Long ingredientId;
//
//    /**
//     * recipeId
//     */
//    private Long recipeId;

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

    /**
     * 备注信息
     */
    private String note;

    /**
     * 是否为可选食材
     */
    private Boolean isOptional;

    /**
     * 显示排序序号
     */
    private Integer sortOrder;

    private static final long serialVersionUID = 1L;
}