package com.yupi.springbootinit.service.nlp;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.HashMap;

/**
 * 步骤分类器 - 基于 NLP 规则的确定性分类
 * 
 * 解决问题：
 * 1. 替代 LLM 进行操作类型识别（确定性输出）
 * 2. 准确分配资源类型
 * 3. 识别是否需要人工操作
 * 4. 判断是否可以并行执行
 *
 * @author cxw
 */
@Service
@Slf4j
public class StepClassifier {

    /**
     * 操作类型关键词映射（基于 NLP 的关键词匹配）
     * 优先级从上到下（更具体的放前面）
     * 注意：优先级很重要！灶台操作应该优先于准备操作
     */
    private static final Map<String, List<String>> OPERATION_KEYWORDS = new LinkedHashMap<>();
    
    static {
        // ===== 高优先级：灶台操作 =====
        
        // 煎炒类 - 需要灶台，需要人工（最高优先级）
        OPERATION_KEYWORDS.put("fry", List.of(
            "炒", "煎", "建",  // "建"是"煎"的常见错别字
            "爆", "热锅", "下油", "倒油", "翻炒", "颠勺", "爆香", 
            "煸", "干煸", "快炒", "大火炒", "小火炒", "滑炒", "软炒",
            "入锅", "下锅炒", "锅中"
        ));
        
        // 炖煮类 - 需要灶台，部分时间可无人值守
        OPERATION_KEYWORDS.put("stew", List.of(
            "炖", "焖", "煨", "小火慢", "慢炖", "红烧", "卤", "煲", "焖煮"
        ));
        
        // 煮制类 - 需要灶台
        OPERATION_KEYWORDS.put("boil", List.of(
            "煮", "烧开", "沸腾", "下锅煮", "焯", "汆", "白灼", "涮", "烫", "焯水"
        ));
        
        // 蒸制类 - 需要灶台
        OPERATION_KEYWORDS.put("steam", List.of(
            "蒸", "上锅蒸", "隔水", "清蒸", "粉蒸", "大火蒸", "小火蒸"
        ));
        
        // ===== 中优先级：腌制（可并行，不占资源）=====
        
        // 腌制类 - 不占资源，可以并行（放在这里让它优先于 prep）
        OPERATION_KEYWORDS.put("marinate", List.of(
            "腌", "腌制", "码味", "入味", "浸泡", "泡", "醒发", "发酵", "静置", "放置"
        ));
        
        // ===== 低优先级：其他操作 =====
        
        // 切配类 - 需要案板
        OPERATION_KEYWORDS.put("cut", List.of(
            "切", "剁", "片", "丝", "丁", "去皮", "削", "斩", 
            "刨", "剥", "抽筋", "改刀", "切块", "切段", "切末"
        ));
        
        // 洗涤类 - 人工操作
        OPERATION_KEYWORDS.put("wash", List.of(
            "洗", "清洗", "冲洗", "淘", "淘洗", "冲净"
        ));
        
        // 准备类 - 人工操作（最低优先级）
        OPERATION_KEYWORDS.put("prep", List.of(
            "准备", "打蛋", "搅拌", "调味", "裹", "拌匀", 
            "调汁", "勾芡", "上浆", "挂糊",
            "摆盘", "装盘", "盛出", "起锅", "出锅", "撒", "淋"
        ));
    }

    /**
     * 资源分配规则
     */
    private static final Map<String, String> OPERATION_TO_RESOURCE = new HashMap<>();
    
    static {
        OPERATION_TO_RESOURCE.put("fry", "stove");
        OPERATION_TO_RESOURCE.put("stew", "stove");
        OPERATION_TO_RESOURCE.put("boil", "stove");
        OPERATION_TO_RESOURCE.put("steam", "stove");
        OPERATION_TO_RESOURCE.put("marinate", "free");  // 腌制不占资源
        OPERATION_TO_RESOURCE.put("cut", "cutting");
        OPERATION_TO_RESOURCE.put("wash", "worker");
        OPERATION_TO_RESOURCE.put("prep", "worker");
    }

    /**
     * 需要持续人工操作的类型
     */
    private static final Set<String> MANUAL_OPERATIONS = Set.of(
        "fry",   // 炒菜需要一直翻炒
        "cut",   // 切菜需要人工
        "wash",  // 洗菜需要人工
        "prep"   // 准备工作需要人工
    );

    /**
     * 可无人值守的操作（设定时间后可以做别的事）
     */
    private static final Set<String> AUTO_OPERATIONS = Set.of(
        "stew",     // 炖煮可以无人值守
        "steam",    // 蒸制可以无人值守
        "boil",     // 煮制大部分时间可以无人值守
        "marinate"  // 腌制可以无人值守
    );

    /**
     * 分类一个步骤
     *
     * @param title 步骤标题
     * @param note  步骤说明
     * @return 分类结果
     */
    public StepClassification classify(String title, String note) {
        String text = buildSearchText(title, note);
        
        // 1. 识别操作类型
        String operationType = detectOperationType(text);
        
        // 2. 确定资源类型
        String resourceType = OPERATION_TO_RESOURCE.getOrDefault(operationType, "free");
        
        // 3. 判断是否需要人工
        boolean requiresManual = MANUAL_OPERATIONS.contains(operationType);
        
        // 4. 判断是否可并行（自动步骤可与其他步骤并行）
        boolean canParallel = AUTO_OPERATIONS.contains(operationType);
        
        // 5. 特殊规则处理
        applySpecialRules(text, operationType);
        
        log.debug("步骤分类: [{}] -> 操作类型={}, 资源={}, 需人工={}, 可并行={}",
            title, operationType, resourceType, requiresManual, canParallel);
        
        return new StepClassification(operationType, resourceType, requiresManual, canParallel);
    }

    /**
     * 构建搜索文本
     */
    private String buildSearchText(String title, String note) {
        StringBuilder sb = new StringBuilder();
        if (title != null) {
            sb.append(title);
        }
        if (note != null) {
            sb.append(" ").append(note);
        }
        return sb.toString().toLowerCase();
    }

    /**
     * 检测操作类型
     */
    private String detectOperationType(String text) {
        // 按优先级遍历，返回第一个匹配的类型
        for (Map.Entry<String, List<String>> entry : OPERATION_KEYWORDS.entrySet()) {
            for (String keyword : entry.getValue()) {
                if (text.contains(keyword)) {
                    return entry.getKey();
                }
            }
        }
        return "prep"; // 默认为准备工作
    }

    /**
     * 应用特殊规则
     */
    private void applySpecialRules(String text, String operationType) {
        // 特殊规则1：如果包含"不停"、"不断"等词，说明需要持续人工操作
        if (text.contains("不停") || text.contains("不断") || text.contains("持续")) {
            // 这类步骤不能并行
        }
        
        // 特殊规则2：如果包含"等待"、"静置"等词，可以无人值守
        if (text.contains("等待") || text.contains("静置") || text.contains("醒发")) {
            // 这类步骤可以并行做其他事
        }
    }

    /**
     * 批量分类步骤
     */
    public List<StepClassification> classifyBatch(List<StepInput> steps) {
        List<StepClassification> results = new ArrayList<>();
        for (StepInput step : steps) {
            results.add(classify(step.getTitle(), step.getNote()));
        }
        return results;
    }

    /**
     * 分类结果
     */
    @Data
    @AllArgsConstructor
    public static class StepClassification {
        /**
         * 操作类型：fry, stew, boil, steam, cut, wash, prep
         */
        private String operationType;
        
        /**
         * 资源类型：stove, cutting, worker, free
         */
        private String resourceType;
        
        /**
         * 是否需要持续人工操作
         */
        private boolean requiresManual;
        
        /**
         * 是否可以与其他步骤并行
         */
        private boolean canParallel;
    }

    /**
     * 步骤输入（用于批量处理）
     */
    @Data
    @AllArgsConstructor
    public static class StepInput {
        private String stepId;
        private String title;
        private String note;
        private Integer estMinutes;
    }
}
