package com.vates.server.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.vates.server.chat.ChatPresence;
import com.vates.server.common.ApiException;
import com.vates.server.dto.ChatExtraDtos;
import com.vates.server.entity.ChatMessage;
import com.vates.server.entity.ChatRoom;
import com.vates.server.entity.ChatRoomMember;
import com.vates.server.entity.ChatSong;
import com.vates.server.entity.ChatUser;
import com.vates.server.mapper.ChatMessageMapper;
import com.vates.server.mapper.ChatRoomMapper;
import com.vates.server.mapper.ChatRoomMemberMapper;
import com.vates.server.mapper.ChatSongMapper;
import com.vates.server.mapper.ChatUserMapper;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 房间信息与数据统计：成员/在线、消息总量、今日与近 7 天、话题/置顶/媒体/点歌数，
 * 活跃榜与最近 24 小时、近 7 天分布。
 */
@Service
public class ChatRoomInfoService {

    private static final DateTimeFormatter HOUR_LABEL = DateTimeFormatter.ofPattern("HH:00");
    private static final DateTimeFormatter DAY_LABEL = DateTimeFormatter.ofPattern("MM-dd");

    private final ChatRoomMapper roomMapper;
    private final ChatRoomMemberMapper memberMapper;
    private final ChatMessageMapper messageMapper;
    private final ChatSongMapper songMapper;
    private final ChatUserMapper userMapper;
    private final ChatPresence presence;

    public ChatRoomInfoService(ChatRoomMapper roomMapper, ChatRoomMemberMapper memberMapper,
                               ChatMessageMapper messageMapper, ChatSongMapper songMapper,
                               ChatUserMapper userMapper, ChatPresence presence) {
        this.roomMapper = roomMapper;
        this.memberMapper = memberMapper;
        this.messageMapper = messageMapper;
        this.songMapper = songMapper;
        this.userMapper = userMapper;
        this.presence = presence;
    }

    public ChatExtraDtos.RoomInfo info(String roomId) {
        ChatRoom room = roomId == null ? null : roomMapper.selectById(roomId);
        if (room == null) {
            throw new ApiException("房间不存在");
        }
        ZoneId zone = ZoneId.systemDefault();
        Date now = new Date();
        Date todayStart = Date.from(LocalDate.now(zone).atStartOfDay(zone).toInstant());
        Date weekStart = new Date(now.getTime() - 7L * 24 * 3600 * 1000);
        Date dayStart = new Date(now.getTime() - 24L * 3600 * 1000);

        ChatExtraDtos.RoomInfo info = new ChatExtraDtos.RoomInfo();
        info.id = room.getId();
        info.name = room.getName();
        info.icon = room.getIcon();
        info.topic = room.getTopic();
        info.createdAt = room.getCreateTime() == null ? null : Instant.ofEpochMilli(room.getCreateTime().getTime()).toString();
        for (String color : (room.getTheme() == null ? "" : room.getTheme()).split(",")) {
            if (!color.trim().isEmpty()) {
                info.theme.add(color.trim());
            }
        }
        if (info.theme.isEmpty()) {
            info.theme.add("#6366f1");
            info.theme.add("#8b5cf6");
        }

        List<ChatRoomMember> memberships = memberMapper.selectList(
                new QueryWrapper<ChatRoomMember>().eq("room_id", roomId));
        info.memberCount = memberships.size();
        for (ChatRoomMember membership : memberships) {
            if (presence.isOnline(membership.getUserId())) {
                info.onlineCount += 1;
            }
        }

        info.messageCount = count(roomId, null, "revoked", false);
        info.todayCount = count(roomId, todayStart, "revoked", false);
        info.weekCount = count(roomId, weekStart, "revoked", false);
        info.threadCount = messageMapper.selectCount(new QueryWrapper<ChatMessage>()
                .eq("room_id", roomId).isNotNull("thread_root_id").eq("revoked", false));
        info.pinnedCount = messageMapper.selectCount(new QueryWrapper<ChatMessage>()
                .eq("room_id", roomId).eq("pinned", true).eq("revoked", false));
        info.mediaCount = messageMapper.selectCount(new QueryWrapper<ChatMessage>()
                .eq("room_id", roomId).eq("revoked", false).in("type", "image", "file"));
        info.songCount = songMapper.selectCount(new QueryWrapper<ChatSong>().eq("room_id", roomId));

        info.topMembers = topMembers(roomId);
        info.hourly = hourly(roomId, dayStart, zone);
        info.daily = daily(roomId, weekStart, zone);
        return info;
    }

    private long count(String roomId, Date since, String column, Object value) {
        QueryWrapper<ChatMessage> wrapper = new QueryWrapper<ChatMessage>().eq("room_id", roomId);
        if (since != null) {
            wrapper.ge("create_time", since);
        }
        if (column != null) {
            wrapper.eq(column, value);
        }
        return messageMapper.selectCount(wrapper);
    }

    private List<ChatExtraDtos.TopMember> topMembers(String roomId) {
        List<ChatExtraDtos.TopMember> list = new ArrayList<>();
        QueryWrapper<ChatMessage> wrapper = new QueryWrapper<ChatMessage>()
                .select("sender_id AS senderId", "COUNT(*) AS total")
                .eq("room_id", roomId).eq("revoked", false)
                .groupBy("sender_id").orderByDesc("total").last("LIMIT 5");
        for (Map<String, Object> row : messageMapper.selectMaps(wrapper)) {
            Object idValue = row.get("senderId") == null ? row.get("sender_id") : row.get("senderId");
            if (idValue == null) {
                continue;
            }
            ChatUser user = userMapper.selectById(String.valueOf(idValue));
            if (user == null) {
                continue;
            }
            ChatExtraDtos.TopMember item = new ChatExtraDtos.TopMember();
            item.id = user.getId();
            item.name = user.getName();
            item.avatar = user.getAvatar();
            Object total = row.get("total") == null ? row.get("TOTAL") : row.get("total");
            item.count = total instanceof Number ? ((Number) total).intValue() : 0;
            list.add(item);
        }
        return list;
    }

    /** 最近 24 小时按小时聚合，右端为当前小时 */
    private List<ChatExtraDtos.StatPoint> hourly(String roomId, Date since, ZoneId zone) {
        List<ChatMessage> rows = messageMapper.selectList(new QueryWrapper<ChatMessage>()
                .select("create_time").eq("room_id", roomId).eq("revoked", false)
                .ge("create_time", since).orderByAsc("create_time").last("LIMIT 3000"));
        Map<String, Integer> counts = new LinkedHashMap<>();
        List<String> labels = new ArrayList<>();
        for (int offset = 23; offset >= 0; offset--) {
            java.time.LocalDateTime time = java.time.LocalDateTime.now(zone).minusHours(offset);
            String label = time.format(HOUR_LABEL);
            labels.add(label);
            counts.put(label, 0);
        }
        for (ChatMessage row : rows) {
            if (row.getCreateTime() == null) {
                continue;
            }
            String label = row.getCreateTime().toInstant().atZone(zone).format(HOUR_LABEL);
            if (counts.containsKey(label)) {
                counts.merge(label, 1, Integer::sum);
            }
        }
        List<ChatExtraDtos.StatPoint> points = new ArrayList<>();
        for (String label : labels) {
            ChatExtraDtos.StatPoint point = new ChatExtraDtos.StatPoint();
            point.label = label;
            point.value = counts.getOrDefault(label, 0);
            points.add(point);
        }
        return points;
    }

    /** 近 7 天按天聚合 */
    private List<ChatExtraDtos.StatPoint> daily(String roomId, Date since, ZoneId zone) {
        List<ChatMessage> rows = messageMapper.selectList(new QueryWrapper<ChatMessage>()
                .select("create_time").eq("room_id", roomId).eq("revoked", false)
                .ge("create_time", since).orderByAsc("create_time").last("LIMIT 5000"));
        Map<String, Integer> counts = new LinkedHashMap<>();
        List<String> labels = new ArrayList<>();
        for (int offset = 6; offset >= 0; offset--) {
            String label = LocalDate.now(zone).minusDays(offset).format(DAY_LABEL);
            labels.add(label);
            counts.put(label, 0);
        }
        for (ChatMessage row : rows) {
            if (row.getCreateTime() == null) {
                continue;
            }
            String label = row.getCreateTime().toInstant().atZone(zone).toLocalDate().format(DAY_LABEL);
            if (counts.containsKey(label)) {
                counts.merge(label, 1, Integer::sum);
            }
        }
        List<ChatExtraDtos.StatPoint> points = new ArrayList<>();
        for (String label : labels) {
            ChatExtraDtos.StatPoint point = new ChatExtraDtos.StatPoint();
            point.label = label;
            point.value = counts.getOrDefault(label, 0);
            points.add(point);
        }
        return points;
    }
}
