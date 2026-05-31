//package com.yupi.springbootinit.service.impl;
//
//import cn.hutool.core.util.StrUtil;
//import cn.hutool.crypto.digest.DigestUtil;
//import cn.hutool.json.JSONArray;
//import cn.hutool.json.JSONObject;
//import cn.hutool.json.JSONUtil;
//import com.yupi.springbootinit.common.ErrorCode;
//import com.yupi.springbootinit.config.AiKitchenConfig;
//import com.yupi.springbootinit.exception.BusinessException;
//import com.yupi.springbootinit.exception.ThrowUtils;
//import com.yupi.springbootinit.model.dto.ai.AiChatRequest;
//import com.yupi.springbootinit.model.dto.ai.AiChatResponse;
//import com.yupi.springbootinit.model.dto.ai.RecipeStepOptimizeRequest;
//import com.yupi.springbootinit.model.dto.ai.RecipeStepOptimizeResponse;
//import com.yupi.springbootinit.model.entity.ChatMessage;
//import com.yupi.springbootinit.model.entity.ChatSession;
//import com.yupi.springbootinit.model.entity.RecipeStep;
//import com.yupi.springbootinit.service.AiKitchenAssistantService;
//import com.yupi.springbootinit.service.ChatSessionService;
//import lombok.extern.slf4j.Slf4j;
//import org.springframework.ai.chat.client.ChatClient;
//import org.springframework.data.redis.core.StringRedisTemplate;
//import org.springframework.stereotype.Service;
//
//import jakarta.annotation.Resource;
//import java.util.ArrayList;
//import java.util.List;
//import java.util.concurrent.TimeUnit;
//
///**
// * AI厨房助手服务实现
// *
// * @author cxw
// */
//@Service
//@Slf4j
//public class AiKitchenAssistantServiceImpl implements AiKitchenAssistantService {
//
//    @Resource
//    private ChatClient.Builder chatClientBuilder;
//
//    @Resource
//    private AiKitchenConfig aiKitchenConfig;
//
//    @Resource
//    private StringRedisTemplate stringRedisTemplate;
//
//    @Resource
//    private ChatSessionService chatSessionService;
//
//    /**
//     * 系统提示词 - 定义AI角色
//     */
//    private static final String SYSTEM_PROMPT =
//            "你是一位经验丰富的专业中餐厨师和烹饪导师，擅长解答各种烹饪问题。\n\n" +
//            "用户在做菜过程中遇到疑问，请给出：\n" +
//            "1. 简洁明确的答案（2-3句话）\n" +
//            "2. 实用的操作建议\n" +
//            "3. 重要的注意事项（如有）\n\n" +
//            "回答风格：专业、友好、通俗易懂，避免过于理论化。\n" +
//            "回答要点：\n" +
//            "- 火候问题：明确温度和时长，给出判断标准\n" +
//            "- 食材处理：具体操作步骤，说明原因\n" +
//            "- 刀工技巧：描述手法和注意事项\n" +
//            "- 调味建议：给出比例参考，考虑地域口味差异\n" +
//            "- 替换方案：提供常见的食材替代建议\n\n" +
//            "请直接回答问题，不要过多寒暄。";
//
//    /**
//     * 步骤优化系统提示词
//     */
//    private static final String OPTIMIZE_SYSTEM_PROMPT =
//            "你是一位专业的烹饪流程优化专家，擅长分析多道菜的烹饪步骤并优化执行顺序。\n\n" +
//            "任务目标：\n" +
//            "1. 分析各个步骤之间的依赖关系（如：必须先切菜才能炒菜）\n" +
//            "2. 识别可以并行执行的步骤（如：煮饭的同时可以切菜）\n" +
//            "3. 考虑设备限制（如：灶台数量限制）\n" +
//            "4. 优化步骤顺序以最小化总耗时\n\n" +
//            "优化原则：\n" +
//            "- 耗时长的步骤优先开始（如：煮米饭、炖汤）\n" +
//            "- 充分利用等待时间（如：等水烧开时可以准备其他食材）\n" +
//            "- 避免食材处理后久置（如：切好的食材应尽快烹饪）\n" +
//            "- 注意烹饪温度和时机（如：趁热食用的菜最后做）\n\n" +
//            "输出格式：必须返回严格的JSON格式，包含以下字段：\n" +
//            "{\n" +
//            "  \"optimizedSteps\": [\n" +
//            "    {\n" +
//            "      \"stepId\": \"原始步骤ID\",\n" +
//            "      \"recipeId\": \"菜谱ID\",\n" +
//            "      \"recipeName\": \"菜谱名称\",\n" +
//            "      \"title\": \"步骤标题\",\n" +
//            "      \"note\": \"步骤说明\",\n" +
//            "      \"estMinutes\": 预计分钟数,\n" +
//            "      \"optimizedOrder\": 优化后顺序（从0开始）,\n" +
//            "      \"startMinute\": 开始时间（分钟）,\n" +
//            "      \"endMinute\": 结束时间（分钟）,\n" +
//            "      \"parallelGroup\": 并行组ID（同组可并行）,\n" +
//            "      \"canParallel\": 是否可并行（true/false）,\n" +
//            "      \"dependencies\": [\"依赖的步骤ID数组\"]\n" +
//            "    }\n" +
//            "  ],\n" +
//            "  \"originalTotalMinutes\": 原始总耗时,\n" +
//            "  \"optimizedTotalMinutes\": 优化后总耗时,\n" +
//            "  \"savedMinutes\": 节省的时间,\n" +
//            "  \"suggestion\": \"优化建议说明（100字以内）\"\n" +
//            "}\n\n" +
//            "重要：只返回JSON，不要包含任何其他文字说明或markdown标记。";
//
//    @Override
//    public AiChatResponse chat(AiChatRequest request) {
//        long startTime = System.currentTimeMillis();
//
//        // 1. 参数校验
//        ThrowUtils.throwIf(request == null, ErrorCode.PARAMS_ERROR, "请求参数不能为空");
//        String question = request.getQuestion();
//        ThrowUtils.throwIf(StrUtil.isBlank(question), ErrorCode.PARAMS_ERROR, "问题不能为空");
//        ThrowUtils.throwIf(question.length() > 500, ErrorCode.PARAMS_ERROR, "问题长度不能超过500字");
//
//        // 2. 获取或创建会话
//        ChatSession session = chatSessionService.getOrCreateSession(request.getSessionId());
//        String sessionId = session.getSessionId();
//
//        // 3. 处理清空历史记录
//        if (Boolean.TRUE.equals(request.getClearHistory())) {
//            chatSessionService.clearSession(sessionId);
//            session = chatSessionService.getSession(sessionId);
//        }
//
//        // 4. 构建用户消息并保存
//        ChatMessage userMessage = new ChatMessage("user", question);
//        chatSessionService.addMessage(sessionId, userMessage);
//
//        // 5. 构建完整提问（含上下文和历史）
//        String userPrompt = buildUserPromptWithHistory(question, request.getContext(), session);
//
//        // 6. 调用AI
//        String answer;
//        try {
//            ChatClient chatClient = chatClientBuilder
//                    .defaultOptions(com.alibaba.cloud.ai.dashscope.chat.DashScopeChatOptions.builder()
////                            .withTemperature(0.8F)  // 设置温度参数
////                            .withMaxTokens(500)     // 设置最大token数
//                            .build())
//                    .build();
//
//            answer = chatClient.prompt()
//                    .system(SYSTEM_PROMPT)
//                    .user(userPrompt)
//                    .call()
//                    .content();
//
//            ThrowUtils.throwIf(StrUtil.isBlank(answer), ErrorCode.SYSTEM_ERROR, "AI返回结果为空");
//
//        } catch (Exception e) {
//            log.error("AI调用失败", e);
//            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "AI助手暂时无法回答，请稍后重试");
//        }
//
//        // 7. 保存AI回答
//        ChatMessage assistantMessage = new ChatMessage("assistant", answer);
//        chatSessionService.addMessage(sessionId, assistantMessage);
//
//        long responseTime = System.currentTimeMillis() - startTime;
//        log.info("AI厨房助手响应完成，会话ID: {}, 耗时: {}ms", sessionId, responseTime);
//
//        return buildResponse(answer, sessionId, responseTime, false);
//    }
//
//    @Override
//    public RecipeStepOptimizeResponse optimizeRecipeSteps(RecipeStepOptimizeRequest request) {
//        long startTime = System.currentTimeMillis();
//
//        // 1. 参数校验
//        ThrowUtils.throwIf(request == null, ErrorCode.PARAMS_ERROR, "请求参数不能为空");
//        List<RecipeStepOptimizeRequest.RecipeStepGroup> recipeGroups = request.getRecipeGroups();
//        ThrowUtils.throwIf(recipeGroups == null || recipeGroups.isEmpty(),
//                ErrorCode.PARAMS_ERROR, "菜谱步骤不能为空");
//        ThrowUtils.throwIf(recipeGroups.size() > 5,
//                ErrorCode.PARAMS_ERROR, "最多支持同时优化5道菜");
//
//        // 2. 计算原始总耗时
//        int originalTotalMinutes = calculateOriginalTotalTime(recipeGroups);
//
//        // 3. 构建优化请求的prompt
//        String userPrompt = buildOptimizePrompt(recipeGroups, request.getParallelLimit());
//
//        // 4. 调用AI进行优化
//        String aiResponse;
//        try {
//            ChatClient chatClient = chatClientBuilder
//                    .defaultOptions(com.alibaba.cloud.ai.dashscope.chat.DashScopeChatOptions.builder()
//                            .withTemperature(0.3)  // 较低温度，更稳定的输出
//                            .build())
//                    .build();
//
//            aiResponse = chatClient.prompt()
//                    .system(OPTIMIZE_SYSTEM_PROMPT)
//                    .user(userPrompt)
//                    .call()
//                    .content();
//
//            ThrowUtils.throwIf(StrUtil.isBlank(aiResponse), ErrorCode.SYSTEM_ERROR, "AI返回结果为空");
//            log.info("AI步骤优化响应: {}", aiResponse);
//
//        } catch (Exception e) {
//            log.error("AI步骤优化调用失败", e);
//            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "AI步骤优化暂时无法完成，请稍后重试");
//        }
//
//        // 5. 解析AI响应
//        RecipeStepOptimizeResponse response = parseOptimizeResponse(aiResponse, originalTotalMinutes);
//
//        long responseTime = System.currentTimeMillis() - startTime;
//        response.setResponseTime(responseTime);
//
//        log.info("AI步骤优化完成，原始耗时: {}分钟, 优化后: {}分钟, 节省: {}分钟, 总耗时: {}ms",
//                response.getOriginalTotalMinutes(),
//                response.getOptimizedTotalMinutes(),
//                response.getSavedMinutes(),
//                responseTime);
//
//        return response;
//    }
//
//    /**
//     * 计算原始总耗时（所有菜顺序执行）
//     */
//    private int calculateOriginalTotalTime(List<RecipeStepOptimizeRequest.RecipeStepGroup> recipeGroups) {
//        int totalMinutes = 0;
//        for (RecipeStepOptimizeRequest.RecipeStepGroup group : recipeGroups) {
//            if (group.getSteps() != null) {
//                for (RecipeStep step : group.getSteps()) {
//                    if (step.getEstMinutes() != null) {
//                        totalMinutes += step.getEstMinutes();
//                    }
//                }
//            }
//        }
//        return totalMinutes;
//    }
//
//    /**
//     * 构建步骤优化的prompt
//     */
//    private String buildOptimizePrompt(List<RecipeStepOptimizeRequest.RecipeStepGroup> recipeGroups,
//                                       Integer parallelLimit) {
//        StringBuilder prompt = new StringBuilder();
//
//        prompt.append("现在要同时准备").append(recipeGroups.size()).append("道菜，");
//        prompt.append("有").append(parallelLimit).append("个灶台可以使用。\n\n");
//
//        prompt.append("【菜谱和步骤信息】\n");
//
//        for (RecipeStepOptimizeRequest.RecipeStepGroup group : recipeGroups) {
//            prompt.append("\n菜谱: ").append(group.getRecipeName())
//                  .append(" (ID: ").append(group.getRecipeId()).append(")\n");
//
//            if (group.getSteps() != null) {
//                for (RecipeStep step : group.getSteps()) {
//                    prompt.append("  步骤").append(step.getOrderIndex()).append(": ")
//                          .append(step.getTitle())
//                          .append(" - ").append(step.getNote())
//                          .append(" (预计").append(step.getEstMinutes()).append("分钟")
//                          .append(", ID: ").append(step.getId())
//                          .append(", 可并行: ").append(step.getParallelizable() == 1 ? "是" : "否")
//                          .append(")\n");
//                }
//            }
//        }
//
//        prompt.append("\n【优化要求】\n");
//        prompt.append("1. 分析各步骤的依赖关系（如：炒菜前必须先切菜）\n");
//        prompt.append("2. 识别可以并行的步骤（如：煮饭时可以切菜）\n");
//        prompt.append("3. 灶台限制：最多").append(parallelLimit).append("个步骤同时进行烹饪\n");
//        prompt.append("4. 优化总耗时，返回优化后的执行计划\n");
//        prompt.append("\n请严格按照JSON格式返回优化结果，不要包含任何其他文字。");
//
//        return prompt.toString();
//    }
//
//    /**
//     * 解析AI返回的优化结果
//     */
//    private RecipeStepOptimizeResponse parseOptimizeResponse(String aiResponse, int originalTotalMinutes) {
//        try {
//            // 清理可能的markdown代码块标记
//            String cleanedResponse = aiResponse.trim();
//            if (cleanedResponse.startsWith("```json")) {
//                cleanedResponse = cleanedResponse.substring(7);
//            }
//            if (cleanedResponse.startsWith("```")) {
//                cleanedResponse = cleanedResponse.substring(3);
//            }
//            if (cleanedResponse.endsWith("```")) {
//                cleanedResponse = cleanedResponse.substring(0, cleanedResponse.length() - 3);
//            }
//            cleanedResponse = cleanedResponse.trim();
//
//            // 解析JSON
//            JSONObject jsonObject = JSONUtil.parseObj(cleanedResponse);
//
//            RecipeStepOptimizeResponse response = new RecipeStepOptimizeResponse();
//            response.setOriginalTotalMinutes(originalTotalMinutes);
//            response.setOptimizedTotalMinutes(jsonObject.getInt("optimizedTotalMinutes"));
//            response.setSavedMinutes(jsonObject.getInt("savedMinutes"));
//            response.setSuggestion(jsonObject.getStr("suggestion"));
//
//            // 解析优化后的步骤
//            JSONArray stepsArray = jsonObject.getJSONArray("optimizedSteps");
//            List<RecipeStepOptimizeResponse.OptimizedStep> optimizedSteps = new ArrayList<>();
//
//            for (int i = 0; i < stepsArray.size(); i++) {
//                JSONObject stepJson = stepsArray.getJSONObject(i);
//                RecipeStepOptimizeResponse.OptimizedStep step = new RecipeStepOptimizeResponse.OptimizedStep();
//
//                step.setStepId(stepJson.getStr("stepId"));
//                step.setRecipeId(stepJson.getStr("recipeId"));
//                step.setRecipeName(stepJson.getStr("recipeName"));
//                step.setTitle(stepJson.getStr("title"));
//                step.setNote(stepJson.getStr("note"));
//                step.setEstMinutes(stepJson.getInt("estMinutes"));
//                step.setOptimizedOrder(stepJson.getInt("optimizedOrder"));
//                step.setStartMinute(stepJson.getInt("startMinute"));
//                step.setEndMinute(stepJson.getInt("endMinute"));
//                step.setParallelGroup(stepJson.getInt("parallelGroup"));
//                step.setCanParallel(stepJson.getBool("canParallel"));
//
//                // 解析依赖关系
//                JSONArray depsArray = stepJson.getJSONArray("dependencies");
//                if (depsArray != null) {
//                    List<String> dependencies = new ArrayList<>();
//                    for (int j = 0; j < depsArray.size(); j++) {
//                        dependencies.add(depsArray.getStr(j));
//                    }
//                    step.setDependencies(dependencies);
//                }
//
//                optimizedSteps.add(step);
//            }
//
//            response.setOptimizedSteps(optimizedSteps);
//            return response;
//
//        } catch (Exception e) {
//            log.error("解析AI优化结果失败: {}", aiResponse, e);
//            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "AI返回结果格式错误，解析失败");
//        }
//    }
//
//    /**
//     * 构建用户提问（含上下文和历史对话）
//     */
//    private String buildUserPromptWithHistory(String question, String context, ChatSession session) {
//        StringBuilder prompt = new StringBuilder();
//
//        // 1. 添加历史对话（最多前4轮，不包括刚添加的当前问题）
//        List<ChatMessage> messages = session.getMessages();
//        if (messages != null && messages.size() > 1) {
//            prompt.append("【历史对话】\n");
//            // 跳过最后一条（刚添加的当前问题），最多取前8条消息（4轮对话）
//            int historySize = Math.min(messages.size() - 1, 8);
//            int startIndex = Math.max(0, messages.size() - 1 - historySize);
//
//            for (int i = startIndex; i < messages.size() - 1; i++) {
//                ChatMessage msg = messages.get(i);
//                String role = "user".equals(msg.getRole()) ? "用户" : "助手";
//                prompt.append(role).append(": ").append(msg.getContent()).append("\n");
//            }
//            prompt.append("\n");
//        }
//
//        // 2. 添加当前情境（如果有）
//        if (StrUtil.isNotBlank(context)) {
//            prompt.append("【当前情境】").append(context).append("\n\n");
//        }
//
//        // 3. 添加当前问题
//        prompt.append("【我的问题】").append(question);
//
//        return prompt.toString();
//    }
//
//    /**
//     * 构建响应对象
//     */
//    private AiChatResponse buildResponse(String answer, String sessionId, long responseTime, boolean fromCache) {
//        AiChatResponse response = new AiChatResponse();
//        response.setAnswer(answer);
//        response.setSessionId(sessionId);
//        response.setResponseTime(responseTime);
//        response.setFromCache(fromCache);
//        return response;
//    }
//}
