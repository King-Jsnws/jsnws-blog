package com.vates.server.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.util.Date;

@TableName("chat_message")
public class ChatMessage {

    /** 内部递增序号：分页游标与未读数都基于它 */
    @TableId(type = IdType.AUTO)
    private Long seq;
    private String id;
    private String roomId;
    private String senderId;
    private String type;
    private String content;
    private String codeLanguage;
    private String codeContent;
    private String attachment;
    private String replyToId;
    private String threadRootId;
    private String mentions;
    private String poll;
    private String share;
    private Boolean pinned;
    private String pinnedBy;
    private Date pinnedTime;
    private Boolean revoked;
    private Date createTime;

    public Long getSeq() { return seq; }
    public void setSeq(Long seq) { this.seq = seq; }
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getRoomId() { return roomId; }
    public void setRoomId(String roomId) { this.roomId = roomId; }
    public String getSenderId() { return senderId; }
    public void setSenderId(String senderId) { this.senderId = senderId; }
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public String getCodeLanguage() { return codeLanguage; }
    public void setCodeLanguage(String codeLanguage) { this.codeLanguage = codeLanguage; }
    public String getCodeContent() { return codeContent; }
    public void setCodeContent(String codeContent) { this.codeContent = codeContent; }
    public String getAttachment() { return attachment; }
    public void setAttachment(String attachment) { this.attachment = attachment; }
    public String getReplyToId() { return replyToId; }
    public void setReplyToId(String replyToId) { this.replyToId = replyToId; }
    public String getThreadRootId() { return threadRootId; }
    public void setThreadRootId(String threadRootId) { this.threadRootId = threadRootId; }
    public String getMentions() { return mentions; }
    public void setMentions(String mentions) { this.mentions = mentions; }
    public String getPoll() { return poll; }
    public void setPoll(String poll) { this.poll = poll; }
    public String getShare() { return share; }
    public void setShare(String share) { this.share = share; }
    public Boolean getPinned() { return pinned; }
    public void setPinned(Boolean pinned) { this.pinned = pinned; }
    public String getPinnedBy() { return pinnedBy; }
    public void setPinnedBy(String pinnedBy) { this.pinnedBy = pinnedBy; }
    public Date getPinnedTime() { return pinnedTime; }
    public void setPinnedTime(Date pinnedTime) { this.pinnedTime = pinnedTime; }
    public Boolean getRevoked() { return revoked; }
    public void setRevoked(Boolean revoked) { this.revoked = revoked; }
    public Date getCreateTime() { return createTime; }
    public void setCreateTime(Date createTime) { this.createTime = createTime; }
}
