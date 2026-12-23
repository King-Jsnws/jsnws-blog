package com.vates.server.dto;

/** 通用分页查询 DTO：兼容原有 current/size 入参 */
public class PageRequests {

    /** 只有分页参数的请求 */
    public static class PageQuery {
        private Long current;
        private Long size;

        public Long getCurrent() { return current; }
        public void setCurrent(Long current) { this.current = current; }
        public Long getSize() { return size; }
        public void setSize(Long size) { this.size = size; }
    }

    /** 分页 + 关键字搜索的请求 */
    public static class SearchPageQuery extends PageQuery {
        private String searchKey;

        public String getSearchKey() { return searchKey; }
        public void setSearchKey(String searchKey) { this.searchKey = searchKey; }
    }
}
