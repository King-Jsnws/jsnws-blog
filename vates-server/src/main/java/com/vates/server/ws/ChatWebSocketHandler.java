package com.vates.server.ws;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.vates.server.chat.ChatPresence;
import com.vates.server.dto.ChatDtos;
import com.vates.server.entity.ChatMessage;
import com.vates.server.entity.ChatUser;
import com.vates.server.service.ChatService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.handler.ConcurrentWebSocketSessionDecorator;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

/**
 * 聊天室实时通道：/ws/chat，帧格式 { type, payload }。
 *
 * 客户端 -> 服务端：room.join / typing / ping
 * 服务端 -> 客户端：message.created / message.revoked / reaction.updated / poll.updated /
 *                  message.pinned / presence.updated / typing.updated / room.updated
 */
@Component
public class ChatWebSocketHandler extends TextWebSocketHandler {

    private static final Logger log = LoggerFactory.getLogger(ChatWebSocketHandler.class);

    public static final String ATTR_SYS_USER_ID = "chatSysUserId";

    public static class Client {
        public final WebSocketSession session;
        public volatile String userId;
        public final Set<String> rooms = ConcurrentHashMap.newKeySet();

        Client(WebSocketSession session) {
            this.session = session;
        }
    }

    private final Map<String, Client> clients = new ConcurrentHashMap<>();
    private final ObjectMapper mapper;
    private final ChatService chatService;
    private final ChatPresence presence;

    public ChatWebSocketHandler(ObjectMapper mapper, ChatService chatService, ChatPresence presence) {
        this.mapper = mapper;
        this.chatService = chatService;
        this.presence = presence;
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession raw) {
        WebSocketSession session = new ConcurrentWebSocketSessionDecorator(raw, 5000, 512 * 1024);
        Object attribute = raw.getAttributes().get(ATTR_SYS_USER_ID);
        if (!(attribute instanceof Long)) {
            closeQuietly(raw, CloseStatus.NOT_ACCEPTABLE);
            return;
        }
        ChatUser user = chatService.ensureUser((Long) attribute);
        Client client = new Client(session);
        client.userId = user.getId();
        clients.put(raw.getId(), client);

        presence.online(user.getId());
        chatService.touchOnline(user);
        log.info("聊天 WebSocket 建立 session={} user={}", raw.getId(), user.getId());
        broadcastPresence(user.getId(), true);
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) {
        Client client = clients.get(session.getId());
        if (client == null) {
            return;
        }
        try {
            JsonNode frame = mapper.readTree(message.getPayload());
            String type = frame.path("type").asText("");
            JsonNode payload = frame.path("payload");
            switch (type) {
                case "room.join":
                    String roomId = payload.path("roomId").asText("");
                    if (!roomId.isBlank()) {
                        client.rooms.add(roomId);
                    }
                    break;
                case "room.leave":
                    client.rooms.remove(payload.path("roomId").asText(""));
                    break;
                case "typing":
                    handleTyping(client, payload);
                    break;
                case "ping":
                    send(client, "pong", Map.of("at", System.currentTimeMillis()));
                    break;
                default:
                    log.debug("忽略未知聊天帧类型 {}", type);
            }
        } catch (Exception error) {
            log.warn("聊天 WebSocket 帧处理失败", error);
        }
    }

    private void handleTyping(Client client, JsonNode payload) {
        String roomId = payload.path("roomId").asText("");
        if (roomId.isBlank()) {
            return;
        }
        ChatUser user = chatService.user(client.userId);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("roomId", roomId);
        body.put("userId", client.userId);
        body.put("name", user == null ? "" : user.getName());
        body.put("typing", payload.path("typing").asBoolean(false));
        broadcastToRoom(roomId, "typing.updated", body);
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        Client client = clients.remove(session.getId());
        if (client == null) {
            return;
        }
        log.info("聊天 WebSocket 关闭 session={} user={} status={}", session.getId(), client.userId, status.getCode());
        if (!hasSessionFor(client.userId)) {
            presence.offline(client.userId);
            chatService.touchOffline(client.userId);
            broadcastPresence(client.userId, false);
        }
    }

    @Override
    public void handleTransportError(WebSocketSession session, Throwable exception) {
        log.warn("聊天 WebSocket 传输异常 session={}: {}", session.getId(), exception.getMessage());
    }

    /* ---------------- 广播 ---------------- */

    public void send(Client client, String type, Object payload) {
        if (client == null || !client.session.isOpen()) {
            return;
        }
        Map<String, Object> frame = new LinkedHashMap<>();
        frame.put("type", type);
        frame.put("payload", payload);
        try {
            client.session.sendMessage(new TextMessage(mapper.writeValueAsString(frame)));
        } catch (Exception error) {
            log.warn("聊天 WebSocket 发送失败 user={}: {}", client.userId, error.getMessage());
        }
    }

    public void broadcastToRoom(String roomId, String type, Object payload) {
        for (Client client : clients.values()) {
            if (client.rooms.contains(roomId)) {
                send(client, type, payload);
            }
        }
    }

    public void broadcastToUser(String userId, String type, Object payload) {
        for (Client client : clients.values()) {
            if (client.userId.equals(userId)) {
                send(client, type, payload);
            }
        }
    }

    public void broadcastAll(String type, Object payload) {
        for (Client client : clients.values()) {
            send(client, type, payload);
        }
    }

    public void broadcastRoomUpdated(String roomId, Function<String, ChatDtos.RoomSummary> resolver) {
        for (Client client : clients.values()) {
            ChatDtos.RoomSummary summary = resolver.apply(client.userId);
            if (summary != null) {
                send(client, "room.updated", summary);
            }
        }
    }

    public void broadcastMessageCreated(String roomId, ChatMessage message) {
        for (Client client : clients.values()) {
            if (!client.rooms.contains(roomId)) {
                continue;
            }
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("roomId", roomId);
            ChatDtos.MessageView view = chatService.toView(message, client.userId);
            payload.put("message", view);
            send(client, "message.created", payload);
            if (view.mentions.contains(client.userId)) {
                Map<String, Object> mention = new LinkedHashMap<>();
                mention.put("roomId", roomId);
                mention.put("messageId", message.getId());
                mention.put("senderName", chatService.user(message.getSenderId()) == null
                        ? "成员" : chatService.user(message.getSenderId()).getName());
                mention.put("preview", ChatService.preview(message));
                send(client, "mention.created", mention);
            }
        }
    }

    public void broadcastPollUpdated(String roomId, String messageId,
                                     Function<String, ChatDtos.PollView> resolver) {
        for (Client client : clients.values()) {
            if (!client.rooms.contains(roomId)) {
                continue;
            }
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("roomId", roomId);
            payload.put("messageId", messageId);
            payload.put("poll", resolver.apply(client.userId));
            send(client, "poll.updated", payload);
        }
    }

    public void broadcastPresence(String userId, boolean online) {
        ChatUser user = chatService.user(userId);
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("userId", userId);
        payload.put("online", online);
        payload.put("lastSeen", user == null || user.getLastSeen() == null ? null : user.getLastSeen().toInstant().toString());
        broadcastAll("presence.updated", payload);
    }

    private boolean hasSessionFor(String userId) {
        return clients.values().stream().anyMatch(item -> item.userId.equals(userId));
    }

    private void closeQuietly(WebSocketSession session, CloseStatus status) {
        try {
            session.close(status);
        } catch (Exception ignored) {
            // 关闭失败无需处理
        }
    }
}
