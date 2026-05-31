package com.yupi.springbootinit.model.dto.recipe;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

@Data
public class RecipeStepAddRequest implements Serializable {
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



 }
