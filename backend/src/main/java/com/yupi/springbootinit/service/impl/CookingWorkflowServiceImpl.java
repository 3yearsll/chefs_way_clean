package com.yupi.springbootinit.service.impl;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.yupi.springbootinit.common.ErrorCode;
import com.yupi.springbootinit.exception.BusinessException;
import com.yupi.springbootinit.exception.ThrowUtils;
import com.yupi.springbootinit.model.dto.ai.RecipeStepOptimizeRequest;
import com.yupi.springbootinit.model.dto.ai.RecipeStepOptimizeResponse;
import com.yupi.springbootinit.model.entity.RecipeStep;
import com.yupi.springbootinit.model.entity.TokenUsageRecord;
import com.yupi.springbootinit.model.entity.UserTokenAccount;
import com.yupi.springbootinit.service.CookingWorkflowService;
import com.yupi.springbootinit.service.UserTokenService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * 烹饪流程优化服务实现（LLM 版本 - 已弃用）
 * 
 * 注意：此实现使用 LLM 进行优化，存在以下问题：
 * 1. 输出不确定性（相同输入可能产生不同输出）
 * 2. 规则遵守不稳定
 * 3. Token 消耗
 * 
 * 推荐使用 NlpCookingWorkflowServiceImpl（NLP + 规则引擎方案）
 *
 * @author cxw
 * @deprecated 请使用 {@link NlpCookingWorkflowServiceImpl}
 */
@Service("aiCookingWorkflowService")  // 改名为 AI 版本，保留备用
@Slf4j
@Deprecated
public class CookingWorkflowServiceImpl implements CookingWorkflowService {

    private final ChatClient chatClient;
    private final String systemPrompt;
    
    @jakarta.annotation.Resource
    private UserTokenService userTokenService;

    /**
     * 服务类型标识
     */
    private static final String SERVICE_TYPE = "cook_assistant";

    /**
     * 依赖关系规则映射
     */
    private static final Map<String, List<String>> DEPENDENCY_RULES = Map.of(
            "炒", List.of("切", "腌", "准备"),
            "煎", List.of("切", "腌", "裹"),
            "炸", List.of("切", "腌", "裹"),
            "炖", List.of("切", "焯"),
            "煮", List.of("切", "洗"),
            "蒸", List.of("切", "腌", "摆")
    );

    public CookingWorkflowServiceImpl(
            @Qualifier("workflowChatClient") ChatClient chatClient,
            @Qualifier("workflowSystemPrompt") String systemPrompt) {
        this.chatClient = chatClient;
        this.systemPrompt = systemPrompt;
    }

    @Override
    public RecipeStepOptimizeResponse optimizeRecipeSteps(Long userId, RecipeStepOptimizeRequest request) {
        long startTime = System.currentTimeMillis();

        // 1. 参数校验
        validateRequest(request);

        // 2. 检查 Token 余额
        if (!userTokenService.checkTokenBalance(userId, 500L)) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "Token余额不足，预计需要500+ Token");
        }

        // 3. 计算原始总耗时
        int originalTotalMinutes = calculateOriginalTotalTime(request.getRecipeGroups());

        // 4. 预处理依赖关系
        Map<String, List<String>> predictedDependencies = analyzeDependencies(request.getRecipeGroups());
        
        // 4.5 构建 stepId → originalOrderIndex 映射（用于后续填充）
        Map<String, Integer> stepIdToOriginalOrder = buildStepIdToOrderMap(request.getRecipeGroups());
        
        // 5. 构建优化请求的 Prompt
        String userPrompt = buildOptimizePrompt(
                request.getRecipeGroups(), 
                request.getParallelLimit(),
                predictedDependencies);

        // 6. 调试输出：显示发送给 AI 的内容
        debugBeforeAiCall(userPrompt, request.getRecipeGroups().size(), request.getParallelLimit());

        // 7. 获取扣减前的余额
        UserTokenAccount accountBefore = userTokenService.getUserTokenAccount(userId);
        Long balanceBefore = accountBefore.getAvailableTokens();

        ChatResponse chatResponse = null;
        TokenUsageRecord usageRecord = new TokenUsageRecord();

        try {
            // 8. 调用 AI 进行优化
            chatResponse = chatClient.prompt()
                    .system(systemPrompt)
                    .user(userPrompt)
                    .call()
                    .chatResponse();

            String aiResponse = chatResponse.getResult().getOutput().getContent();
            ThrowUtils.throwIf(StrUtil.isBlank(aiResponse), ErrorCode.SYSTEM_ERROR, "AI返回结果为空");
            
            log.info("AI步骤优化原始响应长度: {} 字符", aiResponse.length());

            // 9. 提取 Token 使用信息
            var usage = chatResponse.getMetadata().getUsage();
            Long promptTokens = usage != null ? usage.getPromptTokens() : 0L;
            Long completionTokens = usage != null ? usage.getGenerationTokens() : 0L;
            Long totalTokens = usage != null ? usage.getTotalTokens() : 0L;

            log.info("Token 使用 - Prompt: {}, Completion: {}, Total: {}", 
                    promptTokens, completionTokens, totalTokens);

            // 10. 扣减 Token
            UserTokenAccount accountAfter = userTokenService.deductTokens(userId, totalTokens);
            Long balanceAfter = accountAfter.getAvailableTokens();

            // 11. 解析 AI 响应（传入 stepId 映射）
            RecipeStepOptimizeResponse response = parseOptimizeResponse(aiResponse, originalTotalMinutes, stepIdToOriginalOrder);

            // 12. 验证并修正优化顺序（拓扑排序确保依赖关系被满足）
            validateAndFixOptimizedOrder(response.getOptimizedSteps());

            // 12.5 Phase 1 新增：识别操作类型并分配资源
            assignOperationTypesAndResources(response.getOptimizedSteps());

            // 12.6 Phase 1 新增：标记依赖关系类型
            markDependencyTypes(response.getOptimizedSteps());

            // 12.7 Phase 1 新增：验证资源冲突
            validateResourceConflicts(response.getOptimizedSteps());

            // 13. 验证并行约束
            validateParallelConstraints(response.getOptimizedSteps(), request.getParallelLimit());

            // 14. 记录使用详情
            usageRecord.setUserId(userId);
            usageRecord.setServiceType(SERVICE_TYPE);
            usageRecord.setPromptTokens(promptTokens.intValue());
            usageRecord.setCompletionTokens(completionTokens.intValue());
            usageRecord.setTotalTokens(totalTokens.intValue());
            usageRecord.setBeforeBalance(balanceBefore);
            usageRecord.setAfterBalance(balanceAfter);
            usageRecord.setRequestText(truncate(userPrompt, 500));
            usageRecord.setResponseText(truncate(aiResponse, 1000));
            usageRecord.setElapsedMs(System.currentTimeMillis() - startTime);
            usageRecord.setStatus(1); // 成功

            userTokenService.recordTokenUsage(usageRecord);

            // 15. 设置响应时间和 Token 信息
            long responseTime = System.currentTimeMillis() - startTime;
            response.setResponseTime(responseTime);
            response.setPromptTokens(promptTokens);
            response.setCompletionTokens(completionTokens);
            response.setTotalTokens(totalTokens);
            response.setRemainingTokens(balanceAfter);

            log.info("步骤优化完成 - 原始: {}分钟, 优化: {}分钟, 节省: {}分钟, Token: {}, 耗时: {}ms",
                    response.getOriginalTotalMinutes(),
                    response.getOptimizedTotalMinutes(),
                    response.getSavedMinutes(),
                    totalTokens,
                    responseTime);

            return response;

        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("AI步骤优化失败 - userId: {}, error: {}", userId, e.getMessage(), e);

            // 记录失败记录
            usageRecord.setUserId(userId);
            usageRecord.setServiceType(SERVICE_TYPE);
            usageRecord.setRequestText(truncate(userPrompt, 500));
            usageRecord.setStatus(0); // 失败
            usageRecord.setErrorMsg(truncate(e.getMessage(), 500));
            usageRecord.setElapsedMs(System.currentTimeMillis() - startTime);
            userTokenService.recordTokenUsage(usageRecord);

            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "AI步骤优化失败: " + e.getMessage());
        }
    }

    /**
     * 参数校验
     */
    private void validateRequest(RecipeStepOptimizeRequest request) {
        ThrowUtils.throwIf(request == null, ErrorCode.PARAMS_ERROR, "请求参数不能为空");
        
        List<RecipeStepOptimizeRequest.RecipeStepGroup> recipeGroups = request.getRecipeGroups();
        ThrowUtils.throwIf(recipeGroups == null || recipeGroups.isEmpty(),
                ErrorCode.PARAMS_ERROR, "菜谱步骤不能为空");
        ThrowUtils.throwIf(recipeGroups.size() > 5,
                ErrorCode.PARAMS_ERROR, "最多支持同时优化5道菜");
        
        Integer parallelLimit = request.getParallelLimit();
        ThrowUtils.throwIf(parallelLimit == null || parallelLimit < 1 || parallelLimit > 4,
                ErrorCode.PARAMS_ERROR, "并行限制必须在1-4之间");
    }

    /**
     * 计算原始总耗时（所有菜顺序执行）
     */
    private int calculateOriginalTotalTime(List<RecipeStepOptimizeRequest.RecipeStepGroup> recipeGroups) {
        int totalMinutes = 0;
        for (RecipeStepOptimizeRequest.RecipeStepGroup group : recipeGroups) {
            if (group.getSteps() != null) {
                for (RecipeStep step : group.getSteps()) {
                    if (step.getEstMinutes() != null) {
                        totalMinutes += step.getEstMinutes();
                    }
                }
            }
        }
        return totalMinutes;
    }

    /**
     * 预处理：分析步骤的依赖关系
     */
    private Map<String, List<String>> analyzeDependencies(List<RecipeStepOptimizeRequest.RecipeStepGroup> recipeGroups) {
        Map<String, List<String>> dependencies = new HashMap<>();

        for (RecipeStepOptimizeRequest.RecipeStepGroup group : recipeGroups) {
            if (group.getSteps() == null) continue;

            List<RecipeStep> steps = group.getSteps();
            for (int i = 0; i < steps.size(); i++) {
                RecipeStep step = steps.get(i);
                String stepId = step.getId().toString();
                List<String> deps = new ArrayList<>();

                // 基于规则判断依赖
                String title = step.getTitle();
                for (Map.Entry<String, List<String>> rule : DEPENDENCY_RULES.entrySet()) {
                    if (title.contains(rule.getKey())) {
                        // 查找前面是否有匹配的依赖步骤
                        for (int j = 0; j < i; j++) {
                            RecipeStep prevStep = steps.get(j);
                            for (String depKeyword : rule.getValue()) {
                                if (prevStep.getTitle().contains(depKeyword)) {
                                    deps.add(prevStep.getId().toString());
                                    break;
                                }
                            }
                        }
                    }
                }

                // 同一菜谱内，后面的步骤通常依赖前面的步骤
                if (i > 0 && deps.isEmpty()) {
                    deps.add(steps.get(i - 1).getId().toString());
                }

                if (!deps.isEmpty()) {
                    dependencies.put(stepId, deps);
                }
            }
        }

        log.info("预分析依赖关系: {} 个步骤有依赖", dependencies.size());
        return dependencies;
    }

    /**
     * 构建 stepId → originalOrderIndex 映射
     * 用于在解析 AI 响应时填充每个步骤的原始顺序
     */
    private Map<String, Integer> buildStepIdToOrderMap(List<RecipeStepOptimizeRequest.RecipeStepGroup> recipeGroups) {
        Map<String, Integer> stepIdToOrder = new HashMap<>();
        
        for (RecipeStepOptimizeRequest.RecipeStepGroup group : recipeGroups) {
            if (group.getSteps() != null) {
                for (RecipeStep step : group.getSteps()) {
                    String stepId = step.getId().toString();
                    Integer originalOrder = step.getOrderIndex();
                    stepIdToOrder.put(stepId, originalOrder);
                }
            }
        }
        
        log.info("构建 stepId 映射: {} 个步骤", stepIdToOrder.size());
        return stepIdToOrder;
    }

    /**
     * 构建步骤优化的 Prompt
     */
    private String buildOptimizePrompt(
            List<RecipeStepOptimizeRequest.RecipeStepGroup> recipeGroups,
            Integer parallelLimit,
            Map<String, List<String>> predictedDependencies) {

        StringBuilder prompt = new StringBuilder();

        prompt.append("【任务】同时准备 ").append(recipeGroups.size()).append(" 道菜，");
        prompt.append("灶台限制: ").append(parallelLimit).append(" 个\n\n");

        prompt.append("【菜谱步骤】\n");
        for (RecipeStepOptimizeRequest.RecipeStepGroup group : recipeGroups) {
            prompt.append("\n## ").append(group.getRecipeName())
                    .append(" (recipeId: ").append(group.getRecipeId()).append(")\n");

            if (group.getSteps() != null) {
                for (RecipeStep step : group.getSteps()) {
                    prompt.append("- 步骤 ").append(step.getOrderIndex())
                            .append(": ").append(step.getTitle())
                            .append(" | ").append(step.getNote())
                            .append(" | ").append(step.getEstMinutes()).append("分钟")
                            .append(" | stepId: ").append(step.getId());
                    
                    if (step.getParallelizable() != null && step.getParallelizable() == 1) {
                        prompt.append(" | 可并行");
                    }
                    prompt.append("\n");
                }
            }
        }

        // 添加预分析的依赖关系提示
        if (!predictedDependencies.isEmpty()) {
            prompt.append("\n【预分析依赖】\n");
            for (Map.Entry<String, List<String>> entry : predictedDependencies.entrySet()) {
                prompt.append("步骤 ").append(entry.getKey())
                        .append(" 依赖: ").append(String.join(", ", entry.getValue())).append("\n");
            }
        }

        prompt.append("\n【优化目标】\n");
        prompt.append("1. 最小化总耗时\n");
        prompt.append("2. 合理安排并行（耗时长的优先开始）\n");
        prompt.append("3. 尊重依赖关系（如：切菜→炒菜）\n");
        prompt.append("4. 避免食材久置（切好后尽快烹饪）\n");
        prompt.append("5. 趁热食用的菜最后完成\n\n");
        
        prompt.append("请返回严格的 JSON 格式，不要包含任何其他文字或 markdown 标记。");

        return prompt.toString();
    }

    /**
     * 调试输出：AI 调用前
     */
    private void debugBeforeAiCall(String userPrompt, int recipeCount, int parallelLimit) {
        log.info("==================== 步骤优化 AI 调用前 ====================");
        log.info("菜谱数量: {}", recipeCount);
        log.info("并行限制: {} 个灶台", parallelLimit);
        log.info("System Prompt 长度: {} 字符", systemPrompt.length());
        log.info("User Prompt 长度: {} 字符", userPrompt.length());
        log.info("---------- System Prompt ----------");
        log.info("{}", systemPrompt);
        log.info("---------- User Prompt (前500字符) ----------");
        log.info("{}", truncate(userPrompt, 500));
        log.info("==================== 调试信息结束 ====================");
    }

    /**
     * 解析 AI 返回的优化结果（增强版：支持更鲁棒的 JSON 提取）
     * 
     * @param aiResponse AI 的原始响应文本
     * @param originalTotalMinutes 原始总耗时（分钟）
     * @param stepIdToOriginalOrder stepId → originalOrderIndex 映射
     * @return 解析后的优化响应
     */
    private RecipeStepOptimizeResponse parseOptimizeResponse(
            String aiResponse, 
            int originalTotalMinutes,
            Map<String, Integer> stepIdToOriginalOrder) {
        try {
            // 1. 清理 markdown 代码块标记
            String cleanedResponse = cleanMarkdownCodeBlock(aiResponse);

            // 2. 使用正则表达式提取 JSON（防止 AI 在前后加了说明文字）
            String jsonString = extractJsonFromText(cleanedResponse);

            log.info("提取的 JSON 长度: {} 字符", jsonString.length());

            // 3. 解析 JSON
            JSONObject jsonObject = JSONUtil.parseObj(jsonString);

            RecipeStepOptimizeResponse response = new RecipeStepOptimizeResponse();
            response.setOriginalTotalMinutes(originalTotalMinutes);
            response.setOptimizedTotalMinutes(jsonObject.getInt("optimizedTotalMinutes"));
            response.setSavedMinutes(jsonObject.getInt("savedMinutes"));
            response.setSuggestion(jsonObject.getStr("suggestion"));

            // 4. 解析优化后的步骤
            JSONArray stepsArray = jsonObject.getJSONArray("optimizedSteps");
            List<RecipeStepOptimizeResponse.OptimizedStep> optimizedSteps = new ArrayList<>();

            for (int i = 0; i < stepsArray.size(); i++) {
                JSONObject stepJson = stepsArray.getJSONObject(i);
                RecipeStepOptimizeResponse.OptimizedStep step = new RecipeStepOptimizeResponse.OptimizedStep();

                String stepId = stepJson.getStr("stepId");
                step.setStepId(stepId);
                step.setRecipeId(stepJson.getStr("recipeId"));
                step.setRecipeName(stepJson.getStr("recipeName"));
                step.setTitle(stepJson.getStr("title"));
                step.setNote(stepJson.getStr("note"));
                step.setEstMinutes(stepJson.getInt("estMinutes"));
                
                // 从映射中获取原始 orderIndex
                Integer originalOrder = stepIdToOriginalOrder.get(stepId);
                step.setOriginalOrderIndex(originalOrder);
                
                step.setOptimizedOrder(stepJson.getInt("optimizedOrder"));
                step.setStartMinute(stepJson.getInt("startMinute"));
                step.setEndMinute(stepJson.getInt("endMinute"));
                step.setParallelGroup(stepJson.getInt("parallelGroup"));
                step.setCanParallel(stepJson.getBool("canParallel"));

                // 解析依赖关系
                JSONArray depsArray = stepJson.getJSONArray("dependencies");
                if (depsArray != null) {
                    List<String> dependencies = new ArrayList<>();
                    for (int j = 0; j < depsArray.size(); j++) {
                        dependencies.add(depsArray.getStr(j));
                    }
                    step.setDependencies(dependencies);
                }

                optimizedSteps.add(step);
            }

            response.setOptimizedSteps(optimizedSteps);
            
            log.info("成功解析 {} 个优化步骤", optimizedSteps.size());
            
            return response;

        } catch (Exception e) {
            log.error("解析AI优化结果失败，原始响应: {}", aiResponse, e);
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "AI返回结果格式错误: " + e.getMessage());
        }
    }

    /**
     * 清理 markdown 代码块标记
     */
    private String cleanMarkdownCodeBlock(String text) {
        String cleaned = text.trim();
        
        // 移除 ```json 开头
        if (cleaned.startsWith("```json")) {
            cleaned = cleaned.substring(7);
        } else if (cleaned.startsWith("```")) {
            cleaned = cleaned.substring(3);
        }
        
        // 移除 ``` 结尾
        if (cleaned.endsWith("```")) {
            cleaned = cleaned.substring(0, cleaned.length() - 3);
        }
        
        return cleaned.trim();
    }

    /**
     * 从文本中提取 JSON（使用正则表达式）
     */
    private String extractJsonFromText(String text) {
        // 尝试匹配完整的 JSON 对象（支持嵌套）
        Pattern pattern = Pattern.compile("\\{(?:[^{}]|\\{[^{}]*\\})*\\}", Pattern.DOTALL);
        Matcher matcher = pattern.matcher(text);
        
        if (matcher.find()) {
            return matcher.group();
        }
        
        // 如果没找到，返回原文本
        return text;
    }

    /**
     * 验证并修正优化顺序（使用拓扑排序确保依赖关系被满足）
     * 
     * 问题：AI 返回的 optimizedOrder 可能违反依赖约束
     * 例如：步骤A依赖步骤B，但 A.order < B.order
     * 
     * 解决：使用 Kahn 算法进行拓扑排序，重新计算正确的 optimizedOrder
     */
    private void validateAndFixOptimizedOrder(List<RecipeStepOptimizeResponse.OptimizedStep> steps) {
        if (steps == null || steps.isEmpty()) {
            return;
        }

        log.info("开始验证并修正优化顺序...");

        // 1. 构建依赖图和入度表
        Map<String, List<String>> graph = new HashMap<>();  // stepId -> [依赖此步骤的步骤列表]
        Map<String, Integer> inDegree = new HashMap<>();     // stepId -> 入度（被依赖的次数）
        Map<String, RecipeStepOptimizeResponse.OptimizedStep> stepMap = new HashMap<>();

        // 初始化
        for (RecipeStepOptimizeResponse.OptimizedStep step : steps) {
            String stepId = step.getStepId();
            graph.put(stepId, new ArrayList<>());
            inDegree.put(stepId, 0);
            stepMap.put(stepId, step);
        }

        // 建立依赖关系
        for (RecipeStepOptimizeResponse.OptimizedStep step : steps) {
            String stepId = step.getStepId();
            List<String> dependencies = step.getDependencies();
            
            if (dependencies != null && !dependencies.isEmpty()) {
                for (String depId : dependencies) {
                    // step 依赖 depId，即 depId → step
                    if (graph.containsKey(depId)) {
                        graph.get(depId).add(stepId);
                        inDegree.put(stepId, inDegree.get(stepId) + 1);
                    } else {
                        log.warn("步骤 {} 依赖的步骤 {} 不存在", stepId, depId);
                    }
                }
            }
        }

        // 2. Kahn 算法进行拓扑排序
        Queue<String> queue = new LinkedList<>();
        
        // 找到所有入度为0的节点（没有依赖的步骤）
        for (Map.Entry<String, Integer> entry : inDegree.entrySet()) {
            if (entry.getValue() == 0) {
                queue.offer(entry.getKey());
            }
        }

        int newOrder = 0;
        int processedCount = 0;
        List<String> sortedStepIds = new ArrayList<>();

        while (!queue.isEmpty()) {
            String stepId = queue.poll();
            RecipeStepOptimizeResponse.OptimizedStep step = stepMap.get(stepId);
            
            // 保存旧的 order 用于日志
            Integer oldOrder = step.getOptimizedOrder();
            
            // 设置新的 optimizedOrder
            step.setOptimizedOrder(newOrder);
            sortedStepIds.add(stepId);
            
            if (oldOrder != null && !oldOrder.equals(newOrder)) {
                log.info("修正步骤 [{}] 的顺序: {} → {}", step.getTitle(), oldOrder, newOrder);
            }
            
            newOrder++;
            processedCount++;

            // 更新依赖此步骤的其他步骤的入度
            for (String nextStepId : graph.get(stepId)) {
                int newInDegree = inDegree.get(nextStepId) - 1;
                inDegree.put(nextStepId, newInDegree);
                
                // 如果入度变为0，加入队列
                if (newInDegree == 0) {
                    queue.offer(nextStepId);
                }
            }
        }

        // 3. 检测循环依赖
        if (processedCount < steps.size()) {
            log.error("❌ 检测到循环依赖！已处理 {} 个步骤，总共 {} 个步骤", processedCount, steps.size());
            
            // 找出未处理的步骤（这些步骤形成了循环）
            List<String> unprocessedSteps = steps.stream()
                    .map(RecipeStepOptimizeResponse.OptimizedStep::getStepId)
                    .filter(id -> !sortedStepIds.contains(id))
                    .collect(Collectors.toList());
            
            log.error("形成循环的步骤: {}", unprocessedSteps.stream()
                    .map(id -> stepMap.get(id).getTitle())
                    .collect(Collectors.joining(", ")));
            
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "步骤依赖关系存在循环，无法优化");
        }

        log.info("✅ 优化顺序验证完成，共处理 {} 个步骤", processedCount);
        
        // 4. 按新的 optimizedOrder 重新排序步骤列表（方便后续使用）
        steps.sort(Comparator.comparingInt(RecipeStepOptimizeResponse.OptimizedStep::getOptimizedOrder));
    }

    /**
     * 验证并行约束（确保不超过灶台限制）
     */
    private void validateParallelConstraints(List<RecipeStepOptimizeResponse.OptimizedStep> steps, int parallelLimit) {
        if (steps == null || steps.isEmpty()) {
            return;
        }

        // 统计每个时间段的并行步骤数（以5分钟为单位）
        Map<Integer, List<RecipeStepOptimizeResponse.OptimizedStep>> timeSlots = new HashMap<>();
        
        for (RecipeStepOptimizeResponse.OptimizedStep step : steps) {
            int startSlot = step.getStartMinute() / 5;
            int endSlot = (step.getEndMinute() - 1) / 5;
            
            for (int slot = startSlot; slot <= endSlot; slot++) {
                timeSlots.computeIfAbsent(slot, k -> new ArrayList<>()).add(step);
            }
        }

        // 检查是否有超过限制的时间段
        List<String> violations = new ArrayList<>();
        for (Map.Entry<Integer, List<RecipeStepOptimizeResponse.OptimizedStep>> entry : timeSlots.entrySet()) {
            int slot = entry.getKey();
            List<RecipeStepOptimizeResponse.OptimizedStep> parallelSteps = entry.getValue();
            
            if (parallelSteps.size() > parallelLimit) {
                String stepTitles = parallelSteps.stream()
                        .map(RecipeStepOptimizeResponse.OptimizedStep::getTitle)
                        .collect(Collectors.joining(", "));
                
                String violation = String.format("时间段 %d-%d 分钟有 %d 个并行步骤（%s），超过限制 %d",
                        slot * 5, (slot + 1) * 5, parallelSteps.size(), stepTitles, parallelLimit);
                
                violations.add(violation);
                log.warn(violation);
            }
        }

        if (!violations.isEmpty()) {
            log.warn("⚠️ 发现 {} 个并行约束违规", violations.size());
            // 可以选择抛出异常或仅记录警告
            // throw new BusinessException(ErrorCode.SYSTEM_ERROR, "AI返回的优化方案违反并行约束");
        } else {
            log.info("✅ 并行约束验证通过");
        }
    }

    /**
     * Phase 1 新增：识别操作类型并分配资源
     */
    private void assignOperationTypesAndResources(List<RecipeStepOptimizeResponse.OptimizedStep> steps) {
        log.info("======== 🔍 开始识别操作类型并分配资源 ========");
        log.info("总步骤数: {}", steps.size());
        
        // 先输出 AI 返回的原始时间安排
        log.info("\n📊 AI 返回的原始时间安排:");
        for (RecipeStepOptimizeResponse.OptimizedStep step : steps) {
            log.info("   步骤: {} | 时间: {}分-{}分 | 时长: {}分钟", 
                step.getTitle(), step.getStartMinute(), step.getEndMinute(), step.getEstMinutes());
        }
        
        for (RecipeStepOptimizeResponse.OptimizedStep step : steps) {
            // 1. 识别操作类型
            String operationType = detectOperationType(step.getTitle());
            step.setOperationType(operationType);
            
            // 2. 根据操作类型分配资源
            assignResource(step, steps);
            
            log.info("✅ 步骤 [{}] - 操作: {}, 资源: {}-{}, 时间: {}-{}分", 
                step.getTitle(), operationType, step.getResourceType(), step.getResourceId(),
                step.getStartMinute(), step.getEndMinute());
        }
        
        // 输出资源分配汇总
        log.info("\n📊 资源分配汇总:");
        Map<String, List<String>> resourceMap = new java.util.HashMap<>();
        for (RecipeStepOptimizeResponse.OptimizedStep step : steps) {
            String key = step.getResourceType() + "-" + step.getResourceId();
            resourceMap.computeIfAbsent(key, k -> new java.util.ArrayList<>())
                .add(String.format("%s(%d-%d分)", step.getTitle(), step.getStartMinute(), step.getEndMinute()));
        }
        resourceMap.forEach((resource, tasks) -> {
            log.info("   {} : {} 个任务", resource, tasks.size());
            tasks.forEach(task -> log.info("      - {}", task));
        });
        
        log.info("======== ✅ 操作类型识别和资源分配完成 ========\n");
    }
    
    /**
     * 识别操作类型
     */
    private String detectOperationType(String title) {
        if (title == null) {
            return "prep";
        }
        
        // 优先级从高到低匹配
        if (title.contains("切") || title.contains("剁") || title.contains("片") || title.contains("丝")) {
            return "cut";
        }
        if (title.contains("洗") || title.contains("浸") || title.contains("泡")) {
            return "wash";
        }
        if (title.contains("炒") || title.contains("煎") || title.contains("炸")) {
            return "fry";
        }
        if (title.contains("炖") || title.contains("焖") || title.contains("煲")) {
            return "stew";
        }
        if (title.contains("煮") || title.contains("焯") || title.contains("汆")) {
            return "boil";
        }
        if (title.contains("蒸")) {
            return "steam";
        }
        if (title.contains("腌") || title.contains("拌") || title.contains("调")) {
            return "prep";
        }
        
        return "prep";  // 默认为准备工作
    }
    
    /**
     * 分配资源（改进版：避免时间冲突）
     */
    private void assignResource(RecipeStepOptimizeResponse.OptimizedStep step, 
                                 List<RecipeStepOptimizeResponse.OptimizedStep> allSteps) {
        String operationType = step.getOperationType();
        int startMinute = step.getStartMinute();
        int endMinute = step.getEndMinute();
        
        switch (operationType) {
            case "cut":
                // 切菜使用案板
                step.setResourceType("cutting");
                step.setResourceId(0);
                // 检查案板冲突，如果冲突则调整时间或标记
                if (isResourceBusy("cutting", 0, startMinute, endMinute, allSteps, step.getStepId())) {
                    log.warn("案板资源冲突：任务 [{}] 在 {}-{} 分钟", step.getTitle(), startMinute, endMinute);
                }
                break;
                
            case "fry":
            case "boil":
            case "steam":
            case "stew":
                // 烹饪操作使用灶台
                step.setResourceType("stove");
                step.setResourceId(assignStove(step, allSteps));
                break;
                
            case "wash":
            case "prep":
                // 洗涤和准备工作属于人工操作
                step.setResourceType("worker");
                step.setResourceId(0);
                // 检查人工资源冲突
                if (isResourceBusy("worker", 0, startMinute, endMinute, allSteps, step.getStepId())) {
                    log.warn("人工资源冲突：任务 [{}] 在 {}-{} 分钟", step.getTitle(), startMinute, endMinute);
                }
                break;
                
            default:
                // 未知类型归为自由任务
                step.setResourceType("free");
                step.setResourceId(0);
        }
    }
    
    /**
     * 检查指定资源在指定时间段是否被占用
     */
    private boolean isResourceBusy(String resourceType, Integer resourceId, 
                                    int startMinute, int endMinute,
                                    List<RecipeStepOptimizeResponse.OptimizedStep> allSteps,
                                    String excludeStepId) {
        for (RecipeStepOptimizeResponse.OptimizedStep step : allSteps) {
            // 跳过当前步骤
            if (step.getStepId().equals(excludeStepId)) {
                continue;
            }
            
            // 跳过还未分配资源的步骤
            if (step.getResourceType() == null || step.getResourceId() == null) {
                continue;
            }
            
            // 检查是否是同一资源
            if (!step.getResourceType().equals(resourceType) || 
                !step.getResourceId().equals(resourceId)) {
                continue;
            }
            
            // 检查时间是否重叠
            // 重叠条件：A的开始 < B的结束 AND A的结束 > B的开始
            int stepStart = step.getStartMinute();
            int stepEnd = step.getEndMinute();
            
            if (startMinute < stepEnd && endMinute > stepStart) {
                return true;  // 时间重叠，资源被占用
            }
        }
        
        return false;
    }
    
    /**
     * 分配灶台编号（1或2）
     */
    private Integer assignStove(RecipeStepOptimizeResponse.OptimizedStep step, 
                                 List<RecipeStepOptimizeResponse.OptimizedStep> allSteps) {
        int startMinute = step.getStartMinute();
        int endMinute = step.getEndMinute();
        
        // 使用通用方法检查灶台1和灶台2在这个时间段是否被占用
        boolean stove1Busy = isResourceBusy("stove", 1, startMinute, endMinute, allSteps, step.getStepId());
        boolean stove2Busy = isResourceBusy("stove", 2, startMinute, endMinute, allSteps, step.getStepId());
        
        if (!stove1Busy) {
            return 1;
        }
        if (!stove2Busy) {
            return 2;
        }
        
        // 如果两个灶台都忙，选择结束时间更早的那个（简化版）
        // Phase 2 可以优化为更智能的负载均衡
        log.warn("时间段 {}-{} 两个灶台都被占用，任务 [{}] 可能存在冲突", 
            startMinute, endMinute, step.getTitle());
        return 1;  // 默认返回灶台1
    }
    
    /**
     * @deprecated 使用通用方法 isResourceBusy 替代
     * 检查指定灶台在指定时间段是否被占用
     */
    @Deprecated
    private boolean isStoveBusy(int stoveId, int startMinute, int endMinute, 
                                List<RecipeStepOptimizeResponse.OptimizedStep> allSteps) {
        return isResourceBusy("stove", stoveId, startMinute, endMinute, allSteps, null);
    }
    
    /**
     * Phase 1 新增：标记依赖关系类型
     */
    private void markDependencyTypes(List<RecipeStepOptimizeResponse.OptimizedStep> steps) {
        log.info("开始标记依赖关系类型...");
        
        Map<String, RecipeStepOptimizeResponse.OptimizedStep> stepMap = steps.stream()
                .collect(Collectors.toMap(RecipeStepOptimizeResponse.OptimizedStep::getStepId, s -> s));
        
        for (RecipeStepOptimizeResponse.OptimizedStep step : steps) {
            if (step.getDependencies() != null && !step.getDependencies().isEmpty()) {
                // 简单规则：如果依赖的步骤 canParallel=true，则为 soft，否则为 hard
                String firstDepId = step.getDependencies().get(0);
                RecipeStepOptimizeResponse.OptimizedStep depStep = stepMap.get(firstDepId);
                
                if (depStep != null && Boolean.TRUE.equals(depStep.getCanParallel())) {
                    step.setDependencyType("soft");
                    log.debug("步骤 [{}] 依赖 [{}]，类型: soft（可并行开始）", 
                        step.getTitle(), depStep.getTitle());
                } else {
                    step.setDependencyType("hard");
                    log.debug("步骤 [{}] 依赖 [{}]，类型: hard（必须等待）", 
                        step.getTitle(), depStep != null ? depStep.getTitle() : firstDepId);
                }
            }
        }
        
        log.info("✅ 依赖关系类型标记完成");
    }
    
    /**
     * Phase 1 新增：验证资源冲突
     */
    private void validateResourceConflicts(List<RecipeStepOptimizeResponse.OptimizedStep> steps) {
        log.info("开始验证资源冲突...");
        
        // 统计每个时间点每个资源的占用情况
        Map<String, List<RecipeStepOptimizeResponse.OptimizedStep>> timeResourceMap = new HashMap<>();
        
        for (RecipeStepOptimizeResponse.OptimizedStep step : steps) {
            int startMinute = step.getStartMinute();
            int endMinute = step.getEndMinute();
            
            // 对于每一分钟，记录资源占用
            for (int t = startMinute; t < endMinute; t++) {
                String key = t + "-" + step.getResourceType() + "-" + step.getResourceId();
                timeResourceMap.computeIfAbsent(key, k -> new ArrayList<>()).add(step);
            }
        }
        
        // 检查冲突
        List<String> conflicts = new ArrayList<>();
        for (Map.Entry<String, List<RecipeStepOptimizeResponse.OptimizedStep>> entry : timeResourceMap.entrySet()) {
            if (entry.getValue().size() > 1) {
                String[] parts = entry.getKey().split("-");
                int minute = Integer.parseInt(parts[0]);
                String resourceType = parts[1];
                String resourceId = parts[2];
                
                String taskTitles = entry.getValue().stream()
                        .map(RecipeStepOptimizeResponse.OptimizedStep::getTitle)
                        .collect(Collectors.joining(", "));
                
                String conflict = String.format("时间 %d 分钟，资源 %s-%s 被多个任务占用: %s",
                        minute, resourceType, resourceId, taskTitles);
                
                conflicts.add(conflict);
                log.warn("⚠️ {}", conflict);
            }
        }
        
        if (!conflicts.isEmpty()) {
            log.warn("⚠️ 发现 {} 个资源冲突（Phase 1 暂时允许，仅记录警告）", conflicts.size());
            // Phase 1: 暂时不抛异常，允许资源冲突以便验证甘特图展示
            // TODO Phase 2: 优化资源分配算法，确保无冲突
            // throw new BusinessException(ErrorCode.SYSTEM_ERROR, 
            //     "资源冲突：" + conflicts.get(0) + "（共" + conflicts.size() + "个冲突）");
        } else {
            log.info("✅ 资源冲突验证通过，无冲突");
        }
    }

    /**
     * 截断文本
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
}
