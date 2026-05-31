//package com.yupi.springbootinit.service;
//
//import com.yupi.springbootinit.model.dto.ai.AiChatRequest;
//import com.yupi.springbootinit.model.dto.ai.AiChatResponse;
//import com.yupi.springbootinit.model.dto.ai.RecipeStepOptimizeRequest;
//import com.yupi.springbootinit.model.dto.ai.RecipeStepOptimizeResponse;
//
///**
// * AI厨房助手服务
// *
// * @author cxw
// */
//public interface AiKitchenAssistantService {
//
//    /**
//     * AI对话（支持多轮对话）
//     *
//     * @param request 对话请求
//     * @return 对话响应
//     */
//    AiChatResponse chat(AiChatRequest request);
//
//    /**
//     * 优化多个菜谱的步骤顺序（AI分析并行化和时间优化）
//     *
//     * @param request 包含多个菜谱步骤的优化请求
//     * @return 优化后的步骤序列
//     */
//    RecipeStepOptimizeResponse optimizeRecipeSteps(RecipeStepOptimizeRequest request);
//}
