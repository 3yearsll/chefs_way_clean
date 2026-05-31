package com.yupi.springbootinit.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.Getter;

import java.math.BigDecimal;
import java.util.Date;

/**
 * 菜谱步骤
 * @TableName recipe_step
 */
@Data
@TableName(value ="recipe_step")
public class RecipeStep {
    /**
     * 主键
     * -- GETTER --
     *  主键

     */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 菜谱ID
     * -- GETTER --
     *  菜谱ID

     */
    private Long recipeId;

    /**
     * 步骤标题（≤50）
     * -- GETTER --
     *  步骤标题（≤50）

     */
    private String title;

    /**
     * 备注（≤500）
     * -- GETTER --
     *  备注（≤500）

     */
    private String note;

    /**
     * 顺序（0 起，连续）
     * -- GETTER --
     *  顺序（0 起，连续）

     */
    private Integer orderIndex;

    /**
     * 预计分钟数（0–999，可空）
     * -- GETTER --
     *  预计分钟数（0–999，可空）

     */
    private Integer estMinutes;
    // RecipeStep.java 添加字段
/**
 * 节点X坐标位置
 */
private BigDecimal positionX;

/**
 * 节点Y坐标位置  
 */
private BigDecimal positionY;

    /**
     * 是否可并行（可空）
     * -- GETTER --
     *  是否可并行（可空）

     */
    private Integer parallelizable;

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
     * 逻辑删除 0-否 1-是
     * -- GETTER --
     *  逻辑删除 0-否 1-是

     */
    @TableLogic
    private Integer isDelete;


}