package com.vates.server.common;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vates.server.entity.SysUser;
import com.vates.server.mapper.SysUserMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.util.UriUtils;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;
import java.util.HashSet;
import java.util.Set;

/**
 * 鉴权拦截器：
 * 1. 解析 Authorization 头中的 token，把 userId、userRole 放入 request 属性
 * 2. /admin/** 按角色等级放行（1 主理人 / 2 管理员 / 3 作者 / 4 普通用户）
 * 3. 未挂在 /admin 下的管理接口按同一套角色规则校验
 * 4. 默认拒绝：只有 PUBLIC_PATHS 可匿名访问，其余接口一律要求有效登录
 */
@Component
public class AuthInterceptor implements HandlerInterceptor {

    public static final String USER_ID = "userId";
    public static final String USER_ROLE = "userRole";

    /**
     * 公开接口白名单：无需登录即可访问。
     * 新增接口必须显式登记到这里，否则默认要求登录（默认拒绝）。
     */
    private static final Set<String> PUBLIC_PATHS = new HashSet<>(Arrays.asList(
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
            "/family/listRandomFamily"
    ));

    /** 2 级管理员可调用的管理接口（友链、留言、评论、赞助、娱乐） */
    private static final Set<String> ADMIN_PATHS = new HashSet<>(Arrays.asList(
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
            "/family/changeLoveStatus"
    ));

    /** 仅主理人可调用的站点配置 / 分类 / 标签接口 */
    private static final Set<String> BOSS_PATHS = new HashSet<>(Arrays.asList(
            "/webInfo/updateWebInfo",
            "/webInfo/saveSort",
            "/webInfo/updateSort",
            "/webInfo/deleteSort",
            "/webInfo/updateLabel",
            "/webInfo/deleteLabel",
            "/sysConfig/saveOrUpdateConfig",
            "/sysConfig/sendTestMail",
            "/sysConfig/deleteConfig"
    ));

    /** 3 级作者可调用：发文、改自己的文章、取上传 token、新建标签（普通登录用户上传素材走默认登录校验） */
    private static final Set<String> AUTHOR_PATHS = new HashSet<>(Arrays.asList(
            "/article/saveArticle",
            "/article/updateArticle",
            "/qiniu/getUpToken",
            "/webInfo/saveLabel"
    ));

    /**
     * 维护模式仍放行的前台接口：只保留登录入口与站点状态本身，
     * 保证维护期间能登录后台、前端能识别维护状态并展示维护页。
     */
    private static final Set<String> MAINTENANCE_ALLOWED = new HashSet<>(Arrays.asList(
            "/user/login",
            "/user/regist",
            "/user/logout",
            "/user/getCodeForForgetPassword",
            "/user/getCodeForBind",
            "/user/updateForForgetPassword",
            "/webInfo/getWebInfo",
            "/webInfo/getBossInfo",
            "/webInfo/getRandomAvatar",
            "/rss.xml",
            "/atom.xml",
            "/sitemap.xml"
    ));

    @Value("${vates.boss-user-id}")
    private Long bossUserId;

    /** 主理人账号名：与 boss-user-id 同时匹配才授予主理人，避免数字 id 被复用后自动获得权限 */
    @Value("${vates.boss-username}")
    private String bossUsername;

    private final TokenUtil tokenUtil;
    private final ObjectMapper objectMapper;
    private final SysUserMapper userMapper;
    private final MaintenanceService maintenanceService;

    public AuthInterceptor(TokenUtil tokenUtil, ObjectMapper objectMapper, SysUserMapper userMapper,
                           MaintenanceService maintenanceService) {
        this.tokenUtil = tokenUtil;
        this.objectMapper = objectMapper;
        this.userMapper = userMapper;
        this.maintenanceService = maintenanceService;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        // 预检请求与静态上传目录不参与鉴权（CORS 由 CorsFilter 处理）
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        // 先规范化路径：去除矩阵参数（;jsessionid=...）、尾斜杠、重复斜杠，并解析 . 与 ..
        String path = normalizePath(request.getRequestURI().substring(request.getContextPath().length()));
        if (path.startsWith("/resource/file/") || path.startsWith("/media/music/") || "/error".equals(path)) {
            return true;
        }

        // 校验 token 签名、有效期，并确认账号仍启用、密码未变更（密码变更后旧 token 立即失效）
        String token = request.getHeader("Authorization");
        TokenUtil.TokenPayload payload = tokenUtil.verifyPayload(token);
        SysUser authUser = null;
        Long userId = null;
        if (payload != null) {
            authUser = userMapper.selectById(payload.getUserId());
            if (authUser != null
                    && !Boolean.FALSE.equals(authUser.getUserStatus())
                    && tokenUtil.matchesPassword(payload.getPasswordFingerprint(), authUser.getPassword())) {
                userId = authUser.getId();
            } else {
                authUser = null;
            }
        }
        request.setAttribute(USER_ID, userId);

        if (path.startsWith("/admin/")) {
            int role = resolveRole(userId, authUser);
            request.setAttribute(USER_ROLE, role);
            if (userId == null) {
                return reject(response, "登录已失效");
            }
            if (role == UserRole.AI_OWNER) {
                // AI 站长：只放行日常内容管理，账号/运维类接口一律拒绝
                if (!AiStationPermissions.canUseAdminPath(path)) {
                    return rejectForbidden(response);
                }
                return true;
            }
            if (!canUseAdminPath(role, path)) {
                return rejectForbidden(response);
            }
            return true;
        }

        if (PUBLIC_PATHS.contains(path)) {
            // 公开接口：正常运行时不需要区分角色，直接放行（省去登录用户的一次用户表查询）；
            // 维护模式下才需要判断是否为管理员/作者，普通访客按维护拦截
            if (!maintenanceService.isMaintenanceOn() || MAINTENANCE_ALLOWED.contains(path)) {
                return true;
            }
            int role = resolveRole(userId, authUser);
            request.setAttribute(USER_ROLE, role);
            if (role == UserRole.USER) {
                return rejectMaintenance(response);
            }
            return true;
        }

        int role = resolveRole(userId, authUser);
        request.setAttribute(USER_ROLE, role);

        // 维护模式：只拦截前台访客（匿名与普通用户）；放行路径与后台角色继续走后续鉴权
        if (role == UserRole.USER && !MAINTENANCE_ALLOWED.contains(path) && maintenanceService.isMaintenanceOn()) {
            return rejectMaintenance(response);
        }

        // 默认拒绝：未登记为公开的接口一律要求登录
        if (userId == null) {
            return reject(response, "登录已失效");
        }

        // AI 站长：仅放行 AiStationPermissions 中登记的内容/设置接口，其余一律拒绝
        if (role == UserRole.AI_OWNER) {
            if (!AiStationPermissions.canUseApiPath(path)) {
                return rejectForbidden(response);
            }
            return true;
        }

        if (ADMIN_PATHS.contains(path) && role > UserRole.ADMIN) {
            return rejectForbidden(response);
        }

        if (AUTHOR_PATHS.contains(path) && role > UserRole.AUTHOR) {
            return rejectForbidden(response);
        }

        if (BOSS_PATHS.contains(path) || "/article/deleteArticle".equals(path)) {
            if (role != UserRole.BOSS) {
                return rejectForbidden(response);
            }
        }

        return true;
    }

    /**
     * 路径规范化：先 URL 解码，再去掉矩阵参数（;jsessionid=...）、重复斜杠、尾斜杠，
     * 并解析 . 与 ..，保证白名单/角色判断与真实路由一致，避免尾斜杠或矩阵参数绕过。
     */
    private String normalizePath(String rawPath) {
        if (rawPath == null || rawPath.isEmpty()) {
            return "/";
        }
        String decoded;
        try {
            decoded = UriUtils.decode(rawPath, StandardCharsets.UTF_8);
        } catch (IllegalArgumentException e) {
            // 非法编码不尝试匹配任何白名单，后续按默认拒绝处理
            return "/__invalid_path__";
        }
        decoded = decoded.replace('\\', '/');
        Deque<String> segments = new ArrayDeque<>();
        for (String segment : decoded.split("/", -1)) {
            int matrixIndex = segment.indexOf(';');
            String value = matrixIndex >= 0 ? segment.substring(0, matrixIndex) : segment;
            if (value.isEmpty() || ".".equals(value)) {
                continue;
            }
            if ("..".equals(value)) {
                if (!segments.isEmpty()) {
                    segments.removeLast();
                }
                continue;
            }
            segments.addLast(value);
        }
        if (segments.isEmpty()) {
            return "/";
        }
        StringBuilder normalized = new StringBuilder();
        for (String segment : segments) {
            normalized.append('/').append(segment);
        }
        return normalized.toString();
    }

    /**
     * 解析角色：主理人需满足「配置的 id」，且账号名与配置一致或 user_type=1
     * （站长可自助改用户名，配置项不会随改；不改配置也不应失去主理人权限）；
     * 其余按 user_type 归一化。被禁用或不存在的账号一律按普通用户处理。
     */
    private int resolveRole(Long userId, SysUser user) {
        if (userId == null || user == null || Boolean.FALSE.equals(user.getUserStatus())) {
            return UserRole.USER;
        }
        if (bossUserId.equals(userId)
                && (bossUsername.equals(user.getUsername()) || Integer.valueOf(1).equals(user.getUserType()))) {
            return UserRole.BOSS;
        }
        return UserRole.normalize(user.getUserType());
    }

    /** /admin/** 路由的角色矩阵 */
    private boolean canUseAdminPath(int role, String path) {
        if (role == UserRole.BOSS) {
            return true;
        }
        if (role == UserRole.ADMIN) {
            // 管理员：留言、评论、赞助、自己的文章统计与文章编辑（友链与娱乐接口不在 /admin 下，由 ADMIN_PATHS 控制）
            return path.startsWith("/admin/comment/")
                    || path.startsWith("/admin/treeHole/")
                    || path.startsWith("/admin/sponsor/")
                    || "/admin/article/user/list".equals(path)
                    || "/admin/article/getArticleById".equals(path);
        }
        if (role == UserRole.AUTHOR) {
            // 作者：仅自己的文章列表与详情
            return "/admin/article/user/list".equals(path)
                    || "/admin/article/getArticleById".equals(path);
        }
        return false;
    }

    private boolean reject(HttpServletResponse response, String message) throws Exception {
        response.setStatus(200);
        response.setContentType("application/json;charset=UTF-8");
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write(objectMapper.writeValueAsString(Result.tokenInvalid(message)));
        response.getWriter().flush();
        return false;
    }

    /** 维护拦截使用业务错误码（500），避免前端把维护提示当成登录失效而清掉 token */
    private boolean rejectMaintenance(HttpServletResponse response) throws Exception {
        response.setStatus(200);
        response.setContentType("application/json;charset=UTF-8");
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write(objectMapper.writeValueAsString(Result.error("站点维护中，请稍后再访问")));
        response.getWriter().flush();
        return false;
    }

    /** 越权拦截使用业务错误码（500），避免前端把「权限不足」当成登录失效而清 token */
    private boolean rejectForbidden(HttpServletResponse response) throws Exception {
        response.setStatus(200);
        response.setContentType("application/json;charset=UTF-8");
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write(objectMapper.writeValueAsString(Result.error("权限不足，当前角色不允许该操作")));
        response.getWriter().flush();
        return false;
    }
}
