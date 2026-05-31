-- =====================================================
-- PGVector 向量数据库初始化脚本
-- 数据库: chefs_way_vectors (PostgreSQL 17 + PGVector)
-- 用途: RAG 菜谱向量存储
-- =====================================================

-- 1. 创建数据库 (在 psql 中以 postgres 用户执行)
-- CREATE DATABASE chefs_way_vectors;

-- 2. 连接到数据库后，启用 PGVector 扩展
CREATE EXTENSION IF NOT EXISTS vector;

-- 3. 创建向量表
CREATE TABLE IF NOT EXISTS recipe_vectors (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    
    -- MySQL 菜谱关联
    recipe_id BIGINT NOT NULL,
    recipe_name VARCHAR(255) NOT NULL,
    
    -- 分片信息
    chunk_type VARCHAR(50) NOT NULL,      -- 'title', 'intro', 'ingredients', 'step', 'full'
    step_order_index INT DEFAULT NULL,     -- 步骤序号 (仅 chunk_type='step')
    
    -- 内容
    chunk_text TEXT NOT NULL,
    
    -- 向量嵌入 (DashScope text-embedding-v2 = 1536 维)
    embedding vector(1536),
    
    -- 元数据 (用于过滤搜索)
    category VARCHAR(50),
    tags TEXT[],                           -- PostgreSQL 数组类型
    servings INT,
    total_time_minutes INT,
    user_id BIGINT,
    
    -- 来源追踪
    source VARCHAR(50) DEFAULT 'mysql',
    
    -- 时间戳
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

-- 添加注释
COMMENT ON TABLE recipe_vectors IS 'RAG 菜谱向量存储表';
COMMENT ON COLUMN recipe_vectors.chunk_type IS '分片类型: title, intro, ingredients, step, full';
COMMENT ON COLUMN recipe_vectors.embedding IS 'DashScope text-embedding-v2 生成的 1536 维向量';

-- 4. 创建索引

-- 普通 B-Tree 索引
CREATE INDEX IF NOT EXISTS idx_recipe_vectors_recipe_id ON recipe_vectors(recipe_id);
CREATE INDEX IF NOT EXISTS idx_recipe_vectors_chunk_type ON recipe_vectors(chunk_type);
CREATE INDEX IF NOT EXISTS idx_recipe_vectors_category ON recipe_vectors(category);
CREATE INDEX IF NOT EXISTS idx_recipe_vectors_user_id ON recipe_vectors(user_id);

-- HNSW 向量索引 (用于快速相似度搜索)
-- m: 每个节点的最大连接数 (默认 16)
-- ef_construction: 构建索引时的动态候选列表大小 (默认 64)
CREATE INDEX IF NOT EXISTS idx_recipe_vectors_embedding ON recipe_vectors 
USING hnsw (embedding vector_cosine_ops)
WITH (m = 16, ef_construction = 64);

-- 5. 示例查询

-- 向量相似度搜索 (余弦距离)
-- SELECT 
--     id, recipe_id, recipe_name, chunk_type, chunk_text,
--     1 - (embedding <=> '[0.1, 0.2, ...]'::vector) as score
-- FROM recipe_vectors
-- ORDER BY embedding <=> '[0.1, 0.2, ...]'::vector
-- LIMIT 5;

-- 带过滤条件的搜索
-- SELECT 
--     id, recipe_id, recipe_name, chunk_type, chunk_text,
--     1 - (embedding <=> '[0.1, 0.2, ...]'::vector) as score
-- FROM recipe_vectors
-- WHERE category = '川菜'
--   AND 1 - (embedding <=> '[0.1, 0.2, ...]'::vector) >= 0.7
-- ORDER BY embedding <=> '[0.1, 0.2, ...]'::vector
-- LIMIT 5;

-- 6. 维护命令

-- 查看表大小
-- SELECT pg_size_pretty(pg_total_relation_size('recipe_vectors'));

-- 查看索引大小
-- SELECT pg_size_pretty(pg_relation_size('idx_recipe_vectors_embedding'));

-- 统计信息
-- SELECT COUNT(*), chunk_type FROM recipe_vectors GROUP BY chunk_type;

-- 重建 HNSW 索引 (数据大量变更后)
-- REINDEX INDEX idx_recipe_vectors_embedding;
