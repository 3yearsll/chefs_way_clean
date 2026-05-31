package com.yupi.springbootinit.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.util.Date;

/**
 * 菜谱标签
 * @TableName recipe_tag
 */
@Data
@TableName(value ="recipe_tag")
public class RecipeTag {
    /**
     * 主键
     */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 菜谱ID
     */
    private Long recipeId;

    /**
     * 标签（≤20）
     */
    private String tag;

    /**
     * 创建时间
     */
    private Date createTime;

    /**
     * 主键
     */

}