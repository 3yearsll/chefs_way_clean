package com.yupi.springbootinit.service.nlp;

import com.yupi.springbootinit.service.nlp.DependencyAnalyzer.ClassifiedStepWithDeps;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 工作流调度器 - 确定性时间计算
 * 
 * 使用贪心算法进行任务调度，保证：
 * 1. 依赖关系被满足（前置步骤完成后才能开始）
 * 2. 资源约束被满足（同一资源同一时间只能执行一个任务）
 * 3. 人工操作串行（一个人同时只能做一件事）
 * 4. 灶台并行限制
 *
 * @author cxw
 */
@Service
@Slf4j
public class WorkflowScheduler {

    /**
     * 调度步骤
     *
     * @param steps        带依赖关系的步骤列表
     * @param stoveLimit   灶台数量限制
     * @return 调度后的步骤列表（包含开始时间、结束时间、资源分配）
     */
    public List<ScheduledStep> schedule(List<ClassifiedStepWithDeps> steps, int stoveLimit) {
        log.info("======== 开始工作流调度 ========");
        log.info("步骤数: {}, 灶台限制: {}", steps.size(), stoveLimit);
        
        // 硬编码灶台数量为 2，避免出现 stove-3
        int actualStoveLimit = Math.min(stoveLimit, 2);
        log.info("实际使用灶台数: {}", actualStoveLimit);
        
        List<ScheduledStep> result = new ArrayList<>();
        
        // 资源占用时间线（只初始化 stove-1 和 stove-2）
        Map<String, Integer> resourceEndTime = new HashMap<>();
        resourceEndTime.put("stove-1", 0);
        resourceEndTime.put("stove-2", 0);
        resourceEndTime.put("cutting-0", 0);
        resourceEndTime.put("worker-0", 0);
        resourceEndTime.put("free-0", 0);
        
        // 人工操作的全局时间线（保证串行）
        int manualEndTime = 0;
        
        // 步骤完成时间映射（用于依赖计算）
        Map<String, Integer> stepEndTimeMap = new HashMap<>();
        
        // 按拓扑顺序处理（先处理没有依赖的步骤）
        List<ClassifiedStepWithDeps> sortedSteps = topologicalSort(steps);
        
        int optimizedOrder = 0;
        int parallelGroup = 0;
        int lastStartMinute = -1;
        
        for (ClassifiedStepWithDeps step : sortedSteps) {
            // 1. 计算依赖约束的最早开始时间
            int earliestByDep = 0;
            if (step.getDependencies() != null && !step.getDependencies().isEmpty()) {
                for (String depId : step.getDependencies()) {
                    Integer depEndTime = stepEndTimeMap.get(depId);
                    if (depEndTime != null) {
                        if ("hard".equals(step.getDependencyType())) {
                            // 硬依赖：必须等待依赖步骤完成
                            earliestByDep = Math.max(earliestByDep, depEndTime);
                        } else {
                            // 软依赖：可以提前开始（取依赖步骤开始时间）
                            // 简化处理：软依赖也等待完成，但可以在调度时优化
                            earliestByDep = Math.max(earliestByDep, depEndTime);
                        }
                    }
                }
            }
            
            // 2. 选择最佳资源
            String laneId = selectBestLane(step, resourceEndTime, stoveLimit);
            
            // 3. 计算资源约束的最早开始时间
            int earliestByResource = resourceEndTime.getOrDefault(laneId, 0);
            
            // 4. 如果需要人工操作，还要考虑人工时间线
            int earliestByManual = 0;
            if (step.isRequiresManual()) {
                earliestByManual = manualEndTime;
            }
            
            // 5. 取三者的最大值作为实际开始时间
            int startMinute = Math.max(Math.max(earliestByDep, earliestByResource), earliestByManual);
            int endMinute = startMinute + step.getEstMinutes();
            
            // 6. 更新资源时间线
            resourceEndTime.put(laneId, endMinute);
            if (step.isRequiresManual()) {
                manualEndTime = endMinute;
            }
            
            // 7. 记录步骤完成时间
            stepEndTimeMap.put(step.getStepId(), endMinute);
            
            // 8. 计算并行组（相同开始时间的为同一组）
            if (startMinute != lastStartMinute) {
                parallelGroup++;
                lastStartMinute = startMinute;
            }
            
            // 9. 解析资源类型和编号
            String[] laneParts = laneId.split("-");
            String resourceType = laneParts[0];
            int resourceId = Integer.parseInt(laneParts[1]);
            
            // 10. 创建调度结果
            ScheduledStep scheduled = new ScheduledStep(
                step.getStepId(),
                step.getRecipeId(),
                step.getRecipeName(),
                step.getTitle(),
                step.getNote(),
                step.getEstMinutes(),
                step.getOriginalOrderIndex(),
                optimizedOrder++,
                startMinute,
                endMinute,
                parallelGroup,
                step.isCanParallel(),
                step.getDependencies(),
                step.getOperationType(),
                resourceType,
                resourceId,
                step.getDependencyType()
            );
            
            result.add(scheduled);
            
            log.debug("调度步骤 [{}]: 开始={}, 结束={}, 资源={}-{}", 
                step.getTitle(), startMinute, endMinute, resourceType, resourceId);
        }
        
        // 输出调度结果汇总
        logScheduleSummary(result, stoveLimit);
        
        return result;
    }

    /**
     * 拓扑排序 - 确保依赖关系被满足
     */
    private List<ClassifiedStepWithDeps> topologicalSort(List<ClassifiedStepWithDeps> steps) {
        // 构建入度表
        Map<String, Integer> inDegree = new HashMap<>();
        Map<String, ClassifiedStepWithDeps> stepMap = new HashMap<>();
        Map<String, List<String>> dependents = new HashMap<>();
        
        for (ClassifiedStepWithDeps step : steps) {
            stepMap.put(step.getStepId(), step);
            inDegree.put(step.getStepId(), 0);
            dependents.put(step.getStepId(), new ArrayList<>());
        }
        
        // 计算入度
        for (ClassifiedStepWithDeps step : steps) {
            if (step.getDependencies() != null) {
                for (String depId : step.getDependencies()) {
                    if (inDegree.containsKey(depId)) {
                        inDegree.put(step.getStepId(), inDegree.get(step.getStepId()) + 1);
                        dependents.get(depId).add(step.getStepId());
                    }
                }
            }
        }
        
        // Kahn 算法
        Queue<String> queue = new PriorityQueue<>((a, b) -> {
            // 优先处理耗时长的步骤（贪心策略）
            ClassifiedStepWithDeps stepA = stepMap.get(a);
            ClassifiedStepWithDeps stepB = stepMap.get(b);
            return Integer.compare(stepB.getEstMinutes(), stepA.getEstMinutes());
        });
        
        for (String stepId : inDegree.keySet()) {
            if (inDegree.get(stepId) == 0) {
                queue.offer(stepId);
            }
        }
        
        List<ClassifiedStepWithDeps> sorted = new ArrayList<>();
        while (!queue.isEmpty()) {
            String stepId = queue.poll();
            sorted.add(stepMap.get(stepId));
            
            for (String depId : dependents.get(stepId)) {
                int newDegree = inDegree.get(depId) - 1;
                inDegree.put(depId, newDegree);
                if (newDegree == 0) {
                    queue.offer(depId);
                }
            }
        }
        
        if (sorted.size() != steps.size()) {
            log.error("拓扑排序失败：存在循环依赖！已排序 {} 个，总共 {} 个", 
                sorted.size(), steps.size());
            throw new RuntimeException("步骤依赖关系存在循环，无法调度");
        }
        
        return sorted;
    }

    /**
     * 选择最佳资源
     * 
     * 核心逻辑：
     * 1. 灶台类型：选择最早空闲的灶台（严格限制为 stove-1 或 stove-2）
     * 2. 其他资源：直接返回对应资源
     * 
     * 注意：这里只是选择资源，实际开始时间由调用方根据资源时间线计算
     */
    private String selectBestLane(ClassifiedStepWithDeps step, 
                                   Map<String, Integer> endTimes, 
                                   int stoveLimit) {
        String resourceType = step.getResourceType();
        
        if ("stove".equals(resourceType)) {
            // 严格限制灶台数量为 1 和 2（硬编码，确保不会出现 stove-3）
            int actualLimit = Math.min(stoveLimit, 2);  // 最多2个灶台
            
            String bestLane = "stove-1";
            int earliestEnd = endTimes.getOrDefault("stove-1", 0);
            
            for (int i = 2; i <= actualLimit; i++) {
                String lane = "stove-" + i;
                int endTime = endTimes.getOrDefault(lane, 0);
                if (endTime < earliestEnd) {
                    earliestEnd = endTime;
                    bestLane = lane;
                }
            }
            
            log.debug("灶台选择: {} (空闲时间: {}分), 灶台限制: {}", bestLane, earliestEnd, actualLimit);
            return bestLane;
        }
        
        if ("free".equals(resourceType)) {
            // free 类型不占用任何资源，可以随时并行
            return "free-0";
        }
        
        // 其他资源类型（cutting, worker）直接返回
        return resourceType + "-0";
    }

    /**
     * 输出调度结果汇总
     */
    private void logScheduleSummary(List<ScheduledStep> result, int stoveLimit) {
        if (result.isEmpty()) {
            return;
        }
        
        int totalMinutes = result.stream()
            .mapToInt(ScheduledStep::getEndMinute)
            .max()
            .orElse(0);
        
        int originalTotal = result.stream()
            .mapToInt(ScheduledStep::getEstMinutes)
            .sum();
        
        int savedMinutes = originalTotal - totalMinutes;
        
        log.info("======== 调度结果汇总 ========");
        log.info("总步骤数: {}", result.size());
        log.info("原始串行耗时: {} 分钟", originalTotal);
        log.info("优化后耗时: {} 分钟", totalMinutes);
        log.info("节省时间: {} 分钟 ({} %)", savedMinutes, 
            originalTotal > 0 ? savedMinutes * 100 / originalTotal : 0);
        
        // 按资源统计
        log.info("资源使用情况:");
        Map<String, List<ScheduledStep>> byResource = result.stream()
            .collect(Collectors.groupingBy(s -> s.getResourceType() + "-" + s.getResourceId()));
        
        for (Map.Entry<String, List<ScheduledStep>> entry : byResource.entrySet()) {
            List<ScheduledStep> tasks = entry.getValue();
            int totalTime = tasks.stream().mapToInt(ScheduledStep::getEstMinutes).sum();
            log.info("  {} : {} 个任务, 总耗时 {} 分钟", 
                entry.getKey(), tasks.size(), totalTime);
        }
        
        // 验证约束
        validateSchedule(result, stoveLimit);
        
        log.info("======== 调度完成 ========\n");
    }

    /**
     * 验证调度结果的约束
     */
    private void validateSchedule(List<ScheduledStep> result, int stoveLimit) {
        List<String> violations = new ArrayList<>();
        
        // 检查资源冲突
        Map<String, List<ScheduledStep>> byResource = result.stream()
            .collect(Collectors.groupingBy(s -> s.getResourceType() + "-" + s.getResourceId()));
        
        for (Map.Entry<String, List<ScheduledStep>> entry : byResource.entrySet()) {
            List<ScheduledStep> tasks = entry.getValue();
            
            // 检查时间重叠
            for (int i = 0; i < tasks.size(); i++) {
                for (int j = i + 1; j < tasks.size(); j++) {
                    ScheduledStep a = tasks.get(i);
                    ScheduledStep b = tasks.get(j);
                    
                    // 重叠条件
                    if (a.getStartMinute() < b.getEndMinute() && a.getEndMinute() > b.getStartMinute()) {
                        violations.add(String.format(
                            "资源冲突 %s: [%s](%d-%d分) 与 [%s](%d-%d分) 时间重叠",
                            entry.getKey(),
                            a.getTitle(), a.getStartMinute(), a.getEndMinute(),
                            b.getTitle(), b.getStartMinute(), b.getEndMinute()
                        ));
                    }
                }
            }
        }
        
        // 检查依赖关系
        Map<String, ScheduledStep> stepMap = result.stream()
            .collect(Collectors.toMap(ScheduledStep::getStepId, s -> s));
        
        for (ScheduledStep step : result) {
            if (step.getDependencies() != null) {
                for (String depId : step.getDependencies()) {
                    ScheduledStep dep = stepMap.get(depId);
                    if (dep != null && dep.getEndMinute() > step.getStartMinute()) {
                        violations.add(String.format(
                            "依赖违规: [%s] 在 %d 分开始，但依赖的 [%s] 在 %d 分才结束",
                            step.getTitle(), step.getStartMinute(),
                            dep.getTitle(), dep.getEndMinute()
                        ));
                    }
                }
            }
        }
        
        if (!violations.isEmpty()) {
            log.error("❌ 调度验证失败，发现 {} 个违规:", violations.size());
            violations.forEach(v -> log.error("  - {}", v));
        } else {
            log.info("✅ 调度验证通过，无资源冲突，无依赖违规");
        }
    }

    /**
     * 调度后的步骤
     */
    @Data
    @AllArgsConstructor
    public static class ScheduledStep {
        private String stepId;
        private String recipeId;
        private String recipeName;
        private String title;
        private String note;
        private Integer estMinutes;
        private Integer originalOrderIndex;
        private Integer optimizedOrder;
        private Integer startMinute;
        private Integer endMinute;
        private Integer parallelGroup;
        private Boolean canParallel;
        private List<String> dependencies;
        private String operationType;
        private String resourceType;
        private Integer resourceId;
        private String dependencyType;
    }
}
