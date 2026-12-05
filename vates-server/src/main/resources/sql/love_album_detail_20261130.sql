-- 相册详情页：展示标题、拍摄日期、地点与标签
-- 已部署的库直接执行本脚本；全新安装由 schema.sql 一并创建。
ALTER TABLE love_album
    ADD COLUMN title VARCHAR(100) DEFAULT NULL COMMENT '详情页展示标题，留空沿用分类名' AFTER introduction,
    ADD COLUMN shoot_date VARCHAR(20) DEFAULT NULL COMMENT '详情页拍摄日期 yyyy-MM-dd' AFTER title,
    ADD COLUMN location VARCHAR(100) DEFAULT NULL COMMENT '详情页地点 / 来源' AFTER shoot_date,
    ADD COLUMN tags VARCHAR(200) DEFAULT NULL COMMENT '详情页标签，英文逗号分隔' AFTER location;
