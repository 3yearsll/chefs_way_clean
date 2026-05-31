package com.yupi.springbootinit.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 购物清单
 * @TableName shopping_list
 */
@Data
@TableName(value = "shopping_list")
public class ShoppingList implements Serializable {
    
    /**
     * 主键ID
     */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 用户ID，关联user表
     */
    private Long userId;

    /**
     * 食材ID，关联ingredients表
     */
    private Long ingredientId;

    /**
     * 食材数量（支持小数，如：0.5kg）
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
     * 备注信息（如：超市、品牌偏好等）
     */
    private String note;

    /**
     * 创建时间
     */
    private Date createTime;

    /**
     * 更新时间
     */
    private Date updateTime;

    /**
     * 逻辑删除标识：0-正常，1-已删除
     */
    @TableLogic
    private Integer isDelete;

    private static final long serialVersionUID = 1L;
}
