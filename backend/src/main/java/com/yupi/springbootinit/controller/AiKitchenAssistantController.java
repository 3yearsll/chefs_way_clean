//package com.yupi.springbootinit.controller;
//
//import com.yupi.springbootinit.common.BaseResponse;
//import com.yupi.springbootinit.common.ErrorCode;
//import com.yupi.springbootinit.common.ResultUtils;
//import com.yupi.springbootinit.exception.ThrowUtils;
//import com.yupi.springbootinit.model.dto.ai.AiChatRequest;
//import com.yupi.springbootinit.model.dto.ai.AiChatResponse;
//import com.yupi.springbootinit.model.dto.ai.RecipeStepOptimizeRequest;
//import com.yupi.springbootinit.model.dto.ai.RecipeStepOptimizeResponse;
//import com.yupi.springbootinit.model.entity.ChatSession;
//import com.yupi.springbootinit.model.vo.AiChatVO;
//import com.yupi.springbootinit.service.AiKitchenAssistantService;
//import com.yupi.springbootinit.service.ChatSessionService;
//import io.swagger.v3.oas.annotations.Operation;
//import io.swagger.v3.oas.annotations.tags.Tag;
//import lombok.extern.slf4j.Slf4j;
//import org.springframework.beans.BeanUtils;
//import org.springframework.web.bind.annotation.*;
//
//import jakarta.annotation.Resource;
//import java.util.List;
//
///**
// * AI厨房助手接口
// *
// * @author cxw
// */
//@RestController
//@RequestMapping("/ai/kitchen")
//@Slf4j
//@Tag(name = "AI厨房助手", description = "AI烹饪助手相关接口")
//public class AiKitchenAssistantController {
//
//    @Resource
//    private AiKitchenAssistantService aiKitchenAssistantService;
//
//    @Resource
//    private ChatSessionService chatSessionService;
//
//    /**
//     * AI对话接口（支持多轮对话）
//     *
//     * @param request 对话请求
//     * @return AI回答
//     */
//    @PostMapping("/chat")
//    @Operation(summary = "AI厨房助手对话", description = "用于解答烹饪过程中的疑问：火候、食材处理、刀工技巧等，支持多轮对话")
//    public BaseResponse<AiChatVO> chat(@RequestBody AiChatRequest request) {
//        ThrowUtils.throwIf(request == null, ErrorCode.PARAMS_ERROR);
//
//        // 调用服务
//        AiChatResponse response = aiKitchenAssistantService.chat(request);
//
//        // 转换为VO
//        AiChatVO vo = new AiChatVO();
//        BeanUtils.copyProperties(response, vo);
//
//        return ResultUtils.success(vo);
//    }
//
//    /**
//     * 优化多个菜谱的步骤顺序（AI智能优化）
//     *
//     * @param request 包含多个菜谱步骤的优化请求
//     * @return 优化后的步骤序列
//     */
//    @PostMapping("/optimize-steps")
//    @Operation(summary = "优化多菜谱步骤顺序", description = "AI分析多道菜的烹饪步骤，优化执行顺序以节省时间，支持并行化分析")
//    public BaseResponse<RecipeStepOptimizeResponse> optimizeSteps(@RequestBody RecipeStepOptimizeRequest request) {
//        ThrowUtils.throwIf(request == null, ErrorCode.PARAMS_ERROR, "请求参数不能为空");
//
//        // 调用服务
//        RecipeStepOptimizeResponse response = aiKitchenAssistantService.optimizeRecipeSteps(request);
//
//        return ResultUtils.success(response);
//    }
//
//    /**
//     * 获取最近的会话列表
//     *
//     * @return 最近3个会话列表
//     */
//    @GetMapping("/sessions/recent")
//    @Operation(summary = "获取最近会话列表", description = "获取最近的3个对话会话")
//    public BaseResponse<List<ChatSession>> getRecentSessions() {
//        List<ChatSession> sessions = chatSessionService.getRecentSessions(3);
//        return ResultUtils.success(sessions);
//    }
//
//    /**
//     * 获取会话详情
//     *
//     * @param sessionId 会话ID
//     * @return 会话详情（含历史消息）
//     */
//    @GetMapping("/sessions/{sessionId}")
//    @Operation(summary = "获取会话详情", description = "获取指定会话的完整对话历史")
//    public BaseResponse<ChatSession> getSessionDetail(@PathVariable String sessionId) {
//        ThrowUtils.throwIf(sessionId == null || sessionId.isBlank(), ErrorCode.PARAMS_ERROR, "会话ID不能为空");
//
//        ChatSession session = chatSessionService.getSession(sessionId);
//        ThrowUtils.throwIf(session == null, ErrorCode.NOT_FOUND_ERROR, "会话不存在或已过期");
//
//        return ResultUtils.success(session);
//    }
//
//    /**
//     * 清空会话
//     *
//     * @param sessionId 会话ID
//     * @return 是否成功
//     */
//    @DeleteMapping("/sessions/{sessionId}")
//    @Operation(summary = "清空会话", description = "清空指定会话的对话历史")
//    public BaseResponse<Boolean> clearSession(@PathVariable String sessionId) {
//        ThrowUtils.throwIf(sessionId == null || sessionId.isBlank(), ErrorCode.PARAMS_ERROR, "会话ID不能为空");
//
//        chatSessionService.clearSession(sessionId);
//        return ResultUtils.success(true);
//    }
//}
