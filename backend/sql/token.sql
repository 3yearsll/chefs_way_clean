-- ============================================
-- Token 管理系统数据库表设计
-- 创建时间: 2025-11-11
-- 说明: 用户 Token 账户和使用记录管理
-- ============================================

-- ============================================
-- 表1: user_token_account - Token账户表
-- ============================================
CREATE TABLE IF NOT EXISTS user_token_account (
                                                  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
                                                  user_id BIGINT NOT NULL UNIQUE COMMENT '用户ID',

    -- Token 余额字段
                                                  total_tokens BIGINT NOT NULL DEFAULT 0 COMMENT '总获得Token数',
                                                  used_tokens BIGINT NOT NULL DEFAULT 0 COMMENT '已使用Token数',
                                                  available_tokens BIGINT NOT NULL DEFAULT 0 COMMENT '可用Token数 = total - used - frozen',
                                                  frozen_tokens BIGINT NOT NULL DEFAULT 0 COMMENT '冻结Token数（预扣减用）',

    -- 套餐信息（可选，用于未来扩展）
                                                  package_type VARCHAR(32) DEFAULT 'free' COMMENT '套餐类型：free/basic/premium',
    daily_limit INT DEFAULT 5000 COMMENT '每日Token限额',
    monthly_limit INT DEFAULT 100000 COMMENT '每月Token限额',

    -- 统计信息
    total_conversations INT DEFAULT 0 COMMENT '总对话次数',
    last_used_at DATETIME COMMENT '最后使用时间',

    -- 有效期（可选）
    expire_at DATETIME COMMENT 'Token过期时间（NULL表示永久有效）',

    -- 版本号（用于乐观锁）
    version INT NOT NULL DEFAULT 0 COMMENT '版本号，用于并发控制',

    -- 时间戳
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',

    -- 索引
    INDEX idx_user_id (user_id),
    INDEX idx_available_tokens (available_tokens),
    INDEX idx_expire (expire_at),

    -- 约束：可用Token不能为负数
    CONSTRAINT chk_available_tokens CHECK (available_tokens >= 0),
    CONSTRAINT chk_used_tokens CHECK (used_tokens >= 0),
    CONSTRAINT chk_frozen_tokens CHECK (frozen_tokens >= 0)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
    COMMENT='用户Token账户表';


-- ============================================
-- 表2: token_usage_record - Token使用记录表
-- ============================================
CREATE TABLE IF NOT EXISTS token_usage_record (
                                                  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
                                                  user_id BIGINT NOT NULL COMMENT '用户ID',

    -- 业务关联信息
                                                  conversation_id VARCHAR(64) COMMENT '会话ID',
    service_type VARCHAR(32) NOT NULL COMMENT '服务类型：cook_assistant/menu_suggest/image_generate',
    business_id BIGINT COMMENT '业务关联ID（如菜谱ID、图片ID等）',

    -- Token 使用详情
    prompt_tokens INT NOT NULL DEFAULT 0 COMMENT '输入Token数量',
    completion_tokens INT NOT NULL DEFAULT 0 COMMENT '输出Token数量',
    total_tokens INT NOT NULL DEFAULT 0 COMMENT '总Token数量',

    -- 余额变动快照
    before_balance BIGINT COMMENT '使用前可用余额',
    after_balance BIGINT COMMENT '使用后可用余额',

    -- 请求和响应内容（可选，用于调试和审计）
    request_text TEXT COMMENT '请求内容（可截断前500字符）',
    response_text TEXT COMMENT '响应内容（可截断前1000字符）',

    -- 性能指标
    elapsed_ms BIGINT COMMENT '请求耗时（毫秒）',

    -- 成本相关（可选）
    cost_amount DECIMAL(10, 4) DEFAULT 0.0000 COMMENT '本次调用成本（元）',

    -- 状态
    status TINYINT NOT NULL DEFAULT 1 COMMENT '状态：1-成功 0-失败 2-已退款',
    error_msg VARCHAR(500) COMMENT '错误信息（失败时记录）',

    -- 用户代理信息（可选）
    user_agent VARCHAR(255) COMMENT '用户代理信息',
    ip_address VARCHAR(64) COMMENT 'IP地址',

    -- 时间戳
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',

    -- 索引
    INDEX idx_user_id (user_id),
    INDEX idx_conversation (conversation_id),
    INDEX idx_service_type (service_type),
    INDEX idx_created_at (created_at),
    INDEX idx_user_created (user_id, created_at),
    INDEX idx_status (status)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
    COMMENT='Token使用记录表';


-- ============================================
-- 表3: token_recharge_record - Token充值记录表（可选，用于未来扩展）
-- ============================================
CREATE TABLE IF NOT EXISTS token_recharge_record (
                                                     id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
                                                     user_id BIGINT NOT NULL COMMENT '用户ID',

    -- 充值信息
                                                     recharge_type VARCHAR(32) NOT NULL COMMENT '充值类型：system_gift/purchase/activity/refund',
    tokens_amount BIGINT NOT NULL COMMENT '充值Token数量',

    -- 金额相关
    pay_amount DECIMAL(10, 2) DEFAULT 0.00 COMMENT '支付金额（元）',
    order_no VARCHAR(64) UNIQUE COMMENT '订单号',
    payment_method VARCHAR(32) COMMENT '支付方式：alipay/wechat/balance',

    -- 有效期
    expire_at DATETIME COMMENT 'Token过期时间（NULL表示永久有效）',

    -- 状态
    status TINYINT NOT NULL DEFAULT 1 COMMENT '状态：0-待支付 1-已完成 2-已取消 3-已退款',

    -- 备注
    remark VARCHAR(500) COMMENT '备注说明',
    operator_id BIGINT COMMENT '操作人ID（系统赠送时使用）',

    -- 时间戳
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    completed_at DATETIME COMMENT '完成时间',

    -- 索引
    INDEX idx_user_id (user_id),
    INDEX idx_order_no (order_no),
    INDEX idx_recharge_type (recharge_type),
    INDEX idx_created_at (created_at)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
    COMMENT='Token充值记录表';


-- ============================================
-- 初始化新用户 Token 账户的触发器（可选）
-- ============================================
DELIMITER $$

CREATE TRIGGER trg_init_user_token_account
    AFTER INSERT ON user
    FOR EACH ROW
BEGIN
    -- 新用户注册时，自动创建Token账户，赠送1000 Token
    INSERT INTO user_token_account (
        user_id,
        total_tokens,
        available_tokens,
        package_type
    ) VALUES (
                 NEW.id,
                 1000,
                 1000,
                 'free'
             );

    -- 记录赠送记录
    INSERT INTO token_recharge_record (
        user_id,
        recharge_type,
        tokens_amount,
        remark,
        status
    ) VALUES (
                 NEW.id,
                 'system_gift',
                 1000,
                 '新用户注册赠送',
                 1
             );
    END$$

    DELIMITER ;


-- ============================================
-- 视图：用户Token使用统计（便于查询）
-- ============================================
CREATE OR REPLACE VIEW v_user_token_stats AS
    SELECT
        u.id AS user_id,
        u.userAccount AS user_account,
        u.userName AS user_name,
        uta.total_tokens,
        uta.used_tokens,
        uta.available_tokens,
        uta.frozen_tokens,
        uta.package_type,
        uta.total_conversations,
        uta.last_used_at,
        uta.expire_at,
        -- 今日使用量
        COALESCE(today.today_used, 0) AS today_used_tokens,
        -- 本月使用量
        COALESCE(month.month_used, 0) AS month_used_tokens,
        uta.created_at AS account_created_at
    FROM user u
             LEFT JOIN user_token_account uta ON u.id = uta.user_id
             LEFT JOIN (
        SELECT user_id, SUM(total_tokens) AS today_used
        FROM token_usage_record
        WHERE DATE(created_at) = CURDATE() AND status = 1
    GROUP BY user_id
        ) today ON u.id = today.user_id
        LEFT JOIN (
        SELECT user_id, SUM(total_tokens) AS month_used
        FROM token_usage_record
        WHERE DATE_FORMAT(created_at, '%Y-%m') = DATE_FORMAT(NOW(), '%Y-%m') AND status = 1
        GROUP BY user_id
        ) month ON u.id = month.user_id;


-- ============================================
-- 数据初始化示例
-- ============================================

-- 为已存在的用户批量创建Token账户（如果需要）
-- INSERT INTO user_token_account (user_id, total_tokens, available_tokens, package_type)
-- SELECT id, 1000, 1000, 'free' FROM user
-- WHERE NOT EXISTS (SELECT 1 FROM user_token_account WHERE user_id = user.id);

-- ============================================
-- 查询示例
-- ============================================

-- 1. 查询用户Token余额
-- SELECT user_id, available_tokens, used_tokens, total_tokens
-- FROM user_token_account
-- WHERE user_id = 1;

-- 2. 查询用户最近的使用记录
-- SELECT * FROM token_usage_record
-- WHERE user_id = 1
-- ORDER BY created_at DESC
-- LIMIT 10;

-- 3. 查询今日Token使用排行榜
-- SELECT user_id, SUM(total_tokens) AS today_used
-- FROM token_usage_record
-- WHERE DATE(created_at) = CURDATE() AND status = 1
-- GROUP BY user_id
-- ORDER BY today_used DESC
-- LIMIT 10;

-- 4. 查询Token余额不足的用户（低于100）
-- SELECT * FROM user_token_account
-- WHERE available_tokens < 100 AND available_tokens > 0
-- ORDER BY available_tokens ASC;

-- 5. 对账检查：比对账户余额和使用记录
-- SELECT
--     uta.user_id,
--     uta.used_tokens AS account_used,
--     COALESCE(SUM(tur.total_tokens), 0) AS record_used,
--     uta.used_tokens - COALESCE(SUM(tur.total_tokens), 0) AS diff
-- FROM user_token_account uta
-- LEFT JOIN token_usage_record tur ON uta.user_id = tur.user_id AND tur.status = 1
-- GROUP BY uta.user_id, uta.used_tokens
-- HAVING diff != 0;
