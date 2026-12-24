package com.vates.server.dto;

/** 通用分页查询 DTO：兼容原有 current/size 入参 */
public class PageRequests {

    /** 公开列表的可选分页：页码从 1 开始，非法或缺省按第 1 页 */
    public static long normalizePageNum(Integer pageNum) {
        return pageNum == null || pageNum < 1 ? 1L : pageNum;
    }

    /** 公开列表的可选分页：单页缺省 10 条，上限 200 条，避免公开接口被用来一次拉全表 */
    public static long normalizePageSize(Integer pageSize) {
        if (pageSize == null || pageSize < 1) {
            return 10L;
        }
        return Math.min(pageSize, 200);
    }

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
