package com.yupi.springbootinit.rag.migration;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yupi.springbootinit.model.entity.Recipe;
import com.yupi.springbootinit.model.entity.RecipeIngredients;
import com.yupi.springbootinit.model.entity.RecipeStep;
import com.yupi.springbootinit.rag.model.ChunkType;
import com.yupi.springbootinit.rag.model.RecipeVector;
import com.yupi.springbootinit.rag.service.RecipeRagService;
import com.yupi.springbootinit.service.RecipeIngredientsService;
import com.yupi.springbootinit.service.RecipeService;
import com.yupi.springbootinit.service.RecipeStepService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 菜谱数据迁移到 RAG 向量库
 * 使用 Profile=migrate 启动时执行
 * 
 * 启动命令: 
 * ./mvnw spring-boot:run -Dspring-boot.run.profiles=migrate -Dspring-boot.run.arguments="--migrate.limit=100"
 */
@Slf4j
@Component
@Profile("migrate")
@ConditionalOnProperty(name = "rag.enabled", havingValue = "true")
public class RecipeMigrationRunner implements CommandLineRunner {

    @Autowired
    private RecipeService recipeService;

    @Autowired
    private RecipeStepService recipeStepService;

    @Autowired
    private RecipeIngredientsService recipeIngredientsService;

    @Autowired
    private RecipeRagService recipeRagService;

    @Autowired
    private ObjectMapper objectMapper;

    @Value("${migrate.limit:100}")
    private int migrateLimit;

    @Value("${migrate.skip-existing:true}")
    private boolean skipExisting;

    @Override
    public void run(String... args) throws Exception {
        log.info("========== 开始菜谱 RAG 迁移 ==========");
        log.info("迁移限制: {}, 跳过已存在: {}", migrateLimit, skipExisting);

        // 1. 获取所有菜谱
        List<Recipe> recipes = recipeService.list();
        log.info("从 MySQL 读取到 {} 个菜谱", recipes.size());

        // 限制数量
        if (migrateLimit > 0 && recipes.size() > migrateLimit) {
            recipes = recipes.subList(0, migrateLimit);
            log.info("限制迁移数量为 {} 个", migrateLimit);
        }

        int success = 0;
        int skipped = 0;
        int failed = 0;

        for (Recipe recipe : recipes) {
            try {
                // 检查是否已存在
                if (skipExisting && recipeRagService.existsByRecipeId(recipe.getId())) {
                    log.debug("菜谱 {} ({}) 已存在，跳过", recipe.getId(), recipe.getName());
                    skipped++;
                    continue;
                }

                // 迁移单个菜谱
                migrateRecipe(recipe);
                success++;
                log.info("成功迁移菜谱: {} ({})", recipe.getId(), recipe.getName());
                
            } catch (Exception e) {
                failed++;
                log.error("迁移菜谱失败: {} ({}), 原因: {}", 
                        recipe.getId(), recipe.getName(), e.getMessage());
            }
        }

        log.info("========== 迁移完成 ==========");
        log.info("成功: {}, 跳过: {}, 失败: {}", success, skipped, failed);
        log.info("向量库总记录数: {}", recipeRagService.count());
    }

    /**
     * 迁移单个菜谱
     */
    private void migrateRecipe(Recipe recipe) {
        List<RecipeVector> vectors = new ArrayList<>();

        // 解析 tags
        List<String> tags = parseTags(recipe.getTags());

        // 1. Title chunk
        vectors.add(RecipeVector.builder()
                .recipeId(recipe.getId())
                .recipeName(recipe.getName())
                .chunkType(ChunkType.TITLE.getValue())
                .chunkText(recipe.getName())
                .category(recipe.getCategory())
                .tags(tags)
                .servings(recipe.getServings())
                .totalTimeMinutes(recipe.getTotalTime())
                .userId(recipe.getUserId())
                .build());

        // 2. Introduction chunk (if exists)
        if (recipe.getIntroduction() != null && !recipe.getIntroduction().isBlank()) {
            vectors.add(RecipeVector.builder()
                    .recipeId(recipe.getId())
                    .recipeName(recipe.getName())
                    .chunkType(ChunkType.INTRO.getValue())
                    .chunkText(recipe.getIntroduction())
                    .category(recipe.getCategory())
                    .tags(tags)
                    .servings(recipe.getServings())
                    .totalTimeMinutes(recipe.getTotalTime())
                    .userId(recipe.getUserId())
                    .build());
        }

        // 3. Ingredients chunk
        String ingredientsText = buildIngredientsText(recipe.getId());
        if (!ingredientsText.isBlank()) {
            vectors.add(RecipeVector.builder()
                    .recipeId(recipe.getId())
                    .recipeName(recipe.getName())
                    .chunkType(ChunkType.INGREDIENTS.getValue())
                    .chunkText(ingredientsText)
                    .category(recipe.getCategory())
                    .tags(tags)
                    .servings(recipe.getServings())
                    .totalTimeMinutes(recipe.getTotalTime())
                    .userId(recipe.getUserId())
                    .build());
        }

        // 4. Step chunks
        List<RecipeStep> steps = recipeStepService.lambdaQuery()
                .eq(RecipeStep::getRecipeId, recipe.getId())
                .orderByAsc(RecipeStep::getOrderIndex)
                .list();

        for (RecipeStep step : steps) {
            String stepText = buildStepText(step);
            vectors.add(RecipeVector.builder()
                    .recipeId(recipe.getId())
                    .recipeName(recipe.getName())
                    .chunkType(ChunkType.STEP.getValue())
                    .stepOrderIndex(step.getOrderIndex())
                    .chunkText(stepText)
                    .category(recipe.getCategory())
                    .tags(tags)
                    .servings(recipe.getServings())
                    .totalTimeMinutes(recipe.getTotalTime())
                    .userId(recipe.getUserId())
                    .build());
        }

        // 5. Full recipe chunk (for broad search)
        String fullText = buildFullRecipeText(recipe, ingredientsText, steps);
        vectors.add(RecipeVector.builder()
                .recipeId(recipe.getId())
                .recipeName(recipe.getName())
                .chunkType(ChunkType.FULL.getValue())
                .chunkText(fullText)
                .category(recipe.getCategory())
                .tags(tags)
                .servings(recipe.getServings())
                .totalTimeMinutes(recipe.getTotalTime())
                .userId(recipe.getUserId())
                .build());

        // 先删除旧记录，再批量插入
        recipeRagService.deleteByRecipeId(recipe.getId());
        recipeRagService.bulkUpsert(vectors);
    }

    /**
     * 解析 tags JSON 字符串
     */
    private List<String> parseTags(String tagsJson) {
        if (tagsJson == null || tagsJson.isBlank()) {
            return new ArrayList<>();
        }
        try {
            return objectMapper.readValue(tagsJson, new TypeReference<List<String>>() {});
        } catch (Exception e) {
            log.warn("解析 tags 失败: {}", tagsJson);
            return new ArrayList<>();
        }
    }

    /**
     * 构建食材文本
     */
    private String buildIngredientsText(Long recipeId) {
        List<RecipeIngredients> ingredients = recipeIngredientsService.lambdaQuery()
                .eq(RecipeIngredients::getRecipeId, recipeId)
                .list();

        if (ingredients.isEmpty()) {
            return "";
        }

        StringBuilder sb = new StringBuilder("食材：");
        for (RecipeIngredients ing : ingredients) {
            sb.append(ing.getIngredientId()) // TODO: 关联查询食材名称
               .append(" ")
               .append(ing.getQuantity())
               .append(ing.getUnit());
            if (ing.getNote() != null && !ing.getNote().isBlank()) {
                sb.append("(").append(ing.getNote()).append(")");
            }
            sb.append(", ");
        }
        return sb.toString();
    }

    /**
     * 构建步骤文本
     */
    private String buildStepText(RecipeStep step) {
        StringBuilder sb = new StringBuilder();
        sb.append("步骤").append(step.getOrderIndex() + 1).append(": ");
        sb.append(step.getTitle());
        if (step.getNote() != null && !step.getNote().isBlank()) {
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
    private String buildFullRecipeText(Recipe recipe, String ingredientsText, List<RecipeStep> steps) {
        StringBuilder sb = new StringBuilder();
        
        // 名称
        sb.append("【").append(recipe.getName()).append("】\n");
        
        // 分类和标签
        if (recipe.getCategory() != null) {
            sb.append("分类: ").append(recipe.getCategory()).append("\n");
        }
        
        // 简介
        if (recipe.getIntroduction() != null && !recipe.getIntroduction().isBlank()) {
            sb.append("简介: ").append(recipe.getIntroduction()).append("\n");
        }
        
        // 人份和时间
        if (recipe.getServings() != null) {
            sb.append("份量: ").append(recipe.getServings()).append("人份\n");
        }
        if (recipe.getTotalTime() != null) {
            sb.append("总耗时: ").append(recipe.getTotalTime()).append("分钟\n");
        }
        
        // 食材
        if (!ingredientsText.isBlank()) {
            sb.append("\n").append(ingredientsText).append("\n");
        }
        
        // 步骤
        sb.append("\n做法：\n");
        for (RecipeStep step : steps) {
            sb.append(buildStepText(step)).append("\n");
        }
        
        return sb.toString();
    }
}
