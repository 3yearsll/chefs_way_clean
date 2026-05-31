package com.yupi.springbootinit.model.dto.shoppinglist;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 从菜谱批量添加到购物清单请求
 */
@Data
public class ShoppingListBatchAddRequest implements Serializable {

    /**
     * 菜谱ID
     */
    private Long recipeId;

    /**
     * 人份数倍数（默认1.0，即按原菜谱人份数）
     */
    private BigDecimal servingsMultiplier;

    private static final long serialVersionUID = 1L;
}
