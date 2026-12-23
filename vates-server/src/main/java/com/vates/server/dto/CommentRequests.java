package com.vates.server.dto;

/** 评论与留言模块请求 DTO */
public class CommentRequests {

    /** 前台评论列表 */
    public static class ListQuery {
        private Long current;
        private Long size;
        private String source;
        private String commentType;
        private String sortType;
        private Long floorCommentId;

        public Long getCurrent() { return current; }
        public void setCurrent(Long current) { this.current = current; }
        public Long getSize() { return size; }
        public void setSize(Long size) { this.size = size; }
        public String getSource() { return source; }
        public void setSource(String source) { this.source = source; }
        public String getCommentType() { return commentType; }
        public void setCommentType(String commentType) { this.commentType = commentType; }
        public String getSortType() { return sortType; }
        public void setSortType(String sortType) { this.sortType = sortType; }
        public Long getFloorCommentId() { return floorCommentId; }
        public void setFloorCommentId(Long floorCommentId) { this.floorCommentId = floorCommentId; }
    }

    /** 后台评论列表 */
    public static class AdminQuery {
        private Long current;
        private Long size;
        private String source;
        private String commentType;

        public Long getCurrent() { return current; }
        public void setCurrent(Long current) { this.current = current; }
        public Long getSize() { return size; }
        public void setSize(Long size) { this.size = size; }
        public String getSource() { return source; }
        public void setSource(String source) { this.source = source; }
        public String getCommentType() { return commentType; }
        public void setCommentType(String commentType) { this.commentType = commentType; }
    }

    /** 评论点赞 */
    public static class Like {
        private Long commentId;

        public Long getCommentId() { return commentId; }
        public void setCommentId(Long commentId) { this.commentId = commentId; }
    }

    /** 发表评论/回复/游客留言 */
    public static class Save {
        private String commentContent;
        private String source;
        private String commentType;
        private Long floorCommentId;
        private Long parentCommentId;
        private Long parentUserId;
        private String nickname;
        private String email;
        private String website;

        public String getCommentContent() { return commentContent; }
        public void setCommentContent(String commentContent) { this.commentContent = commentContent; }
        public String getSource() { return source; }
        public void setSource(String source) { this.source = source; }
        public String getCommentType() { return commentType; }
        public void setCommentType(String commentType) { this.commentType = commentType; }
        public Long getFloorCommentId() { return floorCommentId; }
        public void setFloorCommentId(Long floorCommentId) { this.floorCommentId = floorCommentId; }
        public Long getParentCommentId() { return parentCommentId; }
        public void setParentCommentId(Long parentCommentId) { this.parentCommentId = parentCommentId; }
        public Long getParentUserId() { return parentUserId; }
        public void setParentUserId(Long parentUserId) { this.parentUserId = parentUserId; }
        public String getNickname() { return nickname; }
        public void setNickname(String nickname) { this.nickname = nickname; }
        public String getEmail() { return email; }
        public void setEmail(String email) { this.email = email; }
        public String getWebsite() { return website; }
        public void setWebsite(String website) { this.website = website; }
    }

    /** 置顶/取消置顶留言 */
    public static class Top {
        private Long id;
        private Boolean top;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public Boolean getTop() { return top; }
        public void setTop(Boolean top) { this.top = top; }
    }
}
