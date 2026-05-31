package com.yupi.springbootinit.model.dto.ai;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 菜单生成响应
 *
 * @author cxw
 */
@Data
public class MenuSuggestResponse implements Serializable {

    /**
     * 推荐的菜品列表
     */
    private List<MenuItem> items;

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
     * 菜单项
     */
    @Data
    public static class MenuItem implements Serializable {
        /**
         * 菜名（必填）
         */
        private String name;

        /**
         * 菜品描述（可选）
         * 简短描述菜品特点、口味、适合人群等
         */
        private String desc;

        /**
         * 预计烹饪时长（分钟，可选）
         */
        private Integer estimatedMinutes;

        /**
         * 标签（可选）
         * 例如：["家常", "川菜", "下饭", "健康"]
         */
        private List<String> tags;

        /**
         * 匹配的本地菜谱ID（可选）
         * 如果用户已保存过同名或相似菜谱，返回该ID
         */
        private String matchedLocalRecipeId;

        /**
         * 是否为外部推荐（非本地菜谱）
         */
        private Boolean external;

        /**
         * 推荐理由（可选）
         * 简短说明为何推荐此菜
         * 例如："低脂高蛋白，符合减脂需求"
         */
        private String reason;

        private static final long serialVersionUID = 1L;
    }
}
