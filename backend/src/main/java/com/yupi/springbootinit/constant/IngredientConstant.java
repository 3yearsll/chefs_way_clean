package com.yupi.springbootinit.constant;

import java.util.Arrays;
import java.util.List;

/**
 * 食材相关常量
 *
 * @author CodeBuddy
 */
public interface IngredientConstant {

    /**
     * 食材分类 - 主料
     */
    String CATEGORY_MAIN = "main";

    /**
     * 食材分类 - 辅料
     */
    String CATEGORY_AUXILIARY = "auxiliary";

    /**
     * 食材分类 - 调料
     */
    String CATEGORY_SEASONING = "seasoning";

    /**
     * 食材分类 - 其他
     */
    String CATEGORY_OTHER = "other";

    /**
     * 常用计量单位 - 克
     */
    String UNIT_GRAM = "g";

    /**
     * 常用计量单位 - 千克
     */
    String UNIT_KILOGRAM = "kg";

    /**
     * 常用计量单位 - 毫升
     */
    String UNIT_MILLILITER = "ml";

    /**
     * 常用计量单位 - 升
     */
    String UNIT_LITER = "l";

    /**
     * 常用计量单位 - 个
     */
    String UNIT_PIECE = "个";

    /**
     * 常用计量单位 - 勺
     */
    String UNIT_SPOON = "勺";

    /**
     * 常用计量单位 - 杯
     */
    String UNIT_CUP = "杯";

    /**
     * 常用计量单位 - 片
     */
    String UNIT_SLICE = "片";

    /**
     * 常用计量单位 - 根
     */
    String UNIT_ROOT = "根";

    /**
     * 常用计量单位 - 颗
     */
    String UNIT_GRAIN = "颗";

    /**
     * 默认人份数
     */
    Integer DEFAULT_SERVINGS = 2;

    /**
     * 最小人份数
     */
    Integer MIN_SERVINGS = 1;

    /**
     * 最大人份数
     */
    Integer MAX_SERVINGS = 20;

    /**
     * 有效的食材分类列表
     */
    List<String> VALID_CATEGORIES = Arrays.asList(
            CATEGORY_MAIN, CATEGORY_AUXILIARY, CATEGORY_SEASONING, CATEGORY_OTHER
    );

    /**
     * 有效的计量单位列表
     */
    List<String> VALID_UNITS = Arrays.asList(
            UNIT_GRAM, UNIT_KILOGRAM, UNIT_MILLILITER, UNIT_LITER,
            UNIT_PIECE, UNIT_SPOON, UNIT_CUP, UNIT_SLICE, UNIT_ROOT, UNIT_GRAIN
    );
}