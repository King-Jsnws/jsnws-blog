package com.jsnws.server.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.util.Date;

/** 随笔点赞：同一用户对同一随笔只保留一条记录 */
@TableName("wei_yan_like")
public class WeiYanLike {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long weiYanId;
    private Long userId;
    private Date createTime;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getWeiYanId() { return weiYanId; }
    public void setWeiYanId(Long weiYanId) { this.weiYanId = weiYanId; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public Date getCreateTime() { return createTime; }
    public void setCreateTime(Date createTime) { this.createTime = createTime; }
}
