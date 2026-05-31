-- =====================================================
-- 食材基础表 (ingredients) 创建脚本
-- 功能：管理系统中所有食材的基础信息
-- 作者：CodeBuddy
-- 创建时间：2025-01-09
-- =====================================================

-- 创建食材基础表
CREATE TABLE ingredients (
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
-- 初始化基础食材数据
-- 提供常用食材的预设数据，便于系统初始化
-- =====================================================

-- 插入常用主料食材
INSERT INTO ingredients (name, category, defaultUnit, description) VALUES
('猪肉', 'main', 'g', '新鲜猪肉，适合炒制、炖煮'),
('牛肉', 'main', 'g', '新鲜牛肉，适合炒制、烧烤'),
('鸡肉', 'main', 'g', '新鲜鸡肉，适合多种烹饪方式'),
('鸡蛋', 'main', '个', '新鲜鸡蛋'),
('豆腐', 'main', '块', '嫩豆腐或老豆腐'),
('土豆', 'main', 'g', '新鲜土豆'),
('白菜', 'main', 'g', '新鲜大白菜'),
('西红柿', 'main', '个', '新鲜西红柿');

-- 插入常用辅料食材
INSERT INTO ingredients (name, category, defaultUnit, description) VALUES
('洋葱', 'auxiliary', '个', '新鲜洋葱，增加香味'),
('胡萝卜', 'auxiliary', 'g', '新鲜胡萝卜'),
('青椒', 'auxiliary', '个', '新鲜青椒'),
('蒜', 'auxiliary', '瓣', '新鲜大蒜'),
('生姜', 'auxiliary', 'g', '新鲜生姜'),
('香菜', 'auxiliary', 'g', '新鲜香菜'),
('葱', 'auxiliary', '根', '新鲜大葱或小葱');

-- 插入常用调料食材
INSERT INTO ingredients (name, category, defaultUnit, description) VALUES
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
-- 数据完整性检查
-- 验证表结构和初始数据是否正确创建
-- =====================================================

-- 查看表结构
-- DESCRIBE ingredients;

-- 统计各分类食材数量
-- SELECT category, COUNT(*) as count FROM ingredients WHERE isDelete = 0 GROUP BY category;

-- 查看所有食材列表
-- SELECT id, name, category, defaultUnit, description FROM ingredients WHERE isDelete = 0 ORDER BY category, name;