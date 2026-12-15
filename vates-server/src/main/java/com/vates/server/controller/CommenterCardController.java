package com.vates.server.controller;

import com.vates.server.common.ApiException;
import com.vates.server.common.IpLocationUtil;
import com.vates.server.common.Result;
import com.vates.server.entity.SysUser;
import com.vates.server.mapper.SysUserMapper;
import com.vates.server.service.CommenterCardService;
import com.vates.server.service.OnlinePresenceService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 评论者卡片 + 在线人数（公开接口，只返回公开字段）。
 */
@RestController
public class CommenterCardController extends BaseController {

    private final CommenterCardService commenterCardService;
    private final OnlinePresenceService onlinePresenceService;
    private final SysUserMapper userMapper;
    private final IpLocationUtil ipLocationUtil;

    @Value("${vates.boss-user-id:1}")
    private Long bossUserId;

    public CommenterCardController(CommenterCardService commenterCardService,
                                   OnlinePresenceService onlinePresenceService,
                                   SysUserMapper userMapper,
                                   IpLocationUtil ipLocationUtil) {
        this.commenterCardService = commenterCardService;
        this.onlinePresenceService = onlinePresenceService;
        this.userMapper = userMapper;
        this.ipLocationUtil = ipLocationUtil;
    }

    /** 评论者卡片：匿名用户 userId=0 不提供卡片 */
    @GetMapping("/comment/card")
    public Result<Map<String, Object>> card(@RequestParam("userId") Long userId) {
        if (userId == null || userId <= 0) {
            throw new ApiException("该用户不支持评论者卡片");
        }
        Map<String, Object> data = commenterCardService.getCard(userId);
        if (data == null) {
            throw new ApiException("用户不存在或已停用");
        }
        return Result.ok(data);
    }

    /** 游客评论卡片：按 commentId 取单条留言；有邮箱按邮箱聚合，无邮箱只回落单条字段 */
    @GetMapping("/comment/card/guest")
    public Result<Map<String, Object>> guestCard(@RequestParam("commentId") Long commentId) {
        if (commentId == null || commentId <= 0) {
            throw new ApiException("该留言不支持评论者卡片");
        }
        Map<String, Object> data = commenterCardService.getGuestCard(commentId);
        if (data == null) {
            throw new ApiException("留言不存在或已删除");
        }
        return Result.ok(data);
    }

    /** 在线心跳：登录用户按账号，游客按 IP 登记；返回当前在线人数 */
    @GetMapping("/online/heartbeat")
    public Result<Map<String, Object>> heartbeat(HttpServletRequest request) {
        Long userId = currentUserId();
        SysUser user = userId == null ? null : userMapper.selectById(userId);
        if (user != null && Boolean.FALSE.equals(user.getUserStatus())) {
            user = null;
            userId = null;
        }
        String ip = clientIp(request);
        String province = provinceOf(ipLocationUtil.resolve(ip));
        boolean boss = user != null && user.getId().equals(bossUserId);
        onlinePresenceService.heartbeat(userId, user, ip, province, boss);
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("count", onlinePresenceService.count());
        return Result.ok(data);
    }

    /** 当前在线人数 */
    @GetMapping("/online/count")
    public Result<Map<String, Object>> count() {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("count", onlinePresenceService.count());
        return Result.ok(data);
    }

    /** 在线列表：昵称 / 头像 / 省份 / 角色，按最近活跃倒序 */
    @GetMapping("/online/list")
    public Result<Map<String, Object>> list() {
        List<Map<String, Object>> records = onlinePresenceService.list();
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("count", records.size());
        data.put("records", records);
        return Result.ok(data);
    }

    /** 归属地只展示省份 */
    private String provinceOf(String location) {
        if (location == null) {
            return null;
        }
        String value = location.trim();
        if (value.isEmpty() || "未知".equals(value)) {
            return null;
        }
        int index = value.indexOf('·');
        String province = index > 0 ? value.substring(0, index) : value;
        return province.isEmpty() ? null : province;
    }

    /** 取客户端真实 IP：X-Forwarded-For 首段 > X-Real-IP > remoteAddr */
    private String clientIp(HttpServletRequest request) {
        String ip = request.getHeader("X-Forwarded-For");
        if (ip != null && !ip.isEmpty() && !"unknown".equalsIgnoreCase(ip)) {
            int index = ip.indexOf(',');
            return index > 0 ? ip.substring(0, index).trim() : ip.trim();
        }
        ip = request.getHeader("X-Real-IP");
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getRemoteAddr();
        }
        return ip;
    }
}
