package com.vates.server.dto;

/** 站点信息模块请求 DTO */
public class WebInfoRequests {

    /** 路由访问埋点 */
    public static class RecordVisit {
        private String path;
        private String referrer;

        public String getPath() { return path; }
        public void setPath(String path) { this.path = path; }
        public String getReferrer() { return referrer; }
        public void setReferrer(String referrer) { this.referrer = referrer; }
    }

    /** 留言墙（树洞）发言 */
    public static class SaveTreeHole {
        private String message;
        private String nickname;
        private String email;
        private String category;
        private String color;

        public String getMessage() { return message; }
        public void setMessage(String message) { this.message = message; }
        public String getNickname() { return nickname; }
        public void setNickname(String nickname) { this.nickname = nickname; }
        public String getEmail() { return email; }
        public void setEmail(String email) { this.email = email; }
        public String getCategory() { return category; }
        public void setCategory(String category) { this.category = category; }
        public String getColor() { return color; }
        public void setColor(String color) { this.color = color; }
    }

    /** 打开私密相册 */
    public static class OpenAlbum {
        private String classify;
        private String password;

        public String getClassify() { return classify; }
        public void setClassify(String classify) { this.classify = classify; }
        public String getPassword() { return password; }
        public void setPassword(String password) { this.password = password; }
    }

    /** 相册/照片墙/收藏夹分页 */
    public static class ResourcePathQuery {
        private Long current;
        private Long size;
        private String resourceType;
        private String classify;
        private String albumToken;
        private Boolean status;

        public Long getCurrent() { return current; }
        public void setCurrent(Long current) { this.current = current; }
        public Long getSize() { return size; }
        public void setSize(Long size) { this.size = size; }
        public String getResourceType() { return resourceType; }
        public void setResourceType(String resourceType) { this.resourceType = resourceType; }
        public String getClassify() { return classify; }
        public void setClassify(String classify) { this.classify = classify; }
        public String getAlbumToken() { return albumToken; }
        public void setAlbumToken(String albumToken) { this.albumToken = albumToken; }
        public Boolean getStatus() { return status; }
        public void setStatus(Boolean status) { this.status = status; }
    }
}
