package com.vates.server.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonSetter;

/** 后台用户管理模块请求 DTO */
public class AdminUserRequests {

    /** 用户分页查询 */
    public static class ListQuery {
        private Long current;
        private Long size;
        private String searchKey;
        private Boolean userStatus;
        private Integer userType;

        public Long getCurrent() { return current; }
        public void setCurrent(Long current) { this.current = current; }
        public Long getSize() { return size; }
        public void setSize(Long size) { this.size = size; }
        public String getSearchKey() { return searchKey; }
        public void setSearchKey(String searchKey) { this.searchKey = searchKey; }
        public Boolean getUserStatus() { return userStatus; }
        public void setUserStatus(Boolean userStatus) { this.userStatus = userStatus; }
        public Integer getUserType() { return userType; }
        public void setUserType(Integer userType) { this.userType = userType; }
    }

    /** 创建用户 */
    public static class Create {
        private String username;
        private String nickname;
        private String password;
        private Integer userType;

        public String getUsername() { return username; }
        public void setUsername(String username) { this.username = username; }
        public String getNickname() { return nickname; }
        public void setNickname(String nickname) { this.nickname = nickname; }
        public String getPassword() { return password; }
        public void setPassword(String password) { this.password = password; }
        public Integer getUserType() { return userType; }
        public void setUserType(Integer userType) { this.userType = userType; }
    }

    /** 站长自助修改账号：email 需区分「未提交」与「提交空值」 */
    public static class UpdateBossAccount {
        private String username;
        private String oldPassword;
        private String newPassword;
        private String email;
        private boolean emailProvided;

        public String getUsername() { return username; }
        public void setUsername(String username) { this.username = username; }
        public String getOldPassword() { return oldPassword; }
        public void setOldPassword(String oldPassword) { this.oldPassword = oldPassword; }
        public String getNewPassword() { return newPassword; }
        public void setNewPassword(String newPassword) { this.newPassword = newPassword; }
        public String getEmail() { return email; }
        /** 只要 JSON 中出现 email 字段（包括 null）就算已提交，保持原 containsKey 语义 */
        @JsonSetter("email")
        public void setEmail(String email) {
            this.email = email;
            this.emailProvided = true;
        }
        @JsonIgnore
        public boolean isEmailProvided() { return emailProvided; }
    }
}
