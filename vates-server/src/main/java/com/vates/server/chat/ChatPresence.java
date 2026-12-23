package com.vates.server.chat;

import org.springframework.stereotype.Component;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 聊天的在线状态：只保存在进程内，重启后由 WebSocket 重新建立。
 */
@Component
public class ChatPresence {

    private final Set<String> online = ConcurrentHashMap.newKeySet();

    public boolean isOnline(String userId) {
        return userId != null && online.contains(userId);
    }

    public void online(String userId) {
        if (userId != null) {
            online.add(userId);
        }
    }

    public void offline(String userId) {
        if (userId != null) {
            online.remove(userId);
        }
    }
}
