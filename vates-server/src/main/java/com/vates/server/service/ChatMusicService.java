package com.vates.server.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.vates.server.common.ApiException;
import com.vates.server.dto.ChatExtraDtos;
import com.vates.server.entity.ChatMusic;
import com.vates.server.entity.ChatPlayback;
import com.vates.server.entity.ChatRoom;
import com.vates.server.entity.ChatSong;
import com.vates.server.entity.ChatUser;
import com.vates.server.mapper.ChatMusicMapper;
import com.vates.server.mapper.ChatPlaybackMapper;
import com.vates.server.mapper.ChatRoomMapper;
import com.vates.server.mapper.ChatSongMapper;
import com.vates.server.mapper.ChatUserMapper;
import com.vates.server.ws.ChatWebSocketHandler;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Random;
import java.util.UUID;

/**
 * 点歌台：房间共享歌单 + 服务端播放状态。
 * 客户端按 positionMs + (now - updatedAt) 推算进度，控制操作统一走服务端后广播，实现多端同步。
 */
@Service
public class ChatMusicService {

    private static final int HISTORY_LIMIT = 20;
    private static final String MODE_LIST = "list";
    private static final String MODE_SINGLE = "single";
    private static final String MODE_SHUFFLE = "shuffle";
    private static final Random RANDOM = new Random();

    private final ChatMusicMapper musicMapper;
    private final ChatSongMapper songMapper;
    private final ChatPlaybackMapper playbackMapper;
    private final ChatRoomMapper roomMapper;
    private final ChatUserMapper userMapper;
    private final ChatWebSocketHandler ws;

    public ChatMusicService(ChatMusicMapper musicMapper, ChatSongMapper songMapper,
                            ChatPlaybackMapper playbackMapper, ChatRoomMapper roomMapper,
                            ChatUserMapper userMapper, ChatWebSocketHandler ws) {
        this.musicMapper = musicMapper;
        this.songMapper = songMapper;
        this.playbackMapper = playbackMapper;
        this.roomMapper = roomMapper;
        this.userMapper = userMapper;
        this.ws = ws;
    }

    public ChatExtraDtos.PlayerView view(String roomId) {
        requireRoom(roomId);
        ChatExtraDtos.PlayerView view = new ChatExtraDtos.PlayerView();
        view.roomId = roomId;
        for (ChatMusic music : musicMapper.selectList(new QueryWrapper<ChatMusic>()
                .orderByAsc("sort_order").orderByAsc("create_time"))) {
            ChatExtraDtos.Track track = new ChatExtraDtos.Track();
            track.id = music.getId();
            track.title = music.getTitle();
            track.artist = music.getArtist();
            track.cover = music.getCover();
            track.url = music.getUrl();
            track.durationMs = music.getDurationMs() == null ? 0L : music.getDurationMs();
            track.lyrics = music.getLyrics();
            view.library.add(track);
        }
        ChatPlayback playback = playback(roomId);
        view.state = state(playback);
        for (ChatSong song : queue(roomId)) {
            view.queue.add(songView(song));
        }
        for (ChatSong song : history(roomId)) {
            view.history.add(songView(song));
        }
        return view;
    }

    public ChatExtraDtos.PlayerView request(ChatUser user, ChatExtraDtos.RequestSongRequest request) {
        if (request == null || request.roomId == null || request.roomId.isBlank()) {
            throw new ApiException("缺少房间参数");
        }
        requireRoom(request.roomId);
        ChatMusic music = request.musicId == null ? null : musicMapper.selectById(request.musicId);
        if (music == null) {
            throw new ApiException("歌曲不存在");
        }
        synchronized (lock(request.roomId)) {
            ChatPlayback playback = playback(request.roomId);
            ChatSong song = new ChatSong();
            song.setId("s_" + UUID.randomUUID().toString().replace("-", ""));
            song.setRoomId(request.roomId);
            song.setMusicId(music.getId());
            song.setTitle(music.getTitle());
            song.setArtist(music.getArtist());
            song.setCover(music.getCover());
            song.setUrl(music.getUrl());
            song.setDurationMs(music.getDurationMs() == null ? 0L : music.getDurationMs());
            song.setRequesterId(user.getId());
            song.setCreateTime(new Date());
            song.setStatus("queue");
            song.setSortOrder(System.currentTimeMillis());

            ChatSong current = currentSong(playback);
            if (current == null) {
                song.setStatus("playing");
                songMapper.insert(song);
                start(playback, song, 0L, request.roomId, user.getId());
            } else {
                songMapper.insert(song);
                playback.setUpdatedAt(new Date());
                playbackMapper.updateById(playback);
            }
        }
        publish(request.roomId);
        return view(request.roomId);
    }

    public ChatExtraDtos.PlayerView control(ChatUser user, ChatExtraDtos.PlayerControlRequest request) {
        if (request == null || request.roomId == null || request.roomId.isBlank()) {
            throw new ApiException("缺少房间参数");
        }
        requireRoom(request.roomId);
        String action = request.action == null ? "" : request.action;
        synchronized (lock(request.roomId)) {
            ChatPlayback playback = playback(request.roomId);
            ChatSong current = currentSong(playback);
            long now = System.currentTimeMillis();
            long effective = effectivePosition(playback, now);

            switch (action) {
                case "play":
                    if (current != null) {
                        playback.setPositionMs(clamp(positionOr(request, effective), current));
                        playback.setPlaying(true);
                        touch(playback, request.roomId, user.getId());
                    }
                    break;
                case "pause":
                    if (current != null) {
                        playback.setPositionMs(clamp(positionOr(request, effective), current));
                        playback.setPlaying(false);
                        touch(playback, request.roomId, user.getId());
                    }
                    break;
                case "seek":
                    if (current != null) {
                        playback.setPositionMs(clamp(positionOr(request, effective), current));
                        touch(playback, request.roomId, user.getId());
                    }
                    break;
                case "mode":
                    if (MODE_LIST.equals(request.mode) || MODE_SINGLE.equals(request.mode)
                            || MODE_SHUFFLE.equals(request.mode)) {
                        playback.setMode(request.mode);
                        touch(playback, request.roomId, user.getId());
                    }
                    break;
                case "next":
                    advance(playback, request.roomId, user.getId(), false);
                    break;
                case "ended":
                    if (request.songId != null && current != null && !request.songId.equals(current.getId())) {
                        return view(request.roomId);
                    }
                    if (MODE_SINGLE.equals(playback.getMode()) && current != null) {
                        playback.setPositionMs(0L);
                        playback.setPlaying(true);
                        touch(playback, request.roomId, user.getId());
                    } else {
                        advance(playback, request.roomId, user.getId(), true);
                    }
                    break;
                case "prev":
                    previous(playback, request.roomId, user.getId());
                    break;
                case "remove":
                    removeQueued(request.roomId, request.songId, playback);
                    break;
                case "clear":
                    songMapper.delete(new QueryWrapper<ChatSong>()
                            .eq("room_id", request.roomId).eq("status", "queue"));
                    playback.setUpdatedAt(new Date());
                    playbackMapper.updateById(playback);
                    break;
                default:
                    throw new ApiException("不支持的操作：" + action);
            }
        }
        publish(request.roomId);
        return view(request.roomId);
    }

    public ChatExtraDtos.PlaybackState stateOf(String roomId) {
        return state(playback(roomId));
    }

    /** 房间被删除时清理歌单与播放状态 */
    public void clearRoom(String roomId) {
        songMapper.delete(new QueryWrapper<ChatSong>().eq("room_id", roomId));
        playbackMapper.deleteById(roomId);
    }

    /* ---------------- 内部 ---------------- */

    private void previous(ChatPlayback playback, String roomId, String userId) {
        ChatSong current = currentSong(playback);
        ChatSong last = songMapper.selectOne(new QueryWrapper<ChatSong>()
                .eq("room_id", roomId).eq("status", "played")
                .orderByDesc("played_time").last("LIMIT 1"));
        if (last == null) {
            throw new ApiException("还没有上一首");
        }
        if (current != null) {
            Long firstSort = nextSort(roomId);
            current.setStatus("queue");
            current.setSortOrder(firstSort - 1);
            current.setPlayedTime(null);
            songMapper.updateById(current);
        }
        last.setStatus("playing");
        last.setPlayedTime(null);
        last.setSortOrder(System.currentTimeMillis());
        songMapper.updateById(last);
        start(playback, last, 0L, roomId, userId);
    }

    private void advance(ChatPlayback playback, String roomId, String userId, boolean auto) {
        ChatSong current = currentSong(playback);
        if (current != null) {
            current.setStatus("played");
            current.setPlayedTime(new Date());
            songMapper.updateById(current);
        }
        ChatSong next = pickNext(roomId, MODE_SHUFFLE.equals(playback.getMode()));
        if (next == null) {
            playback.setSongId(null);
            playback.setPlaying(false);
            playback.setPositionMs(0L);
            touch(playback, roomId, userId);
            return;
        }
        next.setStatus("playing");
        next.setPlayedTime(null);
        songMapper.updateById(next);
        start(playback, next, 0L, roomId, userId);
        if (auto && current != null) {
            ws.broadcastToRoom(roomId, "player.track.finished", java.util.Map.of(
                    "roomId", roomId, "songId", current.getId(), "title", current.getTitle()));
        }
    }

    private ChatSong pickNext(String roomId, boolean shuffle) {
        List<ChatSong> queue = queue(roomId);
        if (queue.isEmpty()) {
            return null;
        }
        return shuffle ? queue.get(RANDOM.nextInt(queue.size())) : queue.get(0);
    }

    private void removeQueued(String roomId, String songId, ChatPlayback playback) {
        if (songId == null || songId.isBlank()) {
            throw new ApiException("缺少歌曲参数");
        }
        ChatSong song = songMapper.selectOne(new QueryWrapper<ChatSong>()
                .eq("room_id", roomId).eq("id", songId).last("LIMIT 1"));
        if (song == null) {
            throw new ApiException("歌曲不存在");
        }
        if ("playing".equals(song.getStatus())) {
            advance(playback, roomId, playback.getUpdatedBy(), false);
            return;
        }
        songMapper.deleteById(song.getId());
        playback.setUpdatedAt(new Date());
        playbackMapper.updateById(playback);
    }

    private void start(ChatPlayback playback, ChatSong song, long position, String roomId, String userId) {
        playback.setSongId(song.getId());
        playback.setPlaying(true);
        playback.setPositionMs(position);
        touch(playback, roomId, userId);
    }

    private void touch(ChatPlayback playback, String roomId, String userId) {
        playback.setRoomId(roomId);
        playback.setUpdatedBy(userId);
        playback.setUpdatedAt(new Date());
        if (playback.getMode() == null) {
            playback.setMode(MODE_LIST);
        }
        if (playbackMapper.selectById(roomId) == null) {
            playbackMapper.insert(playback);
        } else {
            playbackMapper.updateById(playback);
        }
    }

    private void publish(String roomId) {
        ws.broadcastToRoom(roomId, "player.updated", view(roomId));
    }

    private ChatPlayback playback(String roomId) {
        ChatPlayback playback = playbackMapper.selectById(roomId);
        if (playback == null) {
            playback = new ChatPlayback();
            playback.setRoomId(roomId);
            playback.setPlaying(false);
            playback.setPositionMs(0L);
            playback.setMode(MODE_LIST);
            playback.setUpdatedAt(new Date());
            playbackMapper.insert(playback);
        }
        if (playback.getMode() == null) {
            playback.setMode(MODE_LIST);
        }
        if (playback.getPositionMs() == null) {
            playback.setPositionMs(0L);
        }
        return playback;
    }

    private ChatSong currentSong(ChatPlayback playback) {
        if (playback == null || playback.getSongId() == null) {
            return null;
        }
        return songMapper.selectById(playback.getSongId());
    }

    private List<ChatSong> queue(String roomId) {
        return songMapper.selectList(new QueryWrapper<ChatSong>()
                .eq("room_id", roomId).eq("status", "queue")
                .orderByAsc("sort_order").last("LIMIT 60"));
    }

    private List<ChatSong> history(String roomId) {
        return songMapper.selectList(new QueryWrapper<ChatSong>()
                .eq("room_id", roomId).eq("status", "played")
                .orderByDesc("played_time").last("LIMIT " + HISTORY_LIMIT));
    }

    private long nextSort(String roomId) {
        ChatSong last = songMapper.selectOne(new QueryWrapper<ChatSong>()
                .eq("room_id", roomId).eq("status", "queue")
                .orderByDesc("sort_order").last("LIMIT 1"));
        return last == null ? System.currentTimeMillis() : last.getSortOrder() + 1;
    }

    private long effectivePosition(ChatPlayback playback, long now) {
        long base = playback.getPositionMs() == null ? 0L : playback.getPositionMs();
        if (!Boolean.TRUE.equals(playback.getPlaying()) || playback.getUpdatedAt() == null) {
            return base;
        }
        return base + Math.max(0L, now - playback.getUpdatedAt().getTime());
    }

    private long positionOr(ChatExtraDtos.PlayerControlRequest request, long fallback) {
        return request.positionMs == null ? fallback : Math.max(0L, request.positionMs);
    }

    private long clamp(long position, ChatSong song) {
        long duration = song.getDurationMs() == null ? 0L : song.getDurationMs();
        if (duration <= 0) {
            return position;
        }
        return Math.min(position, duration);
    }

    private ChatExtraDtos.PlaybackState state(ChatPlayback playback) {
        ChatExtraDtos.PlaybackState state = new ChatExtraDtos.PlaybackState();
        ChatSong song = currentSong(playback);
        state.song = song == null ? null : songView(song);
        state.playing = song != null && Boolean.TRUE.equals(playback.getPlaying());
        state.positionMs = song == null ? 0L : clamp(effectivePosition(playback, System.currentTimeMillis()), song);
        state.updatedAt = playback.getUpdatedAt() == null ? System.currentTimeMillis() : playback.getUpdatedAt().getTime();
        state.serverTime = System.currentTimeMillis();
        state.mode = playback.getMode();
        ChatUser updater = playback.getUpdatedBy() == null ? null : userMapper.selectById(playback.getUpdatedBy());
        state.updatedBy = updater == null ? null : updater.getName();
        return state;
    }

    private ChatExtraDtos.SongView songView(ChatSong song) {
        ChatExtraDtos.SongView view = new ChatExtraDtos.SongView();
        view.id = song.getId();
        view.musicId = song.getMusicId();
        view.title = song.getTitle();
        view.artist = song.getArtist();
        view.cover = song.getCover();
        view.url = song.getUrl();
        view.durationMs = song.getDurationMs() == null ? 0L : song.getDurationMs();
        view.status = song.getStatus();
        view.createdAt = song.getCreateTime() == null ? null : Instant.ofEpochMilli(song.getCreateTime().getTime()).toString();
        view.playedAt = song.getPlayedTime() == null ? null : Instant.ofEpochMilli(song.getPlayedTime().getTime()).toString();
        ChatUser requester = song.getRequesterId() == null ? null : userMapper.selectById(song.getRequesterId());
        if (requester != null) {
            ChatExtraDtos.Requester item = new ChatExtraDtos.Requester();
            item.id = requester.getId();
            item.name = requester.getName();
            item.avatar = requester.getAvatar();
            view.requester = item;
        }
        return view;
    }

    private void requireRoom(String roomId) {
        ChatRoom room = roomId == null ? null : roomMapper.selectById(roomId);
        if (room == null) {
            throw new ApiException("房间不存在");
        }
    }

    private String lock(String roomId) {
        return ("chat-music-" + roomId).intern();
    }
}
