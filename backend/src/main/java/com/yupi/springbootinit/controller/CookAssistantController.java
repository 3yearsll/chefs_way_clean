package com.yupi.springbootinit.controller;

import com.yupi.springbootinit.common.BaseResponse;
import com.yupi.springbootinit.common.ErrorCode;
import com.yupi.springbootinit.common.ResultUtils;
import com.yupi.springbootinit.exception.ThrowUtils;
import com.yupi.springbootinit.model.dto.ai.CookAssistantRequest;
import com.yupi.springbootinit.model.dto.ai.CookAssistantResponse;
import com.yupi.springbootinit.model.entity.User;
import com.yupi.springbootinit.model.vo.CookAssistantVO;
import com.yupi.springbootinit.model.vo.TokenUsageStatVO;
import com.yupi.springbootinit.model.vo.UserTokenAccountVO;
import com.yupi.springbootinit.service.CookAssistantService;
import com.yupi.springbootinit.service.UserService;
import com.yupi.springbootinit.service.UserTokenService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.messages.Message;
import org.springframework.beans.BeanUtils;
import org.springframework.web.bind.annotation.*;

import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.List;

/**
 * 烹饪助手接口
 *
 * @author cxw
 */
@RestController
@RequestMapping("/cook-assistant")
@Slf4j
@Tag(name = "烹饪助手", description = "AI烹饪助手对话接口")
public class CookAssistantController {

    @Resource
    private CookAssistantService cookAssistantService;

    @Resource
    private UserService userService;

    @Resource
    private UserTokenService userTokenService;

    @Resource
    private ChatMemory chatMemory;

    /**
     * AI对话接口（支持多轮对话）
     *
     * @param request 对话请求
     * @param httpRequest HTTP请求
     * @return AI回答
     */
    @PostMapping("/chat")
    @Operation(summary = "AI烹饪助手对话", description = "用于解答烹饪过程中的疑问：火候、食材处理、刀工技巧等，支持多轮对话")
    public BaseResponse<CookAssistantVO> chat(@Valid @RequestBody CookAssistantRequest request,
                                              HttpServletRequest httpRequest) {
        ThrowUtils.throwIf(request == null, ErrorCode.PARAMS_ERROR);

        // 获取当前登录用户
        User loginUser = userService.getLoginUser(httpRequest);
        Long userId = loginUser.getId();

        // 调用服务
        CookAssistantResponse response = cookAssistantService.getAiReply(userId, request);

        // 获取用户最新Token余额
        Long remainingTokens = userTokenService.getUserTokenAccount(userId).getAvailableTokens();

        // 计算剩余可用消息数
        int remainingMessages = calculateRemainingMessages(response.getConversationId());

        // 转换为VO
        CookAssistantVO vo = new CookAssistantVO();
        BeanUtils.copyProperties(response, vo);
        vo.setRemainingTokens(remainingTokens);
        vo.setRemainingMessages(remainingMessages);

        return ResultUtils.success(vo);
    }

    /**
     * 获取用户Token账户信息
     *
     * @param httpRequest HTTP请求
     * @return Token账户信息
     */
    @GetMapping("/token/account")
    @Operation(summary = "获取Token账户信息", description = "查询当前用户的Token余额和使用情况")
    public BaseResponse<UserTokenAccountVO> getTokenAccount(HttpServletRequest httpRequest) {
        User loginUser = userService.getLoginUser(httpRequest);
        Long userId = loginUser.getId();

        UserTokenAccountVO vo = userTokenService.getUserTokenAccountVO(userId);
        return ResultUtils.success(vo);
    }

    /**
     * 获取Token用量趋势
     *
     * @param days        统计天数，默认14天，最大90天
     * @param httpRequest HTTP请求
     * @return 用量趋势数据
     */
    @GetMapping("/token/usage-trend")
    @Operation(summary = "获取Token用量趋势", description = "按天查询最近N天的Token使用量，过滤已淘汰的类型")
    public BaseResponse<List<TokenUsageStatVO>> getTokenUsageTrend(
            @RequestParam(name = "days", required = false) Integer days,
            HttpServletRequest httpRequest) {

        User loginUser = userService.getLoginUser(httpRequest);
        Long userId = loginUser.getId();

        // 统一返回最近 7 天的真实用量数据（含补零）
        List<TokenUsageStatVO> stats = userTokenService.getUsageTrend(userId, 7);
        return ResultUtils.success(stats);
    }

    /**
     * 清空会话历史
     *
     * @param conversationId 会话ID
     * @param httpRequest HTTP请求
     * @return 是否成功
     */
    @DeleteMapping("/conversation/{conversationId}")
    @Operation(summary = "清空会话历史", description = "清空指定会话的对话历史记录")
    public BaseResponse<Boolean> clearConversation(@PathVariable String conversationId,
                                                   HttpServletRequest httpRequest) {
        ThrowUtils.throwIf(conversationId == null || conversationId.isBlank(), 
                ErrorCode.PARAMS_ERROR, "会话ID不能为空");

        // 验证用户登录
        userService.getLoginUser(httpRequest);

        // 清空会话记忆
        chatMemory.clear(conversationId);
        
        log.info("会话历史已清空，conversationId: {}", conversationId);
        return ResultUtils.success(true);
    }

    /**
     * 获取会话历史消息
     *
     * @param conversationId 会话ID
     * @param httpRequest HTTP请求
     * @return 历史消息列表
     */
    @GetMapping("/conversation/{conversationId}/messages")
    @Operation(summary = "获取会话历史", description = "获取指定会话的历史消息记录")
    public BaseResponse<List<Message>> getConversationMessages(@PathVariable String conversationId,
                                                               HttpServletRequest httpRequest) {
        ThrowUtils.throwIf(conversationId == null || conversationId.isBlank(), 
                ErrorCode.PARAMS_ERROR, "会话ID不能为空");

        // 验证用户登录
        userService.getLoginUser(httpRequest);

        // 获取会话历史
        List<Message> messages = chatMemory.get(conversationId, 100);
        
        return ResultUtils.success(messages);
    }

    /**
     * 计算剩余可用消息数
     *
     * @param conversationId 会话ID
     * @return 剩余消息数
     */
    private int calculateRemainingMessages(String conversationId) {
        if (conversationId == null || conversationId.isEmpty()) {
            return 5; // 新会话
        }

        List<Message> messages = chatMemory.get(conversationId, Integer.MAX_VALUE);
        long userMessageCount = messages.stream()
                .filter(msg -> "user".equalsIgnoreCase(msg.getMessageType().getValue()))
                .count();

        return Math.max(0, 5 - (int) userMessageCount);
    }
}
