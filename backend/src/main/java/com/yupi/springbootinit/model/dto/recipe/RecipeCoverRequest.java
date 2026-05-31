package com.yupi.springbootinit.model.dto.recipe;

import lombok.Data;
import org.springframework.stereotype.Component;

@Data
public class RecipeCoverRequest {

    /**
     * 菜谱id
     */
    private Long recipeId;

    /**
     * 是否为创建菜谱时上传封面
     * true: 创建场景，只需要登录验证
     * false: 更新场景，需要完整的权限验证
     */
    private Boolean isCreating = false;

}
