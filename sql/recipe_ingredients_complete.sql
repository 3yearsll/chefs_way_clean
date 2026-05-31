-- =====================================================
-- 菜谱原材料清单功能 - 完整数据库初始化脚本
-- 功能：一键创建所有相关表结构、视图、存储过程和函数
-- 作者：CodeBuddy
-- 创建时间：2025-01-09
-- 版本：v1.0
-- =====================================================

-- 设置字符集和排序规则
SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- =====================================================
-- 第一部分：创建食材基础表 (ingredients)
-- =====================================================

-- 创建食材基础表
CREATE TABLE IF NOT EXISTS ingredients (
    -- 主键ID，自增长
    id BIGINT AUTO_INCREMENT COMMENT '主键ID' PRIMARY KEY,
    
    -- 食材基本信息
    name VARCHAR(100) NOT NULL COMMENT '食材名称（≤100字符）',
    category ENUM('main', 'auxiliary', 'seasoning', 'other') DEFAULT 'other' COMMENT '食材分类：main-主料，auxiliary-辅料，seasoning-调料，other-其他',
    defaultUnit VARCHAR(20) DEFAULT 'g' COMMENT '默认计量单位（如：g、ml、个、勺等）',
    
    -- 扩展信息字段（预留接口）
    description VARCHAR(255) NULL COMMENT '食材描述信息（可空）',
    nutritionInfo JSON NULL COMMENT '营养信息（JSON格式，预留扩展）',
    
    -- 系统管理字段
    createTime DATETIME DEFAULT CURRENT_TIMESTAMP NOT NULL COMMENT '创建时间',
    updateTime DATETIME DEFAULT CURRENT_TIMESTAMP NOT NULL ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    isDelete TINYINT(1) DEFAULT 0 NOT NULL COMMENT '逻辑删除标识：0-正常，1-已删除',
    
    -- 索引优化
    INDEX idx_ingredients_name (name) COMMENT '食材名称索引，优化搜索性能',
    INDEX idx_ingredients_category (category) COMMENT '食材分类索引，优化分类查询',
    INDEX idx_ingredients_update_time (updateTime) COMMENT '更新时间索引，优化时间范围查询',
    
    -- 唯一约束
    UNIQUE KEY uk_ingredients_name (name) COMMENT '食材名称唯一约束'
) 
COMMENT '食材基础信息表：存储系统中所有食材的基础属性和分类信息' 
CHARSET = utf8mb4 
COLLATE = utf8mb4_unicode_ci;

-- =====================================================
-- 第二部分：创建菜谱食材关联表 (recipe_ingredients)
-- =====================================================

-- 创建菜谱食材关联表
CREATE TABLE IF NOT EXISTS recipe_ingredients (
    -- 主键ID，自增长
    id BIGINT AUTO_INCREMENT COMMENT '主键ID' PRIMARY KEY,
    
    -- 关联关系字段
    recipeId BIGINT NOT NULL COMMENT '菜谱ID，关联recipe表',
    ingredientId BIGINT NOT NULL COMMENT '食材ID，关联ingredients表',
    
    -- 用量信息字段
    quantity DECIMAL(10,2) NOT NULL COMMENT '食材用量（支持小数，如：100.5）',
    unit VARCHAR(20) NOT NULL COMMENT '计量单位（如：g、ml、个、勺等）',
    
    -- 分类和排序字段
    category ENUM('main', 'auxiliary', 'seasoning') DEFAULT 'main' COMMENT '在此菜谱中的食材分类：main-主料，auxiliary-辅料，seasoning-调料',
    sortOrder INT DEFAULT 0 COMMENT '显示排序序号，同分类内按此字段排序',
    
    -- 扩展信息字段（预留接口）
    note VARCHAR(200) NULL COMMENT '食材备注信息（如：切丝、切块等处理方式）',
    isOptional TINYINT(1) DEFAULT 0 COMMENT '是否为可选食材：0-必需，1-可选',
    
    -- 系统管理字段
    createTime DATETIME DEFAULT CURRENT_TIMESTAMP NOT NULL COMMENT '创建时间',
    updateTime DATETIME DEFAULT CURRENT_TIMESTAMP NOT NULL ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    isDelete TINYINT(1) DEFAULT 0 NOT NULL COMMENT '逻辑删除标识：0-正常，1-已删除',
    
    -- 外键约束，确保数据完整性
    CONSTRAINT fk_recipe_ingredients_recipe 
        FOREIGN KEY (recipeId) REFERENCES recipe(id) 
        ON DELETE CASCADE,
    CONSTRAINT fk_recipe_ingredients_ingredient 
        FOREIGN KEY (ingredientId) REFERENCES ingredients(id) 
        ON DELETE RESTRICT,
    
    -- 索引优化
    INDEX idx_recipe_ingredients_recipe (recipeId) COMMENT '菜谱ID索引，优化按菜谱查询食材',
    INDEX idx_recipe_ingredients_ingredient (ingredientId) COMMENT '食材ID索引，优化按食材查询菜谱',
    INDEX idx_recipe_ingredients_category (category) COMMENT '食材分类索引，优化分类查询',
    INDEX idx_recipe_ingredients_sort (recipeId, category, sortOrder) COMMENT '复合索引，优化排序查询',
    INDEX idx_recipe_ingredients_update_time (updateTime) COMMENT '更新时间索引，优化时间范围查询',
    
    -- 唯一约束，防止同一菜谱中重复添加相同食材
    UNIQUE KEY uk_recipe_ingredient (recipeId, ingredientId) COMMENT '菜谱-食材唯一约束'
) 
COMMENT '菜谱食材关联表：记录每个菜谱所需的具体食材及用量信息' 
CHARSET = utf8mb4 
COLLATE = utf8mb4_unicode_ci;

-- =====================================================
-- 第三部分：扩展recipe表结构
-- =====================================================

-- 为recipe表添加新字段（使用安全的添加方式）
-- 检查字段是否存在，如果不存在则添加
SET @sql = '';
SELECT COUNT(*) INTO @col_exists 
FROM information_schema.columns 
WHERE table_schema = DATABASE() 
  AND table_name = 'recipe' 
  AND column_name = 'servings';

SET @sql = IF(@col_exists = 0, 
    'ALTER TABLE recipe ADD COLUMN servings INT DEFAULT 2 COMMENT ''标准人份数（默认2人份）''', 
    'SELECT ''Column servings already exists'' as message');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SELECT COUNT(*) INTO @col_exists 
FROM information_schema.columns 
WHERE table_schema = DATABASE() 
  AND table_name = 'recipe' 
  AND column_name = 'totalTime';

SET @sql = IF(@col_exists = 0, 
    'ALTER TABLE recipe ADD COLUMN totalTime INT NULL COMMENT ''总耗时（分钟）：包含准备和烹饪的总时间''', 
    'SELECT ''Column totalTime already exists'' as message');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 为新字段添加索引，优化查询性能（安全方式）
SET @sql = '';
SELECT COUNT(*) INTO @index_exists 
FROM information_schema.statistics 
WHERE table_schema = DATABASE() 
  AND table_name = 'recipe' 
  AND index_name = 'idx_recipe_servings';

SET @sql = IF(@index_exists = 0, 
    'CREATE INDEX idx_recipe_servings ON recipe (servings)', 
    'SELECT ''Index idx_recipe_servings already exists'' as message');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SELECT COUNT(*) INTO @index_exists 
FROM information_schema.statistics 
WHERE table_schema = DATABASE() 
  AND table_name = 'recipe' 
  AND index_name = 'idx_recipe_total_time';

SET @sql = IF(@index_exists = 0, 
    'CREATE INDEX idx_recipe_total_time ON recipe (totalTime)', 
    'SELECT ''Index idx_recipe_total_time already exists'' as message');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- =====================================================
-- 第四部分：创建视图
-- =====================================================

-- 创建菜谱食材详情视图
CREATE OR REPLACE VIEW v_recipe_ingredients_detail AS
SELECT 
    ri.id AS relationId,
    ri.recipeId,
    r.name AS recipeName,
    ri.ingredientId,
    i.name AS ingredientName,
    ri.quantity,
    ri.unit,
    ri.category AS ingredientCategory,
    ri.sortOrder,
    ri.note,
    ri.isOptional,
    i.description AS ingredientDescription,
    ri.createTime,
    ri.updateTime
FROM recipe_ingredients ri
INNER JOIN recipe r ON ri.recipeId = r.id AND r.isDelete = 0
INNER JOIN ingredients i ON ri.ingredientId = i.id AND i.isDelete = 0
WHERE ri.isDelete = 0
ORDER BY ri.recipeId, ri.category, ri.sortOrder, ri.id;

-- 创建菜谱完整信息视图
CREATE OR REPLACE VIEW v_recipe_complete_info AS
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
-- 第五部分：创建存储过程和函数
-- =====================================================

-- 删除已存在的存储过程和函数
DROP PROCEDURE IF EXISTS sp_batch_add_recipe_ingredients;
DROP PROCEDURE IF EXISTS sp_recommend_recipes;
DROP FUNCTION IF EXISTS fn_calculate_ingredient_quantity;
DROP FUNCTION IF EXISTS fn_calculate_recipe_complexity;

DELIMITER //

-- 批量添加菜谱食材存储过程
CREATE PROCEDURE sp_batch_add_recipe_ingredients(
    IN p_recipe_id BIGINT,
    IN p_ingredients_json JSON
)
COMMENT '批量添加菜谱食材存储过程'
BEGIN
    DECLARE v_ingredient_count INT DEFAULT 0;
    DECLARE v_index INT DEFAULT 0;
    DECLARE v_ingredient_id BIGINT;
    DECLARE v_quantity DECIMAL(10,2);
    DECLARE v_unit VARCHAR(20);
    DECLARE v_category VARCHAR(20);
    DECLARE v_sort_order INT;
    DECLARE v_note VARCHAR(200);
    DECLARE v_is_optional TINYINT(1);
    
    -- 声明异常处理
    DECLARE EXIT HANDLER FOR SQLEXCEPTION
    BEGIN
        ROLLBACK;
        RESIGNAL;
    END;
    
    -- 开始事务
    START TRANSACTION;
    
    -- 获取食材数组长度
    SET v_ingredient_count = JSON_LENGTH(p_ingredients_json);
    
    -- 循环处理每个食材
    WHILE v_index < v_ingredient_count DO
        -- 提取食材信息
        SET v_ingredient_id = JSON_UNQUOTE(JSON_EXTRACT(p_ingredients_json, CONCAT('$[', v_index, '].ingredientId')));
        SET v_quantity = JSON_UNQUOTE(JSON_EXTRACT(p_ingredients_json, CONCAT('$[', v_index, '].quantity')));
        SET v_unit = JSON_UNQUOTE(JSON_EXTRACT(p_ingredients_json, CONCAT('$[', v_index, '].unit')));
        SET v_category = COALESCE(JSON_UNQUOTE(JSON_EXTRACT(p_ingredients_json, CONCAT('$[', v_index, '].category'))), 'main');
        SET v_sort_order = COALESCE(JSON_UNQUOTE(JSON_EXTRACT(p_ingredients_json, CONCAT('$[', v_index, '].sortOrder'))), v_index);
        SET v_note = JSON_UNQUOTE(JSON_EXTRACT(p_ingredients_json, CONCAT('$[', v_index, '].note')));
        SET v_is_optional = COALESCE(JSON_UNQUOTE(JSON_EXTRACT(p_ingredients_json, CONCAT('$[', v_index, '].isOptional'))), 0);
        
        -- 插入食材记录
        INSERT INTO recipe_ingredients (
            recipeId, ingredientId, quantity, unit, category, 
            sortOrder, note, isOptional
        ) VALUES (
            p_recipe_id, v_ingredient_id, v_quantity, v_unit, v_category,
            v_sort_order, v_note, v_is_optional
        ) ON DUPLICATE KEY UPDATE
            quantity = VALUES(quantity),
            unit = VALUES(unit),
            category = VALUES(category),
            sortOrder = VALUES(sortOrder),
            note = VALUES(note),
            isOptional = VALUES(isOptional),
            updateTime = CURRENT_TIMESTAMP;
        
        SET v_index = v_index + 1;
    END WHILE;
    
    -- 提交事务
    COMMIT;
    
    -- 返回成功信息
    SELECT CONCAT('成功处理 ', v_ingredient_count, ' 个食材') AS result;
    
END //

-- 智能推荐菜谱存储过程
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

-- 计算按人数调整后的食材用量函数
CREATE FUNCTION fn_calculate_ingredient_quantity(
    p_original_quantity DECIMAL(10,2),
    p_original_servings INT,
    p_target_servings INT
) RETURNS DECIMAL(10,2)
READS SQL DATA
DETERMINISTIC
COMMENT '计算按人数调整后的食材用量'
BEGIN
    DECLARE v_adjusted_quantity DECIMAL(10,2);
    
    -- 计算调整后的用量
    IF p_original_servings > 0 THEN
        SET v_adjusted_quantity = ROUND(p_original_quantity * p_target_servings / p_original_servings, 2);
    ELSE
        SET v_adjusted_quantity = p_original_quantity;
    END IF;
    
    RETURN v_adjusted_quantity;
END //

-- 计算菜谱复杂度评级函数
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
-- 第六部分：初始化基础数据
-- =====================================================

-- 插入常用主料食材
INSERT IGNORE INTO ingredients (name, category, defaultUnit, description) VALUES
('猪肉', 'main', 'g', '新鲜猪肉，适合炒制、炖煮'),
('牛肉', 'main', 'g', '新鲜牛肉，适合炒制、烧烤'),
('鸡肉', 'main', 'g', '新鲜鸡肉，适合多种烹饪方式'),
('鸡蛋', 'main', '个', '新鲜鸡蛋'),
('豆腐', 'main', '块', '嫩豆腐或老豆腐'),
('土豆', 'main', 'g', '新鲜土豆'),
('白菜', 'main', 'g', '新鲜大白菜'),
('西红柿', 'main', '个', '新鲜西红柿');

-- 插入常用辅料食材
INSERT IGNORE INTO ingredients (name, category, defaultUnit, description) VALUES
('洋葱', 'auxiliary', '个', '新鲜洋葱，增加香味'),
('胡萝卜', 'auxiliary', 'g', '新鲜胡萝卜'),
('青椒', 'auxiliary', '个', '新鲜青椒'),
('蒜', 'auxiliary', '瓣', '新鲜大蒜'),
('生姜', 'auxiliary', 'g', '新鲜生姜'),
('香菜', 'auxiliary', 'g', '新鲜香菜'),
('葱', 'auxiliary', '根', '新鲜大葱或小葱');

-- 插入常用调料食材
INSERT IGNORE INTO ingredients (name, category, defaultUnit, description) VALUES
('盐', 'seasoning', 'g', '食用盐'),
('生抽', 'seasoning', 'ml', '生抽酱油'),
('老抽', 'seasoning', 'ml', '老抽酱油，用于上色'),
('料酒', 'seasoning', 'ml', '烹饪用料酒'),
('白糖', 'seasoning', 'g', '白砂糖'),
('醋', 'seasoning', 'ml', '食用醋'),
('胡椒粉', 'seasoning', 'g', '黑胡椒粉或白胡椒粉'),
('香油', 'seasoning', 'ml', '芝麻香油'),
('植物油', 'seasoning', 'ml', '烹饪用植物油');

-- =====================================================
-- 第七部分：更新现有数据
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

-- 恢复外键检查
SET FOREIGN_KEY_CHECKS = 1;

-- =====================================================
-- 安装完成提示
-- =====================================================

SELECT '菜谱原材料清单功能数据库结构创建完成！' AS message,
       '包含ingredients表、recipe_ingredients表、相关视图、存储过程和函数' AS details,
       CONCAT('共初始化 ', COUNT(*), ' 个基础食材') AS ingredient_count
FROM ingredients WHERE isDelete = 0;