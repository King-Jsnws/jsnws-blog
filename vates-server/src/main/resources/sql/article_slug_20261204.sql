-- 文章详情地址从数字 id 改为英文 slug：/article/{slug}
-- 执行方式：mysql -uroot -p vates < article_slug_20261204.sql
-- 执行前请先备份 article 表与线上数据库。

ALTER TABLE article
    ADD COLUMN slug VARCHAR(200) DEFAULT NULL COMMENT '文章短路径（/article/{slug}）' AFTER article_title;

-- 现有已发布文章使用语义化英文 slug；其余历史数据回退为 post-{id}，避免唯一索引冲突
UPDATE article
SET slug = CASE id
    WHEN 1 THEN 'native-deploy-jsnws-blog'
    WHEN 2 THEN 'baota-panel-deploy-jsnws-blog'
    WHEN 3 THEN '1panel-deploy-jsnws-blog'
    WHEN 8 THEN 'blog-usage-guide'
    WHEN 9 THEN 'how-to-update-this-project'
    ELSE CONCAT('post-', id)
END
WHERE slug IS NULL OR slug = '';

ALTER TABLE article
    ADD UNIQUE KEY uk_slug (slug);
