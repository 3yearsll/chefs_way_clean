package com.yupi.springbootinit.model.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.util.Date;

/**
 * 菜谱食材详情视图对象（包含完整的食材和关联信息）
 */
@Data
public class RecipeIngredientDetailVO {

    /**
     * 关联记录ID
     */
    private Long id;

    /**
     * 菜谱ID
     */
    private Long recipeId;

    /**
     * 食材ID
     */
    private Long ingredientId;

    /**
     * 食材名称
     */
    private String ingredientName;

    /**
     * 食材基础分类（main-主料，auxiliary-辅料，seasoning-调料，other-其他）
     */
    private String ingredientCategory;

    /**
     * 食材默认单位
     */
    private String ingredientDefaultUnit;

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
     * 备注信息（如：切丝、切块等处理方式）
     */
    private String note;

    /**
     * 是否为可选食材（0-必需，1-可选）
     */
    private Boolean isOptional;

    /**
     * 创建时间
     */
    private Date createTime;

    /**
     * 更新时间
     */
    private Date updateTime;
}