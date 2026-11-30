package com.jsnws.server.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.util.Date;

/**
 * 友链文章更新：RSS/Atom 抓取到的单篇文章。
 * 以 friend_id + guid 去重，重复抓取只更新内容，不重复入库。
 */
@TableName("friend_feed_item")
public class FriendFeedItem {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long friendId;
    /** 条目唯一标识：RSS guid / Atom id，缺失时回退文章链接 */
    private String guid;
    private String title;
    private String link;
    /** 纯文本摘要，已去 HTML 标签 */
    private String summary;
    private Date publishedAt;
    private Date createTime;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getFriendId() { return friendId; }
    public void setFriendId(Long friendId) { this.friendId = friendId; }
    public String getGuid() { return guid; }
    public void setGuid(String guid) { this.guid = guid; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getLink() { return link; }
    public void setLink(String link) { this.link = link; }
    public String getSummary() { return summary; }
    public void setSummary(String summary) { this.summary = summary; }
    public Date getPublishedAt() { return publishedAt; }
    public void setPublishedAt(Date publishedAt) { this.publishedAt = publishedAt; }
    public Date getCreateTime() { return createTime; }
    public void setCreateTime(Date createTime) { this.createTime = createTime; }
}
