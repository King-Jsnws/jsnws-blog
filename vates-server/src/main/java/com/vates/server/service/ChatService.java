package com.vates.server.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.vates.server.chat.ChatAvatarUtil;
import com.vates.server.chat.ChatPresence;
import com.vates.server.common.ApiException;
import com.vates.server.common.UserRole;
import com.vates.server.dto.ChatDtos;
import com.vates.server.entity.ChatMessage;
import com.vates.server.entity.ChatPollVote;
import com.vates.server.entity.ChatReaction;
import com.vates.server.entity.ChatRoom;
import com.vates.server.entity.ChatRoomMember;
import com.vates.server.entity.ChatSong;
import com.vates.server.entity.ChatUser;
import com.vates.server.entity.SysUser;
import com.vates.server.mapper.ChatMessageMapper;
import com.vates.server.mapper.ChatPollVoteMapper;
import com.vates.server.mapper.ChatReactionMapper;
import com.vates.server.mapper.ChatRoomMapper;
import com.vates.server.mapper.ChatRoomMemberMapper;
import com.vates.server.mapper.ChatSongMapper;
import com.vates.server.mapper.ChatUserMapper;
import com.vates.server.mapper.SysUserMapper;
import com.vates.server.ws.ChatWebSocketHandler;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 聊天室业务：统一 {code,message,data} 返回、token 登录身份、上传落盘与站长权限都沿用 vates-server 约定。
 */
@Service
public class ChatService {

    private static final Set<String> MESSAGE_TYPES =
            new HashSet<>(Arrays.asList("text", "markdown", "code", "image", "file", "sticker", "poll", "share"));
    private static final Set<String> PRIVILEGED_ROLES = new HashSet<>(Arrays.asList("owner", "admin"));
    private static final long REVOKE_WINDOW_MS = 2 * 60 * 1000L;
    private static final int MAX_PAGE_SIZE = 100;

    private final ChatUserMapper userMapper;
    private final ChatRoomMapper roomMapper;
    private final ChatRoomMemberMapper memberMapper;
    private final ChatMessageMapper messageMapper;
    private final ChatSongMapper songMapper;
    private final ChatReactionMapper reactionMapper;
    private final ChatPollVoteMapper pollVoteMapper;
    private final SysUserMapper sysUserMapper;
    private final ChatAvatarUtil avatarUtil;
    private final ChatPresence presence;
    private final ChatWebSocketHandler ws;
    private final ChatPushService pushService;
    private final ObjectMapper objectMapper;

    @Value("${vates.boss-user-id}")
    private Long bossUserId;

    @Value("${vates.boss-username:vates}")
    private String bossUsername;

    @Value("${vates.upload-base-dir:./resource}")
    private String uploadBaseDir;

    public ChatService(ChatUserMapper userMapper, ChatRoomMapper roomMapper,
                       ChatRoomMemberMapper memberMapper, ChatMessageMapper messageMapper,
                       ChatSongMapper songMapper,
                       ChatReactionMapper reactionMapper, ChatPollVoteMapper pollVoteMapper,
                       SysUserMapper sysUserMapper, ChatAvatarUtil avatarUtil, ChatPresence presence,
                       @Lazy ChatWebSocketHandler ws, ChatPushService pushService,
                       ObjectMapper objectMapper) {
        this.userMapper = userMapper;
        this.roomMapper = roomMapper;
        this.memberMapper = memberMapper;
        this.messageMapper = messageMapper;
        this.songMapper = songMapper;
        this.reactionMapper = reactionMapper;
        this.pollVoteMapper = pollVoteMapper;
        this.sysUserMapper = sysUserMapper;
        this.avatarUtil = avatarUtil;
        this.presence = presence;
        this.ws = ws;
        this.pushService = pushService;
        this.objectMapper = objectMapper;
    }

    /* ---------------- 身份 ---------------- */

    /**
     * 把博客登录用户映射为聊天用户：优先按 sys_user_id 查找；
     * 站长首次进入时接管种子里的 u_vates 资料，保证演示消息与真实身份连续。
     */
    public ChatUser ensureUser(Long sysUserId) {
        if (sysUserId == null) {
            throw new ApiException("登录已失效");
        }
        SysUser sys = sysUserMapper.selectById(sysUserId);
        if (sys == null || Boolean.FALSE.equals(sys.getUserStatus())) {
            throw new ApiException("登录已失效");
        }
        ChatUser user = userMapper.selectOne(new QueryWrapper<ChatUser>().eq("sys_user_id", sysUserId));
        if (user == null && bossUserId != null && bossUserId.equals(sysUserId)) {
            ChatUser seed = userMapper.selectById("u_vates");
            if (seed != null && seed.getSysUserId() == null) {
                seed.setSysUserId(sysUserId);
                seed.setIsVirtual(false);
                userMapper.updateById(seed);
                user = seed;
            }
        }
        if (user == null) {
            user = new ChatUser();
            user.setId("u" + sysUserId);
            user.setSysUserId(sysUserId);
            user.setIsVirtual(false);
            user.setCreateTime(new Date());
            user.setName(displayName(sys));
            user.setAvatar(avatarOf(sys));
            applyRole(user, sys);
            userMapper.insert(user);
        } else {
            user.setName(displayName(sys));
            if (sys.getAvatar() != null && !sys.getAvatar().trim().isEmpty()
                    && !sys.getAvatar().contains("default-avatar")) {
                user.setAvatar(sys.getAvatar().trim());
            }
            if (user.getAvatar() == null || user.getAvatar().isEmpty()) {
                user.setAvatar(avatarOf(sys));
            }
            if (sys.getIntroduction() != null && !sys.getIntroduction().isEmpty()) {
                user.setIntroduction(sys.getIntroduction());
            }
            applyRole(user, sys);
            userMapper.updateById(user);
        }
        joinAllRooms(user.getId());
        return user;
    }

    private void applyRole(ChatUser chatUser, SysUser sys) {
        boolean boss = bossUserId != null && bossUserId.equals(sys.getId())
                && (sys.getUsername() != null && sys.getUsername().equals(bossUsername)
                || Integer.valueOf(1).equals(sys.getUserType()));
        int level = boss ? UserRole.BOSS : UserRole.normalize(sys.getUserType());
        if (boss || level == UserRole.BOSS) {
            chatUser.setRole("owner");
            chatUser.setTitle("站长");
        } else if (level == UserRole.ADMIN) {
            chatUser.setRole("admin");
            chatUser.setTitle("管理员");
        } else if (level == UserRole.AUTHOR) {
            chatUser.setRole("author");
            chatUser.setTitle("作者");
        } else {
            chatUser.setRole("member");
            chatUser.setTitle("成员");
        }
    }

    private String displayName(SysUser sys) {
        String name = sys.getNickname();
        if (name == null || name.trim().isEmpty()) {
            name = sys.getUsername();
        }
        return name == null ? "用户" + sys.getId() : name.trim();
    }

    private String avatarOf(SysUser sys) {
        String avatar = sys.getAvatar();
        if (avatar != null && !avatar.trim().isEmpty() && !avatar.contains("default-avatar")) {
            return avatar.trim();
        }
        return avatarUtil.generate(displayName(sys));
    }

    private void joinAllRooms(String userId) {
        for (ChatRoom room : roomMapper.selectList(new QueryWrapper<ChatRoom>().orderByAsc("sort_order"))) {
            ChatRoomMember member = member(room.getId(), userId);
            if (member == null) {
                ChatRoomMember created = new ChatRoomMember();
                created.setRoomId(room.getId());
                created.setUserId(userId);
                created.setRole("member");
                created.setJoinTime(new Date());
                created.setLastReadSeq(maxSeq(room.getId()));
                memberMapper.insert(created);
            }
        }
    }

    public ChatUser user(String chatUserId) {
        return chatUserId == null ? null : userMapper.selectById(chatUserId);
    }

    /* ---------------- 查询 ---------------- */

    public List<ChatDtos.RoomSummary> rooms(ChatUser user) {
        List<ChatDtos.RoomSummary> list = new ArrayList<>();
        for (ChatRoom room : roomMapper.selectList(new QueryWrapper<ChatRoom>()
                .orderByAsc("sort_order").orderByAsc("create_time"))) {
            list.add(summary(room.getId(), user.getId()));
        }
        return list;
    }

    public ChatDtos.RoomSummary summary(String roomId, String userId) {
        ChatRoom room = roomMapper.selectById(roomId);
        if (room == null) {
            return null;
        }
        ChatDtos.RoomSummary summary = new ChatDtos.RoomSummary();
        summary.id = room.getId();
        summary.name = room.getName();
        summary.icon = room.getIcon();
        summary.theme = splitTheme(room.getTheme());
        summary.topic = room.getTopic();
        summary.memberCount = memberMapper.selectCount(new QueryWrapper<ChatRoomMember>()
                .eq("room_id", roomId)).intValue();
        ChatRoomMember member = member(roomId, userId);
        long lastRead = member == null || member.getLastReadSeq() == null ? 0 : member.getLastReadSeq();
        summary.unread = messageMapper.selectCount(new QueryWrapper<ChatMessage>()
                .eq("room_id", roomId)
                .gt("seq", lastRead)
                .ne("sender_id", userId)
                .eq("revoked", false)
                .isNull("thread_root_id")).intValue();
        summary.pinnedCount = messageMapper.selectCount(new QueryWrapper<ChatMessage>()
                .eq("room_id", roomId).eq("pinned", true).eq("revoked", false)).intValue();
        ChatMessage last = messageMapper.selectOne(new QueryWrapper<ChatMessage>()
                .eq("room_id", roomId).isNull("thread_root_id")
                .orderByDesc("seq").last("LIMIT 1"));
        if (last != null) {
            ChatUser sender = userMapper.selectById(last.getSenderId());
            ChatDtos.LastMessage lastMessage = new ChatDtos.LastMessage();
            lastMessage.id = last.getId();
            lastMessage.senderId = last.getSenderId();
            lastMessage.senderName = sender == null ? "成员" : sender.getName();
            lastMessage.preview = preview(last);
            lastMessage.createdAt = iso(last.getCreateTime());
            summary.lastMessage = lastMessage;
        }
        return summary;
    }

    public List<ChatDtos.MemberView> members(String roomId, ChatUser self) {
        requireRoom(roomId);
        List<ChatDtos.MemberView> list = new ArrayList<>();
        List<ChatRoomMember> rows = memberMapper.selectList(new QueryWrapper<ChatRoomMember>().eq("room_id", roomId));
        for (ChatRoomMember row : rows) {
            ChatUser user = userMapper.selectById(row.getUserId());
            if (user == null) {
                continue;
            }
            ChatDtos.MemberView view = new ChatDtos.MemberView();
            view.id = user.getId();
            view.name = user.getName();
            view.avatar = user.getAvatar();
            view.role = user.getRole();
            view.title = user.getTitle();
            view.online = presence.isOnline(user.getId());
            view.isSelf = user.getId().equals(self.getId());
            view.lastSeen = user.getLastSeen() == null ? null : iso(user.getLastSeen());
            list.add(view);
        }
        list.sort((a, b) -> {
            if (a.online != b.online) {
                return a.online ? -1 : 1;
            }
            int wa = roleWeight(a.role);
            int wb = roleWeight(b.role);
            if (wa != wb) {
                return wa - wb;
            }
            return a.name.compareTo(b.name);
        });
        return list;
    }

    private int roleWeight(String role) {
        if ("owner".equals(role)) return 0;
        if ("admin".equals(role)) return 1;
        if ("author".equals(role)) return 2;
        return 3;
    }

    public ChatDtos.MessagePage messages(String roomId, String before, int limit, ChatUser user) {
        requireRoom(roomId);
        int size = limit <= 0 ? 20 : Math.min(limit, MAX_PAGE_SIZE);
        QueryWrapper<ChatMessage> wrapper = new QueryWrapper<ChatMessage>()
                .eq("room_id", roomId).isNull("thread_root_id");
        if (before != null && !before.isBlank()) {
            wrapper.lt("seq", parseCursor(before));
        }
        wrapper.orderByDesc("seq").last("LIMIT " + (size + 1));
        List<ChatMessage> rows = messageMapper.selectList(wrapper);
        boolean hasMore = rows.size() > size;
        if (hasMore) {
            rows = rows.subList(0, size);
        }
        List<ChatMessage> ordered = new ArrayList<>(rows);
        ordered.sort((a, b) -> a.getSeq().compareTo(b.getSeq()));
        ChatDtos.MessagePage page = new ChatDtos.MessagePage();
        for (ChatMessage message : ordered) {
            page.items.add(toView(message, user.getId()));
        }
        page.hasMore = hasMore;
        page.nextCursor = ordered.isEmpty() ? null : String.valueOf(ordered.get(0).getSeq());
        return page;
    }

    public ChatDtos.ThreadView thread(String roomId, String rootId, ChatUser user) {
        requireRoom(roomId);
        ChatMessage root = messageMapper.selectOne(new QueryWrapper<ChatMessage>()
                .eq("room_id", roomId).eq("id", rootId).last("LIMIT 1"));
        if (root == null) {
            throw new ApiException("消息不存在");
        }
        ChatDtos.ThreadView view = new ChatDtos.ThreadView();
        view.root = toView(root, user.getId());
        List<ChatMessage> replies = messageMapper.selectList(new QueryWrapper<ChatMessage>()
                .eq("room_id", roomId).eq("thread_root_id", root.getId())
                .orderByAsc("seq").last("LIMIT 200"));
        for (ChatMessage reply : replies) {
            view.replies.add(toView(reply, user.getId()));
        }
        return view;
    }

    public ChatDtos.SearchResult search(String roomId, String keyword, ChatUser user) {
        String value = keyword == null ? "" : keyword.trim();
        if (value.isEmpty()) {
            throw new ApiException("请输入搜索关键词");
        }
        QueryWrapper<ChatMessage> wrapper = new QueryWrapper<ChatMessage>()
                .eq("revoked", false)
                .like("content", value)
                .orderByDesc("seq")
                .last("LIMIT 40");
        if (roomId != null && !roomId.isBlank()) {
            requireRoom(roomId);
            wrapper.eq("room_id", roomId);
        } else {
            List<ChatRoomMember> memberships = memberMapper.selectList(
                    new QueryWrapper<ChatRoomMember>().eq("user_id", user.getId()));
            List<String> roomIds = new ArrayList<>();
            for (ChatRoomMember member : memberships) {
                roomIds.add(member.getRoomId());
            }
            if (roomIds.isEmpty()) {
                return new ChatDtos.SearchResult();
            }
            wrapper.in("room_id", roomIds);
        }
        List<ChatMessage> rows = messageMapper.selectList(wrapper);
        ChatDtos.SearchResult result = new ChatDtos.SearchResult();
        for (ChatMessage message : rows) {
            result.items.add(toView(message, user.getId()));
        }
        result.total = rows.size();
        return result;
    }

    public List<ChatDtos.MessageView> pins(String roomId, ChatUser user) {
        requireRoom(roomId);
        List<ChatMessage> rows = messageMapper.selectList(new QueryWrapper<ChatMessage>()
                .eq("room_id", roomId).eq("pinned", true).eq("revoked", false)
                .orderByDesc("pinned_time").orderByDesc("seq").last("LIMIT 50"));
        List<ChatDtos.MessageView> list = new ArrayList<>();
        for (ChatMessage message : rows) {
            list.add(toView(message, user.getId()));
        }
        return list;
    }

    public ChatDtos.MemberCard memberCard(String userId, ChatUser viewer) {
        ChatUser user = userMapper.selectById(userId);
        if (user == null) {
            throw new ApiException("成员不存在");
        }
        ChatDtos.MemberCard card = new ChatDtos.MemberCard();
        card.id = user.getId();
        card.name = user.getName();
        card.avatar = user.getAvatar();
        card.role = user.getRole();
        card.roleLabel = roleLabel(user.getRole());
        card.title = user.getTitle();
        card.introduction = user.getIntroduction();
        card.online = presence.isOnline(user.getId());
        card.lastSeen = user.getLastSeen() == null ? null : iso(user.getLastSeen());
        card.joinedAt = user.getCreateTime() == null ? null : iso(user.getCreateTime());
        card.isSelf = user.getId().equals(viewer.getId());
        card.messageCount = messageMapper.selectCount(new QueryWrapper<ChatMessage>()
                .eq("sender_id", user.getId()).eq("revoked", false));
        List<ChatRoomMember> memberships = memberMapper.selectList(
                new QueryWrapper<ChatRoomMember>().eq("user_id", user.getId()));
        card.roomCount = memberships.size();
        for (ChatRoomMember membership : memberships) {
            ChatRoom chatRoom = roomMapper.selectById(membership.getRoomId());
            if (chatRoom != null && card.roomNames.size() < 6) {
                card.roomNames.add(chatRoom.getName());
            }
        }

        // 名片右侧页签：最近发言（跨房间）与点过的歌
        List<ChatMessage> recent = messageMapper.selectList(new QueryWrapper<ChatMessage>()
                .eq("sender_id", user.getId()).eq("revoked", false)
                .orderByDesc("create_time").last("LIMIT 20"));
        for (ChatMessage message : recent) {
            ChatDtos.RecentItem item = new ChatDtos.RecentItem();
            item.id = message.getId();
            item.roomId = message.getRoomId();
            ChatRoom chatRoom = roomMapper.selectById(message.getRoomId());
            item.roomName = chatRoom == null ? "" : chatRoom.getName();
            item.type = message.getType();
            item.title = messagePreview(message);
            item.subtitle = item.roomName;
            item.time = message.getCreateTime() == null ? null : iso(message.getCreateTime());
            card.recentMessages.add(item);
        }
        List<ChatSong> songs = songMapper.selectList(new QueryWrapper<ChatSong>()
                .eq("requester_id", user.getId()).orderByDesc("create_time").last("LIMIT 20"));
        card.songCount = songMapper.selectCount(new QueryWrapper<ChatSong>().eq("requester_id", user.getId()));
        for (ChatSong song : songs) {
            ChatDtos.RecentItem item = new ChatDtos.RecentItem();
            item.id = song.getId();
            item.roomId = song.getRoomId();
            ChatRoom chatRoom = roomMapper.selectById(song.getRoomId());
            item.roomName = chatRoom == null ? "" : chatRoom.getName();
            item.type = "song";
            item.title = song.getTitle();
            item.subtitle = (song.getArtist() == null || song.getArtist().isBlank() ? "未知歌手" : song.getArtist())
                    + (item.roomName.isBlank() ? "" : " · " + item.roomName);
            item.time = song.getCreateTime() == null ? null : iso(song.getCreateTime());
            card.requestedSongs.add(item);
        }
        if ("owner".equals(user.getRole())) {
            card.badges.add(new ChatDtos.Badge("owner", "站长", "amber"));
        } else if ("admin".equals(user.getRole())) {
            card.badges.add(new ChatDtos.Badge("admin", "管理员", "blue"));
        } else if ("author".equals(user.getRole())) {
            card.badges.add(new ChatDtos.Badge("author", "作者", "green"));
        }
        if (card.online) {
            card.badges.add(new ChatDtos.Badge("online", "实时在线", "green"));
        }
        if (card.messageCount >= 30) {
            card.badges.add(new ChatDtos.Badge("active", "活跃成员", "violet"));
        }
        if (card.roomCount >= 3) {
            card.badges.add(new ChatDtos.Badge("explorer", "全房参与", "sky"));
        }
        return card;
    }

    /* ---------------- 写入 ---------------- */

    public ChatDtos.MessageView send(ChatUser user, ChatDtos.SendRequest request) {
        if (request.roomId == null || request.roomId.isBlank()) {
            throw new ApiException("缺少房间参数");
        }
        ChatRoom room = requireRoom(request.roomId);
        ensureMember(room.getId(), user.getId());

        String type = request.type == null || request.type.isBlank() ? "text" : request.type;
        if (!MESSAGE_TYPES.contains(type)) {
            throw new ApiException("不支持的消息类型：" + type);
        }
        String content = request.content == null ? "" : request.content.trim();
        boolean blank = content.isEmpty() && request.attachment == null && request.poll == null
                && request.share == null;
        if (blank) {
            throw new ApiException("消息内容不能为空");
        }

        ChatMessage message = new ChatMessage();
        message.setId("m_" + UUID.randomUUID().toString().replace("-", ""));
        message.setRoomId(room.getId());
        message.setSenderId(user.getId());
        message.setType(type);
        message.setContent(content);
        message.setRevoked(false);
        message.setPinned(false);
        message.setCreateTime(new Date());
        if ("code".equals(type) && request.code != null) {
            message.setCodeLanguage(request.code.language);
            message.setCodeContent(request.code.code);
        }
        if (request.attachment != null) {
            message.setAttachment(writeJson(request.attachment));
        }
        if ("poll".equals(type)) {
            message.setPoll(buildPoll(request.poll));
            message.setContent(request.poll.question == null ? "" : request.poll.question.trim());
        }
        if ("share".equals(type)) {
            if (request.share == null || request.share.title == null || request.share.title.isBlank()) {
                throw new ApiException("分享内容不能为空");
            }
            message.setShare(writeJson(request.share));
            if (content.isEmpty()) {
                message.setContent(request.share.title.trim());
            }
        }
        if (request.replyToId != null && !request.replyToId.isBlank()) {
            ChatMessage target = messageMapper.selectOne(new QueryWrapper<ChatMessage>()
                    .eq("room_id", room.getId()).eq("id", request.replyToId).last("LIMIT 1"));
            if (target != null) {
                message.setReplyToId(target.getId());
            }
        }
        if (request.threadRootId != null && !request.threadRootId.isBlank()) {
            ChatMessage target = messageMapper.selectOne(new QueryWrapper<ChatMessage>()
                    .eq("room_id", room.getId()).eq("id", request.threadRootId).last("LIMIT 1"));
            if (target != null) {
                String rootId = target.getThreadRootId() == null ? target.getId() : target.getThreadRootId();
                message.setThreadRootId(rootId);
                if (message.getReplyToId() == null) {
                    message.setReplyToId(target.getId());
                }
            }
        }
        message.setMentions(joinMentions(room.getId(), request.mentions));
        messageMapper.insert(message);

        memberMapper.update(null, new com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper<ChatRoomMember>()
                .eq("room_id", room.getId()).eq("user_id", user.getId())
                .set("last_read_seq", message.getSeq()));

        ws.broadcastMessageCreated(room.getId(), message);
        publishRoomUpdated(room.getId());

        // 离线推送：只针对 @、回复与 scope=all 且当前不在线的订阅者，失败不影响发送
        try {
            String replySenderId = null;
            if (message.getReplyToId() != null) {
                ChatMessage replyTarget = messageMapper.selectById(message.getReplyToId());
                if (replyTarget != null) {
                    replySenderId = replyTarget.getSenderId();
                }
            }
            pushService.notifyMessage(room.getId(), user.getId(), user.getName(), room.getName(),
                    message.getId(), preview(message), splitMentions(message.getMentions()), replySenderId);
        } catch (Exception error) {
            // 推送属于旁路能力，异常不阻断消息发送
        }
        return toView(message, user.getId());
    }

    public boolean revoke(ChatUser user, String roomId, String messageId) {
        ChatMessage message = requireMessage(roomId, messageId);
        if (Boolean.TRUE.equals(message.getRevoked())) {
            return true;
        }
        boolean privileged = PRIVILEGED_ROLES.contains(user.getRole());
        boolean self = message.getSenderId().equals(user.getId());
        if (!privileged) {
            if (!self) {
                throw new ApiException("只能撤回自己发送的消息");
            }
            long age = System.currentTimeMillis() - message.getCreateTime().getTime();
            if (age > REVOKE_WINDOW_MS) {
                throw new ApiException("超过 2 分钟的消息不能撤回");
            }
        }
        message.setRevoked(true);
        message.setContent("");
        message.setCodeLanguage(null);
        message.setCodeContent(null);
        message.setAttachment(null);
        message.setPoll(null);
        message.setShare(null);
        message.setMentions("");
        messageMapper.updateById(message);
        reactionMapper.delete(new QueryWrapper<ChatReaction>().eq("message_id", messageId));
        pollVoteMapper.delete(new QueryWrapper<ChatPollVote>().eq("message_id", messageId));

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("roomId", roomId);
        payload.put("messageId", messageId);
        payload.put("operatorName", user.getName());
        ws.broadcastToRoom(roomId, "message.revoked", payload);
        publishRoomUpdated(roomId);
        return true;
    }

    public List<ChatDtos.Reaction> react(ChatUser user, String roomId, String messageId, String emoji) {
        if (emoji == null || emoji.trim().isEmpty()) {
            throw new ApiException("表情不能为空");
        }
        if (emoji.length() > 16) {
            throw new ApiException("表情不合法");
        }
        ChatMessage message = requireMessage(roomId, messageId);
        if (Boolean.TRUE.equals(message.getRevoked())) {
            throw new ApiException("该消息已撤回");
        }
        ChatReaction existing = reactionMapper.selectOne(new QueryWrapper<ChatReaction>()
                .eq("message_id", messageId).eq("user_id", user.getId()).eq("emoji", emoji)
                .last("LIMIT 1"));
        if (existing != null) {
            reactionMapper.deleteById(existing.getId());
        } else {
            ChatReaction reaction = new ChatReaction();
            reaction.setMessageId(messageId);
            reaction.setUserId(user.getId());
            reaction.setEmoji(emoji);
            reaction.setCreateTime(new Date());
            reactionMapper.insert(reaction);
        }
        List<ChatDtos.Reaction> reactions = reactionsOf(messageId);
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("roomId", roomId);
        payload.put("messageId", messageId);
        payload.put("reactions", reactions);
        ws.broadcastToRoom(roomId, "reaction.updated", payload);
        return reactions;
    }

    public boolean pin(ChatUser user, String roomId, String messageId, Boolean pinned) {
        if (!PRIVILEGED_ROLES.contains(user.getRole())) {
            throw new ApiException("只有站长或管理员可以置顶消息");
        }
        ChatMessage message = requireMessage(roomId, messageId);
        boolean value = !Boolean.FALSE.equals(pinned);
        message.setPinned(value);
        message.setPinnedBy(value ? user.getId() : null);
        message.setPinnedTime(value ? new Date() : null);
        messageMapper.updateById(message);

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("roomId", roomId);
        payload.put("messageId", messageId);
        payload.put("pinned", value);
        payload.put("operatorName", user.getName());
        ws.broadcastToRoom(roomId, "message.pinned", payload);
        publishRoomUpdated(roomId);
        return true;
    }

    public ChatDtos.PollView vote(ChatUser user, String roomId, String messageId, Integer optionIndex) {
        ChatMessage message = requireMessage(roomId, messageId);
        if (!"poll".equals(message.getType()) || message.getPoll() == null) {
            throw new ApiException("该消息不是投票");
        }
        JsonNode poll = readTree(message.getPoll());
        int optionCount = poll.path("options").size();
        if (optionIndex == null || optionIndex < 0 || optionIndex >= optionCount) {
            throw new ApiException("投票选项不存在");
        }
        ChatPollVote existing = pollVoteMapper.selectOne(new QueryWrapper<ChatPollVote>()
                .eq("message_id", messageId).eq("user_id", user.getId()).last("LIMIT 1"));
        if (existing != null && existing.getOptionIndex().equals(optionIndex)) {
            pollVoteMapper.deleteById(existing.getId());
        } else if (existing != null) {
            existing.setOptionIndex(optionIndex);
            existing.setCreateTime(new Date());
            pollVoteMapper.updateById(existing);
        } else {
            ChatPollVote vote = new ChatPollVote();
            vote.setMessageId(messageId);
            vote.setUserId(user.getId());
            vote.setOptionIndex(optionIndex);
            vote.setCreateTime(new Date());
            pollVoteMapper.insert(vote);
        }
        ChatDtos.PollView view = pollView(message, user.getId());
        ws.broadcastPollUpdated(roomId, messageId, userId -> pollView(message, userId));
        return view;
    }

    public boolean markRead(ChatUser user, String roomId) {
        requireRoom(roomId);
        ChatRoomMember member = ensureMember(roomId, user.getId());
        member.setLastReadSeq(maxSeq(roomId));
        memberMapper.updateById(member);
        ws.broadcastToUser(user.getId(), "room.updated", summary(roomId, user.getId()));
        return true;
    }

    public void touchOnline(ChatUser user) {
        user.setLastSeen(new Date());
        userMapper.updateById(user);
    }

    public void touchOffline(String chatUserId) {
        ChatUser user = userMapper.selectById(chatUserId);
        if (user == null) {
            return;
        }
        user.setLastSeen(new Date());
        userMapper.updateById(user);
    }

    public ChatDtos.Attachment upload(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new ApiException("上传文件不能为空");
        }
        if (file.getSize() > 20 * 1024 * 1024L) {
            throw new ApiException("附件不能超过 20 MB");
        }
        String original = file.getOriginalFilename() == null ? "file" : file.getOriginalFilename();
        original = Paths.get(original).getFileName().toString();
        String extension = "";
        int dot = original.lastIndexOf('.');
        if (dot >= 0) {
            extension = original.substring(dot).toLowerCase();
        }
        String stored = UUID.randomUUID().toString().replace("-", "") + extension;
        try {
            Path dir = Paths.get(uploadBaseDir, "chat").toAbsolutePath().normalize();
            Files.createDirectories(dir);
            Path target = dir.resolve(stored);
            Files.copy(file.getInputStream(), target);

            ChatDtos.Attachment attachment = new ChatDtos.Attachment();
            // 返回相对路径，由前端按当前 vates-server 地址补全，避免换主机后仍指向 localhost
            attachment.url = "/resource/file/chat/" + stored;
            attachment.name = original;
            attachment.size = file.getSize();
            attachment.mime = file.getContentType() == null ? "application/octet-stream" : file.getContentType();
            if (attachment.mime.startsWith("image/")) {
                BufferedImage image = ImageIO.read(target.toFile());
                if (image != null) {
                    attachment.width = image.getWidth();
                    attachment.height = image.getHeight();
                }
            }
            return attachment;
        } catch (Exception error) {
            throw new ApiException("文件上传失败：" + error.getMessage());
        }
    }

    /* ---------------- 视图组装 ---------------- */

    public ChatDtos.MessageView toView(ChatMessage message, String viewerId) {
        ChatDtos.MessageView view = new ChatDtos.MessageView();
        view.id = message.getId();
        view.roomId = message.getRoomId();
        view.type = message.getType();
        view.content = message.getContent();
        view.revoked = Boolean.TRUE.equals(message.getRevoked());
        view.pinned = Boolean.TRUE.equals(message.getPinned());
        view.createdAt = iso(message.getCreateTime());
        view.threadRootId = message.getThreadRootId();
        ChatUser sender = userMapper.selectById(message.getSenderId());
        view.sender = userView(sender, message.getSenderId());
        if (message.getCodeLanguage() != null || message.getCodeContent() != null) {
            ChatDtos.CodeSnippet code = new ChatDtos.CodeSnippet();
            code.language = message.getCodeLanguage();
            code.code = message.getCodeContent();
            view.code = code;
        }
        if (message.getAttachment() != null && !message.getAttachment().isBlank()) {
            try {
                view.attachment = objectMapper.readValue(message.getAttachment(), ChatDtos.Attachment.class);
            } catch (Exception ignored) {
                // 附件 JSON 异常时按无附件处理
            }
        }
        if (message.getShare() != null && !message.getShare().isBlank()) {
            try {
                view.share = objectMapper.readValue(message.getShare(), ChatDtos.ShareCard.class);
            } catch (Exception ignored) {
                // 分享 JSON 异常时按普通文本处理
            }
        }
        if (message.getReplyToId() != null) {
            ChatMessage target = messageMapper.selectOne(new QueryWrapper<ChatMessage>()
                    .eq("id", message.getReplyToId()).last("LIMIT 1"));
            if (target != null) {
                ChatDtos.ReplyRef ref = new ChatDtos.ReplyRef();
                ref.id = target.getId();
                ChatUser targetSender = userMapper.selectById(target.getSenderId());
                ref.senderName = targetSender == null ? "成员" : targetSender.getName();
                ref.summary = preview(target);
                view.replyTo = ref;
            }
        }
        if (message.getThreadRootId() != null) {
            view.threadCount = messageMapper.selectCount(new QueryWrapper<ChatMessage>()
                    .eq("thread_root_id", message.getId())).intValue();
        } else {
            int count = messageMapper.selectCount(new QueryWrapper<ChatMessage>()
                    .eq("thread_root_id", message.getId())).intValue();
            view.threadCount = count;
        }
        view.reactions = reactionsOf(message.getId());
        view.mentions = splitMentions(message.getMentions());
        if ("poll".equals(message.getType()) && message.getPoll() != null) {
            view.poll = pollView(message, viewerId);
        }
        return view;
    }

    private ChatDtos.UserView userView(ChatUser user, String fallbackId) {
        ChatDtos.UserView view = new ChatDtos.UserView();
        if (user == null) {
            view.id = fallbackId;
            view.name = "已注销成员";
            view.role = "member";
            view.title = "成员";
            view.online = false;
            return view;
        }
        view.id = user.getId();
        view.name = user.getName();
        view.avatar = user.getAvatar();
        view.role = user.getRole();
        view.title = user.getTitle();
        view.online = presence.isOnline(user.getId());
        view.lastSeen = user.getLastSeen() == null ? null : iso(user.getLastSeen());
        return view;
    }

    private List<ChatDtos.Reaction> reactionsOf(String messageId) {
        List<ChatReaction> rows = reactionMapper.selectList(new QueryWrapper<ChatReaction>()
                .eq("message_id", messageId).orderByAsc("id"));
        Map<String, ChatDtos.Reaction> grouped = new LinkedHashMap<>();
        for (ChatReaction row : rows) {
            ChatDtos.Reaction reaction = grouped.computeIfAbsent(row.getEmoji(),
                    key -> new ChatDtos.Reaction(key));
            reaction.userIds.add(row.getUserId());
        }
        return new ArrayList<>(grouped.values());
    }

    public ChatDtos.PollView pollView(ChatMessage message, String viewerId) {
        JsonNode poll = readTree(message.getPoll());
        ChatDtos.PollView view = new ChatDtos.PollView();
        view.question = poll.path("question").asText("");
        view.multiple = poll.path("multiple").asBoolean(false);
        List<ChatPollVote> votes = pollVoteMapper.selectList(
                new QueryWrapper<ChatPollVote>().eq("message_id", message.getId()));
        Map<Integer, Integer> counts = new LinkedHashMap<>();
        for (ChatPollVote vote : votes) {
            counts.merge(vote.getOptionIndex(), 1, Integer::sum);
            if (vote.getUserId().equals(viewerId)) {
                view.voted = true;
            }
        }
        int total = 0;
        for (JsonNode option : poll.path("options")) {
            int index = view.options.size();
            ChatDtos.PollOption item = new ChatDtos.PollOption();
            item.text = option.asText("");
            item.count = counts.getOrDefault(index, 0);
            item.mine = votes.stream().anyMatch(vote -> vote.getOptionIndex() == index
                    && vote.getUserId().equals(viewerId));
            total += item.count;
            view.options.add(item);
        }
        view.total = total;
        return view;
    }

    /* ---------------- 内部工具 ---------------- */

    public void publishRoomUpdated(String roomId) {
        ws.broadcastRoomUpdated(roomId, userId -> summary(roomId, userId));
    }

    private ChatRoom requireRoom(String roomId) {
        ChatRoom room = roomId == null ? null : roomMapper.selectById(roomId);
        if (room == null) {
            throw new ApiException("房间不存在");
        }
        return room;
    }

    private ChatMessage requireMessage(String roomId, String messageId) {
        requireRoom(roomId);
        ChatMessage message = messageId == null ? null : messageMapper.selectOne(
                new QueryWrapper<ChatMessage>().eq("room_id", roomId).eq("id", messageId).last("LIMIT 1"));
        if (message == null) {
            throw new ApiException("消息不存在");
        }
        return message;
    }

    private ChatRoomMember member(String roomId, String userId) {
        return memberMapper.selectOne(new QueryWrapper<ChatRoomMember>()
                .eq("room_id", roomId).eq("user_id", userId).last("LIMIT 1"));
    }

    private ChatRoomMember ensureMember(String roomId, String userId) {
        ChatRoomMember member = member(roomId, userId);
        if (member == null) {
            member = new ChatRoomMember();
            member.setRoomId(roomId);
            member.setUserId(userId);
            member.setRole("member");
            member.setJoinTime(new Date());
            member.setLastReadSeq(0L);
            memberMapper.insert(member);
        }
        return member;
    }

    private long maxSeq(String roomId) {
        ChatMessage last = messageMapper.selectOne(new QueryWrapper<ChatMessage>()
                .eq("room_id", roomId).orderByDesc("seq").last("LIMIT 1"));
        return last == null ? 0L : last.getSeq();
    }

    private long parseCursor(String raw) {
        try {
            return Long.parseLong(raw.trim());
        } catch (Exception error) {
            throw new ApiException("分页游标格式不正确");
        }
    }

    private List<String> splitTheme(String theme) {
        List<String> list = new ArrayList<>();
        if (theme == null || theme.isBlank()) {
            list.add("#6366f1");
            list.add("#8b5cf6");
            return list;
        }
        for (String part : theme.split(",")) {
            if (!part.trim().isEmpty()) {
                list.add(part.trim());
            }
        }
        return list;
    }

    private String joinMentions(String roomId, List<String> mentions) {
        if (mentions == null || mentions.isEmpty()) {
            return "";
        }
        Set<String> allowed = new HashSet<>();
        for (ChatRoomMember member : memberMapper.selectList(
                new QueryWrapper<ChatRoomMember>().eq("room_id", roomId))) {
            allowed.add(member.getUserId());
        }
        List<String> result = new ArrayList<>();
        for (String id : mentions) {
            if (id != null && allowed.contains(id) && !result.contains(id)) {
                result.add(id);
            }
        }
        return String.join(",", result);
    }

    private List<String> splitMentions(String mentions) {
        List<String> list = new ArrayList<>();
        if (mentions == null || mentions.isBlank()) {
            return list;
        }
        for (String part : mentions.split(",")) {
            if (!part.trim().isEmpty()) {
                list.add(part.trim());
            }
        }
        return list;
    }

    private String buildPoll(ChatDtos.PollInput input) {
        if (input == null || input.question == null || input.question.trim().isEmpty()) {
            throw new ApiException("请填写投票问题");
        }
        List<String> options = new ArrayList<>();
        if (input.options != null) {
            for (String option : input.options) {
                if (option != null && !option.trim().isEmpty()) {
                    options.add(option.trim());
                }
            }
        }
        if (options.size() < 2) {
            throw new ApiException("投票至少需要两个选项");
        }
        if (options.size() > 10) {
            throw new ApiException("投票最多支持十个选项");
        }
        ObjectNode node = objectMapper.createObjectNode();
        node.put("question", input.question.trim());
        node.put("multiple", Boolean.TRUE.equals(input.multiple));
        node.putArray("options").addAll(options.stream().map(objectMapper.getNodeFactory()::textNode)
                .collect(java.util.stream.Collectors.toList()));
        return node.toString();
    }

    private String writeJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception error) {
            throw new ApiException("附件参数不合法");
        }
    }

    private JsonNode readTree(String raw) {
        try {
            return objectMapper.readTree(raw == null ? "{}" : raw);
        } catch (Exception error) {
            return objectMapper.createObjectNode();
        }
    }

    private String iso(Date date) {
        return date == null ? null : Instant.ofEpochMilli(date.getTime()).toString();
    }

    /** 名片里展示的消息摘要：富媒体按类型给出可读前缀 */
    private String messagePreview(ChatMessage message) {
        String type = message.getType() == null ? "text" : message.getType();
        String content = message.getContent() == null ? "" : message.getContent().trim();
        switch (type) {
            case "image":
                return "[图片] " + (content.isEmpty() ? "图片消息" : content);
            case "file":
                return "[文件] " + (content.isEmpty() ? "文件消息" : content);
            case "code":
                return "[代码] " + (message.getCodeLanguage() == null ? "" : message.getCodeLanguage());
            case "share":
                return "[分享] " + (content.isEmpty() ? "站内内容" : content);
            case "poll":
                return "[投票] " + (content.isEmpty() ? "投票" : content);
            case "sticker":
                return "[表情] " + (content.isEmpty() ? "贴纸" : content);
            default:
                return content.length() > 80 ? content.substring(0, 80) + "…" : content;
        }
    }

    private String roleLabel(String role) {
        if ("owner".equals(role)) return "站长";
        if ("admin".equals(role)) return "管理员";
        if ("author".equals(role)) return "作者";
        return "成员";
    }

    public static String preview(ChatMessage message) {
        if (message == null) {
            return "";
        }
        if (Boolean.TRUE.equals(message.getRevoked())) {
            return "消息已撤回";
        }
        String type = message.getType();
        if ("image".equals(type)) {
            return "[图片]";
        }
        if ("file".equals(type)) {
            String name = "";
            try {
                JsonNode node = new ObjectMapper().readTree(message.getAttachment());
                name = node.path("name").asText("");
            } catch (Exception ignored) {
                // 附件解析失败时只显示类型
            }
            return "[文件] " + name;
        }
        if ("sticker".equals(type)) {
            return "[贴纸] " + (message.getContent() == null ? "" : message.getContent());
        }
        if ("poll".equals(type)) {
            try {
                JsonNode poll = new ObjectMapper().readTree(message.getPoll());
                return "[投票] " + poll.path("question").asText("");
            } catch (Exception ignored) {
                return "[投票]";
            }
        }
        if ("share".equals(type)) {
            try {
                JsonNode share = new ObjectMapper().readTree(message.getShare());
                String kind = share.path("kind").asText("article");
                String label = "note".equals(kind) ? "说说" : "link".equals(kind) ? "友链" : "文章";
                return "[分享·" + label + "] " + share.path("title").asText("");
            } catch (Exception ignored) {
                return "[分享]";
            }
        }
        if ("code".equals(type)) {
            String content = message.getContent() == null ? "" : message.getContent();
            return "[代码] " + (content.length() > 24 ? content.substring(0, 24) : content);
        }
        String text = (message.getContent() == null ? "" : message.getContent())
                .replaceAll("[#>*`_\\[\\]()!-]", "").replaceAll("\\s+", " ");
        return text.length() > 42 ? text.substring(0, 42) + "…" : text;
    }
}
