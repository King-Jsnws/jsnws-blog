-- 关于页 README 面板：meta 文案、Markdown 正文、作者悬浮卡字段
-- 执行：mysql -u<用户名> -p jsnws < web_info_readme_panel_20261201.sql
ALTER TABLE web_info
    ADD COLUMN readme_meta VARCHAR(100) DEFAULT NULL COMMENT '关于页 README 面板：标题右侧 meta 文案' AFTER readme_tech,
    ADD COLUMN readme_markdown TEXT COMMENT '关于页 README 面板：Markdown 正文' AFTER readme_meta,
    ADD COLUMN readme_author_avatar VARCHAR(500) DEFAULT NULL COMMENT '关于页 README 面板：作者悬浮卡头像' AFTER readme_markdown,
    ADD COLUMN readme_author_name VARCHAR(100) DEFAULT NULL COMMENT '关于页 README 面板：作者名' AFTER readme_author_avatar,
    ADD COLUMN readme_author_role VARCHAR(100) DEFAULT NULL COMMENT '关于页 README 面板：作者角色' AFTER readme_author_name,
    ADD COLUMN readme_author_bio VARCHAR(255) DEFAULT NULL COMMENT '关于页 README 面板：作者简介' AFTER readme_author_role;
