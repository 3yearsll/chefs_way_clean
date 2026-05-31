package com.yupi.springbootinit.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.util.Date;

/**
 * 菜谱
 * @TableName recipe
 */
@Data
@TableName(value ="recipe")
public class Recipe {
    /**
     * 主键
     */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 所属用户ID
     */
    private Long userId;

    /**
     * 菜谱名称（≤50）
     */
    private String name;

    /**
     * 分类（可空，≤20）
     */
    private String category;

    /**
     * 标签 json数组
     */
    private String tags;

    /**
     * 简介
     */
    private String introduction;
    /**
     * 封面对象键（COS key）
     */
    private String coverKey;

    /**
     * 封面状态
     */
    private Object coverStatus;

    /**
     * 步骤数量缓存（可选）
     */
    private Integer stepCount;

    /**
     * 标准人份数（默认2人份）
     * -- GETTER --
     *  标准人份数（默认2人份）
     */
    private Integer servings;

    /**
     * 总耗时（分钟）：包含准备和烹饪的总时间
     * -- GETTER --
     *  总耗时（分钟）：包含准备和烹饪的总时间
     */
    private Integer totalTime;

    /**
     * 创建时间
     */
    private Date createTime;

    /**
     * 更新时间
     */
    private Date updateTime;

    /**
     * 逻辑删除 0-否 1-是
     */
    @TableLogic
    private Integer isDelete;


}