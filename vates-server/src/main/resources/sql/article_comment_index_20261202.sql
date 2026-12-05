-- 性能索引（已有库执行一次即可；schema.sql 已同步，新库无需执行）
-- article：前台文章列表按 view_status 过滤 + is_top/create_time 排序
ALTER TABLE article ADD INDEX idx_list (view_status, is_top, create_time);

-- comment：批量加载楼层子评论时按 floor_comment_id 过滤 + create_time 排序
ALTER TABLE comment ADD INDEX idx_floor_time (floor_comment_id, create_time);
