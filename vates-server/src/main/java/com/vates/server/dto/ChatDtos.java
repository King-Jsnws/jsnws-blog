package com.vates.server.dto;

import java.util.ArrayList;
import java.util.List;

/**
 * 聊天室接口契约（与前端 vates-chat/src/api 对齐）。
 * 所有字段名直接序列化给前端，修改时需同步前端适配层。
 */
public final class ChatDtos {

    private ChatDtos() {
    }

    /* ---------------- 视图 ---------------- */

    public static class UserView {
        public String id;
        public String name;
        public String avatar;
        public String role;
        public String title;
        public Boolean online;
        public String lastSeen;
    }

    public static class LastMessage {
        public String id;
        public String senderName;
        public String senderId;
        public String preview;
        public String createdAt;
    }

    public static class RoomSummary {
        public String id;
        public String name;
        public String icon;
        public List<String> theme = new ArrayList<>();
        public String topic;
        public int unread;
        public int memberCount;
        public int pinnedCount;
        public LastMessage lastMessage;
    }

    public static class MemberView {
        public String id;
        public String name;
        public String avatar;
        public String role;
        public String title;
        public boolean online;
        public boolean isSelf;
        public String lastSeen;
    }

    public static class Badge {
        public String key;
        public String label;
        public String color;

        public Badge() {
        }

        public Badge(String key, String label, String color) {
            this.key = key;
            this.label = label;
            this.color = color;
        }
    }

    public static class MemberCard {
        public String id;
        public String name;
        public String avatar;
        public String role;
        public String roleLabel;
        public String title;
        public String introduction;
        public boolean online;
        public String lastSeen;
        public String joinedAt;
        public long messageCount;
        public long songCount;
        public int roomCount;
        public List<String> roomNames = new ArrayList<>();
        public List<Badge> badges = new ArrayList<>();
        public List<RecentItem> recentMessages = new ArrayList<>();
        public List<RecentItem> requestedSongs = new ArrayList<>();
        public boolean isSelf;
    }

    /** 成员名片右侧页签的条目：最近发言 / 点过的歌 */
    public static class RecentItem {
        public String id;
        public String roomId;
        public String roomName;
        public String title;
        public String subtitle;
        public String type;
        public String time;
    }

    public static class Attachment {
        public String url;
        public String name;
        public long size;
        public String mime;
        public Integer width;
        public Integer height;
    }

    public static class CodeSnippet {
        public String language;
        public String code;
    }

    public static class Reaction {
        public String emoji;
        public List<String> userIds = new ArrayList<>();

        public Reaction() {
        }

        public Reaction(String emoji) {
            this.emoji = emoji;
        }
    }

    public static class ReplyRef {
        public String id;
        public String senderName;
        public String summary;
    }

    public static class PollOption {
        public String text;
        public int count;
        public boolean mine;
    }

    public static class PollView {
        public String question;
        public boolean multiple;
        public int total;
        public boolean voted;
        public List<PollOption> options = new ArrayList<>();
    }

    public static class PollInput {
        public String question;
        public List<String> options = new ArrayList<>();
        public Boolean multiple;
    }

    public static class ShareCard {
        public String kind;
        public String title;
        public String summary;
        public String cover;
        public String url;
        public String meta;
        public String author;
        public Long refId;
    }

    public static class MessageView {
        public String id;
        public String roomId;
        public String type;
        public String content;
        public CodeSnippet code;
        public Attachment attachment;
        public ShareCard share;
        public UserView sender;
        public ReplyRef replyTo;
        public String threadRootId;
        public int threadCount;
        public List<String> mentions = new ArrayList<>();
        public List<Reaction> reactions = new ArrayList<>();
        public PollView poll;
        public boolean pinned;
        public boolean revoked;
        public String createdAt;
    }

    public static class MessagePage {
        public List<MessageView> items = new ArrayList<>();
        public boolean hasMore;
        public String nextCursor;
    }

    public static class ThreadView {
        public MessageView root;
        public List<MessageView> replies = new ArrayList<>();
    }

    public static class SearchResult {
        public List<MessageView> items = new ArrayList<>();
        public int total;
    }

    /* ---------------- 请求体 ---------------- */

    public static class SendRequest {
        public String roomId;
        public String type;
        public String content;
        public CodeSnippet code;
        public Attachment attachment;
        public ShareCard share;
        public String replyToId;
        public String threadRootId;
        public List<String> mentions;
        public PollInput poll;
    }

    public static class RevokeRequest {
        public String roomId;
        public String messageId;
    }

    public static class ReactionRequest {
        public String roomId;
        public String messageId;
        public String emoji;
    }

    public static class ReadRequest {
        public String roomId;
    }

    public static class PinRequest {
        public String roomId;
        public String messageId;
        public Boolean pinned;
    }

    public static class VoteRequest {
        public String roomId;
        public String messageId;
        public Integer optionIndex;
    }
}
