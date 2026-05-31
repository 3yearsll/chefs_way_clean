-- ============================================
-- MySQL 9 兼容的触发器创建脚本
-- 单独执行此文件来创建触发器
-- ============================================

USE chefs_way2;

-- 1. 先删除可能存在的旧触发器
DROP TRIGGER IF EXISTS trg_init_user_token_account;

-- 2. 创建新触发器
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

-- 3. 验证触发器是否创建成功
SHOW TRIGGERS LIKE 'user';

-- 4. 查看触发器详情
SELECT 
    TRIGGER_NAME,
    EVENT_MANIPULATION,
    EVENT_OBJECT_TABLE,
    ACTION_STATEMENT
FROM information_schema.TRIGGERS
WHERE TRIGGER_SCHEMA = 'chefs_way2'
  AND TRIGGER_NAME = 'trg_init_user_token_account';
