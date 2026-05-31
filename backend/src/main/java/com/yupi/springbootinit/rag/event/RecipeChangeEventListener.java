package com.yupi.springbootinit.rag.event;

import com.yupi.springbootinit.model.entity.Recipe;
import com.yupi.springbootinit.model.entity.RecipeIngredients;
import com.yupi.springbootinit.model.entity.RecipeStep;
import com.yupi.springbootinit.rag.model.ChunkType;
import com.yupi.springbootinit.rag.model.RecipeVector;
import com.yupi.springbootinit.rag.service.RecipeRagService;
import com.yupi.springbootinit.service.RecipeIngredientsService;
import com.yupi.springbootinit.service.RecipeStepService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 菜谱变更事件监听器
 * 监听菜谱的创建、更新、删除事件，自动同步到 RAG 向量库
 */
@Component
@Slf4j
@ConditionalOnProperty(name = "rag.enabled", havingValue = "true")
public class RecipeChangeEventListener {

    @Autowired
    private RecipeRagService recipeRagService;

    @Autowired
    private RecipeStepService recipeStepService;

    @Autowired
    private RecipeIngredientsService recipeIngredientsService;

    /**
     * 异步处理菜谱变更事件
     */
    @Async
    @EventListener
    public void handleRecipeChangeEvent(RecipeChangeEvent event) {
        Long recipeId = event.getRecipeId();
        RecipeChangeEvent.ChangeType changeType = event.getChangeType();

        log.info("收到菜谱变更事件 - recipeId: {}, type: {}", recipeId, changeType);

        try {
            switch (changeType) {
                case CREATED:
                case UPDATED:
                    syncRecipeToVectorDb(event.getRecipe());
                    break;
                case DELETED:
                    deleteRecipeFromVectorDb(recipeId);
                    break;
            }
        } catch (Exception e) {
            log.error("处理菜谱变更事件失败 - recipeId: {}, type: {}, error: {}", 
                    recipeId, changeType, e.getMessage(), e);
        }
    }

    /**
     * 同步菜谱到向量库
     */
    private void syncRecipeToVectorDb(Recipe recipe) {
        if (recipe == null) {
            log.warn("菜谱为空，跳过同步");
            return;
        }

        Long recipeId = recipe.getId();
        log.info("开始同步菜谱到向量库 - recipeId: {}, name: {}", recipeId, recipe.getName());

        try {
            // 1. 先删除旧的向量数据
            recipeRagService.deleteByRecipeId(recipeId);

            // 2. 获取菜谱步骤
            List<RecipeStep> steps = recipeStepService.lambdaQuery()
                    .eq(RecipeStep::getRecipeId, recipeId)
                    .orderByAsc(RecipeStep::getOrderIndex)
                    .list();

            // 3. 获取菜谱食材
            List<RecipeIngredients> ingredients = recipeIngredientsService.lambdaQuery()
                    .eq(RecipeIngredients::getRecipeId, recipeId)
                    .list();

            // 4. 构建向量记录
            List<RecipeVector> vectors = buildRecipeVectors(recipe, steps, ingredients);

            // 5. 批量插入向量库
            if (!vectors.isEmpty()) {
                recipeRagService.bulkUpsert(vectors);
                log.info("菜谱同步完成 - recipeId: {}, 向量数: {}", recipeId, vectors.size());
            }

        } catch (Exception e) {
            log.error("同步菜谱到向量库失败 - recipeId: {}, error: {}", recipeId, e.getMessage(), e);
            throw e;
        }
    }

    /**
     * 从向量库删除菜谱
     */
    private void deleteRecipeFromVectorDb(Long recipeId) {
        log.info("开始从向量库删除菜谱 - recipeId: {}", recipeId);
        recipeRagService.deleteByRecipeId(recipeId);
        log.info("菜谱删除完成 - recipeId: {}", recipeId);
    }

    /**
     * 构建菜谱向量记录列表
     */
    private List<RecipeVector> buildRecipeVectors(Recipe recipe, List<RecipeStep> steps, 
                                                   List<RecipeIngredients> ingredients) {
        List<RecipeVector> vectors = new ArrayList<>();
        Long recipeId = recipe.getId();
        String recipeName = recipe.getName();
        String category = recipe.getCategory();
        String tagsJson = recipe.getTags();
        List<String> tags = parseJsonArray(tagsJson);
        Integer servings = recipe.getServings();
        Integer totalTime = recipe.getTotalTime();
        Long userId = recipe.getUserId();

        // 1. 标题向量
        RecipeVector titleVector = new RecipeVector();
        titleVector.setRecipeId(recipeId);
        titleVector.setRecipeName(recipeName);
        titleVector.setChunkType(ChunkType.TITLE.name().toLowerCase());
        titleVector.setChunkText(recipeName);
        titleVector.setCategory(category);
        titleVector.setTags(tags);
        titleVector.setServings(servings);
        titleVector.setTotalTimeMinutes(totalTime);
        titleVector.setUserId(userId);
        vectors.add(titleVector);

        // 2. 食材向量
        if (ingredients != null && !ingredients.isEmpty()) {
            String ingredientsText = buildIngredientsText(ingredients);
            RecipeVector ingredientsVector = new RecipeVector();
            ingredientsVector.setRecipeId(recipeId);
            ingredientsVector.setRecipeName(recipeName);
            ingredientsVector.setChunkType(ChunkType.INGREDIENTS.name().toLowerCase());
            ingredientsVector.setChunkText(ingredientsText);
            ingredientsVector.setCategory(category);
            ingredientsVector.setTags(tags);
            ingredientsVector.setServings(servings);
            ingredientsVector.setTotalTimeMinutes(totalTime);
            ingredientsVector.setUserId(userId);
            vectors.add(ingredientsVector);
        }

        // 3. 步骤向量（每个步骤一个向量）
        if (steps != null && !steps.isEmpty()) {
            for (RecipeStep step : steps) {
                String stepText = buildStepText(step);
                RecipeVector stepVector = new RecipeVector();
                stepVector.setRecipeId(recipeId);
                stepVector.setRecipeName(recipeName);
                stepVector.setChunkType(ChunkType.STEP.name().toLowerCase());
                stepVector.setStepOrderIndex(step.getOrderIndex());
                stepVector.setChunkText(stepText);
                stepVector.setCategory(category);
                stepVector.setTags(tags);
                stepVector.setServings(servings);
                stepVector.setTotalTimeMinutes(totalTime);
                stepVector.setUserId(userId);
                vectors.add(stepVector);
            }
        }

        // 4. 完整菜谱向量
        String fullText = buildFullRecipeText(recipe, steps, ingredients);
        RecipeVector fullVector = new RecipeVector();
        fullVector.setRecipeId(recipeId);
        fullVector.setRecipeName(recipeName);
        fullVector.setChunkType(ChunkType.FULL.name().toLowerCase());
        fullVector.setChunkText(fullText);
        fullVector.setCategory(category);
        fullVector.setTags(tags);
        fullVector.setServings(servings);
        fullVector.setTotalTimeMinutes(totalTime);
        fullVector.setUserId(userId);
        vectors.add(fullVector);

        return vectors;
    }

    /**
     * 构建食材文本
     */
    private String buildIngredientsText(List<RecipeIngredients> ingredients) {
        return ingredients.stream()
                .map(ing -> String.format("%s %s%s", 
                        ing.getIngredientId(), // TODO: 获取食材名称
                        ing.getQuantity(),
                        ing.getUnit() != null ? ing.getUnit() : ""))
                .collect(Collectors.joining(", "));
    }

    /**
     * 构建步骤文本
     */
    private String buildStepText(RecipeStep step) {
        StringBuilder sb = new StringBuilder();
        sb.append("步骤").append(step.getOrderIndex() + 1).append(": ");
        sb.append(step.getTitle());
        if (step.getNote() != null && !step.getNote().isEmpty()) {
            sb.append(" - ").append(step.getNote());
        }
        if (step.getEstMinutes() != null && step.getEstMinutes() > 0) {
            sb.append(" (约").append(step.getEstMinutes()).append("分钟)");
        }
        return sb.toString();
    }

    /**
     * 构建完整菜谱文本
     */
    private String buildFullRecipeText(Recipe recipe, List<RecipeStep> steps, 
                                        List<RecipeIngredients> ingredients) {
        StringBuilder sb = new StringBuilder();
        sb.append("【").append(recipe.getName()).append("】\n");
        sb.append("分类: ").append(recipe.getCategory()).append("\n");
        if (recipe.getServings() != null) {
            sb.append("份量: ").append(recipe.getServings()).append("人份\n");
        }
        if (recipe.getTotalTime() != null) {
            sb.append("总耗时: ").append(recipe.getTotalTime()).append("分钟\n");
        }
        if (recipe.getIntroduction() != null && !recipe.getIntroduction().isEmpty()) {
            sb.append("简介: ").append(recipe.getIntroduction()).append("\n");
        }

        if (ingredients != null && !ingredients.isEmpty()) {
            sb.append("\n食材：").append(buildIngredientsText(ingredients)).append("\n");
        }

        if (steps != null && !steps.isEmpty()) {
            sb.append("\n做法：\n");
            for (RecipeStep step : steps) {
                sb.append(buildStepText(step)).append("\n");
            }
        }

        return sb.toString();
    }

    /**
     * 解析 JSON 数组
     */
    private List<String> parseJsonArray(String json) {
        if (json == null || json.isEmpty()) {
            return List.of();
        }
        try {
            return cn.hutool.json.JSONUtil.toList(json, String.class);
        } catch (Exception e) {
            return List.of();
        }
    }
}
