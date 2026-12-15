package com.vates.server.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.Date;

@TableName("tree_hole")
public class TreeHole {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    private String avatar;
    private String message;
    /** 访客自填名称（选填），为空时列表按 user_id 关联用户补齐展示名 */
    private String nickname;
    /** 访客邮箱（选填），仅后台可见：前台列表接口会置空，置空后序列化时直接省略 */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private String email;
    /** 留言分类：info/suggest/bug/features/other，默认 other */
    private String category;
    /** 留言墙便签配色：blue/amber/emerald/violet/rose，为空时前端按序号轮换 */
    private String color;
    /** 发言客户端 IP，仅落库用于安全审核，不随前台接口返回 */
    @JsonIgnore
    private String ip;
    private Date createTime;
    /** 后台弹幕列表展示用 IP（仅 /admin/treeHole/** 填充，前台接口恒为 null） */
    @TableField(exist = false)
    private String ipAddress;
    /** 后台列表展示用关联用户个人网址（仅 /admin/treeHole/** 填充，前台接口不返回） */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    @TableField(exist = false)
    private String website;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public String getAvatar() { return avatar; }
    public void setAvatar(String avatar) { this.avatar = avatar; }
    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
    public String getNickname() { return nickname; }
    public void setNickname(String nickname) { this.nickname = nickname; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public String getColor() { return color; }
    public void setColor(String color) { this.color = color; }
    public String getIp() { return ip; }
    public void setIp(String ip) { this.ip = ip; }
    public Date getCreateTime() { return createTime; }
    public void setCreateTime(Date createTime) { this.createTime = createTime; }
    public String getIpAddress() { return ipAddress; }
    public void setIpAddress(String ipAddress) { this.ipAddress = ipAddress; }
    public String getWebsite() { return website; }
    public void setWebsite(String website) { this.website = website; }
}
