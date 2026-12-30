package com.vates.server.common;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/**
 * 鉴权规则的唯一配置入口：路径白名单、后台角色矩阵、AI 站长权限与维护模式放行清单都收敛在这里。
 *
 * <p>规则优先级（与 AuthInterceptor 保持一致）：
 * <ol>
 *   <li>{@code /admin/**} 先走后台角色矩阵；AI 站长单独按 {@link #canAiUseAdmin(String)} 判定</li>
 *   <li>{@link #isPublic(String)} 公开接口匿名可访问，维护模式下仅放行 {@link #isMaintenanceAllowed(String)}</li>
 *   <li>其余接口默认要求登录，再按管理员 / 作者 / 站长三级收紧</li>
 *   <li>AI 站长在非后台接口中只放行 {@link #canAiUseApi(String)} 登记的内容/设置类接口</li>
 * </ol>
 *
 * <p>调整权限时只改本类，不要在其他类里新增路径常量。
 */
public final class AuthRules {

    /** 公开接口白名单：无需登录即可访问。新增公开接口必须显式登记，否则默认要求登录。 */
    private static final Set<String> PUBLIC_PATHS = unmodifiable(
            // 登录、注册、退出、找回密码（找回密码是否可用由业务层校验验证码）
            "/user/login",
            "/user/regist",
            "/user/logout",
            "/user/getCodeForForgetPassword",
            "/user/getCodeForBind",
            "/user/updateForForgetPassword",
            // 前台站点信息
            "/webInfo/getWebInfo",
            "/webInfo/getRandomAvatar",
            "/webInfo/getBossInfo",
            "/webInfo/getSortInfo",
            "/webInfo/listSortAndLabel",
            "/webInfo/listCollect",
            "/webInfo/listTreeHole",
            "/webInfo/saveTreeHole",
            "/webInfo/listAdminLovePhoto",
            "/webInfo/listResourcePath",
            "/webInfo/openLoveAlbum",
            "/webInfo/getLoveAlbumBySlug",
            "/webInfo/listFunny",
            "/webInfo/getAdmire",
            "/webInfo/listChangelog",
            "/webInfo/getVisitSummary",
            "/webInfo/getAnalytics",
            "/webInfo/getPushRhythm",
            "/webInfo/recordVisit",
            // 服务状态（只读健康检查，不写库）
            "/webInfo/serverStatus",
            // 运维探针（仅 health/info，供负载均衡与监控匿名访问）
            "/actuator/health",
            "/actuator/info",
            // 前台友链
            "/webInfo/listFriend",
            "/webInfo/friendClick",
            // 朋友圈（友链文章更新，只读公开数据）
            "/friendFeed/list",
            "/friendFeed/random",
            "/friendFeed/stats",
            // 前台文章
            "/article/listArticle",
            "/article/listArticleBrief",
            "/article/listSortArticle",
            "/article/getArticleById",
            "/article/getArticleBySlug",
            // 前台评论与随笔
            "/comment/getCommentCount",
            "/comment/listComment",
            "/comment/saveComment",
            // 评论者卡片（公开字段：昵称/头像/角色/等级/省份/最近评论/个人网站状态）
            "/comment/card",
            "/comment/card/guest",
            // 在线人数与在线列表（只读公开信息，心跳按 IP 登记）
            "/online/heartbeat",
            "/online/count",
            "/online/list",
            "/weiYan/listWeiYan",
            "/weiYan/listNews",
            // 前台番剧、音乐、我的设备
            "/webInfo/listAnime",
            "/webInfo/getAnimeSyncStatus",
            "/webInfo/listMusic",
            "/webInfo/listPlaylists",
            "/webInfo/listDevice",
            // 前台公开配置（仅 config_type=2）
            "/sysConfig/listSysConfig",
            // 站点 RSS / Atom 订阅（只读公开文章，无需登录）
            "/rss.xml",
            "/atom.xml",
            // 站点 Sitemap（只读公开文章与静态路由，无需登录）
            "/sitemap.xml",
            // 爱情页公开数据
            "/family/getAdminFamily",
            "/family/listRandomFamily");

    /** 2 级管理员可调用的管理接口（友链、留言、评论、赞助、娱乐） */
    private static final Set<String> ADMIN_PATHS = unmodifiable(
            // 友链
            "/webInfo/listAdminFriend",
            "/webInfo/updateFriend",
            "/webInfo/deleteFriend",
            "/webInfo/auditFriend",
            "/webInfo/recommendFriend",
            "/webInfo/runFriendProbe",
            "/sysConfig/listFriendConfig",
            "/sysConfig/saveFriendConfig",
            // 留言（树洞）
            "/webInfo/deleteTreeHole",
            // 娱乐-番剧
            "/webInfo/listAdminAnime",
            "/webInfo/syncAnime",
            "/webInfo/getBilibiliConfig",
            "/webInfo/saveBilibiliConfig",
            "/webInfo/saveAnime",
            "/webInfo/updateAnime",
            "/webInfo/deleteAnime",
            // 娱乐-音乐
            "/webInfo/admin/listMusic",
            "/webInfo/saveMusic",
            "/webInfo/updateMusic",
            "/webInfo/deleteMusic",
            "/webInfo/sortMusic",
            // 娱乐-歌单
            "/webInfo/savePlaylist",
            "/webInfo/updatePlaylist",
            "/webInfo/deletePlaylist",
            "/webInfo/sortPlaylist",
            // 我的设备（后台手工配置，前台公开只读）
            "/webInfo/listAdminDevice",
            "/webInfo/saveDevice",
            "/webInfo/updateDevice",
            "/webInfo/deleteDevice",
            // 娱乐-相册（公开列表在 PUBLIC_PATHS，这里只限制写操作与后台列表）
            "/webInfo/listAdminResourcePath",
            "/webInfo/saveResourcePath",
            "/webInfo/updateResourcePath",
            "/webInfo/deleteResourcePath",
            "/webInfo/saveLoveAlbum",
            "/webInfo/listLoveAlbumMeta",
            // 娱乐-视频/资源（管理端）
            "/resource/deleteResource",
            "/resource/changeResourceStatus",
            "/resource/listResource",
            // 访问统计（IP/用户明细，仅管理员及以上）
            "/webInfo/getHistoryInfo",
            // 后台配置读取（全部配置含非公开项）
            "/sysConfig/listConfig",
            // 爱情小屋后台管理
            "/family/listFamily",
            "/family/deleteFamily",
            "/family/changeLoveStatus",
            // 聊天室管理代理（子路径见 ADMIN_PREFIXES）
            "/webInfo/chatAdmin");

    /** 2 级管理员可调用的接口前缀：前缀下所有子路径一并放行 */
    private static final Set<String> ADMIN_PREFIXES = unmodifiable(
            // 聊天室管理代理：/webInfo/chatAdmin/**，具体接口由 ChatAdminController 转发
            "/webInfo/chatAdmin/");

    /** 仅主理人可调用的站点配置 / 分类 / 标签接口 */
    private static final Set<String> BOSS_PATHS = unmodifiable(
            "/webInfo/updateWebInfo",
            "/webInfo/saveSort",
            "/webInfo/updateSort",
            "/webInfo/deleteSort",
            "/webInfo/updateLabel",
            "/webInfo/deleteLabel",
            "/sysConfig/saveOrUpdateConfig",
            "/sysConfig/sendTestMail",
            "/sysConfig/deleteConfig");

    /** 3 级作者可调用：发文、改自己的文章、取上传 token、新建标签 */
    private static final Set<String> AUTHOR_PATHS = unmodifiable(
            "/article/saveArticle",
            "/article/updateArticle",
            "/qiniu/getUpToken",
            "/webInfo/saveLabel");

    /** 维护模式仍放行的前台接口：登录入口与站点状态本身 */
    private static final Set<String> MAINTENANCE_ALLOWED = unmodifiable(
            "/user/login",
            "/user/regist",
            "/user/logout",
            "/user/getCodeForForgetPassword",
            "/user/getCodeForBind",
            "/user/updateForForgetPassword",
            "/webInfo/getWebInfo",
            "/webInfo/getBossInfo",
            "/webInfo/getRandomAvatar",
            "/actuator/health",
            "/actuator/info",
            "/rss.xml",
            "/atom.xml",
            "/sitemap.xml");

    /** /admin/** 路由：2 级管理员可访问的路径前缀 */
    private static final Set<String> ADMIN_ROUTE_PREFIXES = unmodifiable(
            "/admin/comment/",
            "/admin/treeHole/",
            "/admin/sponsor/");

    /** /admin/** 路由：2 级管理员与 3 级作者都可访问的精确路径 */
    private static final Set<String> ADMIN_ROUTE_USER_ARTICLES = unmodifiable(
            "/admin/article/user/list",
            "/admin/article/getArticleById");

    /** AI 站长可访问的 /admin/** 精确路径 */
    private static final Set<String> AI_ADMIN_PATHS = unmodifiable(
            "/admin/webInfo/getAdminWebInfo");

    /** AI 站长可访问的 /admin/** 路径前缀 */
    private static final Set<String> AI_ADMIN_PREFIXES = unmodifiable(
            "/admin/article/",
            "/admin/comment/",
            "/admin/treeHole/");

    /** AI 站长可访问的非 /admin 接口白名单 */
    private static final Set<String> AI_API_PATHS = unmodifiable(
            // 文章编辑
            "/article/saveArticle",
            "/article/updateArticle",
            "/article/deleteArticle",
            // 分类（taxonomy）
            "/webInfo/saveSort",
            "/webInfo/updateSort",
            "/webInfo/deleteSort",
            // 标签（taxonomy）
            "/webInfo/saveLabel",
            "/webInfo/updateLabel",
            "/webInfo/deleteLabel",
            // 资源/相册（resource）
            "/webInfo/listAdminResourcePath",
            "/webInfo/saveResourcePath",
            "/webInfo/updateResourcePath",
            "/webInfo/deleteResourcePath",
            "/resource/upload",
            "/resource/saveResource",
            "/resource/listResource",
            "/resource/deleteResource",
            "/resource/changeResourceStatus",
            "/qiniu/getUpToken",
            // 追番/音乐（resource）
            "/webInfo/listAdminAnime",
            "/webInfo/saveAnime",
            "/webInfo/updateAnime",
            "/webInfo/deleteAnime",
            "/webInfo/admin/listMusic",
            "/webInfo/saveMusic",
            "/webInfo/updateMusic",
            "/webInfo/deleteMusic",
            "/webInfo/sortMusic",
            // 歌单管理（music）
            "/webInfo/savePlaylist",
            "/webInfo/updatePlaylist",
            "/webInfo/deletePlaylist",
            "/webInfo/sortPlaylist",
            // 我的设备（后台手工配置）
            "/webInfo/listAdminDevice",
            "/webInfo/saveDevice",
            "/webInfo/updateDevice",
            "/webInfo/deleteDevice",
            // 追番接入配置与同步：页面已对 AI 站长开放，接口精确对应
            "/webInfo/getBilibiliConfig",
            "/webInfo/saveBilibiliConfig",
            "/webInfo/syncAnime",
            // 弹幕删除（后台列表走 /admin/treeHole/**）
            "/webInfo/deleteTreeHole",
            // 操作自己的账号：只按 token 取当前用户，不接受 userId
            "/user/updateUserInfo",
            "/user/updateSecretInfo",
            // 读取自己的精简资料（聊天服务校验身份用）
            "/user/me",
            // 站点基本信息（settings）：status 字段由 WebInfoSiteService 单独锁定
            "/webInfo/updateWebInfo");

    /** 除 BOSS_PATHS 外，额外要求站长的接口 */
    private static final Set<String> BOSS_ONLY_EXTRA = unmodifiable(
            "/article/deleteArticle");

    private AuthRules() {
    }

    private static Set<String> unmodifiable(String... paths) {
        return Collections.unmodifiableSet(new HashSet<>(Arrays.asList(paths)));
    }

    public static boolean isAdminScope(String path) {
        return path != null && path.startsWith("/admin/");
    }

    public static boolean isPublic(String path) {
        return path != null && PUBLIC_PATHS.contains(path);
    }

    public static boolean isMaintenanceAllowed(String path) {
        return path != null && MAINTENANCE_ALLOWED.contains(path);
    }

    public static boolean isAdminPath(String path) {
        if (path == null) {
            return false;
        }
        if (ADMIN_PATHS.contains(path)) {
            return true;
        }
        for (String prefix : ADMIN_PREFIXES) {
            if (path.startsWith(prefix)) {
                return true;
            }
        }
        return false;
    }

    public static boolean isAuthorPath(String path) {
        return path != null && AUTHOR_PATHS.contains(path);
    }

    /** 是否要求站长（含 /article/deleteArticle 这类未登记在 BOSS_PATHS 的接口） */
    public static boolean isBossOnlyPath(String path) {
        return path != null && (BOSS_PATHS.contains(path) || BOSS_ONLY_EXTRA.contains(path));
    }

    /** /admin/** 路由的角色矩阵：站长全放行，管理员/作者按登记范围放行 */
    public static boolean canUseAdminRoute(int role, String path) {
        if (path == null) {
            return false;
        }
        if (role == UserRole.BOSS) {
            return true;
        }
        if (role == UserRole.ADMIN) {
            if (ADMIN_ROUTE_USER_ARTICLES.contains(path)) {
                return true;
            }
            for (String prefix : ADMIN_ROUTE_PREFIXES) {
                if (path.startsWith(prefix)) {
                    return true;
                }
            }
            return false;
        }
        if (role == UserRole.AUTHOR) {
            return ADMIN_ROUTE_USER_ARTICLES.contains(path);
        }
        return false;
    }

    /** AI 站长可访问的 /admin/** 接口 */
    public static boolean canAiUseAdmin(String path) {
        if (path == null) {
            return false;
        }
        if (AI_ADMIN_PATHS.contains(path)) {
            return true;
        }
        for (String prefix : AI_ADMIN_PREFIXES) {
            if (path.startsWith(prefix)) {
                return true;
            }
        }
        return false;
    }

    /** AI 站长可访问的普通管理接口（公开接口由拦截器统一放行） */
    public static boolean canAiUseApi(String path) {
        return path != null && AI_API_PATHS.contains(path);
    }
}
