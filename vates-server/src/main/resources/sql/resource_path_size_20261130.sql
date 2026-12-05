-- 相册图片原始宽高：详情页按原始比例预留卡片，避免加载时跳动
-- 已部署的库直接执行本脚本；全新安装由 schema.sql 一并创建。
ALTER TABLE resource_path
    ADD COLUMN width INT DEFAULT NULL COMMENT '图片原始宽度，详情页预留宽高比' AFTER status,
    ADD COLUMN height INT DEFAULT NULL COMMENT '图片原始高度，详情页预留宽高比' AFTER width;
