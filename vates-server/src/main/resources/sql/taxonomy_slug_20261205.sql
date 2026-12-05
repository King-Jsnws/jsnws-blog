-- 分类与标签详情地址改为英文 slug：/categories/{slug}、/tags/{slug}
-- 执行方式：mysql -uroot -p vates < taxonomy_slug_20261205.sql
-- 执行前请先备份 sort、label 与线上数据库。

ALTER TABLE sort
    ADD COLUMN slug VARCHAR(200) DEFAULT NULL COMMENT '分类短路径（/categories/{slug}）' AFTER sort_name;

UPDATE sort
SET slug = CASE id
    WHEN 1 THEN 'tech-tutorials'
    WHEN 2 THEN 'usage-guide'
    ELSE CONCAT('category-', id)
END
WHERE slug IS NULL OR slug = '';

ALTER TABLE sort
    ADD UNIQUE KEY uk_slug (slug);

ALTER TABLE label
    ADD COLUMN slug VARCHAR(200) DEFAULT NULL COMMENT '标签短路径（/tags/{slug}）' AFTER label_name;

UPDATE label
SET slug = CASE id
    WHEN 1 THEN 'deployment-ops'
    WHEN 6 THEN 'site-notes'
    ELSE CONCAT('tag-', id)
END
WHERE slug IS NULL OR slug = '';

ALTER TABLE label
    ADD UNIQUE KEY uk_slug (slug);
