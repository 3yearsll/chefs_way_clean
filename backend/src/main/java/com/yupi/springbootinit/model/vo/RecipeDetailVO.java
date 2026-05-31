 package com.yupi.springbootinit.model.vo;

import lombok.Data;
import org.springframework.beans.BeanUtils;

import java.util.Date;
import java.util.List;

/**
 * 菜谱详情视图对象（包含完整信息和步骤列表）
 */
@Data
public class RecipeDetailVO {
    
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
     * 标签列表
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
     * 步骤数量缓存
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
     * 菜谱步骤列表（按orderIndex排序）
     */
    private List<RecipeStepVO> steps;

    /**
     * 菜谱食材列表
     */
    private List<RecipeIngredientVO> ingredients;

    /**
     * 标准人份数
     */
    private Integer servings;

    /**
     * 总耗时（分钟）
     */
    private Integer totalTime;


}
