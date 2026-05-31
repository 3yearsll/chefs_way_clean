package com.yupi.springbootinit.model.dto.shoppinglist;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 批量更新购买状态请求
 */
@Data
public class ShoppingListBatchStatusRequest implements Serializable {

    /**
     * 购物清单项ID列表
     */
    private List<Long> ids;

    /**
     * 购买状态：0-未购买，1-已购买
     */
    private Integer isPurchased;

    private static final long serialVersionUID = 1L;
}
