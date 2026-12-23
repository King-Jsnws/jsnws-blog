package com.vates.server.dto;

/** 资源模块请求 DTO */
public class ResourceRequests {

    /** 上传完成后登记资源记录 */
    public static class Save {
        private String path;
        private String name;
        private String originalName;
        private Long size;
        private String mimeType;
        private String type;
        private String storeType;

        public String getPath() { return path; }
        public void setPath(String path) { this.path = path; }
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public String getOriginalName() { return originalName; }
        public void setOriginalName(String originalName) { this.originalName = originalName; }
        public Long getSize() { return size; }
        public void setSize(Long size) { this.size = size; }
        public String getMimeType() { return mimeType; }
        public void setMimeType(String mimeType) { this.mimeType = mimeType; }
        public String getType() { return type; }
        public void setType(String type) { this.type = type; }
        public String getStoreType() { return storeType; }
        public void setStoreType(String storeType) { this.storeType = storeType; }
    }

    /** 资源记录分页 */
    public static class ListQuery {
        private Long current;
        private Long size;
        private String resourceType;

        public Long getCurrent() { return current; }
        public void setCurrent(Long current) { this.current = current; }
        public Long getSize() { return size; }
        public void setSize(Long size) { this.size = size; }
        public String getResourceType() { return resourceType; }
        public void setResourceType(String resourceType) { this.resourceType = resourceType; }
    }
}
