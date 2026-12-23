package com.vates.server.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.util.Date;

/** 浏览器 Web Push 订阅（标准 Push API 订阅信息） */
@TableName("chat_push_subscription")
public class ChatPushSubscription {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String userId;
    private String endpoint;
    private String p256dh;
    private String auth;
    /** mentions=仅 @ 与回复，all=全部房间消息 */
    private String scope;
    private String userAgent;
    private Date createTime;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }
    public String getEndpoint() { return endpoint; }
    public void setEndpoint(String endpoint) { this.endpoint = endpoint; }
    public String getP256dh() { return p256dh; }
    public void setP256dh(String p256dh) { this.p256dh = p256dh; }
    public String getAuth() { return auth; }
    public void setAuth(String auth) { this.auth = auth; }
    public String getScope() { return scope; }
    public void setScope(String scope) { this.scope = scope; }
    public String getUserAgent() { return userAgent; }
    public void setUserAgent(String userAgent) { this.userAgent = userAgent; }
    public Date getCreateTime() { return createTime; }
    public void setCreateTime(Date createTime) { this.createTime = createTime; }
}
