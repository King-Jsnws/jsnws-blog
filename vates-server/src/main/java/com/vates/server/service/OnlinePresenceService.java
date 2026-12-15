package com.vates.server.service;

import com.vates.server.common.UserRole;
import com.vates.server.entity.SysUser;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 在线访客登记。
 * <p>
 * 用进程内表记录最近活跃的访客（登录用户按 userId、游客按 IP），
 * 60 秒心跳一次，超过 3 分钟未心跳自动清理；只对外暴露昵称、头像、省份与角色等公开字段。
 */
@Service
public class OnlinePresenceService {

    /** 超过该时长未心跳视为离线 */
    private static final long TTL_MS = 3 * 60 * 1000L;
    /** 在线列表最多返回条数 */
    private static final int MAX_LIST = 50;
    /** 记录上限，防止被恶意刷爆内存 */
    private static final int MAX_ENTRIES = 5000;

    private final Map<String, Entry> entries = new ConcurrentHashMap<>();

    private static class Entry {
        final Long userId;
        final String name;
        final String avatar;
        final String location;
        final String roleLabel;
        final boolean boss;
        final boolean guest;
        final long firstSeen;
        volatile long lastSeen;

        Entry(Long userId, String name, String avatar, String location,
              String roleLabel, boolean boss, boolean guest, long now) {
            this.userId = userId;
            this.name = name;
            this.avatar = avatar;
            this.location = location;
            this.roleLabel = roleLabel;
            this.boss = boss;
            this.guest = guest;
            this.firstSeen = now;
            this.lastSeen = now;
        }
    }

    /** 记录一次心跳：登录用户以 userId 为键，游客以 IP 为键 */
    public void heartbeat(Long userId, SysUser user, String ip, String province, boolean boss) {
        long now = System.currentTimeMillis();
        String key = userId == null ? "g:" + safeIp(ip) : "u:" + userId;
        String name;
        String avatar = null;
        String roleLabel = null;
        boolean guest = user == null;
        if (user != null) {
            name = user.getNickname() != null && !user.getNickname().trim().isEmpty()
                    ? user.getNickname().trim() : user.getUsername();
            avatar = user.getAvatar();
            roleLabel = boss ? "本站主理人" : UserRole.label(user.getUserType());
        } else {
            name = "游客";
        }
        Entry existing = entries.get(key);
        if (existing != null) {
            existing.lastSeen = now;
        } else {
            entries.put(key, new Entry(userId, name, avatar, province, roleLabel, boss, guest, now));
            if (entries.size() > MAX_ENTRIES) {
                evictOldest();
            }
        }
    }

    public int count() {
        cleanup();
        return entries.size();
    }

    /** 在线列表：按最近活跃倒序，最多 50 条 */
    public List<Map<String, Object>> list() {
        cleanup();
        long now = System.currentTimeMillis();
        List<Entry> snapshot = new ArrayList<>(entries.values());
        snapshot.sort(Comparator.comparingLong((Entry entry) -> entry.lastSeen).reversed());
        List<Map<String, Object>> records = new ArrayList<>();
        for (Entry entry : snapshot) {
            if (records.size() >= MAX_LIST) {
                break;
            }
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("name", entry.name);
            row.put("avatar", entry.avatar);
            row.put("location", entry.location);
            row.put("roleLabel", entry.roleLabel);
            row.put("isBoss", entry.boss);
            row.put("guest", entry.guest);
            row.put("onlineMinutes", Math.max(1, (now - entry.firstSeen) / 60000L));
            records.add(row);
        }
        return records;
    }

    /** 每分钟清理一次过期记录 */
    @Scheduled(initialDelayString = "${vates.online.cleanup-initial-delay-ms:60000}",
            fixedDelayString = "${vates.online.cleanup-interval-ms:60000}")
    public void cleanup() {
        long expireBefore = System.currentTimeMillis() - TTL_MS;
        entries.entrySet().removeIf(entry -> entry.getValue().lastSeen < expireBefore);
    }

    private void evictOldest() {
        entries.entrySet().stream()
                .min(Comparator.comparingLong(entry -> entry.getValue().lastSeen))
                .ifPresent(entry -> entries.remove(entry.getKey()));
    }

    private String safeIp(String ip) {
        if (ip == null || ip.trim().isEmpty()) {
            return "unknown";
        }
        return ip.trim();
    }
}
