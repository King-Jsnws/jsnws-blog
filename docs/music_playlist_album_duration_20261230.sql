-- 音乐歌单 + 专辑/时长：已有库增量迁移（MySQL 8）
-- 仅含 ALTER / CREATE 语句，需人工在各环境执行一次，不在应用启动时自动执行。
-- 新建库请直接使用 vates-server/src/main/resources/schema.sql，无需再执行本文件。

-- 1. 歌单表：独立实体，歌曲通过 music.playlist_id 归属
CREATE TABLE IF NOT EXISTS music_playlist (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(60) NOT NULL COMMENT '歌单名称',
    sort INT DEFAULT 0 COMMENT '排序，越小越靠前',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='歌单';

-- 2. 歌曲表补充专辑、时长（秒）、所属歌单；可空，不影响存量数据
ALTER TABLE music
    ADD COLUMN album VARCHAR(100) DEFAULT NULL COMMENT '专辑' AFTER artist,
    ADD COLUMN duration INT DEFAULT NULL COMMENT '时长（秒）' AFTER sort,
    ADD COLUMN playlist_id INT DEFAULT NULL COMMENT '所属歌单 id，NULL 表示未归类' AFTER duration,
    ADD KEY idx_music_playlist (playlist_id);

-- 回滚参考（按需人工执行）：
-- ALTER TABLE music DROP INDEX idx_music_playlist, DROP COLUMN playlist_id, DROP COLUMN duration, DROP COLUMN album;
-- DROP TABLE IF EXISTS music_playlist;
