package com.vates.server.dto;

/** 文章模块请求 DTO */
public class ArticleRequests {

    /** 前后台文章分页查询（前台额外支持 userId 过滤） */
    public static class ListQuery {
        private Long current;
        private Long size;
        private String searchKey;
        private Long sortId;
        private Long labelId;
        private Long userId;
        private Boolean recommendStatus;

        public Long getCurrent() { return current; }
        public void setCurrent(Long current) { this.current = current; }
        public Long getSize() { return size; }
        public void setSize(Long size) { this.size = size; }
        public String getSearchKey() { return searchKey; }
        public void setSearchKey(String searchKey) { this.searchKey = searchKey; }
        public Long getSortId() { return sortId; }
        public void setSortId(Long sortId) { this.sortId = sortId; }
        public Long getLabelId() { return labelId; }
        public void setLabelId(Long labelId) { this.labelId = labelId; }
        public Long getUserId() { return userId; }
        public void setUserId(Long userId) { this.userId = userId; }
        public Boolean getRecommendStatus() { return recommendStatus; }
        public void setRecommendStatus(Boolean recommendStatus) { this.recommendStatus = recommendStatus; }
    }
}
