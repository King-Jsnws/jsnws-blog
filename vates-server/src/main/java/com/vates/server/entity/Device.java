package com.vates.server.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.Date;

/**
 * 我的设备：完全由后台手动配置，前台只读展示。
 * specs 存放逗号分隔的型号/配置标签；deviceSystem 对应数据库 os 列，
 * JSON 字段名仍输出 system（system 是 MySQL 保留字，不能直接作为列别名）。
 */
@TableName("device")
public class Device {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String name;
    private String subtitle;
    private String specs;
    @TableField("os")
    @JsonProperty("system")
    private String deviceSystem;
    private String description;
    private String icon;
    private String image;
    private String category;
    private Integer sort;
    private Date createTime;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getSubtitle() { return subtitle; }
    public void setSubtitle(String subtitle) { this.subtitle = subtitle; }
    public String getSpecs() { return specs; }
    public void setSpecs(String specs) { this.specs = specs; }
    public String getDeviceSystem() { return deviceSystem; }
    public void setDeviceSystem(String deviceSystem) { this.deviceSystem = deviceSystem; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getIcon() { return icon; }
    public void setIcon(String icon) { this.icon = icon; }
    public String getImage() { return image; }
    public void setImage(String image) { this.image = image; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public Integer getSort() { return sort; }
    public void setSort(Integer sort) { this.sort = sort; }
    public Date getCreateTime() { return createTime; }
    public void setCreateTime(Date createTime) { this.createTime = createTime; }
}
