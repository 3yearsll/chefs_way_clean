package com.yupi.springbootinit.service.nlp;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * 依赖关系分析器 - 基于规则推断步骤间的依赖关系
 * 
 * 核心规则：
 * 1. 同一菜谱内：后面的步骤通常依赖前面的步骤
 * 2. 烹饪操作依赖切配操作
 * 3. 切配操作依赖洗涤操作
 * 4. 可并行的步骤（如炖煮）可以提前开始
 *
 * @author cxw
 */
@Service
@Slf4j
public class DependencyAnalyzer {

    /**
     * 操作类型的自然依赖规则
     * key: 当前操作类型
     * value: 需要先完成的操作类型列表
     */
    private static final Map<String, List<String>> NATURAL_DEPENDENCIES = new HashMap<>();
    
    static {
        NATURAL_DEPENDENCIES.put("fry", List.of("cut", "wash", "prep", "marinate"));  // 炒菜前要切好、洗好、腌好
        NATURAL_DEPENDENCIES.put("stew", List.of("cut", "wash", "boil", "marinate")); // 炖菜前要切好、洗好、腌好
        NATURAL_DEPENDENCIES.put("boil", List.of("wash", "cut"));                      // 煮之前要洗、可能要切
        NATURAL_DEPENDENCIES.put("steam", List.of("wash", "cut", "prep", "marinate")); // 蒸之前要洗、切、准备、腌
        NATURAL_DEPENDENCIES.put("cut", List.of("wash"));                              // 切之前要洗
        NATURAL_DEPENDENCIES.put("marinate", List.of("wash", "cut"));                  // 腌制前要洗、切
        NATURAL_DEPENDENCIES.put("prep", List.of());                                   // 准备工作通常是最开始
        NATURAL_DEPENDENCIES.put("wash", List.of());                                   // 洗涤通常是最开始
    }

    /**
     * 分析步骤间的依赖关系
     *
     * @param classifiedSteps 已分类的步骤列表
     * @return 带有依赖关系的步骤列表
     */
    public List<ClassifiedStepWithDeps> analyze(List<ClassifiedStep> classifiedSteps) {
        log.info("开始分析依赖关系，步骤数: {}", classifiedSteps.size());
        
        List<ClassifiedStepWithDeps> result = new ArrayList<>();
        
        // 按菜谱分组
        Map<String, List<ClassifiedStep>> recipeGroups = new LinkedHashMap<>();
        for (ClassifiedStep step : classifiedSteps) {
            recipeGroups.computeIfAbsent(step.getRecipeId(), k -> new ArrayList<>()).add(step);
        }
        
        // 对每个菜谱分析依赖
        for (Map.Entry<String, List<ClassifiedStep>> entry : recipeGroups.entrySet()) {
            String recipeId = entry.getKey();
            List<ClassifiedStep> steps = entry.getValue();
            
            log.debug("分析菜谱 {} 的 {} 个步骤", recipeId, steps.size());
            
            List<ClassifiedStepWithDeps> recipeResult = analyzeRecipeDependencies(steps);
            result.addAll(recipeResult);
        }
        
        // 跨菜谱依赖分析（如：多道菜的最后步骤应该接近同时完成）
        analyzeCrossRecipeDependencies(result, recipeGroups);
        
        log.info("依赖关系分析完成，共 {} 个步骤", result.size());
        return result;
    }

    /**
     * 分析单个菜谱内的依赖关系
     */
    private List<ClassifiedStepWithDeps> analyzeRecipeDependencies(List<ClassifiedStep> steps) {
        List<ClassifiedStepWithDeps> result = new ArrayList<>();
        
        for (int i = 0; i < steps.size(); i++) {
            ClassifiedStep current = steps.get(i);
            List<String> dependencies = new ArrayList<>();
            String dependencyType = "hard"; // 默认硬依赖
            
            String currentOpType = current.getOperationType();
            List<String> requiredPrecedingOps = NATURAL_DEPENDENCIES.getOrDefault(currentOpType, List.of());
            
            // 查找需要依赖的前置步骤
            for (int j = 0; j < i; j++) {
                ClassifiedStep preceding = steps.get(j);
                
                // 规则1：如果前置步骤的操作类型在依赖列表中
                if (requiredPrecedingOps.contains(preceding.getOperationType())) {
                    dependencies.add(preceding.getStepId());
                    log.debug("步骤 [{}] 依赖 [{}]（操作类型规则）", 
                        current.getTitle(), preceding.getTitle());
                }
            }
            
            // 规则2：如果没有找到自然依赖，则依赖前一个步骤（保证顺序）
            if (dependencies.isEmpty() && i > 0) {
                ClassifiedStep preceding = steps.get(i - 1);
                dependencies.add(preceding.getStepId());
                
                // 如果前一步可以并行（如炖煮），则为软依赖
                if (preceding.isCanParallel()) {
                    dependencyType = "soft";
                }
                
                log.debug("步骤 [{}] 依赖 [{}]（顺序规则，{}）", 
                    current.getTitle(), preceding.getTitle(), dependencyType);
            }
            
            // 规则3：可并行的步骤（炖、蒸）可以设为软依赖
            if (current.isCanParallel() && !dependencies.isEmpty()) {
                dependencyType = "soft";
            }
            
            result.add(new ClassifiedStepWithDeps(current, dependencies, dependencyType));
        }
        
        return result;
    }

    /**
     * 分析跨菜谱的依赖关系
     * 目标：让多道菜尽量同时完成
     */
    private void analyzeCrossRecipeDependencies(
            List<ClassifiedStepWithDeps> allSteps,
            Map<String, List<ClassifiedStep>> recipeGroups) {
        
        if (recipeGroups.size() <= 1) {
            return; // 只有一道菜，不需要跨菜谱分析
        }
        
        // 找出每道菜的最后一步（成菜步骤）
        List<ClassifiedStepWithDeps> finalSteps = new ArrayList<>();
        for (Map.Entry<String, List<ClassifiedStep>> entry : recipeGroups.entrySet()) {
            List<ClassifiedStep> steps = entry.getValue();
            if (!steps.isEmpty()) {
                ClassifiedStep lastStep = steps.get(steps.size() - 1);
                // 找到对应的 ClassifiedStepWithDeps
                for (ClassifiedStepWithDeps stepWithDeps : allSteps) {
                    if (stepWithDeps.getStepId().equals(lastStep.getStepId())) {
                        finalSteps.add(stepWithDeps);
                        break;
                    }
                }
            }
        }
        
        log.debug("跨菜谱分析：{} 道菜的最后步骤需要协调", finalSteps.size());
        
        // TODO Phase 2: 可以在这里添加更复杂的跨菜谱协调逻辑
        // 例如：让所有菜的"炒"步骤尽量接近同时完成
    }

    /**
     * 已分类的步骤（输入）
     */
    @Data
    @AllArgsConstructor
    public static class ClassifiedStep {
        private String stepId;
        private String recipeId;
        private String recipeName;
        private String title;
        private String note;
        private Integer estMinutes;
        private Integer originalOrderIndex;
        private String operationType;
        private String resourceType;
        private boolean requiresManual;
        private boolean canParallel;
    }

    /**
     * 带依赖关系的步骤（输出）
     */
    @Data
    public static class ClassifiedStepWithDeps {
        private String stepId;
        private String recipeId;
        private String recipeName;
        private String title;
        private String note;
        private Integer estMinutes;
        private Integer originalOrderIndex;
        private String operationType;
        private String resourceType;
        private boolean requiresManual;
        private boolean canParallel;
        
        /**
         * 依赖的步骤ID列表
         */
        private List<String> dependencies;
        
        /**
         * 依赖类型：hard（必须等待）或 soft（可并行开始）
         */
        private String dependencyType;
        
        public ClassifiedStepWithDeps(ClassifiedStep step, List<String> dependencies, String dependencyType) {
            this.stepId = step.getStepId();
            this.recipeId = step.getRecipeId();
            this.recipeName = step.getRecipeName();
            this.title = step.getTitle();
            this.note = step.getNote();
            this.estMinutes = step.getEstMinutes();
            this.originalOrderIndex = step.getOriginalOrderIndex();
            this.operationType = step.getOperationType();
            this.resourceType = step.getResourceType();
            this.requiresManual = step.isRequiresManual();
            this.canParallel = step.isCanParallel();
            this.dependencies = dependencies;
            this.dependencyType = dependencyType;
        }
    }
}
