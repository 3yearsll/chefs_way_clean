package com.yupi.springbootinit.model.dto.recipe;

import com.yupi.springbootinit.common.PageRequest;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

@Data
public class RecipeStepQueryRequest extends PageRequest implements Serializable {
    private Long id;
    private Long recipeId;
    private String title;
    private String note;

    private Integer minOrderIndex;
    private Integer maxOrderIndex;

    private Integer minEstMinutes;
    private Integer maxEstMinutes;
// RecipeStep.java 添加字段
    /**
     * 节点X坐标位置
     */
    private BigDecimal positionX;

    /**
     * 节点Y坐标位置
     */
    private BigDecimal positionY;
    private Boolean parallelizable;
}


