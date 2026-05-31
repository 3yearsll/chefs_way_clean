package com.yupi.springbootinit.model.dto.recipe;

import com.yupi.springbootinit.model.entity.RecipeStep;
import lombok.Data;

import java.io.Serializable;
import java.util.Date;
import java.util.List;
@Data
public class RecipeAddRequest implements Serializable {

    /**
     * 菜谱名称（≤50）
     */
    private String name;

    /**
     * 分类（可空，≤20）
     */
    private String category;

    /**
     * 标签列表
     */
    private List<String> tags;

    /**
     * 简介
     */
    private String introduction;

    /**
     * 封面对象键（COS key）
     */
    private String coverKey;







}
