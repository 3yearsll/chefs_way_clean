package com.yupi.springbootinit.model.dto.shoppinglist;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 创建购物清单请求
 */
@Data
public class ShoppingListAddRequest implements Serializable {

    /**
     * 食材ID
     */
    private Long ingredientId;

    /**
     * 食材数量
     */
    private BigDecimal quantity;

    /**
     * 计量单位：g-克，kg-千克
     */
    private String unit;

    /**
     * 备注信息
     */
    private String note;

    private static final long serialVersionUID = 1L;
}
