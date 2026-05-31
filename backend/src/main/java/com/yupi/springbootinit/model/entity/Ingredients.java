package com.yupi.springbootinit.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.util.Date;

/**
 * 食材基础信息
 * @TableName ingredients
 */
@Data
@TableName(value = "ingredients")
public class Ingredients {
    /**
     * 主键ID
     * -- GETTER --
     *  主键ID
     */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 食材名称（≤100字符）
     * -- GETTER --
     *  食材名称（≤100字符）
     */
    private String name;

    /**
     * 食材分类：main-主料，auxiliary-辅料，seasoning-调料，other-其他
     * @see com.yupi.springbootinit.constant.IngredientConstant
     * -- GETTER --
     *  食材分类：main-主料，auxiliary-辅料，seasoning-调料，other-其他
     */
    private String category;

    /**
     * 默认计量单位（如：g、ml、个、勺等）
     * -- GETTER --
     *  默认计量单位（如：g、ml、个、勺等）
     */
    private String defaultUnit;

    /**
     * 食材描述信息（可空）
     * -- GETTER --
     *  食材描述信息（可空）
     */
    private String description;

    /**
     * 营养信息（JSON格式，预留扩展）
     * -- GETTER --
     *  营养信息（JSON格式，预留扩展）
     */
    private String nutritionInfo;

    /**
     * 创建时间
     * -- GETTER --
     *  创建时间
     */
    private Date createTime;

    /**
     * 更新时间
     * -- GETTER --
     *  更新时间
     */
    private Date updateTime;

    /**
     * 逻辑删除标识：0-正常，1-已删除
     * -- GETTER --
     *  逻辑删除标识：0-正常，1-已删除
     */
    @TableLogic
    private Integer isDelete;
}