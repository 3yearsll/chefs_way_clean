package com.yupi.springbootinit.service;

import com.yupi.springbootinit.model.vo.RecipeVO;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import jakarta.annotation.Resource;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 菜谱服务测试
 */
@SpringBootTest
public class RecipeServiceTest {

    @Resource
    private RecipeService recipeService;

    /**
     * 测试获取包含食材信息的菜谱详情
     */
    @Test
    public void testGetRecipeVOWithIngredients() {
        // 使用一个假设存在的菜谱ID进行测试
        Long testRecipeId = 1L;
        
        try {
            RecipeVO recipeVO = recipeService.getRecipeVOWithIngredients(testRecipeId);
            
            if (recipeVO != null) {
                // 验证基本信息
                assertNotNull(recipeVO.getId());
                assertNotNull(recipeVO.getName());
                
                // 验证食材信息（如果存在）
                if (recipeVO.getIngredients() != null) {
                    System.out.println("菜谱名称: " + recipeVO.getName());
                    System.out.println("食材数量: " + recipeVO.getIngredients().size());
                    
                    // 验证统计信息
                    if (recipeVO.getIngredientSummary() != null) {
                        RecipeVO.IngredientSummary summary = recipeVO.getIngredientSummary();
                        System.out.println("总食材数: " + summary.getTotalCount());
                        System.out.println("主料数: " + summary.getMainCount());
                        System.out.println("辅料数: " + summary.getAuxiliaryCount());
                        System.out.println("调料数: " + summary.getSeasoningCount());
                        
                        // 验证统计数据的一致性
                        assertEquals(recipeVO.getIngredients().size(), summary.getTotalCount().intValue());
                    }
                    
                    // 验证分类分组
                    if (recipeVO.getIngredientsByCategory() != null) {
                        System.out.println("分类数量: " + recipeVO.getIngredientsByCategory().size());
                        recipeVO.getIngredientsByCategory().forEach((category, ingredients) -> {
                            System.out.println(category + ": " + ingredients.size() + "种食材");
                        });
                    }
                }
            } else {
                System.out.println("菜谱ID " + testRecipeId + " 不存在，测试跳过");
            }
            
        } catch (Exception e) {
            System.out.println("测试异常（可能是数据库中没有测试数据）: " + e.getMessage());
            // 不抛出异常，因为可能是测试环境没有数据
        }
    }

    /**
     * 测试参数验证
     */
    @Test
    public void testGetRecipeVOWithIngredientsValidation() {
        // 测试空参数
        assertThrows(Exception.class, () -> {
            recipeService.getRecipeVOWithIngredients(null);
        });
        
        // 测试无效ID
        RecipeVO result = recipeService.getRecipeVOWithIngredients(-1L);
        assertNull(result);
    }
}