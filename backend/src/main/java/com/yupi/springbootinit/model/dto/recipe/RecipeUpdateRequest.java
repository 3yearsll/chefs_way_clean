package com.yupi.springbootinit.model.dto.recipe;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

@Data
public class RecipeUpdateRequest implements Serializable {
    private Long id;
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
    private List<String> tags;

    /**
     * 简介
     */
    private String introduction;


}
