package com.vates.server.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.util.Date;

/** 命名歌单里的曲目（引用曲库 music_id） */
@TableName("chat_playlist_song")
public class ChatPlaylistSong {

    @TableId(type = IdType.INPUT)
    private String id;
    private String playlistId;
    private String musicId;
    private Long sortOrder;
    private Date createTime;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getPlaylistId() { return playlistId; }
    public void setPlaylistId(String playlistId) { this.playlistId = playlistId; }
    public String getMusicId() { return musicId; }
    public void setMusicId(String musicId) { this.musicId = musicId; }
    public Long getSortOrder() { return sortOrder; }
    public void setSortOrder(Long sortOrder) { this.sortOrder = sortOrder; }
    public Date getCreateTime() { return createTime; }
    public void setCreateTime(Date createTime) { this.createTime = createTime; }
}
