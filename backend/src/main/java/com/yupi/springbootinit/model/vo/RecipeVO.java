package com.yupi.springbootinit.model.vo;

import cn.hutool.json.JSONUtil;
import com.yupi.springbootinit.model.entity.Recipe;
import lombok.Data;
import org.springframework.beans.BeanUtils;

import java.util.Date;
import java.util.List;
import java.util.Map;

@Data
public class RecipeVO {
    private Long id;


    /**
     * 菜谱名称（≤50）
     */
    private String name;

    /**
     * 分类（可空，≤20）
     */
    private String category;

    /**
     * 标签 json数组
     */
    private List<String> tags;

    /**
     * 简介
     */
    private String introduction;
    /**
     * 封面对象键（COS key）
     */
    private String coverKey;



    /**
     * 步骤数量缓存（可选）
     */
    private Integer stepCount;

    /**
     * 创建时间
     */
    private Date createTime;

    /**
     * 更新时间
     */
    private Date updateTime;

    /**
     * 标准人份数
     */
    private Integer servings;

    /**
     * 总耗时（分钟）
     */
    private Integer totalTime;

    /**
     * 菜谱食材详情列表
     */
    private List<RecipeIngredientDetailVO> ingredients;

    /**
     * 按分类分组的食材（key: 分类, value: 该分类下的食材列表）
     */
    private Map<String, List<RecipeIngredientDetailVO>> ingredientsByCategory;

    /**
     * 食材统计信息
     */
    private IngredientSummary ingredientSummary;

    /**
     * 食材统计信息内部类
     */
    @Data
    public static class IngredientSummary {
        /**
         * 总食材数量
         */
        private Integer totalCount;

        /**
         * 主料数量
         */
        private Integer mainCount;

        /**
         * 辅料数量
         */
        private Integer auxiliaryCount;

        /**
         * 调料数量
         */
        private Integer seasoningCount;
    }

    /**
     * 封装类转对象
     */
    public static Recipe voToObj(RecipeVO recipeVO) {
        if (recipeVO == null) {
            return null;
        }
        Recipe recipe = new Recipe();
        BeanUtils.copyProperties(recipeVO, recipe);
        // 类型不同，需要转换
        recipe.setTags(JSONUtil.toJsonStr(recipeVO.getTags()));
        return recipe;
    }

    /**
     * 对象转封装类
     */
    public static RecipeVO objToVo(Recipe recipe) {
        if (recipe == null) {
            return null;
        }
        RecipeVO recipeVO = new RecipeVO();
        BeanUtils.copyProperties(recipe, recipeVO);
        // 类型不同，需要转换
        recipeVO.setTags(JSONUtil.toList(recipe.getTags(), String.class));
        return recipeVO;
    }
}
