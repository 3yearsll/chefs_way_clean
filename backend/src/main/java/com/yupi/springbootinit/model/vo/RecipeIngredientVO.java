package com.yupi.springbootinit.model.vo;

import com.yupi.springbootinit.model.entity.RecipeIngredients;
import lombok.Data;
import org.springframework.beans.BeanUtils;

import java.math.BigDecimal;

/**
 * 菜谱食材视图对象
 */
@Data
public class RecipeIngredientVO {

    /**
     * 食材ID
     */
    private Long ingredientId;

    /**
     * 食材名称
     */
    private String ingredientName;

    /**
     * 食材分类（main-主料，auxiliary-辅料，seasoning-调料）
     */
    private String ingredientCategory;

    /**
     * 用量
     */
    private BigDecimal quantity;

    /**
     * 计量单位
     */
    private String unit;

    /**
     * 在此菜谱中的分类（main-主料，auxiliary-辅料，seasoning-调料）
     */
    private String category;

    /**
     * 排序
     */
    private Integer sortOrder;

    /**
     * 对象转换
     */
    public static RecipeIngredientVO objToVo(RecipeIngredients recipeIngredients) {
        if (recipeIngredients == null) {
            return null;
        }
        RecipeIngredientVO recipeIngredientVO = new RecipeIngredientVO();
        BeanUtils.copyProperties(recipeIngredients, recipeIngredientVO);
        recipeIngredientVO.setIngredientId(recipeIngredients.getIngredientId());
        return recipeIngredientVO;
    }

    /**
     * VO转对象
     */
    public static RecipeIngredients voToObj(RecipeIngredientVO recipeIngredientVO) {
        if (recipeIngredientVO == null) {
            return null;
        }
        RecipeIngredients recipeIngredients = new RecipeIngredients();
        BeanUtils.copyProperties(recipeIngredientVO, recipeIngredients);
        recipeIngredients.setIngredientId(recipeIngredientVO.getIngredientId());
        return recipeIngredients;
    }
}