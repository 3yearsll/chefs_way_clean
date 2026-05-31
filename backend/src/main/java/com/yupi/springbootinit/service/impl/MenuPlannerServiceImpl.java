package com.yupi.springbootinit.service.impl;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.yupi.springbootinit.common.ErrorCode;
import com.yupi.springbootinit.exception.BusinessException;
import com.yupi.springbootinit.exception.ThrowUtils;
import com.yupi.springbootinit.model.dto.ai.MenuSuggestRequest;
import com.yupi.springbootinit.model.dto.ai.MenuSuggestResponse;
import com.yupi.springbootinit.model.entity.TokenUsageRecord;
import com.yupi.springbootinit.rag.service.RagEnhancedService;
import com.yupi.springbootinit.model.entity.UserTokenAccount;
import com.yupi.springbootinit.service.MenuPlannerService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.yupi.springbootinit.model.entity.Recipe;
import com.yupi.springbootinit.service.RecipeService;
import com.yupi.springbootinit.service.UserTokenService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import jakarta.annotation.Resource;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * 菜单规划服务实现
 * 基于 AI 的智能菜单推荐
 *
 * @author cxw
 */
@Service
@Slf4j
public class MenuPlannerServiceImpl implements MenuPlannerService {

    private final ChatClient chatClient;
    private final String systemPrompt;

    @Resource
    private UserTokenService userTokenService;

    @Resource
    private RecipeService recipeService;

    /**
     * RAG 增强服务（可选，仅当 rag.enabled=true 时注入）
     */
    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private RagEnhancedService ragEnhancedService;

    /**
     * 服务类型标识
     */
    private static final String SERVICE_TYPE = "menu_suggest";

    public MenuPlannerServiceImpl(
            @Qualifier("menuPlannerChatClient") ChatClient chatClient,
            @Qualifier("menuSuggestSystemPrompt") String systemPrompt) {
        this.chatClient = chatClient;
        this.systemPrompt = systemPrompt;
    }

    @Override
    public MenuSuggestResponse suggestMenu(Long userId, MenuSuggestRequest request) {
        long startTime = System.currentTimeMillis();

        // 1. 参数校验
        validateRequest(request);

        // 1.1 校验用户菜谱数量（保险机制）
        long recipeCount = recipeService.count(new LambdaQueryWrapper<Recipe>().eq(Recipe::getUserId, userId));
        if (recipeCount < 10) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "您的菜谱数量不足10道，无法使用智能菜单规划功能");
        }

        // 2. 检查 Token 余额
        if (!userTokenService.checkTokenBalance(userId, 300L)) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "Token余额不足，预计需要300+ Token");
        }

        // 3. 构建 User Prompt
        String userPrompt = buildSuggestPrompt(request);

        // 4. RAG 增强：根据场景检索相关菜谱
        String ragContext = "";
        if (ragEnhancedService != null) {
            try {
                // 基于场景描述检索相关菜谱
                ragContext = ragEnhancedService.buildContext(request.getScene(), 5);
                if (!ragContext.isEmpty()) {
                    log.info("RAG 检索到相关菜谱上下文，长度: {} 字符", ragContext.length());
                }
            } catch (Exception e) {
                log.warn("RAG 检索失败，继续使用普通模式: {}", e.getMessage());
            }
        }

        // 5. 调试输出
        debugBeforeAiCall(userPrompt, request);

        // 6. 获取扣减前的余额
        UserTokenAccount accountBefore = userTokenService.getUserTokenAccount(userId);
        Long balanceBefore = accountBefore.getAvailableTokens();

        ChatResponse chatResponse = null;
        TokenUsageRecord usageRecord = new TokenUsageRecord();

        try {
            // 7. 构建增强后的用户消息（如果有 RAG 上下文）
            String enhancedUserPrompt = userPrompt;
            if (!ragContext.isEmpty()) {
                enhancedUserPrompt = "【参考菜谱资料（来自向量库检索）】\n" + ragContext + "\n\n" + userPrompt;
                log.info("已使用 RAG 增强用户消息");
            }

            // 8. 调用 AI 进行推荐
            chatResponse = chatClient.prompt()
                    .system(systemPrompt)
                    .user(enhancedUserPrompt)
                    .call()
                    .chatResponse();

            String aiResponse = chatResponse.getResult().getOutput().getContent();
            ThrowUtils.throwIf(StrUtil.isBlank(aiResponse), ErrorCode.SYSTEM_ERROR, "AI返回结果为空");

            log.info("AI菜单推荐原始响应长度: {} 字符", aiResponse.length());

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

            // 11. 解析 AI 响应
            MenuSuggestResponse response = parseMenuResponse(aiResponse);

            // 12. 记录使用详情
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

            // 13. 设置响应时间和 Token 信息
            long responseTime = System.currentTimeMillis() - startTime;
            response.setResponseTime(responseTime);
            response.setPromptTokens(promptTokens);
            response.setCompletionTokens(completionTokens);
            response.setTotalTokens(totalTokens);
            response.setRemainingTokens(balanceAfter);

            log.info("菜单推荐完成 - 推荐{}道菜, Token: {}, 耗时: {}ms",
                    response.getItems().size(), totalTokens, responseTime);

            return response;

        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("AI菜单推荐失败 - userId: {}, error: {}", userId, e.getMessage(), e);

            // 记录失败记录
            usageRecord.setUserId(userId);
            usageRecord.setServiceType(SERVICE_TYPE);
            usageRecord.setRequestText(truncate(userPrompt, 500));
            usageRecord.setStatus(0); // 失败
            usageRecord.setErrorMsg(truncate(e.getMessage(), 500));
            usageRecord.setElapsedMs(System.currentTimeMillis() - startTime);
            userTokenService.recordTokenUsage(usageRecord);

            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "AI菜单推荐失败: " + e.getMessage());
        }
    }

    /**
     * 参数校验
     */
    private void validateRequest(MenuSuggestRequest request) {
        ThrowUtils.throwIf(request == null, ErrorCode.PARAMS_ERROR, "请求参数不能为空");
        ThrowUtils.throwIf(StrUtil.isBlank(request.getScene()), ErrorCode.PARAMS_ERROR, "场景描述不能为空");
        ThrowUtils.throwIf(request.getPeople() == null || request.getPeople() < 1 || request.getPeople() > 10,
                ErrorCode.PARAMS_ERROR, "用餐人数必须在1-10之间");
        ThrowUtils.throwIf(request.getCount() != null && (request.getCount() < 1 || request.getCount() > 8),
                ErrorCode.PARAMS_ERROR, "菜品数量必须在1-8之间");
        
        // 核心校验：用户菜谱必须传入且数量 >= 10
        ThrowUtils.throwIf(request.getUserRecipes() == null || request.getUserRecipes().isEmpty(),
                ErrorCode.PARAMS_ERROR, "请先添加菜谱到您的知识库");
        
        int recipeCount = request.getUserRecipes().size();
        ThrowUtils.throwIf(recipeCount < 10,
                ErrorCode.OPERATION_ERROR, 
                String.format("您的菜谱库只有 %d 道菜，至少需要 10 道菜才能使用智能菜单规划功能。" +
                        "建议先学习更多菜谱，丰富您的烹饪技能！", recipeCount));
        
        log.info("菜谱库校验通过 - 用户拥有 {} 道菜谱", recipeCount);
    }

    /**
     * 构建菜单推荐的 Prompt
     */
    private String buildSuggestPrompt(MenuSuggestRequest request) {
        StringBuilder prompt = new StringBuilder();

        // 基本信息
        prompt.append("【用餐场景】").append(request.getScene()).append("\n");
        prompt.append("【用餐人数】").append(request.getPeople()).append("人\n");
        prompt.append("【需要菜品】").append(request.getCount() != null ? request.getCount() : 4).append("道\n");

        if (request.getTargetMinutes() != null) {
            prompt.append("【时间限制】总烹饪时长控制在 ").append(request.getTargetMinutes()).append(" 分钟以内\n");
        }

        // 用户菜谱库（核心：必须从这些菜中选择）
        prompt.append("\n【用户已掌握的菜谱】\n");
        for (MenuSuggestRequest.UserRecipe recipe : request.getUserRecipes()) {
            prompt.append("- ID:").append(recipe.getId())
                  .append(" | ").append(recipe.getName());
            
            if (recipe.getTags() != null && !recipe.getTags().isEmpty()) {
                prompt.append(" | 标签:").append(String.join(",", recipe.getTags()));
            }
            if (recipe.getTotalTime() != null) {
                prompt.append(" | 时长:").append(recipe.getTotalTime()).append("分钟");
            }
            prompt.append("\n");
        }
        
        prompt.append("\n⚠️ 【重要要求】必须只从上述菜谱中选择，不要推荐用户不会做的菜！\n");
        prompt.append("推荐时请在返回的 JSON 中包含菜谱的 ID（matchedLocalRecipeId 字段）\n\n");

        // 饮食偏好
        if (request.getPreferences() != null) {
            MenuSuggestRequest.Preferences prefs = request.getPreferences();
            if (prefs.getAvoid() != null && !prefs.getAvoid().isEmpty()) {
                prompt.append("【忌口】").append(String.join("、", prefs.getAvoid())).append("\n");
            }
            if (prefs.getTaste() != null && !prefs.getTaste().isEmpty()) {
                prompt.append("【口味偏好】").append(String.join("、", prefs.getTaste())).append("\n");
            }
            if (prefs.getMethods() != null && !prefs.getMethods().isEmpty()) {
                prompt.append("【烹饪方式】").append(String.join("、", prefs.getMethods())).append("\n");
            }
        }

        // 替换模式的额外约束
        if (request.getExclude() != null && !request.getExclude().isEmpty()) {
            prompt.append("【排除菜品】不要推荐：").append(String.join("、", request.getExclude())).append("\n");
        }

        if (request.getCurrentMenu() != null && !request.getCurrentMenu().isEmpty()) {
            prompt.append("【已有菜品】当前菜单包含：").append(String.join("、", request.getCurrentMenu()))
                    .append("\n请避免推荐相同类型或食材重复的菜\n");
        }

        prompt.append("\n请严格从用户菜谱库中选择合适的菜品，并按 JSON 格式返回。");

        return prompt.toString();
    }

    /**
     * 调试输出：AI 调用前
     */
    private void debugBeforeAiCall(String userPrompt, MenuSuggestRequest request) {
        log.info("==================== 菜单推荐 AI 调用前 ====================");
        log.info("场景: {}", request.getScene());
        log.info("人数: {}", request.getPeople());
        log.info("菜品数: {}", request.getCount() != null ? request.getCount() : 4);
        log.info("System Prompt 长度: {} 字符", systemPrompt.length());
        log.info("User Prompt 长度: {} 字符", userPrompt.length());
        log.info("---------- User Prompt ----------");
        log.info("{}", userPrompt);
        log.info("==================== 调试信息结束 ====================");
    }

    /**
     * 解析 AI 返回的菜单推荐
     */
    private MenuSuggestResponse parseMenuResponse(String aiResponse) {
        try {
            // 1. 清理 markdown 代码块标记
            String cleanedResponse = cleanMarkdownCodeBlock(aiResponse);

            // 2. 使用正则表达式提取 JSON
            String jsonString = extractJsonFromText(cleanedResponse);

            log.info("提取的 JSON 长度: {} 字符", jsonString.length());

            // 3. 解析 JSON
            JSONObject jsonObject = JSONUtil.parseObj(jsonString);

            MenuSuggestResponse response = new MenuSuggestResponse();

            // 4. 解析菜品列表
            JSONArray itemsArray = jsonObject.getJSONArray("items");
            List<MenuSuggestResponse.MenuItem> items = new ArrayList<>();

            for (int i = 0; i < itemsArray.size(); i++) {
                JSONObject itemJson = itemsArray.getJSONObject(i);
                MenuSuggestResponse.MenuItem item = new MenuSuggestResponse.MenuItem();

                item.setName(itemJson.getStr("name"));
                item.setDesc(itemJson.getStr("desc"));
                item.setEstimatedMinutes(itemJson.getInt("estimatedMinutes"));
                item.setReason(itemJson.getStr("reason"));
                
                // 获取匹配的本地菜谱ID（AI 应该返回）
                String matchedId = itemJson.getStr("matchedLocalRecipeId");
                if (StrUtil.isNotBlank(matchedId)) {
                    item.setMatchedLocalRecipeId(matchedId);
                    item.setExternal(false); // 本地菜谱
                } else {
                    // 如果 AI 没返回 ID，尝试通过菜名匹配
                    // 注意：这种情况不应该发生，因为我们要求 AI 只从本地选择
                    item.setExternal(true);
                    log.warn("AI 返回的菜品 {} 没有 matchedLocalRecipeId", item.getName());
                }

                // 解析标签
                JSONArray tagsArray = itemJson.getJSONArray("tags");
                if (tagsArray != null) {
                    List<String> tags = new ArrayList<>();
                    for (int j = 0; j < tagsArray.size(); j++) {
                        tags.add(tagsArray.getStr(j));
                    }
                    item.setTags(tags);
                }

                items.add(item);
            }

            response.setItems(items);

            log.info("成功解析 {} 道推荐菜品", items.size());

            return response;

        } catch (Exception e) {
            log.error("解析AI菜单推荐结果失败，原始响应: {}", aiResponse, e);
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
