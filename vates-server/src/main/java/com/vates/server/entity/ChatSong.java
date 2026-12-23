package com.vates.server.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.util.Date;

/** 房间歌单条目：queue 待播、playing 正在播、played 已播历史 */
@TableName("chat_song")
public class ChatSong {

    @TableId(type = IdType.INPUT)
    private String id;
    private String roomId;
    private String musicId;
    private String title;
    private String artist;
    private String cover;
    private String url;
    private Long durationMs;
    private String requesterId;
    private String status;
    private Long sortOrder;
    private Date createTime;
    private Date playedTime;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getRoomId() { return roomId; }
    public void setRoomId(String roomId) { this.roomId = roomId; }
    public String getMusicId() { return musicId; }
    public void setMusicId(String musicId) { this.musicId = musicId; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getArtist() { return artist; }
    public void setArtist(String artist) { this.artist = artist; }
    public String getCover() { return cover; }
    public void setCover(String cover) { this.cover = cover; }
    public String getUrl() { return url; }
    public void setUrl(String url) { this.url = url; }
    public Long getDurationMs() { return durationMs; }
    public void setDurationMs(Long durationMs) { this.durationMs = durationMs; }
    public String getRequesterId() { return requesterId; }
    public void setRequesterId(String requesterId) { this.requesterId = requesterId; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Long getSortOrder() { return sortOrder; }
    public void setSortOrder(Long sortOrder) { this.sortOrder = sortOrder; }
    public Date getCreateTime() { return createTime; }
    public void setCreateTime(Date createTime) { this.createTime = createTime; }
    public Date getPlayedTime() { return playedTime; }
    public void setPlayedTime(Date playedTime) { this.playedTime = playedTime; }
}
