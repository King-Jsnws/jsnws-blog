-- Vates 博客开发环境重置脚本（仅开发调试使用，切勿在生产库执行）
-- 用途：清空所有业务表，之后重新执行 schema.sql 建表并写入初始数据
-- 执行：mysql -u<用户名> -p vates < reset-dev.sql
--
-- 说明：建库脚本 schema.sql 已改为幂等建表（CREATE TABLE IF NOT EXISTS），
-- 且不再包含 CREATE DATABASE / USE；需要「清库重建」时先跑本文件，再显式指定库名执行：
--   mysql -u<用户名> -p vates < schema.sql

CREATE DATABASE IF NOT EXISTS vates DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
USE vates;

-- 业务表按依赖关系的逆序清理（当前无外键约束，顺序仅为可读性）
DROP TABLE IF EXISTS history;
DROP TABLE IF EXISTS changelog;
DROP TABLE IF EXISTS device;
DROP TABLE IF EXISTS sponsor_record;
DROP TABLE IF EXISTS friend_feed_item;
DROP TABLE IF EXISTS friend;
DROP TABLE IF EXISTS love_album;
DROP TABLE IF EXISTS resource_path;
DROP TABLE IF EXISTS resource;
DROP TABLE IF EXISTS family;
DROP TABLE IF EXISTS wei_yan_like;
DROP TABLE IF EXISTS wei_yan;
DROP TABLE IF EXISTS tree_hole;
DROP TABLE IF EXISTS comment_like;
DROP TABLE IF EXISTS comment;
DROP TABLE IF EXISTS article;
DROP TABLE IF EXISTS label;
DROP TABLE IF EXISTS sort;
DROP TABLE IF EXISTS sys_user;
DROP TABLE IF EXISTS sys_config;
DROP TABLE IF EXISTS music;
DROP TABLE IF EXISTS anime;
DROP TABLE IF EXISTS web_info;
