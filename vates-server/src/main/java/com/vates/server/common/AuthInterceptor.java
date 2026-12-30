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
import java.util.Deque;

/**
 * 鉴权拦截器：
 * 1. 解析 Authorization 头中的 token，把 userId、userRole 放入 request 属性
 * 2. /admin/** 按角色等级放行（1 主理人 / 2 管理员 / 3 作者 / 4 普通用户）
 * 3. 未挂在 /admin 下的管理接口按同一套角色规则校验
 * 4. 默认拒绝：只有公开白名单可匿名访问，其余接口一律要求有效登录
 *
 * <p>所有路径规则集中在 {@link AuthRules}，本类只负责解析身份与执行判定。
 */
@Component
public class AuthInterceptor implements HandlerInterceptor {

    public static final String USER_ID = "userId";
    public static final String USER_ROLE = "userRole";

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

        if (AuthRules.isAdminScope(path)) {
            int role = resolveRole(userId, authUser);
            request.setAttribute(USER_ROLE, role);
            if (userId == null) {
                return reject(response, "登录已失效");
            }
            if (role == UserRole.AI_OWNER) {
                // AI 站长：只放行日常内容管理，账号/运维类接口一律拒绝
                if (!AuthRules.canAiUseAdmin(path)) {
                    return rejectForbidden(response);
                }
                return true;
            }
            if (!AuthRules.canUseAdminRoute(role, path)) {
                return rejectForbidden(response);
            }
            return true;
        }

        if (AuthRules.isPublic(path)) {
            // 公开接口：正常运行时不需要区分角色，直接放行（省去登录用户的一次用户表查询）；
            // 维护模式下才需要判断是否为管理员/作者，普通访客按维护拦截
            if (!maintenanceService.isMaintenanceOn() || AuthRules.isMaintenanceAllowed(path)) {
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
        if (role == UserRole.USER && !AuthRules.isMaintenanceAllowed(path) && maintenanceService.isMaintenanceOn()) {
            return rejectMaintenance(response);
        }

        // 默认拒绝：未登记为公开的接口一律要求登录
        if (userId == null) {
            return reject(response, "登录已失效");
        }

        // AI 站长：仅放行 AuthRules 中登记的内容/设置接口，其余一律拒绝
        if (role == UserRole.AI_OWNER) {
            if (!AuthRules.canAiUseApi(path)) {
                return rejectForbidden(response);
            }
            return true;
        }

        if (AuthRules.isAdminPath(path) && role > UserRole.ADMIN) {
            return rejectForbidden(response);
        }

        if (AuthRules.isAuthorPath(path) && role > UserRole.AUTHOR) {
            return rejectForbidden(response);
        }

        if (AuthRules.isBossOnlyPath(path) && role != UserRole.BOSS) {
            return rejectForbidden(response);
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
