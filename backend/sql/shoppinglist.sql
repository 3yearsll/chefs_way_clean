-- =====================================================
-- 购物清单表 (shopping_list) 创建脚本
-- 功能：记录用户的购物清单，包含食材及其数量单位信息
-- 作者：Assistant
-- 创建时间：2025-09-22
-- =====================================================

-- 创建购物清单表
CREATE TABLE shopping_list (
    -- 主键ID，自增长
    id BIGINT AUTO_INCREMENT COMMENT '主键ID' PRIMARY KEY,
    
    -- 关联关系字段
    userId BIGINT NOT NULL COMMENT '用户ID，关联user表',
    ingredientId BIGINT NOT NULL COMMENT '食材ID，关联ingredients表',
    
    -- 数量和单位信息
    quantity DECIMAL(10,2) NOT NULL COMMENT '食材数量（支持小数，如：0.5kg）',
    unit ENUM('g', 'kg') NOT NULL COMMENT '计量单位：g-克，kg-千克',
    
    -- 购物状态和备注
    isPurchased TINYINT(1) DEFAULT 0 COMMENT '购买状态：0-未购买，1-已购买',
    note VARCHAR(200) NULL COMMENT '备注信息（如：超市、品牌偏好等）',
    
    -- 系统管理字段
    createTime DATETIME DEFAULT CURRENT_TIMESTAMP NOT NULL COMMENT '创建时间',
    updateTime DATETIME DEFAULT CURRENT_TIMESTAMP NOT NULL ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    isDelete TINYINT(1) DEFAULT 0 NOT NULL COMMENT '逻辑删除标识：0-正常，1-已删除',
    
    -- 外键约束，确保数据完整性
    CONSTRAINT fk_shopping_list_user 
        FOREIGN KEY (userId) REFERENCES user(id) 
        ON DELETE CASCADE,
    CONSTRAINT fk_shopping_list_ingredient 
        FOREIGN KEY (ingredientId) REFERENCES ingredients(id) 
        ON DELETE RESTRICT,
    
    -- 索引优化
    INDEX idx_shopping_list_user (userId) COMMENT '用户ID索引，优化按用户查询',
    INDEX idx_shopping_list_ingredient (ingredientId) COMMENT '食材ID索引，优化按食材查询',
    INDEX idx_shopping_list_status (isPurchased) COMMENT '购买状态索引，优化状态筛选',
    INDEX idx_shopping_list_create_time (createTime) COMMENT '创建时间索引，优化时间排序',
    
    -- 唯一约束，防止同一用户重复添加相同食材
    UNIQUE KEY uk_user_ingredient (userId, ingredientId) COMMENT '用户-食材唯一约束'
) 
COMMENT '购物清单表：记录用户的购物清单食材及数量信息' 
CHARSET = utf8mb4 
COLLATE = utf8mb4_unicode_ci;

-- =====================================================
-- 创建视图：购物清单详情视图
-- 功能：联合查询用户、食材信息，便于前端展示
-- =====================================================

CREATE VIEW v_shopping_list_detail AS
SELECT 
    sl.id AS shoppingListId,
    sl.userId,
    u.userName,
    sl.ingredientId,
    i.name AS ingredientName,
    i.category AS ingredientCategory,
    sl.quantity,
    sl.unit,
    sl.isPurchased,
    sl.note,
    i.description AS ingredientDescription,
    sl.createTime,
    sl.updateTime
FROM shopping_list sl
INNER JOIN user u ON sl.userId = u.id AND u.isDelete = 0
INNER JOIN ingredients i ON sl.ingredientId = i.id AND i.isDelete = 0
WHERE sl.isDelete = 0
ORDER BY sl.isPurchased ASC, sl.createTime DESC;

-- =====================================================
-- 创建存储过程：从菜谱批量添加到购物清单
-- 功能：将菜谱中的食材批量添加到用户购物清单
-- =====================================================

DELIMITER //

CREATE PROCEDURE sp_add_recipe_to_shopping_list(
    IN p_user_id BIGINT,
    IN p_recipe_id BIGINT,
    IN p_servings_multiplier DECIMAL(3,2)
)
COMMENT '从菜谱批量添加食材到购物清单'
BEGIN
    -- 声明所有变量
    DECLARE v_ingredient_count INT DEFAULT 0;
    DECLARE v_success_count INT DEFAULT 0;
    DECLARE v_duplicate_count INT DEFAULT 0;
    
    -- 声明异常处理（必须在所有变量声明之后，其他语句之前）
    DECLARE EXIT HANDLER FOR SQLEXCEPTION
    BEGIN
        ROLLBACK;
        RESIGNAL;
    END;
    
    -- 设置默认值
    IF p_servings_multiplier IS NULL THEN
        SET p_servings_multiplier = 1.00;
    END IF;
    
    -- 开始事务
    START TRANSACTION;
    
    -- 插入菜谱食材到购物清单（处理重复项）
    INSERT INTO shopping_list (userId, ingredientId, quantity, unit, note)
    SELECT 
        p_user_id,
        ri.ingredientId,
        ROUND(ri.quantity * p_servings_multiplier, 2),
        CASE 
            WHEN ri.unit IN ('g', 'kg') THEN ri.unit
            ELSE 'g'  -- 默认转换为克
        END,
        CONCAT('来自菜谱：', r.name) AS note
    FROM recipe_ingredients ri
    INNER JOIN recipe r ON ri.recipeId = r.id
    WHERE ri.recipeId = p_recipe_id 
      AND ri.isDelete = 0 
      AND r.isDelete = 0
    ON DUPLICATE KEY UPDATE
        quantity = quantity + VALUES(quantity),
        note = CONCAT(IFNULL(note, ''), '；', VALUES(note)),
        updateTime = CURRENT_TIMESTAMP;
    
    -- 获取影响的行数
    SET v_success_count = ROW_COUNT();
    
    -- 提交事务
    COMMIT;
    
    -- 返回操作结果
    SELECT 
        p_recipe_id AS recipeId,
        v_success_count AS addedItems,
        CONCAT('成功处理 ', v_success_count, ' 个食材项目') AS result;
    
END //

DELIMITER ;