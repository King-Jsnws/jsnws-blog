package com.vates.server.dto;

/** 爱情小屋模块请求 DTO */
public class FamilyRequests {

    /** 后台爱情小屋分页 */
    public static class ListQuery {
        private Long current;
        private Long size;
        private Boolean status;

        public Long getCurrent() { return current; }
        public void setCurrent(Long current) { this.current = current; }
        public Long getSize() { return size; }
        public void setSize(Long size) { this.size = size; }
        public Boolean getStatus() { return status; }
        public void setStatus(Boolean status) { this.status = status; }
    }
}
