package com.vates.server.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.util.Date;

/** 房间播放状态：position_ms + updated_at 让所有客户端推算同一播放进度 */
@TableName("chat_playback")
public class ChatPlayback {

    @TableId(type = IdType.INPUT)
    private String roomId;
    private String songId;
    private Boolean playing;
    private Long positionMs;
    private String mode;
    private String updatedBy;
    private Date updatedAt;

    public String getRoomId() { return roomId; }
    public void setRoomId(String roomId) { this.roomId = roomId; }
    public String getSongId() { return songId; }
    public void setSongId(String songId) { this.songId = songId; }
    public Boolean getPlaying() { return playing; }
    public void setPlaying(Boolean playing) { this.playing = playing; }
    public Long getPositionMs() { return positionMs; }
    public void setPositionMs(Long positionMs) { this.positionMs = positionMs; }
    public String getMode() { return mode; }
    public void setMode(String mode) { this.mode = mode; }
    public String getUpdatedBy() { return updatedBy; }
    public void setUpdatedBy(String updatedBy) { this.updatedBy = updatedBy; }
    public Date getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Date updatedAt) { this.updatedAt = updatedAt; }
}
