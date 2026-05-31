package com.yupi.springbootinit.model.vo;

import com.yupi.springbootinit.model.entity.ShoppingList;
import lombok.Data;
import org.springframework.beans.BeanUtils;

import java.math.BigDecimal;
import java.util.Date;

/**
 * 购物清单视图对象
 */
@Data
public class ShoppingListVO {

    /**
     * 购物清单ID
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
     * 食材名称
     */
    private String ingredientName;

    /**
     * 食材分类
     */
    private String ingredientCategory;

    /**
     * 食材数量
     */
    private BigDecimal quantity;

    /**
     * 计量单位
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

    /**
     * 食材描述信息
     */
    private String ingredientDescription;

    /**
     * 创建时间
     */
    private Date createTime;

    /**
     * 更新时间
     */
    private Date updateTime;

    /**
     * 封装类转对象
     */
    public static ShoppingList voToObj(ShoppingListVO shoppingListVO) {
        if (shoppingListVO == null) {
            return null;
        }
        ShoppingList shoppingList = new ShoppingList();
        BeanUtils.copyProperties(shoppingListVO, shoppingList);
        return shoppingList;
    }

    /**
     * 对象转封装类
     */
    public static ShoppingListVO objToVo(ShoppingList shoppingList) {
        if (shoppingList == null) {
            return null;
        }
        ShoppingListVO shoppingListVO = new ShoppingListVO();
        BeanUtils.copyProperties(shoppingList, shoppingListVO);
        return shoppingListVO;
    }
}
