-- 关于页改版：正在关注、README 卡片与面板、技术轨迹、个人卡片字段
-- 已部署的库执行一次；全新安装由 schema.sql 一并创建。
ALTER TABLE web_info
    ADD COLUMN interest_desc VARCHAR(255) DEFAULT NULL COMMENT '关于页「正在关注」简介' AFTER description,
    ADD COLUMN interest_tags VARCHAR(500) DEFAULT NULL COMMENT '关于页「正在关注」标签，逗号/顿号分隔' AFTER interest_desc,
    ADD COLUMN readme_quote VARCHAR(255) DEFAULT NULL COMMENT '关于页 README 引言' AFTER interest_tags,
    ADD COLUMN readme_about_me VARCHAR(500) DEFAULT NULL COMMENT '关于页 README：关于我' AFTER readme_quote,
    ADD COLUMN readme_about_site VARCHAR(500) DEFAULT NULL COMMENT '关于页 README：关于本站' AFTER readme_about_me,
    ADD COLUMN readme_tech VARCHAR(500) DEFAULT NULL COMMENT '关于页 README：技术栈' AFTER readme_about_site,
    ADD COLUMN readme_meta VARCHAR(100) DEFAULT NULL COMMENT '关于页 README 面板：标题右侧 meta 文案' AFTER readme_tech,
    ADD COLUMN readme_markdown TEXT COMMENT '关于页 README 面板：Markdown 正文' AFTER readme_meta,
    ADD COLUMN readme_author_avatar VARCHAR(500) DEFAULT NULL COMMENT '关于页 README 面板：作者悬浮卡头像' AFTER readme_markdown,
    ADD COLUMN readme_author_name VARCHAR(100) DEFAULT NULL COMMENT '关于页 README 面板：作者名' AFTER readme_author_avatar,
    ADD COLUMN readme_author_role VARCHAR(100) DEFAULT NULL COMMENT '关于页 README 面板：作者角色' AFTER readme_author_name,
    ADD COLUMN readme_author_bio VARCHAR(255) DEFAULT NULL COMMENT '关于页 README 面板：作者简介' AFTER readme_author_role,
    ADD COLUMN tech_stack VARCHAR(500) DEFAULT NULL COMMENT '关于页技术轨迹：标签，逗号/顿号分隔' AFTER readme_author_bio,
    ADD COLUMN tech_note VARCHAR(255) DEFAULT NULL COMMENT '关于页技术轨迹：底部备注' AFTER tech_stack,
    ADD COLUMN profile_handle VARCHAR(120) DEFAULT NULL COMMENT '关于页个人卡片：身份行（名字 · 角色）' AFTER tech_note,
    ADD COLUMN profile_lead VARCHAR(255) DEFAULT NULL COMMENT '关于页个人卡片：一句话简介' AFTER profile_handle,
    ADD COLUMN profile_status VARCHAR(255) DEFAULT NULL COMMENT '关于页个人卡片：状态文案' AFTER profile_lead;
