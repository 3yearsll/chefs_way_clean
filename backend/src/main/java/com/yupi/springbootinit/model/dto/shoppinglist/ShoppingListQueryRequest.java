package com.yupi.springbootinit.model.dto.shoppinglist;

import com.yupi.springbootinit.common.PageRequest;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;

/**
 * 查询购物清单请求
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class ShoppingListQueryRequest extends PageRequest implements Serializable {

    /**
     * id
     */
    private Long id;

    /**
     * 用户ID
     */
    private Long userId;

    /**
     * 食材ID
     */
    private Long ingredientId;

    /**
     * 购买状态：0-未购买，1-已购买
     */
    private Integer isPurchased;

    /**
     * 食材名称（模糊搜索）
     */
    private String ingredientName;

    /**
     * 食材分类
     */
    private String ingredientCategory;

    private static final long serialVersionUID = 1L;
}
