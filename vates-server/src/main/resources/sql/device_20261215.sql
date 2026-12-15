-- 我的设备：后台手工配置，前台只读展示
CREATE TABLE IF NOT EXISTS `device` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  `name` VARCHAR(100) NOT NULL COMMENT '设备名称',
  `subtitle` VARCHAR(100) DEFAULT '' COMMENT '副标题，如「主力开发本」',
  `specs` VARCHAR(300) DEFAULT '' COMMENT '型号/配置标签，逗号分隔',
  `os` VARCHAR(100) DEFAULT '' COMMENT '系统，如 Windows 11',
  `description` VARCHAR(1000) DEFAULT '' COMMENT '描述/备注',
  `icon` VARCHAR(32) DEFAULT 'laptop' COMMENT '图标标识',
  `image` VARCHAR(500) DEFAULT '' COMMENT '图片地址，填写后优先展示图片',
  `category` VARCHAR(50) DEFAULT '主力设备' COMMENT '分组，如主力设备/桌面日常/音乐角落',
  `sort` INT DEFAULT 0 COMMENT '排序，越小越靠前',
  `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `idx_device_sort` (`sort`, `id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='我的设备';
