package com.yupi.springbootinit.model.dto.shoppinglist;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 更新购物清单请求
 */
@Data
public class ShoppingListUpdateRequest implements Serializable {

    /**
     * id
     */
    private Long id;

    /**
     * 食材数量
     */
    private BigDecimal quantity;

    /**
     * 计量单位：g-克，kg-千克
     */
    private String unit;

    /**
     * 购买状态：0-未购买，1-已购买
     */
    private Integer isPurchased;

    /**
     * 备注信息
     */
    private String note;

    private static final long serialVersionUID = 1L;
}
