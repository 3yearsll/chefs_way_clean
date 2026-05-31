package com.yupi.springbootinit.rag.event;

import com.yupi.springbootinit.model.entity.Recipe;
import lombok.Getter;
import org.springframework.context.ApplicationEvent;

/**
 * 菜谱变更事件
 * 用于触发 RAG 向量库同步
 */
@Getter
public class RecipeChangeEvent extends ApplicationEvent {

    /**
     * 事件类型
     */
    public enum ChangeType {
        CREATED,    // 新建
        UPDATED,    // 更新
        DELETED     // 删除
    }

    private final Long recipeId;
    private final Recipe recipe;
    private final ChangeType changeType;

    /**
     * 创建菜谱变更事件
     * @param source 事件源
     * @param recipeId 菜谱ID
     * @param recipe 菜谱实体（删除时可为null）
     * @param changeType 变更类型
     */
    public RecipeChangeEvent(Object source, Long recipeId, Recipe recipe, ChangeType changeType) {
        super(source);
        this.recipeId = recipeId;
        this.recipe = recipe;
        this.changeType = changeType;
    }

    /**
     * 创建新建事件
     */
    public static RecipeChangeEvent created(Object source, Recipe recipe) {
        return new RecipeChangeEvent(source, recipe.getId(), recipe, ChangeType.CREATED);
    }

    /**
     * 创建更新事件
     */
    public static RecipeChangeEvent updated(Object source, Recipe recipe) {
        return new RecipeChangeEvent(source, recipe.getId(), recipe, ChangeType.UPDATED);
    }

    /**
     * 创建删除事件
     */
    public static RecipeChangeEvent deleted(Object source, Long recipeId) {
        return new RecipeChangeEvent(source, recipeId, null, ChangeType.DELETED);
    }
}
