-- 聊天室数据表（增量脚本，可重复执行）
-- 聊天成员独立于 sys_user：虚拟成员（演示数据）没有 sys_user_id，真实登录用户绑定到 sys_user

CREATE TABLE IF NOT EXISTS chat_user (
    id VARCHAR(40) NOT NULL PRIMARY KEY COMMENT '聊天用户 id（虚拟成员 u_xxx，真实用户 u+sys_user_id）',
    sys_user_id BIGINT DEFAULT NULL COMMENT '绑定 sys_user.id，空表示虚拟演示成员',
    name VARCHAR(60) NOT NULL COMMENT '昵称',
    avatar TEXT COMMENT '头像（URL 或 SVG data URI）',
    title VARCHAR(60) DEFAULT '成员' COMMENT '成员名片上的身份文案',
    role VARCHAR(16) NOT NULL DEFAULT 'member' COMMENT 'owner/admin/author/member',
    introduction VARCHAR(255) DEFAULT '' COMMENT '成员名片简介',
    is_virtual TINYINT NOT NULL DEFAULT 0 COMMENT '1=演示成员，不可登录',
    last_seen DATETIME DEFAULT NULL COMMENT '最近在线时间',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_sys_user (sys_user_id),
    KEY idx_name (name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='聊天用户';

CREATE TABLE IF NOT EXISTS chat_room (
    id VARCHAR(40) NOT NULL PRIMARY KEY,
    name VARCHAR(60) NOT NULL,
    icon VARCHAR(8) DEFAULT '#' COMMENT '房间图标（单个 emoji）',
    theme VARCHAR(120) DEFAULT '#6366f1,#8b5cf6' COMMENT '渐变主题色，逗号分隔',
    topic VARCHAR(255) DEFAULT '' COMMENT '房间话题',
    sort_order INT NOT NULL DEFAULT 0,
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='聊天房间';

CREATE TABLE IF NOT EXISTS chat_room_member (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    room_id VARCHAR(40) NOT NULL,
    user_id VARCHAR(40) NOT NULL,
    role VARCHAR(16) NOT NULL DEFAULT 'member',
    last_read_seq BIGINT NOT NULL DEFAULT 0 COMMENT '已读位置（chat_message.seq）',
    join_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_room_user (room_id, user_id),
    KEY idx_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='聊天房间成员';

CREATE TABLE IF NOT EXISTS chat_message (
    seq BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY COMMENT '内部递增序号，用于分页与未读数',
    id VARCHAR(64) NOT NULL COMMENT '对外消息 id',
    room_id VARCHAR(40) NOT NULL,
    sender_id VARCHAR(40) NOT NULL,
    type VARCHAR(16) NOT NULL DEFAULT 'text' COMMENT 'text/markdown/code/image/file/sticker/poll',
    content TEXT,
    code_language VARCHAR(32) DEFAULT NULL,
    code_content MEDIUMTEXT,
    attachment TEXT COMMENT '附件 JSON',
    reply_to_id VARCHAR(64) DEFAULT NULL,
    thread_root_id VARCHAR(64) DEFAULT NULL COMMENT '线程根消息 id，空表示主楼消息',
    mentions VARCHAR(500) DEFAULT '' COMMENT '被 @ 的用户 id，逗号分隔',
    poll TEXT COMMENT '投票 JSON',
    pinned TINYINT NOT NULL DEFAULT 0,
    pinned_by VARCHAR(40) DEFAULT NULL,
    pinned_time DATETIME DEFAULT NULL,
    revoked TINYINT NOT NULL DEFAULT 0,
    create_time DATETIME(3) NOT NULL,
    UNIQUE KEY uk_message_id (id),
    KEY idx_room_seq (room_id, seq),
    KEY idx_thread (room_id, thread_root_id),
    KEY idx_sender (sender_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='聊天消息';

CREATE TABLE IF NOT EXISTS chat_reaction (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    message_id VARCHAR(64) NOT NULL,
    user_id VARCHAR(40) NOT NULL,
    emoji VARCHAR(32) NOT NULL,
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_message_user_emoji (message_id, user_id, emoji),
    KEY idx_message (message_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='消息表情回应';

CREATE TABLE IF NOT EXISTS chat_poll_vote (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    message_id VARCHAR(64) NOT NULL,
    user_id VARCHAR(40) NOT NULL,
    option_index INT NOT NULL,
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_message_user (message_id, user_id),
    KEY idx_message (message_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='投票记录';
