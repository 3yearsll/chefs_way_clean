-- 用户表（满足登录/注册/角色）
CREATE TABLE `user` (
  `id` BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键',
  `userAccount` VARCHAR(128) NOT NULL UNIQUE COMMENT '账号（建议邮箱/手机号）',
  `userPassword` VARCHAR(255) NOT NULL COMMENT '密码（MVP保留MD5+SALT；二期迁移BCrypt）',
  `userName` VARCHAR(64) DEFAULT NULL COMMENT '昵称',
  `userAvatar` VARCHAR(512) DEFAULT NULL COMMENT '头像URL（COS）',
  `userProfile` VARCHAR(512) DEFAULT NULL COMMENT '个人简介',
  `userRole` VARCHAR(16) NOT NULL DEFAULT 'user' COMMENT '角色：user|admin|ban',
  `lastLoginAt` DATETIME DEFAULT NULL COMMENT '上次登录时间（可选）',
  `createTime` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updateTime` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `isDelete` TINYINT(1) NOT NULL DEFAULT 0 COMMENT '逻辑删除 0-否 1-是',
  UNIQUE KEY `uk_user_account` (`userAccount`),
  KEY `idx_user_role` (`userRole`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户';

-- =============================================
-- 菜谱与步骤（迁移为 MySQL 存储，MVP 范围）
-- 设计依据：SRS 与 详细设计文档（字段/约束/索引）
-- =============================================

-- 菜谱表
CREATE TABLE `recipe` (
  `id` BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键',
  `userId` BIGINT NOT NULL COMMENT '所属用户ID',
  `name` VARCHAR(50) NOT NULL COMMENT '菜谱名称（≤50）',
  `category` VARCHAR(20) DEFAULT NULL COMMENT '分类（可空，≤20）',
  `coverKey` VARCHAR(255) DEFAULT NULL COMMENT '封面对象键（COS key）',
  `coverStatus` ENUM('approved','pending','rejected') NOT NULL DEFAULT 'approved' COMMENT '封面状态',
  `stepCount` INT DEFAULT NULL COMMENT '步骤数量缓存（可选）',
  `createTime` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updateTime` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `isDelete` TINYINT(1) NOT NULL DEFAULT 0 COMMENT '逻辑删除 0-否 1-是',
  CONSTRAINT `fk_recipe_user` FOREIGN KEY (`userId`) REFERENCES `user`(`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='菜谱';

CREATE INDEX `idx_recipe_userId` ON `recipe`(`userId`);
CREATE INDEX `idx_recipe_updatedAt` ON `recipe`(`updateTime`);
CREATE INDEX `idx_recipe_name` ON `recipe`(`name`);
CREATE INDEX `idx_recipe_category` ON `recipe`(`category`);

-- 步骤表（同一菜谱内 orderIndex 必须连续且唯一）
CREATE TABLE `recipe_step` (
  `id` BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键',
  `recipeId` BIGINT NOT NULL COMMENT '菜谱ID',
  `title` VARCHAR(50) NOT NULL COMMENT '步骤标题（≤50）',
  `note` VARCHAR(500) DEFAULT NULL COMMENT '备注（≤500）',
  `orderIndex` INT NOT NULL COMMENT '顺序（0 起，连续）',
  `estMinutes` INT DEFAULT NULL COMMENT '预计分钟数（0–999，可空）',
  `parallelizable` TINYINT(1) DEFAULT NULL COMMENT '是否可并行（可空）',
  `createTime` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updateTime` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `isDelete` TINYINT(1) NOT NULL DEFAULT 0 COMMENT '逻辑删除 0-否 1-是',
  CONSTRAINT `fk_step_recipe` FOREIGN KEY (`recipeId`) REFERENCES `recipe`(`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='菜谱步骤';

CREATE UNIQUE INDEX `uk_step_recipe_order` ON `recipe_step`(`recipeId`, `orderIndex`);
CREATE INDEX `idx_step_recipe` ON `recipe_step`(`recipeId`);

-- 标签（简单字符串多对多，不设独立 tag 维表，便于快速筛选与去重）
CREATE TABLE `recipe_tag` (
  `id` BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键',
  `recipeId` BIGINT NOT NULL COMMENT '菜谱ID',
  `tag` VARCHAR(20) NOT NULL COMMENT '标签（≤20）',
  `createTime` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  CONSTRAINT `fk_tag_recipe` FOREIGN KEY (`recipeId`) REFERENCES `recipe`(`id`) ON DELETE CASCADE,
  CONSTRAINT `uk_recipe_tag` UNIQUE (`recipeId`, `tag`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='菜谱标签';

CREATE INDEX `idx_tag_tag` ON `recipe_tag`(`tag`);

-- （可选）媒体对象元数据：若启用 /media/complete 记录直传信息
-- 可按需启用：不依赖于核心菜谱/步骤表
CREATE TABLE IF NOT EXISTS `media_object` (
  `id` BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键',
  `userId` BIGINT NOT NULL COMMENT '所属用户ID',
  `key` VARCHAR(512) NOT NULL COMMENT '对象键（COS key）',
  `etag` VARCHAR(128) DEFAULT NULL COMMENT 'ETag',
  `size` BIGINT DEFAULT NULL COMMENT '字节大小',
  `width` INT DEFAULT NULL COMMENT '宽（像素）',
  `height` INT DEFAULT NULL COMMENT '高（像素）',
  `createTime` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updateTime` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `isDelete` TINYINT(1) NOT NULL DEFAULT 0 COMMENT '逻辑删除 0-否 1-是',
  UNIQUE KEY `uk_media_key` (`key`),
  CONSTRAINT `fk_media_user` FOREIGN KEY (`userId`) REFERENCES `user`(`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='媒体对象元数据（可选）';