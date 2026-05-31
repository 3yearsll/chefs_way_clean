package com.yupi.springbootinit.model.dto.ingredients;

import lombok.Data;

import java.io.Serializable;

/**
 * 更新食材请求
 */
@Data
public class IngredientUpdateRequest implements Serializable {

    /**
     * id
     */
    private Long id;

    /**
     * 食材名称
     */
    private String name;

    /**
     * 食材分类
     */
    private String category;

    /**
     * 默认单位
     */
    private String defaultUnit;

    private static final long serialVersionUID = 1L;
}