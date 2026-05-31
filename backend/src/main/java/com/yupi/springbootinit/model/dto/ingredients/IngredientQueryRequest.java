package com.yupi.springbootinit.model.dto.ingredients;

import com.yupi.springbootinit.common.PageRequest;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;

/**
 * 查询食材请求
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class IngredientQueryRequest extends PageRequest implements Serializable {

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
     * 搜索词
     */
    private String searchText;

    private static final long serialVersionUID = 1L;
}