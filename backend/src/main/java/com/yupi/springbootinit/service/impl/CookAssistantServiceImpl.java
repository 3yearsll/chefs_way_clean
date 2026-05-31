package com.yupi.springbootinit.service.impl;

import cn.hutool.core.util.IdUtil;
import com.yupi.springbootinit.common.ErrorCode;
import com.yupi.springbootinit.exception.BusinessException;
import com.yupi.springbootinit.model.dto.ai.CookAssistantRequest;
import com.yupi.springbootinit.model.dto.ai.CookAssistantResponse;
import com.yupi.springbootinit.model.entity.TokenUsageRecord;
import com.yupi.springbootinit.model.entity.UserTokenAccount;
import com.yupi.springbootinit.rag.service.RagEnhancedService;
import com.yupi.springbootinit.service.CookAssistantService;
import com.yupi.springbootinit.service.UserTokenService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import jakarta.annotation.Resource;

import static org.springframework.ai.chat.client.advisor.AbstractChatMemoryAdvisor.CHAT_MEMORY_CONVERSATION_ID_KEY;

/**
 * 烹饪助手服务实现（带Token统计和扣减）
 *
 * @author cxw
 */
@Service
@Slf4j
public class CookAssistantServiceImpl implements CookAssistantService {
    
    private final ChatClient chatClient;
    private final ChatMemory chatMemory;
    private final String systemPrompt;

    @Resource
    private UserTokenService userTokenService;

    /**
     * RAG 增强服务（可选，仅当 rag.enabled=true 时注入）
     */
    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private RagEnhancedService ragEnhancedService;

    /**
     * 每个对话会话中，用户消息的最大数量
     */
    private static final int MAX_USER_MESSAGES = 5;

    /**
     * 服务类型标识
     */
    private static final String SERVICE_TYPE = "cook_assistant";

    public CookAssistantServiceImpl(@Qualifier("cookingAssistantChatClient") ChatClient chatClient,
                       ChatMemory chatMemory,
                       @Qualifier("cookAssistantSystemPrompt") String systemPrompt) {
        this.chatClient = chatClient;
        this.chatMemory = chatMemory;
        this.systemPrompt = systemPrompt;
    }

    @Override
    public CookAssistantResponse getAiReply(Long userId, CookAssistantRequest request) {
        long startTime = System.currentTimeMillis();
        String userMessageText = request.getMessage();
        
        // 1. 生成会话ID（如果没有）
        final String conversationId;
        if (request.getConversationId() == null || request.getConversationId().isEmpty()) {
            conversationId = IdUtil.simpleUUID();
            log.info("创建新会话，conversationId: {}", conversationId);
        } else {
            conversationId = request.getConversationId();
        }

        // 2. 检查会话消息数量上限
        long userMessageCount = chatMemory.get(conversationId, Integer.MAX_VALUE)
                .stream()
                .filter(msg -> msg instanceof UserMessage)
                .count();

        if (userMessageCount >= MAX_USER_MESSAGES) {
            chatMemory.clear(conversationId);
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "超出对话上限，已清空会话记录");
        }

        // 3. 检查Token余额
        if (!userTokenService.checkTokenBalance(userId, 100L)) { // 预估最少需要100 Token
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "Token余额不足，请充值后继续使用");
        }

        // 4. 检查每日限额
        if (!userTokenService.checkDailyLimit(userId)) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "今日Token使用已达上限");
        }

        // 5. 获取扣减前的余额
        UserTokenAccount accountBefore = userTokenService.getUserTokenAccount(userId);
        Long balanceBefore = accountBefore.getAvailableTokens();

        ChatResponse chatResponse = null;
        TokenUsageRecord usageRecord = new TokenUsageRecord();
        
        try {
            // 6. 调用 AI 模型（获取完整响应对象）
            // 判断是否是第一轮对话（历史消息数为0）
            boolean isFirstMessage = userMessageCount == 0;
            
            // 6.0 RAG 增强：获取相关菜谱上下文
            String ragContext = "";
            if (ragEnhancedService != null) {
                try {
                    ragContext = ragEnhancedService.buildContext(userMessageText, 3);
                    if (!ragContext.isEmpty()) {
                        log.info("RAG 检索到相关菜谱上下文，长度: {} 字符", ragContext.length());
                    }
                } catch (Exception e) {
                    log.warn("RAG 检索失败，继续使用普通模式: {}", e.getMessage());
                }
            }
            
            // 6.1 调试输出：在调用 AI 之前，打印将要发送的内容
            debugBeforeAiCall(conversationId, isFirstMessage, userMessageText);
            
            // 构建增强后的用户消息（如果有 RAG 上下文）
            String enhancedUserMessage = userMessageText;
            if (!ragContext.isEmpty()) {
                enhancedUserMessage = "【参考菜谱资料】\n" + ragContext + "\n\n【用户问题】\n" + userMessageText;
                log.info("已使用 RAG 增强用户消息");
            }
            
            if (isFirstMessage) {
                // 第一轮对话：发送 System Prompt
                chatResponse = chatClient.prompt()
                        .system(systemPrompt)
                        .user(enhancedUserMessage)
                        .advisors(spec -> spec.param(CHAT_MEMORY_CONVERSATION_ID_KEY, conversationId))
                        .call()
                        .chatResponse();
                
                log.info("第一轮对话，已发送 System Prompt，conversationId: {}", conversationId);
            } else {
                // 后续对话：不发送 System Prompt，依赖 ChatMemory 中的历史记忆
                chatResponse = chatClient.prompt()
                        .user(enhancedUserMessage)
                        .advisors(spec -> spec.param(CHAT_MEMORY_CONVERSATION_ID_KEY, conversationId))
                        .call()
                        .chatResponse();
                
                log.info("后续对话（第{}轮），跳过 System Prompt，conversationId: {}", userMessageCount + 1, conversationId);
            }

            // 7. 提取Token使用信息
            var usage = chatResponse.getMetadata().getUsage();
            Long promptTokens = usage != null ? usage.getPromptTokens() : 0L;
            Long completionTokens = usage != null ? usage.getGenerationTokens() : 0L;
            Long totalTokens = usage != null ? usage.getTotalTokens() : 0L;

            // 8. 扣减Token
            UserTokenAccount accountAfter = userTokenService.deductTokens(userId, totalTokens);
            Long balanceAfter = accountAfter.getAvailableTokens();

            // 9. 记录使用详情
            usageRecord.setUserId(userId);
            usageRecord.setConversationId(conversationId);
            usageRecord.setServiceType(SERVICE_TYPE);
            usageRecord.setPromptTokens(promptTokens.intValue());
            usageRecord.setCompletionTokens(completionTokens.intValue());
            usageRecord.setTotalTokens(totalTokens.intValue());
            usageRecord.setBeforeBalance(balanceBefore);
            usageRecord.setAfterBalance(balanceAfter);
            usageRecord.setRequestText(truncate(userMessageText, 500));
            usageRecord.setResponseText(truncate(chatResponse.getResult().getOutput().getContent(), 1000));
            usageRecord.setElapsedMs(System.currentTimeMillis() - startTime);
            usageRecord.setStatus(1); // 1-成功
            
            userTokenService.recordTokenUsage(usageRecord);

            // 10. 构建响应
            CookAssistantResponse response = new CookAssistantResponse();
            response.setConversationId(conversationId);
            response.setReply(chatResponse.getResult().getOutput().getContent());
            response.setPromptTokens(promptTokens);
            response.setCompletionTokens(completionTokens);
            response.setTotalTokens(totalTokens);

            log.info("AI烹饪助手调用成功 - userId: {}, conversationId: {}, tokens: {}, 耗时: {}ms",
                    userId, conversationId, totalTokens, usageRecord.getElapsedMs());

            return response;

        } catch (BusinessException e) {
            // 业务异常直接抛出
            throw e;
        } catch (Exception e) {
            // AI调用失败，记录失败日志
            log.error("AI烹饪助手调用失败 - userId: {}, conversationId: {}, error: {}", 
                    userId, conversationId, e.getMessage(), e);
            
            // 记录失败记录
            usageRecord.setUserId(userId);
            usageRecord.setConversationId(conversationId);
            usageRecord.setServiceType(SERVICE_TYPE);
            usageRecord.setRequestText(truncate(userMessageText, 500));
            usageRecord.setStatus(0); // 0-失败
            usageRecord.setErrorMsg(e.getMessage());
            usageRecord.setElapsedMs(System.currentTimeMillis() - startTime);
            userTokenService.recordTokenUsage(usageRecord);
            
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "AI助手暂时无法回答，请稍后重试");
        }
    }

    /**
     * 截断文本（防止存储过大内容）
     */
    private String truncate(String text, int maxLength) {
        if (text == null) {
            return null;
        }
        if (text.length() <= maxLength) {
            return text;
        }
        return text.substring(0, maxLength) + "...";
    }

    /**
     * 调试功能：在调用 AI 之前，输出即将发送的内容
     */
    private void debugBeforeAiCall(String conversationId, boolean isFirstMessage, String userMessage) {
        log.info("==================== AI 调用前调试信息 ====================");
        log.info("会话ID: {}", conversationId);
        log.info("是否第一轮对话: {}", isFirstMessage);
        log.info("当前用户消息: {}", userMessage);
        
        // 1. 输出 System Prompt（如果是第一轮）
        if (isFirstMessage) {
            log.info("---------- System Prompt (第一轮发送) ----------");
            log.info("{}", systemPrompt);
            log.info("System Prompt 长度: {} 字符", systemPrompt.length());
        } else {
            log.info("---------- System Prompt ----------");
            log.info("⚠️ 本轮不发送 System Prompt（依赖 ChatMemory）");
        }
        
        // 2. 输出 ChatMemory 中的历史消息
        var historyMessages = chatMemory.get(conversationId, Integer.MAX_VALUE);
        log.info("---------- ChatMemory 历史消息 (共 {} 条) ----------", historyMessages.size());
        
        if (historyMessages.isEmpty()) {
            log.info("📭 ChatMemory 为空（新会话）");
        } else {
            for (int i = 0; i < historyMessages.size(); i++) {
                var msg = historyMessages.get(i);
                log.info("历史[{}] - 角色: {}", i, msg.getMessageType());
                log.info("       内容: {}", msg.getContent());
                log.info("       长度: {} 字符", msg.getContent() != null ? msg.getContent().length() : 0);
                log.info("---");
            }
        }
        
        // 3. 总结将要发送给 AI 的消息结构
        log.info("---------- 本次 AI 调用将发送的消息结构 ----------");
        if (isFirstMessage) {
            log.info("1. System Message: {} 字符", systemPrompt.length());
            log.info("2. User Message: {} 字符", userMessage.length());
            log.info("总计: 2 条消息");
        } else {
            log.info("ChatMemory 历史: {} 条", historyMessages.size());
            log.info("+ 本次 User Message: {} 字符", userMessage.length());
            log.info("总计: {} 条消息", historyMessages.size() + 1);
        }
        
        log.info("==================== AI 调用前调试信息结束 ====================\n");
    }

    /**
     * 调试功能：输出 ChatResponse 的详细信息
     */
    private void debugChatResponse(ChatResponse chatResponse, String conversationId, boolean isFirstMessage) {
        log.info("========== ChatResponse 调试信息 ==========");
        log.info("会话ID: {}", conversationId);
        log.info("是否第一轮对话: {}", isFirstMessage);
        
        if (chatResponse == null) {
            log.warn("ChatResponse 为 null");
            return;
        }

        try {
            // 1. 输出结果内容
            var result = chatResponse.getResult();
            if (result != null) {
                log.info("--- AI 响应内容 ---");
                log.info("Content: {}", result.getOutput().getContent());
                log.info("FinishReason: {}", result.getMetadata().getFinishReason());
            }

            // 2. 输出 Token 使用情况
            var metadata = chatResponse.getMetadata();
            if (metadata != null && metadata.getUsage() != null) {
                var usage = metadata.getUsage();
                log.info("--- Token 使用统计 ---");
                log.info("Prompt Tokens: {}", usage.getPromptTokens());
                log.info("Completion Tokens: {}", usage.getGenerationTokens());
                log.info("Total Tokens: {}", usage.getTotalTokens());
            }

            // 3. 输出所有消息（包括 System Prompt）
            var results = chatResponse.getResults();
            if (results != null && !results.isEmpty()) {
                log.info("--- 消息列表详情 ---");
                log.info("消息数量: {}", results.size());
                
                for (int i = 0; i < results.size(); i++) {
                    var generation = results.get(i);
                    var output = generation.getOutput();
                    
                    log.info("消息[{}] - 角色: {}, 内容长度: {} 字符", 
                            i, 
                            output.getMessageType(), 
                            output.getContent() != null ? output.getContent().length() : 0);
                    
                    // 如果是第一轮对话，输出完整内容用于调试
                    if (isFirstMessage) {
                        log.info("消息[{}] - 完整内容: {}", i, truncate(output.getContent(), 200));
                    }
                }
            }

            // 4. 从 ChatMemory 中获取当前会话的所有历史消息
            var historyMessages = chatMemory.get(conversationId, 10);
            log.info("--- ChatMemory 历史消息 ---");
            log.info("历史消息数量: {}", historyMessages.size());
            
            for (int i = 0; i < historyMessages.size(); i++) {
                var msg = historyMessages.get(i);
                log.info("历史[{}] - 类型: {}, 内容: {}", 
                        i, 
                        msg.getMessageType(),
                        truncate(msg.getContent(), 100));
            }

            // 5. 输出模型信息
            if (metadata != null) {
                log.info("--- 模型信息 ---");
                log.info("Model: {}", metadata.getModel());
                log.info("Id: {}", metadata.getId());
            }

        } catch (Exception e) {
            log.error("调试输出时发生异常: {}", e.getMessage(), e);
        }
        
        log.info("========== 调试信息结束 ==========");
    }
}
