package com.vates.server.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.Date;

@TableName("article")
public class Article {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    private String articleTitle;
    /** 英文短路径（文章详情地址 /article/{slug}） */
    private String slug;
    /** 正文；轻量列表接口会置空，序列化时自动省略该字段 */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private String articleContent;
    private String articleCover;
    private Boolean hasVideo;
    private String videoUrl;
    private Long sortId;
    private Long labelId;
    private Integer viewCount;
    private Integer likeCount;
    private Integer commentCount;
    private Boolean viewStatus;
    private Boolean commentStatus;
    private Boolean recommendStatus;
    /** 是否置顶 */
    private Boolean isTop;
    private String password;
    private String tips;
    private Date createTime;

    /** 列表/详情返回时填充的关联对象 */
    @TableField(exist = false)
    private Sort sort;
    @TableField(exist = false)
    private Label label;
    /** 详情返回时填充的作者昵称（非表字段） */
    @TableField(exist = false)
    private String username;
    /** 轻量列表返回的字数（与前端归档统计口径一致，非表字段） */
    @TableField(exist = false)
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private Integer wordCount;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public String getArticleTitle() { return articleTitle; }
    public void setArticleTitle(String articleTitle) { this.articleTitle = articleTitle; }
    public String getSlug() { return slug; }
    public void setSlug(String slug) { this.slug = slug; }
    public String getArticleContent() { return articleContent; }
    public void setArticleContent(String articleContent) { this.articleContent = articleContent; }
    public String getArticleCover() { return articleCover; }
    public void setArticleCover(String articleCover) { this.articleCover = articleCover; }
    public Boolean getHasVideo() { return hasVideo; }
    public void setHasVideo(Boolean hasVideo) { this.hasVideo = hasVideo; }
    public String getVideoUrl() { return videoUrl; }
    public void setVideoUrl(String videoUrl) { this.videoUrl = videoUrl; }
    public Long getSortId() { return sortId; }
    public void setSortId(Long sortId) { this.sortId = sortId; }
    public Long getLabelId() { return labelId; }
    public void setLabelId(Long labelId) { this.labelId = labelId; }
    public Integer getViewCount() { return viewCount; }
    public void setViewCount(Integer viewCount) { this.viewCount = viewCount; }
    public Integer getLikeCount() { return likeCount; }
    public void setLikeCount(Integer likeCount) { this.likeCount = likeCount; }
    public Integer getCommentCount() { return commentCount; }
    public void setCommentCount(Integer commentCount) { this.commentCount = commentCount; }
    public Boolean getViewStatus() { return viewStatus; }
    public void setViewStatus(Boolean viewStatus) { this.viewStatus = viewStatus; }
    public Boolean getCommentStatus() { return commentStatus; }
    public void setCommentStatus(Boolean commentStatus) { this.commentStatus = commentStatus; }
    public Boolean getRecommendStatus() { return recommendStatus; }
    public void setRecommendStatus(Boolean recommendStatus) { this.recommendStatus = recommendStatus; }
    public Boolean getIsTop() { return isTop; }
    public void setIsTop(Boolean isTop) { this.isTop = isTop; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    public String getTips() { return tips; }
    public void setTips(String tips) { this.tips = tips; }
    public Date getCreateTime() { return createTime; }
    public void setCreateTime(Date createTime) { this.createTime = createTime; }
    public Sort getSort() { return sort; }
    public void setSort(Sort sort) { this.sort = sort; }
    public Label getLabel() { return label; }
    public void setLabel(Label label) { this.label = label; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public Integer getWordCount() { return wordCount; }
    public void setWordCount(Integer wordCount) { this.wordCount = wordCount; }
}
