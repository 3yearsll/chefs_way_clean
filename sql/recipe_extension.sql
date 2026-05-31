-- =====================================================
-- 菜谱表 (recipe) 扩展脚本
-- 功能：为现有recipe表添加人份数和总耗时字段
-- 作者：CodeBuddy
-- 创建时间：2025-01-09
-- =====================================================

-- 为recipe表添加新字段
ALTER TABLE recipe 
ADD COLUMN servings INT DEFAULT 2 COMMENT '标准人份数（默认2人份）',
ADD COLUMN totalTime INT NULL COMMENT '总耗时（分钟）：包含准备和烹饪的总时间';

-- 为新字段添加索引，优化查询性能
CREATE INDEX idx_recipe_servings ON recipe (servings) COMMENT '人份数索引，优化按人份数查询';
CREATE INDEX idx_recipe_total_time ON recipe (totalTime) COMMENT '总耗时索引，优化按时间查询';

-- =====================================================
-- 创建视图：菜谱完整信息视图
-- 功能：整合菜谱基本信息、食材统计、步骤统计等
-- =====================================================

CREATE VIEW v_recipe_complete_info AS
SELECT 
    r.id,
    r.userId,
    r.name,
    r.category,
    r.coverKey,
    r.coverStatus,
    r.stepCount,
    r.servings,
    r.totalTime,
    r.tags,
    r.introduction,
    r.createTime,
    r.updateTime,
    -- 统计食材数量
    COALESCE(ingredient_stats.ingredientCount, 0) AS ingredientCount,
    COALESCE(ingredient_stats.mainIngredientCount, 0) AS mainIngredientCount,
    COALESCE(ingredient_stats.auxiliaryIngredientCount, 0) AS auxiliaryIngredientCount,
    COALESCE(ingredient_stats.seasoningIngredientCount, 0) AS seasoningIngredientCount,
    -- 计算平均每人用时
    CASE 
        WHEN r.servings > 0 AND r.totalTime IS NOT NULL 
        THEN ROUND(r.totalTime / r.servings, 1)
        ELSE NULL 
    END AS timePerServing
FROM recipe r
LEFT JOIN (
    SELECT 
        ri.recipeId,
        COUNT(*) AS ingredientCount,
        SUM(CASE WHEN ri.category = 'main' THEN 1 ELSE 0 END) AS mainIngredientCount,
        SUM(CASE WHEN ri.category = 'auxiliary' THEN 1 ELSE 0 END) AS auxiliaryIngredientCount,
        SUM(CASE WHEN ri.category = 'seasoning' THEN 1 ELSE 0 END) AS seasoningIngredientCount
    FROM recipe_ingredients ri
    WHERE ri.isDelete = 0
    GROUP BY ri.recipeId
) ingredient_stats ON r.id = ingredient_stats.recipeId
WHERE r.isDelete = 0;

-- =====================================================
-- 创建存储过程：智能推荐菜谱
-- 功能：根据可用时间、人数等条件推荐合适的菜谱
-- =====================================================

DELIMITER //

CREATE PROCEDURE sp_recommend_recipes(
    IN p_max_time INT,           -- 最大可用时间（分钟）
    IN p_target_servings INT,    -- 目标人数
    IN p_category VARCHAR(64),   -- 菜谱分类（可选）
    IN p_limit INT DEFAULT 10   -- 返回数量限制
)
COMMENT '智能推荐菜谱存储过程'
BEGIN
    SELECT 
        r.id,
        r.name,
        r.category,
        r.servings,
        r.totalTime,
        r.ingredientCount,
        r.introduction,
        -- 计算匹配度评分
        (
            -- 时间匹配度（50%权重）
            CASE 
                WHEN r.totalTime IS NULL THEN 0.3
                WHEN r.totalTime <= p_max_time THEN 0.5
                WHEN r.totalTime <= p_max_time * 1.2 THEN 0.3
                ELSE 0.1
            END +
            -- 人数匹配度（30%权重）
            CASE 
                WHEN r.servings = p_target_servings THEN 0.3
                WHEN ABS(r.servings - p_target_servings) <= 1 THEN 0.2
                WHEN ABS(r.servings - p_target_servings) <= 2 THEN 0.1
                ELSE 0.05
            END +
            -- 食材丰富度（20%权重）
            CASE 
                WHEN r.ingredientCount >= 8 THEN 0.2
                WHEN r.ingredientCount >= 5 THEN 0.15
                WHEN r.ingredientCount >= 3 THEN 0.1
                ELSE 0.05
            END
        ) AS matchScore
    FROM v_recipe_complete_info r
    WHERE 
        (p_category IS NULL OR r.category = p_category)
        AND (p_max_time IS NULL OR r.totalTime IS NULL OR r.totalTime <= p_max_time * 1.5)
    ORDER BY matchScore DESC, r.updateTime DESC
    LIMIT p_limit;
END //

DELIMITER ;

-- =====================================================
-- 创建函数：计算菜谱复杂度评级
-- 功能：根据食材数量、步骤数量、耗时等计算菜谱复杂度
-- =====================================================

DELIMITER //

CREATE FUNCTION fn_calculate_recipe_complexity(
    p_ingredient_count INT,
    p_step_count INT,
    p_total_time INT
) RETURNS VARCHAR(10)
READS SQL DATA
DETERMINISTIC
COMMENT '计算菜谱复杂度评级：简单、中等、复杂'
BEGIN
    DECLARE v_complexity_score INT DEFAULT 0;
    DECLARE v_complexity_level VARCHAR(10);
    
    -- 根据食材数量计分（0-30分）
    SET v_complexity_score = v_complexity_score + 
        CASE 
            WHEN p_ingredient_count <= 3 THEN 5
            WHEN p_ingredient_count <= 6 THEN 15
            WHEN p_ingredient_count <= 10 THEN 25
            ELSE 30
        END;
    
    -- 根据步骤数量计分（0-40分）
    SET v_complexity_score = v_complexity_score + 
        CASE 
            WHEN p_step_count <= 3 THEN 10
            WHEN p_step_count <= 6 THEN 20
            WHEN p_step_count <= 10 THEN 30
            ELSE 40
        END;
    
    -- 根据总耗时计分（0-30分）
    SET v_complexity_score = v_complexity_score + 
        CASE 
            WHEN p_total_time IS NULL THEN 15
            WHEN p_total_time <= 30 THEN 10
            WHEN p_total_time <= 60 THEN 20
            WHEN p_total_time <= 120 THEN 25
            ELSE 30
        END;
    
    -- 根据总分确定复杂度等级
    SET v_complexity_level = 
        CASE 
            WHEN v_complexity_score <= 35 THEN '简单'
            WHEN v_complexity_score <= 70 THEN '中等'
            ELSE '复杂'
        END;
    
    RETURN v_complexity_level;
END //

DELIMITER ;

-- =====================================================
-- 更新现有数据：为已有菜谱设置默认值
-- =====================================================

-- 为现有菜谱设置默认人份数（如果为NULL）
UPDATE recipe 
SET servings = 2 
WHERE servings IS NULL AND isDelete = 0;

-- 根据步骤数量估算总耗时（如果为NULL且有步骤）
UPDATE recipe r
SET totalTime = (
    SELECT COALESCE(SUM(rs.estMinutes), r.stepCount * 15)
    FROM recipe_step rs 
    WHERE rs.recipeId = r.id AND rs.isDelete = 0
)
WHERE r.totalTime IS NULL 
  AND r.isDelete = 0 
  AND EXISTS (
      SELECT 1 FROM recipe_step rs 
      WHERE rs.recipeId = r.id AND rs.isDelete = 0
  );

-- =====================================================
-- 数据完整性检查和示例查询
-- =====================================================

-- 查看扩展后的表结构
-- DESCRIBE recipe;

-- 查看完整信息视图结构
-- DESCRIBE v_recipe_complete_info;

-- 示例：查询所有菜谱的完整信息
-- SELECT * FROM v_recipe_complete_info ORDER BY updateTime DESC LIMIT 10;

-- 示例：查询适合2人份、60分钟内完成的菜谱
-- CALL sp_recommend_recipes(60, 2, NULL, 5);

-- 示例：查看各复杂度等级的菜谱数量统计
-- SELECT 
--     fn_calculate_recipe_complexity(ingredientCount, stepCount, totalTime) AS complexity,
--     COUNT(*) AS recipeCount
-- FROM v_recipe_complete_info 
-- GROUP BY complexity;