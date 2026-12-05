-- 朋友圈：友链 RSS/Atom 文章更新
-- 已部署的库直接执行本脚本；全新安装由 schema.sql 一并创建。
CREATE TABLE IF NOT EXISTS friend_feed_item (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    friend_id BIGINT NOT NULL COMMENT '所属友链',
    guid VARCHAR(255) NOT NULL COMMENT '条目唯一标识（guid/id，缺失时回退链接）',
    title VARCHAR(500) DEFAULT NULL COMMENT '文章标题',
    link VARCHAR(1000) NOT NULL COMMENT '文章地址',
    summary TEXT COMMENT '纯文本摘要',
    published_at DATETIME NOT NULL COMMENT '发布时间',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_friend_guid (friend_id, guid),
    KEY idx_published_at (published_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='友链文章更新';
