package com.yupi.springbootinit.model.vo;

import lombok.Data;

/**
 * 购物清单统计信息视图对象
 */
@Data
public class ShoppingListStatisticsVO {

    /**
     * 总商品数量
     */
    private Long totalItems;

    /**
     * 未购买商品数量
     */
    private Long unpurchasedItems;

    /**
     * 已购买商品数量
     */
    private Long purchasedItems;

    /**
     * 购买完成率（百分比）
     */
    private Double completionRate;

    /**
     * 主料数量
     */
    private Long mainIngredientCount;

    /**
     * 辅料数量
     */
    private Long auxiliaryIngredientCount;

    /**
     * 调料数量
     */
    private Long seasoningIngredientCount;
}
