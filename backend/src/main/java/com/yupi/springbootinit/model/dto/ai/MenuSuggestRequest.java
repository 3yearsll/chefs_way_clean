package com.yupi.springbootinit.model.dto.ai;

import lombok.Data;

import java.io.Serializable;
import java.util.List;
import java.util.Map;

/**
 * 菜单生成请求
 * 支持完整生成和单项替换两种模式
 *
 * @author cxw
 */
@Data
public class MenuSuggestRequest implements Serializable {

    /**
     * 场景描述（必填）
     * 例如：家常日常、一人食、健康减脂、朋友聚会、节庆宴请、川湘重味
     * 或自定义场景如："周末家庭聚餐"、"宝宝辅食"
     */
    private String scene;

    /**
     * 用餐人数（必填，1-10）
     */
    private Integer people;

    /**
     * 需要生成的菜品数量（可选，默认4）
     * - 完整生成模式：通常为 3-6
     * - 替换模式：设置为 1
     */
    private Integer count = 4;

    /**
     * 目标总时长（分钟，可选）
     * 用于限制推荐菜品的总体烹饪时间
     */
    private Integer targetMinutes;

    /**
     * 饮食偏好（可选）
     */
    private Preferences preferences;

    /**
     * 排除的菜品（可选）
     * 用于替换场景：排除不想要的菜品
     * 例如：["宫保鸡丁", "麻婆豆腐"]
     */
    private List<String> exclude;

    /**
     * 当前菜单（可选）
     * 用于替换场景：告知 AI 当前已有哪些菜，避免推荐重复类型
     * 例如：["清蒸鲈鱼", "蒜蓉西兰花", "紫菜蛋花汤"]
     */
    private List<String> currentMenu;

    /**
     * 用户的菜谱库（必填）
     * 必须传入用户已保存的所有菜谱，AI 只从中选择推荐
     * 注意：用户菜谱数量必须 >= 10 道，否则功能不可用
     */
    private List<UserRecipe> userRecipes;

    private static final long serialVersionUID = 1L;

    /**
     * 饮食偏好
     */
    @Data
    public static class Preferences implements Serializable {
        /**
         * 忌口食材
         * 例如：["香菜", "花生", "海鲜", "辣椒"]
         */
        private List<String> avoid;

        /**
         * 口味偏好
         * 例如：["清淡", "微辣", "酸甜"]
         */
        private List<String> taste;

        /**
         * 烹饪方式偏好
         * 例如：["蒸", "煮", "炒"]
         */
        private List<String> methods;

        private static final long serialVersionUID = 1L;
    }

    /**
     * 用户菜谱（简化版）
     */
    @Data
    public static class UserRecipe implements Serializable {
        /**
         * 菜谱ID
         */
        private String id;

        /**
         * 菜名
         */
        private String name;

        /**
         * 标签
         */
        private List<String> tags;

        /**
         * 总耗时（分钟）
         */
        private Integer totalTime;

        private static final long serialVersionUID = 1L;
    }
}
