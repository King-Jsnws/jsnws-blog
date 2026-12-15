-- 留言页游客留言字段（2026-12-11）
-- 留言输入区改为「昵称 + 邮箱 + 网址(可选)」的游客表单：
--   昵称、邮箱必填（服务端校验邮箱格式），头像按邮箱生成 Gravatar，存到 comment.avatar；
--   邮箱与网址落库用于展示与后续通知，历史匿名留言保持 is_anonymous=1 不受影响。
ALTER TABLE comment
    ADD COLUMN email VARCHAR(100) DEFAULT NULL COMMENT '游客留言邮箱（仅留言页游客留言写入，用于 Gravatar）' AFTER anonymous_avatar,
    ADD COLUMN website VARCHAR(255) DEFAULT NULL COMMENT '游客留言个人网址（仅留言页游客留言写入，http/https）' AFTER email;
