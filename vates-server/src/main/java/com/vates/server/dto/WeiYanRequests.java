package com.vates.server.dto;

/** 随笔与树洞后台模块请求 DTO */
public class WeiYanRequests {

    /** 随笔分页（可按 userId 过滤） */
    public static class ListQuery {
        private Long current;
        private Long size;
        private Long userId;

        public Long getCurrent() { return current; }
        public void setCurrent(Long current) { this.current = current; }
        public Long getSize() { return size; }
        public void setSize(Long size) { this.size = size; }
        public Long getUserId() { return userId; }
        public void setUserId(Long userId) { this.userId = userId; }
    }

    /** 文章页留言分页 */
    public static class NewsQuery {
        private Long current;
        private Long size;
        private String source;

        public Long getCurrent() { return current; }
        public void setCurrent(Long current) { this.current = current; }
        public Long getSize() { return size; }
        public void setSize(Long size) { this.size = size; }
        public String getSource() { return source; }
        public void setSource(String source) { this.source = source; }
    }

    /** 树洞后台分页 */
    public static class AdminListQuery {
        private Long current;
        private Long size;
        private String searchKey;

        public Long getCurrent() { return current; }
        public void setCurrent(Long current) { this.current = current; }
        public Long getSize() { return size; }
        public void setSize(Long size) { this.size = size; }
        public String getSearchKey() { return searchKey; }
        public void setSearchKey(String searchKey) { this.searchKey = searchKey; }
    }

    /** 留言墙后台分页 */
    public static class WallQuery {
        private Long current;
        private Long size;
        private String category;
        private String keyword;

        public Long getCurrent() { return current; }
        public void setCurrent(Long current) { this.current = current; }
        public Long getSize() { return size; }
        public void setSize(Long size) { this.size = size; }
        public String getCategory() { return category; }
        public void setCategory(String category) { this.category = category; }
        public String getKeyword() { return keyword; }
        public void setKeyword(String keyword) { this.keyword = keyword; }
    }

    /** 随笔点赞 */
    public static class Like {
        private Long weiYanId;

        public Long getWeiYanId() { return weiYanId; }
        public void setWeiYanId(Long weiYanId) { this.weiYanId = weiYanId; }
    }

    /** 发表随笔 */
    public static class SaveNews {
        private String content;
        private String source;
        private String createTime;

        public String getContent() { return content; }
        public void setContent(String content) { this.content = content; }
        public String getSource() { return source; }
        public void setSource(String source) { this.source = source; }
        public String getCreateTime() { return createTime; }
        public void setCreateTime(String createTime) { this.createTime = createTime; }
    }
}
