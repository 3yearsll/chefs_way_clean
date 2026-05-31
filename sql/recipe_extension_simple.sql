-- =====================================================
-- 菜谱表 (recipe) 扩展脚本 - 简化版本
-- 功能：为现有recipe表添加人份数和总耗时字段
-- 兼容性：适用于所有MySQL版本
-- 作者：CodeBuddy
-- 创建时间：2025-01-09
-- =====================================================

-- 方案1：直接添加字段（如果字段已存在会报错，但不影响后续操作）
-- 建议：在生产环境中先检查字段是否存在

-- 添加人份数字段
ALTER TABLE recipe ADD COLUMN servings INT DEFAULT 2 COMMENT '标准人份数（默认2人份）';

-- 添加总耗时字段  
ALTER TABLE recipe ADD COLUMN totalTime INT NULL COMMENT '总耗时（分钟）：包含准备和烹饪的总时间';

-- 为新字段添加索引，优化查询性能
CREATE INDEX idx_recipe_servings ON recipe (servings);
CREATE INDEX idx_recipe_total_time ON recipe (totalTime);

-- =====================================================
-- 为现有数据设置默认值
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
-- 验证扩展结果
-- =====================================================

-- 查看扩展后的表结构
DESCRIBE recipe;

-- 查看字段添加结果
SELECT 
    COLUMN_NAME,
    DATA_TYPE,
    IS_NULLABLE,
    COLUMN_DEFAULT,
    COLUMN_COMMENT
FROM information_schema.COLUMNS 
WHERE TABLE_SCHEMA = DATABASE() 
  AND TABLE_NAME = 'recipe' 
  AND COLUMN_NAME IN ('servings', 'totalTime');

-- 统计现有数据情况
SELECT 
    COUNT(*) as total_recipes,
    COUNT(servings) as recipes_with_servings,
    COUNT(totalTime) as recipes_with_time,
    AVG(servings) as avg_servings,
    AVG(totalTime) as avg_time
FROM recipe 
WHERE isDelete = 0;