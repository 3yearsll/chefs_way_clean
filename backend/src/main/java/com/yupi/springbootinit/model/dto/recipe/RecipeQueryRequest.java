package com.yupi.springbootinit.model.dto.recipe;

import com.yupi.springbootinit.common.PageRequest;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.util.List;

@EqualsAndHashCode(callSuper = true)
@Data
public class RecipeQueryRequest  extends PageRequest implements Serializable {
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



    /**
     * 搜索栏 搜索 菜谱名,分类,标签等
     */
    private String searchText;

    /**
     * 用户id
     */
    private Long userId;

}
