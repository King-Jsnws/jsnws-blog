package com.vates.server.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonSetter;

import java.util.HashSet;
import java.util.Set;

/** 用户模块请求 DTO */
public class UserRequests {

    /** 注册 */
    public static class Regist {
        private String username;
        private String password;
        private String code;
        private String account;
        private String email;
        private String nickname;

        public String getUsername() { return username; }
        public void setUsername(String username) { this.username = username; }
        public String getPassword() { return password; }
        public void setPassword(String password) { this.password = password; }
        public String getCode() { return code; }
        public void setCode(String code) { this.code = code; }
        public String getAccount() { return account; }
        public void setAccount(String account) { this.account = account; }
        public String getEmail() { return email; }
        public void setEmail(String email) { this.email = email; }
        public String getNickname() { return nickname; }
        public void setNickname(String nickname) { this.nickname = nickname; }
    }

    /**
     * 修改个人资料：原实现按 containsKey 判断字段是否提交，
     * 这里为每个字段记录「是否出现」，保持「未提交不改、提交 null 则清空」的语义。
     */
    public static class UpdateInfo {
        private final Set<String> present = new HashSet<>();
        private String username;
        private String nickname;
        private Integer gender;
        private String introduction;
        private String website;
        private String avatar;

        @JsonSetter("username")
        public void setUsername(String username) { present.add("username"); this.username = username; }
        @JsonSetter("nickname")
        public void setNickname(String nickname) { present.add("nickname"); this.nickname = nickname; }
        @JsonSetter("gender")
        public void setGender(Integer gender) { present.add("gender"); this.gender = gender; }
        @JsonSetter("introduction")
        public void setIntroduction(String introduction) { present.add("introduction"); this.introduction = introduction; }
        @JsonSetter("website")
        public void setWebsite(String website) { present.add("website"); this.website = website; }
        @JsonSetter("avatar")
        public void setAvatar(String avatar) { present.add("avatar"); this.avatar = avatar; }

        public String getUsername() { return username; }
        public String getNickname() { return nickname; }
        public Integer getGender() { return gender; }
        public String getIntroduction() { return introduction; }
        public String getWebsite() { return website; }
        public String getAvatar() { return avatar; }

        @JsonIgnore public boolean hasUsername() { return present.contains("username"); }
        @JsonIgnore public boolean hasNickname() { return present.contains("nickname"); }
        @JsonIgnore public boolean hasGender() { return present.contains("gender"); }
        @JsonIgnore public boolean hasIntroduction() { return present.contains("introduction"); }
        @JsonIgnore public boolean hasWebsite() { return present.contains("website"); }
        @JsonIgnore public boolean hasAvatar() { return present.contains("avatar"); }
    }
}
