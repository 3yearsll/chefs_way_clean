package com.yupi.springbootinit.model.dto.ai;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 菜谱步骤优化响应
 *
 * @author cxw
 */
@Data
public class RecipeStepOptimizeResponse implements Serializable {

    /**
     * 优化后的步骤序列
     */
    private List<OptimizedStep> optimizedSteps;

    /**
     * 原始总耗时（分钟）
     */
    private Integer originalTotalMinutes;

    /**
     * 优化后总耗时（分钟）
     */
    private Integer optimizedTotalMinutes;

    /**
     * 节省的时间（分钟）
     */
    private Integer savedMinutes;

    /**
     * 优化建议说明
     */
    private String suggestion;

    /**
     * 响应时间（毫秒）
     */
    private Long responseTime;

    /**
     * Prompt Token 数量
     */
    private Long promptTokens;

    /**
     * Completion Token 数量
     */
    private Long completionTokens;

    /**
     * 总 Token 数量
     */
    private Long totalTokens;

    /**
     * 剩余 Token 数量
     */
    private Long remainingTokens;

    private static final long serialVersionUID = 1L;

    /**
     * 优化后的步骤
     */
    @Data
    public static class OptimizedStep implements Serializable {
        /**
         * 原始步骤ID
         */
        private String stepId;

        /**
         * 所属菜谱ID
         */
        private String recipeId;

        /**
         * 菜谱名称
         */
        private String recipeName;

        /**
         * 步骤标题
         */
        private String title;

        /**
         * 步骤说明
         */
        private String note;

        /**
         * 预计耗时（分钟）
         */
        private Integer estMinutes;

        /**
         * 原始步骤顺序（在原菜谱中的orderIndex）
         */
        private Integer originalOrderIndex;

        /**
         * 优化后的执行顺序（从0开始）
         */
        private Integer optimizedOrder;

        /**
         * 开始时间（相对于整体开始，分钟）
         */
        private Integer startMinute;

        /**
         * 结束时间（相对于整体开始，分钟）
         */
        private Integer endMinute;

        /**
         * 并行组ID（同一组可以并行执行）
         */
        private Integer parallelGroup;

        /**
         * 是否可以和其他步骤并行
         */
        private Boolean canParallel;

        /**
         * 依赖的步骤ID列表（需要在这些步骤完成后才能开始）
         */
        private List<String> dependencies;

        /**
         * 操作类型（Phase 1 新增）
         * wash: 洗涤, cut: 切配, fry: 煎炒, stew: 炖煮, boil: 煮制, steam: 蒸制, prep: 准备
         */
        private String operationType;

        /**
         * 资源类型（Phase 1 新增）
         * stove: 灶台, cutting: 案板, worker: 人工操作, free: 自由任务
         */
        private String resourceType;

        /**
         * 资源编号（Phase 1 新增）
         * 灶台: 1或2, 其他资源: 0
         */
        private Integer resourceId;

        /**
         * 依赖关系类型（Phase 1 新增）
         * hard: 必须等待完成, soft: 可以并行开始
         */
        private String dependencyType;

        private static final long serialVersionUID = 1L;
    }
}
