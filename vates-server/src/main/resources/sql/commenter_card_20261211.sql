-- 评论者卡片（2026-12-11）
-- 1. 用户个人网站字段：个人资料页可填写/修改，后台用户管理可查看/修改，
--    评论者卡片据此展示站点在线状态与最近文章（仅允许 http/https）。
-- 2. 评论者卡片统计索引：按 user_id 聚合评论数 / 取最近评论 / 最近活跃时间。
-- 幂等：列/索引已存在时跳过，便于在已有 website 字段的环境重复执行。

SET @has := (SELECT COUNT(*) FROM information_schema.columns
             WHERE table_schema = DATABASE() AND table_name = 'sys_user' AND column_name = 'website');
SET @sql := IF(@has = 0,
  'ALTER TABLE sys_user ADD COLUMN website VARCHAR(255) DEFAULT NULL COMMENT ''个人网站（http/https 绝对地址）'' AFTER introduction',
  'SELECT ''sys_user.website exists''');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @has := (SELECT COUNT(*) FROM information_schema.statistics
             WHERE table_schema = DATABASE() AND table_name = 'comment' AND index_name = 'idx_user_time');
SET @sql := IF(@has = 0,
  'ALTER TABLE comment ADD INDEX idx_user_time (user_id, create_time)',
  'SELECT ''comment.idx_user_time exists''');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;
