-- 相册简介与私密设置：相册索引卡片上的一行简介 + 私密相册访问密码
-- 已部署的库直接执行本脚本；全新安装由 schema.sql 一并创建。
CREATE TABLE IF NOT EXISTS love_album (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    classify VARCHAR(50) NOT NULL COMMENT '相册分类名，对应 resource_path.classify',
    introduction VARCHAR(500) DEFAULT NULL COMMENT '相册简介，留空则前台不显示',
    slug VARCHAR(80) DEFAULT NULL COMMENT '相册访问别名，前台 /travel/{slug}',
    is_private TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否私密相册（0公开/1私密）',
    password VARCHAR(100) DEFAULT NULL COMMENT '私密相册访问密码',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_classify (classify),
    UNIQUE KEY uk_slug (slug)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='相册简介与私密设置';
