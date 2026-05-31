package com.yupi.springbootinit.service;

import com.yupi.springbootinit.model.dto.ai.RecipeStepOptimizeRequest;
import com.yupi.springbootinit.model.dto.ai.RecipeStepOptimizeResponse;

/**
 * 烹饪流程优化服务
 * 用于多道菜的步骤优化和并行化处理
 *
 * @author cxw
 */
public interface CookingWorkflowService {
    
    /**
     * 优化多道菜的烹饪步骤流程
     * 分析步骤依赖关系，识别可并行执行的步骤，优化总耗时
     *
     * @param userId 用户ID（用于Token扣减）
     * @param request 优化请求（包含多道菜的步骤信息）
     * @return 优化后的步骤执行计划
     */
    RecipeStepOptimizeResponse optimizeRecipeSteps(Long userId, RecipeStepOptimizeRequest request);
}
