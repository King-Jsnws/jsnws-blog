package com.jsnws.server.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.util.Date;

/**
 * 相册简介：按相册分类（classify）保存一段简介，前台相册卡片直接展示。
 */
@TableName("love_album")
public class LoveAlbum {

    @TableId(type = IdType.AUTO)
    private Long id;
    /** 相册分类名，与 resource_path.classify 对应 */
    private String classify;
    private String introduction;
    /** 详情页展示标题，留空时前台沿用分类名 */
    private String title;
    /** 详情页拍摄日期，yyyy-MM-dd */
    private String shootDate;
    /** 详情页地点 / 来源 */
    private String location;
    /** 详情页标签，英文逗号分隔 */
    private String tags;
    /** 相册访问别名：前台详情路由 /travel/{slug} */
    private String slug;
    /** 是否私密相册：1 私密，0 公开 */
    private Integer isPrivate;
    /** 私密相册访问密码（仅后台接口返回） */
    private String password;
    private Date createTime;
    private Date updateTime;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getClassify() { return classify; }
    public void setClassify(String classify) { this.classify = classify; }
    public String getIntroduction() { return introduction; }
    public void setIntroduction(String introduction) { this.introduction = introduction; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getShootDate() { return shootDate; }
    public void setShootDate(String shootDate) { this.shootDate = shootDate; }
    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }
    public String getTags() { return tags; }
    public void setTags(String tags) { this.tags = tags; }
    public String getSlug() { return slug; }
    public void setSlug(String slug) { this.slug = slug; }
    public Integer getIsPrivate() { return isPrivate; }
    public void setIsPrivate(Integer isPrivate) { this.isPrivate = isPrivate; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    public Date getCreateTime() { return createTime; }
    public void setCreateTime(Date createTime) { this.createTime = createTime; }
    public Date getUpdateTime() { return updateTime; }
    public void setUpdateTime(Date updateTime) { this.updateTime = updateTime; }
}
