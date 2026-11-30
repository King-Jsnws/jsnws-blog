-- 随笔点赞：同一用户对同一随笔只保留一条，取消点赞即删除
CREATE TABLE IF NOT EXISTS wei_yan_like (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    wei_yan_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_wei_yan_user (wei_yan_id, user_id),
    KEY idx_wei_yan_id (wei_yan_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='随笔点赞';
