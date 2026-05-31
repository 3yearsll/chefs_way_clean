-- 修复所有菜谱的 totalTime 字段
-- 将所有步骤的 estMinutes 求和，更新到对应菜谱的 totalTime 字段

-- 更新所有菜谱的 totalTime
UPDATE recipe r
SET totalTime = (
    SELECT COALESCE(SUM(COALESCE(rs.estMinutes, 0)), 0)
    FROM recipe_step rs
    WHERE rs.recipeId = r.id
      AND rs.isDelete = 0
)
WHERE r.isDelete = 0;

-- 查看修复结果（可选）
SELECT 
    r.id,
    r.name,
    r.stepCount,
    r.totalTime AS updated_total_time,
    (SELECT COUNT(*) FROM recipe_step WHERE recipeId = r.id AND isDelete = 0) AS actual_step_count,
    (SELECT SUM(COALESCE(estMinutes, 0)) FROM recipe_step WHERE recipeId = r.id AND isDelete = 0) AS calculated_total_time
FROM recipe r
WHERE r.isDelete = 0
ORDER BY r.createTime DESC
LIMIT 20;
