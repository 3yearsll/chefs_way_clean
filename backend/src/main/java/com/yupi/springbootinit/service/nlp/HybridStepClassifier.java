package com.yupi.springbootinit.service.nlp;

import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 混合步骤分类器
 * 结合规则匹配和 ML 模型，提高分类准确性
 * 
 * 策略：
 * 1. 优先使用规则匹配（高精度关键词）
 * 2. 当规则返回默认值(prep)时，使用 ML 模型补救
 * 3. ML 模型置信度低于阈值时，回退到规则结果
 *
 * @author cxw
 */
@Slf4j
@Component
public class HybridStepClassifier {

    @Resource
    private StepClassifier ruleClassifier;

    @Resource
    private FastTextClassifier mlClassifier;

    /**
     * ML 模型置信度阈值
     * 低于此值时，不信任 ML 结果
     */
    private static final double ML_CONFIDENCE_THRESHOLD = 0.5;

    /**
     * 使用混合策略分类步骤
     *
     * @param title 步骤标题
     * @param note  步骤说明
     * @return 分类结果
     */
    public StepClassifier.StepClassification classify(String title, String note) {
        // 1. 先用规则匹配
        StepClassifier.StepClassification ruleResult = ruleClassifier.classify(title, note);

        // 2. 如果规则返回默认值(prep)，尝试用 ML 补救
        if ("prep".equals(ruleResult.getOperationType()) && mlClassifier.isAvailable()) {
            String text = buildText(title, note);
            FastTextClassifier.PredictResult mlResult = mlClassifier.predict(text);

            // 3. 如果 ML 置信度足够高且不是 prep，使用 ML 结果
            if (mlResult.getConfidence() >= ML_CONFIDENCE_THRESHOLD 
                    && !"prep".equals(mlResult.getLabel())) {
                
                log.info("ML 补救成功: [{}] {} -> {} (置信度: {})",
                        title, ruleResult.getOperationType(), mlResult.getLabel(), 
                        String.format("%.1f%%", mlResult.getConfidence() * 100));
                
                // 根据 ML 标签创建新的分类结果
                return createClassificationFromLabel(mlResult.getLabel());
            }
        }

        return ruleResult;
    }

    /**
     * 仅使用规则分类（用于对比测试）
     */
    public StepClassifier.StepClassification classifyByRuleOnly(String title, String note) {
        return ruleClassifier.classify(title, note);
    }

    /**
     * 仅使用 ML 分类（用于对比测试）
     */
    public StepClassifier.StepClassification classifyByMlOnly(String title, String note) {
        if (!mlClassifier.isAvailable()) {
            return ruleClassifier.classify(title, note);
        }

        String text = buildText(title, note);
        FastTextClassifier.PredictResult mlResult = mlClassifier.predict(text);
        return createClassificationFromLabel(mlResult.getLabel());
    }

    /**
     * 检查 ML 服务是否可用
     */
    public boolean isMlAvailable() {
        return mlClassifier.isAvailable();
    }

    /**
     * 构建文本
     */
    private String buildText(String title, String note) {
        StringBuilder sb = new StringBuilder();
        if (title != null) {
            sb.append(title);
        }
        if (note != null && !note.isEmpty()) {
            sb.append(" ").append(note);
        }
        return sb.toString();
    }

    /**
     * 根据标签创建分类结果
     */
    private StepClassifier.StepClassification createClassificationFromLabel(String label) {
        // 资源映射
        String resourceType = switch (label) {
            case "fry", "stew", "boil", "steam" -> "stove";
            case "cut" -> "cutting";
            case "bake" -> "oven";
            case "marinate", "proof", "wait" -> "free";
            default -> "worker";
        };

        // 是否需要人工
        boolean requiresManual = switch (label) {
            case "fry", "cut", "wash", "prep", "knead" -> true;
            default -> false;
        };

        // 是否可并行
        boolean canParallel = switch (label) {
            case "marinate", "proof", "wait", "stew", "steam", "boil", "bake" -> true;
            default -> false;
        };

        return new StepClassifier.StepClassification(label, resourceType, requiresManual, canParallel);
    }
}
