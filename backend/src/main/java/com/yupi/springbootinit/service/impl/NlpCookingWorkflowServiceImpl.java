package com.yupi.springbootinit.service.impl;

import com.yupi.springbootinit.common.ErrorCode;
import com.yupi.springbootinit.exception.BusinessException;
import com.yupi.springbootinit.exception.ThrowUtils;
import com.yupi.springbootinit.model.dto.ai.RecipeStepOptimizeRequest;
import com.yupi.springbootinit.model.dto.ai.RecipeStepOptimizeResponse;
import com.yupi.springbootinit.model.entity.RecipeStep;
import com.yupi.springbootinit.service.CookingWorkflowService;
import com.yupi.springbootinit.service.nlp.DependencyAnalyzer;
import com.yupi.springbootinit.service.nlp.DependencyAnalyzer.ClassifiedStep;
import com.yupi.springbootinit.service.nlp.DependencyAnalyzer.ClassifiedStepWithDeps;
import com.yupi.springbootinit.service.nlp.HybridStepClassifier;
import com.yupi.springbootinit.service.nlp.StepClassifier;
import com.yupi.springbootinit.service.nlp.StepClassifier.StepClassification;
import com.yupi.springbootinit.service.nlp.WorkflowScheduler;
import com.yupi.springbootinit.service.nlp.WorkflowScheduler.ScheduledStep;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * 烹饪流程优化服务实现 - NLP + 规则引擎版本
 * 
 * 核心改进：
 * 1. 使用关键词匹配进行步骤分类（替代 LLM）
 * 2. 使用规则引擎分析依赖关系
 * 3. 使用贪心算法进行任务调度
 * 4. 100% 确定性输出，相同输入总是相同结果
 * 5. 零 Token 消耗，毫秒级响应
 *
 * @author cxw
 */
@Service("nlpCookingWorkflowService")
@Slf4j
@RequiredArgsConstructor
public class NlpCookingWorkflowServiceImpl implements CookingWorkflowService {

    private final HybridStepClassifier hybridClassifier;
    private final DependencyAnalyzer dependencyAnalyzer;
    private final WorkflowScheduler workflowScheduler;

    @Override
    public RecipeStepOptimizeResponse optimizeRecipeSteps(Long userId, RecipeStepOptimizeRequest request) {
        long startTime = System.currentTimeMillis();
        
        log.info("======== NLP 流程优化开始 ========");
        log.info("用户ID: {}, 菜谱数: {}, 灶台限制: {}", 
            userId, request.getRecipeGroups().size(), request.getParallelLimit());

        // 1. 参数校验
        validateRequest(request);

        // 2. 计算原始总耗时
        int originalTotalMinutes = calculateOriginalTotalTime(request.getRecipeGroups());
        log.info("原始串行总耗时: {} 分钟", originalTotalMinutes);

        // 3. NLP 分类：识别每个步骤的操作类型和资源类型
        List<ClassifiedStep> classifiedSteps = classifyAllSteps(request.getRecipeGroups());
        log.info("步骤分类完成: {} 个步骤", classifiedSteps.size());

        // 4. 依赖分析：推断步骤间的依赖关系
        List<ClassifiedStepWithDeps> stepsWithDeps = dependencyAnalyzer.analyze(classifiedSteps);
        log.info("依赖分析完成");

        // 5. 调度计算：使用贪心算法分配时间和资源
        List<ScheduledStep> scheduledSteps = workflowScheduler.schedule(
            stepsWithDeps, 
            request.getParallelLimit()
        );
        log.info("调度计算完成");

        // 6. 构建响应
        RecipeStepOptimizeResponse response = buildResponse(
            scheduledSteps, 
            originalTotalMinutes,
            System.currentTimeMillis() - startTime
        );

        log.info("======== NLP 流程优化完成 ========");
        log.info("原始耗时: {} 分钟, 优化后: {} 分钟, 节省: {} 分钟, 处理时间: {} ms",
            response.getOriginalTotalMinutes(),
            response.getOptimizedTotalMinutes(),
            response.getSavedMinutes(),
            response.getResponseTime());

        return response;
    }

    /**
     * 参数校验
     */
    private void validateRequest(RecipeStepOptimizeRequest request) {
        ThrowUtils.throwIf(request == null, ErrorCode.PARAMS_ERROR, "请求参数不能为空");
        
        List<RecipeStepOptimizeRequest.RecipeStepGroup> recipeGroups = request.getRecipeGroups();
        ThrowUtils.throwIf(recipeGroups == null || recipeGroups.isEmpty(),
                ErrorCode.PARAMS_ERROR, "菜谱步骤不能为空");
        ThrowUtils.throwIf(recipeGroups.size() > 20,
                ErrorCode.PARAMS_ERROR, "最多支持同时优化20道菜");
        
        Integer parallelLimit = request.getParallelLimit();
        ThrowUtils.throwIf(parallelLimit == null || parallelLimit < 1 || parallelLimit > 4,
                ErrorCode.PARAMS_ERROR, "并行限制必须在1-4之间");
        
        // 检查步骤数量
        int totalSteps = recipeGroups.stream()
            .filter(g -> g.getSteps() != null)
            .mapToInt(g -> g.getSteps().size())
            .sum();
        ThrowUtils.throwIf(totalSteps == 0, ErrorCode.PARAMS_ERROR, "没有可优化的步骤");
        ThrowUtils.throwIf(totalSteps > 200, ErrorCode.PARAMS_ERROR, "步骤数量过多，最多支持200个步骤");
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
     * 分类所有步骤
     */
    private List<ClassifiedStep> classifyAllSteps(List<RecipeStepOptimizeRequest.RecipeStepGroup> recipeGroups) {
        List<ClassifiedStep> result = new ArrayList<>();
        
        for (RecipeStepOptimizeRequest.RecipeStepGroup group : recipeGroups) {
            if (group.getSteps() == null) {
                continue;
            }
            
            for (RecipeStep step : group.getSteps()) {
                // 使用混合分类器（规则 + ML）
                StepClassification classification = hybridClassifier.classify(
                    step.getTitle(), 
                    step.getNote()
                );
                
                // 构建分类后的步骤
                ClassifiedStep classifiedStep = new ClassifiedStep(
                    step.getId().toString(),
                    group.getRecipeId(),
                    group.getRecipeName(),
                    step.getTitle(),
                    step.getNote(),
                    step.getEstMinutes() != null ? step.getEstMinutes() : 5,
                    step.getOrderIndex(),
                    classification.getOperationType(),
                    classification.getResourceType(),
                    classification.isRequiresManual(),
                    classification.isCanParallel()
                );
                
                result.add(classifiedStep);
                
                log.debug("分类步骤: [{}] -> 操作={}, 资源={}", 
                    step.getTitle(), 
                    classification.getOperationType(),
                    classification.getResourceType());
            }
        }
        
        return result;
    }

    /**
     * 构建响应
     */
    private RecipeStepOptimizeResponse buildResponse(
            List<ScheduledStep> scheduledSteps,
            int originalTotalMinutes,
            long elapsedMs) {
        
        RecipeStepOptimizeResponse response = new RecipeStepOptimizeResponse();
        
        // 计算优化后总耗时
        int optimizedTotalMinutes = scheduledSteps.stream()
            .mapToInt(ScheduledStep::getEndMinute)
            .max()
            .orElse(0);
        
        response.setOriginalTotalMinutes(originalTotalMinutes);
        response.setOptimizedTotalMinutes(optimizedTotalMinutes);
        response.setSavedMinutes(originalTotalMinutes - optimizedTotalMinutes);
        
        // 生成优化建议
        response.setSuggestion(generateSuggestion(scheduledSteps, originalTotalMinutes, optimizedTotalMinutes));
        
        // 转换步骤
        List<RecipeStepOptimizeResponse.OptimizedStep> optimizedSteps = new ArrayList<>();
        for (ScheduledStep scheduled : scheduledSteps) {
            RecipeStepOptimizeResponse.OptimizedStep step = new RecipeStepOptimizeResponse.OptimizedStep();
            
            step.setStepId(scheduled.getStepId());
            step.setRecipeId(scheduled.getRecipeId());
            step.setRecipeName(scheduled.getRecipeName());
            step.setTitle(scheduled.getTitle());
            step.setNote(scheduled.getNote());
            step.setEstMinutes(scheduled.getEstMinutes());
            step.setOriginalOrderIndex(scheduled.getOriginalOrderIndex());
            step.setOptimizedOrder(scheduled.getOptimizedOrder());
            step.setStartMinute(scheduled.getStartMinute());
            step.setEndMinute(scheduled.getEndMinute());
            step.setParallelGroup(scheduled.getParallelGroup());
            step.setCanParallel(scheduled.getCanParallel());
            step.setDependencies(scheduled.getDependencies());
            step.setOperationType(scheduled.getOperationType());
            step.setResourceType(scheduled.getResourceType());
            step.setResourceId(scheduled.getResourceId());
            step.setDependencyType(scheduled.getDependencyType());
            
            optimizedSteps.add(step);
        }
        
        response.setOptimizedSteps(optimizedSteps);
        
        // 设置统计信息
        response.setResponseTime(elapsedMs);
        response.setPromptTokens(0L);      // NLP 方案不消耗 Token
        response.setCompletionTokens(0L);
        response.setTotalTokens(0L);
        response.setRemainingTokens(null); // 不查询余额
        
        return response;
    }

    /**
     * 生成优化建议
     */
    private String generateSuggestion(List<ScheduledStep> steps, int originalMinutes, int optimizedMinutes) {
        StringBuilder sb = new StringBuilder();
        
        int savedMinutes = originalMinutes - optimizedMinutes;
        int savedPercent = originalMinutes > 0 ? savedMinutes * 100 / originalMinutes : 0;
        
        sb.append("通过智能调度优化，节省了 ").append(savedMinutes).append(" 分钟");
        sb.append("（节省 ").append(savedPercent).append("%）。\n");
        
        // 统计资源使用
        long stoveCount = steps.stream().filter(s -> "stove".equals(s.getResourceType())).count();
        long cuttingCount = steps.stream().filter(s -> "cutting".equals(s.getResourceType())).count();
        long workerCount = steps.stream().filter(s -> "worker".equals(s.getResourceType())).count();
        
        sb.append("资源分配：灶台 ").append(stoveCount).append(" 个任务");
        sb.append("，案板 ").append(cuttingCount).append(" 个任务");
        sb.append("，人工 ").append(workerCount).append(" 个任务。\n");
        
        // 找出关键路径
        ScheduledStep lastStep = steps.stream()
            .max((a, b) -> Integer.compare(a.getEndMinute(), b.getEndMinute()))
            .orElse(null);
        
        if (lastStep != null) {
            sb.append("最后完成的是「").append(lastStep.getTitle()).append("」");
            sb.append("，在第 ").append(lastStep.getEndMinute()).append(" 分钟完成。");
        }
        
        return sb.toString();
    }
}
