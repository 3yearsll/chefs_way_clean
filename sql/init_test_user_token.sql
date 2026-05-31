-- ============================================
-- 测试账号 Token 初始化脚本
-- 用户ID: 1954441869358952450
-- ============================================

USE chefs_way2;

-- 1. 检查该用户是否已存在 Token 账户
SELECT * FROM user_token_account WHERE user_id = 1954441869358952450;

-- 2. 如果不存在，则插入新的 Token 账户（赠送 10000 Token 用于测试）
INSERT INTO user_token_account (
    user_id,
    total_tokens,
    used_tokens,
    available_tokens,
    frozen_tokens,
    package_type,
    daily_limit,
    monthly_limit,
    total_conversations,
    version,
    created_at,
    updated_at
) VALUES (
    1954441869358952450,
    10000,           -- 赠送 10000 Token（测试用）
    0,               -- 已使用 0
    10000,           -- 可用 10000
    0,               -- 冻结 0
    'free',          -- 免费套餐
    5000,            -- 每日限额 5000
    100000,          -- 每月限额 100000
    0,               -- 对话次数 0
    0,               -- 版本号 0
    NOW(),           -- 创建时间
    NOW()            -- 更新时间
)
ON DUPLICATE KEY UPDATE
    total_tokens = total_tokens + 10000,
    available_tokens = available_tokens + 10000,
    updated_at = NOW();

-- 3. 记录充值记录
INSERT INTO token_recharge_record (
    user_id,
    recharge_type,
    tokens_amount,
    pay_amount,
    remark,
    status,
    created_at
) VALUES (
    1954441869358952450,
    'system_gift',
    10000,
    0.00,
    '测试账号初始化赠送',
    1,
    NOW()
);

-- 4. 验证插入结果
SELECT 
    user_id,
    total_tokens,
    used_tokens,
    available_tokens,
    package_type,
    daily_limit,
    total_conversations,
    created_at
FROM user_token_account 
WHERE user_id = 1954441869358952450;

-- 5. 查看充值记录
SELECT * FROM token_recharge_record 
WHERE user_id = 1954441869358952450 
ORDER BY created_at DESC;

-- ============================================
-- 预期结果：
-- - 用户获得 10000 Token
-- - 可用余额 10000
-- - 已使用 0
-- - 对话次数 0
-- ============================================
