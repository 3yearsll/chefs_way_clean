package com.yupi.springbootinit.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.util.Date;

/**
 * 菜谱食材关联
 * @TableName recipe_ingredients
 */
@Data
@TableName(value = "recipe_ingredients")
public class RecipeIngredients {
    /**
     * 主键ID
     * -- GETTER --
     *  主键ID
     */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 菜谱ID，关联recipe表
     * -- GETTER --
     *  菜谱ID，关联recipe表
     */
    private Long recipeId;

    /**
     * 食材ID，关联ingredients表
     * -- GETTER --
     *  食材ID，关联ingredients表
     */
    private Long ingredientId;

    /**
     * 食材用量（支持小数，如：100.5）
     * -- GETTER --
     *  食材用量（支持小数，如：100.5）
     */
    private BigDecimal quantity;

    /**
     * 计量单位（如：g、ml、个、勺等）
     * -- GETTER --
     *  计量单位（如：g、ml、个、勺等）
     */
    private String unit;

    /**
     * 在此菜谱中的食材分类：main-主料，auxiliary-辅料，seasoning-调料
     * @see com.yupi.springbootinit.constant.IngredientConstant
     * -- GETTER --
     *  在此菜谱中的食材分类：main-主料，auxiliary-辅料，seasoning-调料
     */
    private String category;

    /**
     * 显示排序序号，同分类内按此字段排序
     * -- GETTER --
     *  显示排序序号，同分类内按此字段排序
     */
    private Integer sortOrder;

    /**
     * 食材备注信息（如：切丝、切块等处理方式）
     * -- GETTER --
     *  食材备注信息（如：切丝、切块等处理方式）
     */
    private String note;

    /**
     * 是否为可选食材：0-必需，1-可选
     * -- GETTER --
     *  是否为可选食材：0-必需，1-可选
     */
    private Integer isOptional;

    /**
     * 创建时间
     * -- GETTER --
     *  创建时间
     */
    private Date createTime;

    /**
     * 更新时间
     * -- GETTER --
     *  更新时间
     */
    private Date updateTime;

    /**
     * 逻辑删除标识：0-正常，1-已删除
     * -- GETTER --
     *  逻辑删除标识：0-正常，1-已删除
     */
    @TableLogic
    private Integer isDelete;
}