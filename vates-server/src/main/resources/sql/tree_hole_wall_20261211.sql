-- 留言墙（树洞）补充字段：分类 / 便签配色 / 访客名称 / 访客邮箱
-- 执行：mysql -uvates vates < tree_hole_wall_20261211.sql
-- 幂等：已存在的列会自动跳过（先查 information_schema 再决定是否 ALTER）

SET @has := (SELECT COUNT(*) FROM information_schema.columns
             WHERE table_schema = DATABASE() AND table_name = 'tree_hole' AND column_name = 'nickname');
SET @sql := IF(@has = 0,
  'ALTER TABLE `tree_hole` ADD COLUMN `nickname` varchar(32) DEFAULT NULL COMMENT ''访客自填名称（选填）'' AFTER `avatar`',
  'SELECT ''nickname exists''');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @has := (SELECT COUNT(*) FROM information_schema.columns
             WHERE table_schema = DATABASE() AND table_name = 'tree_hole' AND column_name = 'email');
SET @sql := IF(@has = 0,
  'ALTER TABLE `tree_hole` ADD COLUMN `email` varchar(128) DEFAULT NULL COMMENT ''访客邮箱（选填，仅后台可见）'' AFTER `nickname`',
  'SELECT ''email exists''');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @has := (SELECT COUNT(*) FROM information_schema.columns
             WHERE table_schema = DATABASE() AND table_name = 'tree_hole' AND column_name = 'category');
SET @sql := IF(@has = 0,
  'ALTER TABLE `tree_hole` ADD COLUMN `category` varchar(32) NOT NULL DEFAULT ''other'' COMMENT ''留言分类 info/suggest/bug/features/other'' AFTER `message`',
  'SELECT ''category exists''');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @has := (SELECT COUNT(*) FROM information_schema.columns
             WHERE table_schema = DATABASE() AND table_name = 'tree_hole' AND column_name = 'color');
SET @sql := IF(@has = 0,
  'ALTER TABLE `tree_hole` ADD COLUMN `color` varchar(16) DEFAULT NULL COMMENT ''留言墙便签配色 blue/amber/emerald/violet/rose'' AFTER `category`',
  'SELECT ''color exists''');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;
