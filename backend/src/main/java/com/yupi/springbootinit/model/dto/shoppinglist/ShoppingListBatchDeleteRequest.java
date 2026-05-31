package com.yupi.springbootinit.model.dto.shoppinglist;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 批量删除购物清单请求
 */
@Data
public class ShoppingListBatchDeleteRequest implements Serializable {

    /**
     * 购物清单项ID列表
     */
    private List<Long> ids;

    private static final long serialVersionUID = 1L;
}
