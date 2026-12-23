package com.vates.server.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.vates.server.entity.ChatMessage;
import com.vates.server.entity.ChatReaction;
import com.vates.server.entity.ChatRoom;
import com.vates.server.entity.ChatRoomMember;
import com.vates.server.entity.ChatUser;
import com.vates.server.mapper.ChatMessageMapper;
import com.vates.server.mapper.ChatReactionMapper;
import com.vates.server.mapper.ChatRoomMapper;
import com.vates.server.mapper.ChatRoomMemberMapper;
import com.vates.server.mapper.ChatUserMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.InputStream;
import java.time.Instant;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

/**
 * 首次启动时把交接项目里的演示数据（chat-seed.json）导入聊天表，
 * 让聊天室打开即有房间、成员与历史消息；表内已有数据时跳过。
 */
@Component
public class ChatSeedRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(ChatSeedRunner.class);

    private final ChatUserMapper userMapper;
    private final ChatRoomMapper roomMapper;
    private final ChatRoomMemberMapper memberMapper;
    private final ChatMessageMapper messageMapper;
    private final ChatReactionMapper reactionMapper;
    private final ObjectMapper objectMapper;

    public ChatSeedRunner(ChatUserMapper userMapper, ChatRoomMapper roomMapper,
                          ChatRoomMemberMapper memberMapper, ChatMessageMapper messageMapper,
                          ChatReactionMapper reactionMapper, ObjectMapper objectMapper) {
        this.userMapper = userMapper;
        this.roomMapper = roomMapper;
        this.memberMapper = memberMapper;
        this.messageMapper = messageMapper;
        this.reactionMapper = reactionMapper;
        this.objectMapper = objectMapper;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (userMapper.selectCount(null) > 0) {
            return;
        }
        try (InputStream in = new ClassPathResource("chat-seed.json").getInputStream()) {
            JsonNode seed = objectMapper.readTree(in);
            Map<String, String> roles = importUsers(seed.path("users"));
            importRooms(seed.path("rooms"), roles);
            Map<String, Long> maxSeq = importMessages(seed.path("messages"));
            adjustUnread(seed.path("rooms"), maxSeq);
            log.info("聊天演示数据导入完成：{} 位成员、{} 个房间、{} 条消息",
                    userMapper.selectCount(null), roomMapper.selectCount(null), messageMapper.selectCount(null));
        } catch (Exception error) {
            log.warn("聊天演示数据导入失败：{}", error.getMessage());
        }
    }

    private Map<String, String> importUsers(JsonNode users) {
        Map<String, String> roles = new HashMap<>();
        for (JsonNode node : users) {
            ChatUser user = new ChatUser();
            user.setId(node.path("id").asText());
            user.setName(node.path("name").asText("成员"));
            user.setAvatar(node.path("avatar").asText(""));
            user.setRole(node.path("role").asText("member"));
            user.setTitle(node.path("title").asText("成员"));
            user.setIntroduction("");
            user.setIsVirtual(true);
            user.setCreateTime(new Date());
            userMapper.insert(user);
            roles.put(user.getId(), user.getRole());
        }
        return roles;
    }

    private void importRooms(JsonNode rooms, Map<String, String> roles) {
        int index = 0;
        for (JsonNode node : rooms) {
            ChatRoom room = new ChatRoom();
            room.setId(node.path("id").asText());
            room.setName(node.path("name").asText("房间"));
            room.setIcon(node.path("icon").asText("#"));
            StringBuilder theme = new StringBuilder();
            for (JsonNode color : node.path("theme")) {
                if (theme.length() > 0) {
                    theme.append(",");
                }
                theme.append(color.asText());
            }
            room.setTheme(theme.length() == 0 ? "#6366f1,#8b5cf6" : theme.toString());
            room.setTopic(node.path("topic").asText(""));
            room.setSortOrder(index++);
            room.setCreateTime(new Date());
            roomMapper.insert(room);

            for (JsonNode memberNode : node.path("memberIds")) {
                String userId = memberNode.asText();
                if (userMapper.selectById(userId) == null) {
                    continue;
                }
                ChatRoomMember member = new ChatRoomMember();
                member.setRoomId(room.getId());
                member.setUserId(userId);
                member.setRole(roles.getOrDefault(userId, "member"));
                member.setLastReadSeq(0L);
                member.setJoinTime(new Date());
                memberMapper.insert(member);
            }
        }
    }

    private Map<String, Long> importMessages(JsonNode messages) {
        Map<String, Long> maxSeq = new HashMap<>();
        for (JsonNode node : messages) {
            String id = node.path("id").asText();
            String roomId = node.path("roomId").asText();
            if (id.isEmpty() || roomId.isEmpty()) {
                continue;
            }
            ChatMessage message = new ChatMessage();
            message.setId(id);
            message.setRoomId(roomId);
            message.setSenderId(node.path("sender").path("id").asText());
            message.setType(node.path("type").asText("text"));
            message.setContent(node.path("content").asText(""));
            JsonNode code = node.path("code");
            if (!code.isMissingNode() && !code.isNull()) {
                message.setCodeLanguage(code.path("language").asText(""));
                message.setCodeContent(code.path("code").asText(""));
            }
            JsonNode attachment = node.path("attachment");
            if (!attachment.isMissingNode() && !attachment.isNull()) {
                message.setAttachment(attachment.toString());
            }
            String replyToId = node.path("replyToId").asText("");
            if (!replyToId.isEmpty()) {
                message.setReplyToId(replyToId);
            }
            message.setMentions("");
            message.setPinned(false);
            message.setRevoked(node.path("revoked").asBoolean(false));
            message.setCreateTime(parseTime(node.path("createdAt").asText("")));
            messageMapper.insert(message);
            maxSeq.merge(roomId, message.getSeq(), Math::max);

            for (JsonNode reactionNode : node.path("reactions")) {
                String emoji = reactionNode.path("emoji").asText("");
                if (emoji.isEmpty()) {
                    continue;
                }
                for (JsonNode userNode : reactionNode.path("userIds")) {
                    ChatReaction reaction = new ChatReaction();
                    reaction.setMessageId(id);
                    reaction.setUserId(userNode.asText());
                    reaction.setEmoji(emoji);
                    reaction.setCreateTime(new Date());
                    reactionMapper.insert(reaction);
                }
            }
        }
        return maxSeq;
    }

    /** 按种子里的 unread 数字，把站长账号的已读位置往前挪，打开就能看到未读角标 */
    private void adjustUnread(JsonNode rooms, Map<String, Long> maxSeq) {
        for (JsonNode node : rooms) {
            String roomId = node.path("id").asText();
            int unread = node.path("unread").asInt(0);
            Long max = maxSeq.get(roomId);
            if (max == null || unread <= 0) {
                continue;
            }
            ChatRoomMember member = memberMapper.selectOne(
                    new com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<ChatRoomMember>()
                            .eq("room_id", roomId).eq("user_id", "u_vates").last("LIMIT 1"));
            if (member != null) {
                member.setLastReadSeq(Math.max(0, max - unread));
                memberMapper.updateById(member);
            }
        }
    }

    private Date parseTime(String raw) {
        try {
            return Date.from(Instant.parse(raw));
        } catch (Exception error) {
            return new Date();
        }
    }
}
