package com.vates.server.dto;

import java.util.ArrayList;
import java.util.List;

/**
 * 点歌台、房间统计、分享卡片、个人偏好与 Web Push 的接口契约。
 * 字段直接序列化给前端，修改时同步 vates-chat/src/api。
 */
public final class ChatExtraDtos {

    private ChatExtraDtos() {
    }

    /* ---------------- 点歌台 ---------------- */

    public static class Track {
        public String id;
        public String title;
        public String artist;
        public String cover;
        public String url;
        public long durationMs;
        public String lyrics;
    }

    /** 房间命名歌单 */
    public static class PlaylistView {
        public String id;
        public String roomId;
        public String name;
        public String createdBy;
        public String createdAt;
        public boolean editable;
        public int songCount;
        public List<PlaylistTrack> songs = new ArrayList<>();
    }

    public static class PlaylistTrack {
        public String musicId;
        public String title;
        public String artist;
        public long durationMs;
    }

    public static class PlaylistRequest {
        public String roomId;
        public String playlistId;
        public String name;
        public String musicId;
    }

    public static class Requester {
        public String id;
        public String name;
        public String avatar;    }

    public static class SongView {
        public String id;
        public String musicId;
        public String title;
        public String artist;
        public String cover;
        public String url;
        public long durationMs;
        public String status;
        public Requester requester;
        public String createdAt;
        public String playedAt;
    }

    public static class PlaybackState {
        public SongView song;
        public boolean playing;
        public long positionMs;
        /** 服务端写入状态的时间戳（毫秒），客户端据此补偿播放进度 */
        public long updatedAt;
        public long serverTime;
        public String mode;
        public String updatedBy;
    }

    public static class PlayerView {
        public String roomId;
        public List<Track> library = new ArrayList<>();
        public PlaybackState state = new PlaybackState();
        public List<SongView> queue = new ArrayList<>();
        public List<SongView> history = new ArrayList<>();
    }

    public static class RequestSongRequest {
        public String roomId;
        public String musicId;
    }

    public static class PlayerControlRequest {
        public String roomId;
        /** play/pause/seek/next/prev/remove/clear/mode/ended */
        public String action;
        public Long positionMs;
        public String songId;
        public String mode;
    }

    /* ---------------- 房间信息与统计 ---------------- */

    public static class StatPoint {
        public String label;
        public int value;
    }

    public static class TopMember {
        public String id;
        public String name;
        public String avatar;
        public int count;
    }

    public static class RoomInfo {
        public String id;
        public String name;
        public String icon;
        public List<String> theme = new ArrayList<>();
        public String topic;
        public String createdAt;
        public int memberCount;
        public int onlineCount;
        public long messageCount;
        public long todayCount;
        public long weekCount;
        public long threadCount;
        public long pinnedCount;
        public long mediaCount;
        public long songCount;
        public List<TopMember> topMembers = new ArrayList<>();
        public List<StatPoint> hourly = new ArrayList<>();
        public List<StatPoint> daily = new ArrayList<>();
    }

    /* ---------------- 分享卡片（博客文章 / 说说 / 友链） ---------------- */

    public static class ShareItem {
        public String kind;
        public String refId;
        public String title;
        public String summary;
        public String cover;
        public String url;
        public String meta;
        public String author;
        public String createdAt;
    }

    public static class ShareFeed {
        public List<ShareItem> items = new ArrayList<>();
        public int total;
    }

    /* ---------------- 个人偏好 ---------------- */

    public static class PreferenceView {
        public String accent;
        public String wallpaper;
        public String wallpaperImage;
        public String updatedAt;
    }

    /* ---------------- Web Push ---------------- */

    public static class PushKeys {
        public String publicKey;
        public boolean configured;
    }

    public static class PushSubscribeRequest {
        public String endpoint;
        public String p256dh;
        public String auth;
        public String scope;
    }

    public static class PushStatus {
        public boolean supported;
        public boolean subscribed;
        public String scope;
        public int devices;
        public String message;
    }

    public static class PushTestResult {
        public int devices;
        public int delivered;
        public int failed;
        public String message;
    }

    public static class PushCryptoCheck {
        public boolean encryption;
        public boolean decryption;
        public String publicKey;
        public String message;
    }
}
