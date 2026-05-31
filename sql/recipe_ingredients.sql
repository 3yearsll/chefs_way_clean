-- =====================================================
-- 菜谱食材关联表 (recipe_ingredients) 创建脚本
-- 功能：建立菜谱与食材的多对多关联关系，记录具体用量信息
-- 作者：CodeBuddy
-- 创建时间：2025-01-09
-- =====================================================

-- 创建菜谱食材关联表
CREATE TABLE recipe_ingredients (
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
-- 创建视图：菜谱食材详情视图
-- 功能：联合查询菜谱、食材信息，便于前端展示
-- =====================================================

CREATE VIEW v_recipe_ingredients_detail AS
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

-- =====================================================
-- 创建存储过程：批量添加菜谱食材
-- 功能：支持一次性为菜谱添加多个食材，提高操作效率
-- =====================================================

DELIMITER //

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

DELIMITER ;

-- =====================================================
-- 创建函数：计算菜谱按人数调整后的食材用量
-- 功能：根据目标人数计算调整后的食材用量
-- =====================================================

DELIMITER //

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

DELIMITER ;

-- =====================================================
-- 数据完整性检查和示例查询
-- =====================================================

-- 查看表结构
-- DESCRIBE recipe_ingredients;

-- 查看视图结构
-- DESCRIBE v_recipe_ingredients_detail;

-- 示例：查询某个菜谱的所有食材（按分类和排序）
-- SELECT * FROM v_recipe_ingredients_detail WHERE recipeId = 1 ORDER BY ingredientCategory, sortOrder;

-- 示例：统计各菜谱的食材数量
-- SELECT recipeId, recipeName, COUNT(*) as ingredientCount 
-- FROM v_recipe_ingredients_detail 
-- GROUP BY recipeId, recipeName;