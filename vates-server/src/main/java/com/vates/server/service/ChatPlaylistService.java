package com.vates.server.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.vates.server.common.ApiException;
import com.vates.server.dto.ChatExtraDtos;
import com.vates.server.entity.ChatMusic;
import com.vates.server.entity.ChatPlaylist;
import com.vates.server.entity.ChatPlaylistSong;
import com.vates.server.entity.ChatRoomMember;
import com.vates.server.entity.ChatUser;
import com.vates.server.mapper.ChatMusicMapper;
import com.vates.server.mapper.ChatPlaylistMapper;
import com.vates.server.mapper.ChatPlaylistSongMapper;
import com.vates.server.mapper.ChatRoomMemberMapper;
import com.vates.server.mapper.ChatUserMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.UUID;

/**
 * 房间命名歌单：每个房间独立维护多张歌单，成员可新建/重命名/删除/切换与增删曲目。
 * 与「同步待播队列」区分：队列负责实时播放，歌单只是可复用的收藏集合。
 */
@Service
public class ChatPlaylistService {

    private static final int NAME_MAX = 40;
    private static final int PLAYLIST_MAX = 20;

    private final ChatPlaylistMapper playlistMapper;
    private final ChatPlaylistSongMapper playlistSongMapper;
    private final ChatMusicMapper musicMapper;
    private final ChatRoomMemberMapper memberMapper;
    private final ChatUserMapper userMapper;

    public ChatPlaylistService(ChatPlaylistMapper playlistMapper, ChatPlaylistSongMapper playlistSongMapper,
                               ChatMusicMapper musicMapper, ChatRoomMemberMapper memberMapper,
                               ChatUserMapper userMapper) {
        this.playlistMapper = playlistMapper;
        this.playlistSongMapper = playlistSongMapper;
        this.musicMapper = musicMapper;
        this.memberMapper = memberMapper;
        this.userMapper = userMapper;
    }

    public List<ChatExtraDtos.PlaylistView> list(ChatUser user, String roomId) {
        requireRoom(roomId);
        requireMember(roomId, user.getId());
        List<ChatPlaylist> rows = playlistMapper.selectList(new QueryWrapper<ChatPlaylist>()
                .eq("room_id", roomId).orderByAsc("create_time"));
        List<ChatExtraDtos.PlaylistView> views = new ArrayList<>();
        for (ChatPlaylist row : rows) {
            views.add(view(row, user));
        }
        return views;
    }

    @Transactional
    public List<ChatExtraDtos.PlaylistView> create(ChatUser user, ChatExtraDtos.PlaylistRequest request) {
        if (request == null || request.roomId == null || request.roomId.isBlank()) {
            throw new ApiException("缺少房间参数");
        }
        String name = cleanName(request.name);
        requireMember(request.roomId, user.getId());
        long count = playlistMapper.selectCount(new QueryWrapper<ChatPlaylist>().eq("room_id", request.roomId));
        if (count >= PLAYLIST_MAX) {
            throw new ApiException("每个房间最多创建 " + PLAYLIST_MAX + " 张歌单");
        }
        ChatPlaylist playlist = new ChatPlaylist();
        playlist.setId("pl_" + UUID.randomUUID().toString().replace("-", ""));
        playlist.setRoomId(request.roomId);
        playlist.setName(name);
        playlist.setCreatedBy(user.getId());
        playlist.setCreateTime(new Date());
        playlistMapper.insert(playlist);
        return list(user, request.roomId);
    }

    @Transactional
    public List<ChatExtraDtos.PlaylistView> rename(ChatUser user, ChatExtraDtos.PlaylistRequest request) {
        ChatPlaylist playlist = editable(user, request == null ? null : request.playlistId);
        playlist.setName(cleanName(request.name));
        playlistMapper.updateById(playlist);
        return list(user, playlist.getRoomId());
    }

    @Transactional
    public List<ChatExtraDtos.PlaylistView> delete(ChatUser user, ChatExtraDtos.PlaylistRequest request) {
        ChatPlaylist playlist = editable(user, request == null ? null : request.playlistId);
        playlistSongMapper.delete(new QueryWrapper<ChatPlaylistSong>().eq("playlist_id", playlist.getId()));
        playlistMapper.deleteById(playlist.getId());
        return list(user, playlist.getRoomId());
    }

    @Transactional
    public List<ChatExtraDtos.PlaylistView> addSong(ChatUser user, ChatExtraDtos.PlaylistRequest request) {
        ChatPlaylist playlist = requirePlaylist(request == null ? null : request.playlistId);
        requireMember(playlist.getRoomId(), user.getId());
        ChatMusic music = request.musicId == null ? null : musicMapper.selectById(request.musicId);
        if (music == null) {
            throw new ApiException("歌曲不存在");
        }
        long exists = playlistSongMapper.selectCount(new QueryWrapper<ChatPlaylistSong>()
                .eq("playlist_id", playlist.getId()).eq("music_id", music.getId()));
        if (exists == 0) {
            ChatPlaylistSong row = new ChatPlaylistSong();
            row.setId("ps_" + UUID.randomUUID().toString().replace("-", ""));
            row.setPlaylistId(playlist.getId());
            row.setMusicId(music.getId());
            row.setSortOrder(System.currentTimeMillis());
            row.setCreateTime(new Date());
            playlistSongMapper.insert(row);
        }
        return list(user, playlist.getRoomId());
    }

    @Transactional
    public List<ChatExtraDtos.PlaylistView> removeSong(ChatUser user, ChatExtraDtos.PlaylistRequest request) {
        ChatPlaylist playlist = requirePlaylist(request == null ? null : request.playlistId);
        requireMember(playlist.getRoomId(), user.getId());
        playlistSongMapper.delete(new QueryWrapper<ChatPlaylistSong>()
                .eq("playlist_id", playlist.getId()).eq("music_id", request.musicId));
        return list(user, playlist.getRoomId());
    }

    /* ---------------- 内部 ---------------- */

    private ChatExtraDtos.PlaylistView view(ChatPlaylist playlist, ChatUser user) {
        ChatExtraDtos.PlaylistView view = new ChatExtraDtos.PlaylistView();
        view.id = playlist.getId();
        view.roomId = playlist.getRoomId();
        view.name = playlist.getName();
        view.createdBy = playlist.getCreatedBy();
        view.createdAt = playlist.getCreateTime() == null ? null : Instant.ofEpochMilli(playlist.getCreateTime().getTime()).toString();
        view.editable = canEdit(playlist, user);
        List<ChatPlaylistSong> rows = playlistSongMapper.selectList(new QueryWrapper<ChatPlaylistSong>()
                .eq("playlist_id", playlist.getId()).orderByAsc("sort_order"));
        for (ChatPlaylistSong row : rows) {
            ChatMusic music = musicMapper.selectById(row.getMusicId());
            if (music == null) continue;
            ChatExtraDtos.PlaylistTrack track = new ChatExtraDtos.PlaylistTrack();
            track.musicId = music.getId();
            track.title = music.getTitle();
            track.artist = music.getArtist();
            track.durationMs = music.getDurationMs() == null ? 0L : music.getDurationMs();
            view.songs.add(track);
        }
        view.songCount = view.songs.size();
        return view;
    }

    private boolean canEdit(ChatPlaylist playlist, ChatUser user) {
        if (user == null) return false;
        if ("owner".equals(user.getRole()) || "admin".equals(user.getRole())) return true;
        return user.getId().equals(playlist.getCreatedBy());
    }

    private ChatPlaylist editable(ChatUser user, String playlistId) {
        ChatPlaylist playlist = requirePlaylist(playlistId);
        requireMember(playlist.getRoomId(), user.getId());
        if (!canEdit(playlist, user)) {
            throw new ApiException("只有创建者或管理员可以修改这张歌单");
        }
        return playlist;
    }

    private ChatPlaylist requirePlaylist(String playlistId) {
        if (playlistId == null || playlistId.isBlank()) {
            throw new ApiException("缺少歌单参数");
        }
        ChatPlaylist playlist = playlistMapper.selectById(playlistId);
        if (playlist == null) {
            throw new ApiException("歌单不存在");
        }
        return playlist;
    }

    private void requireRoom(String roomId) {
        if (roomId == null || roomId.isBlank()) {
            throw new ApiException("缺少房间参数");
        }
    }

    private void requireMember(String roomId, String userId) {
        long count = memberMapper.selectCount(new QueryWrapper<ChatRoomMember>()
                .eq("room_id", roomId).eq("user_id", userId));
        if (count == 0) {
            throw new ApiException("你不在这个房间，无法管理歌单");
        }
    }

    private String cleanName(String raw) {
        String name = raw == null ? "" : raw.trim();
        if (name.isEmpty()) {
            throw new ApiException("歌单名称不能为空");
        }
        if (name.length() > NAME_MAX) {
            throw new ApiException("歌单名称最多 " + NAME_MAX + " 个字符");
        }
        return name;
    }
}
