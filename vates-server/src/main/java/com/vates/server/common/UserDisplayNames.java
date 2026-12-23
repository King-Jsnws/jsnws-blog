package com.vates.server.common;

import com.vates.server.entity.SysUser;

/** 展示名约定：昵称优先、账号兜底，无用户时统一称呼为匿名网友 */
public final class UserDisplayNames {

    private UserDisplayNames() {
    }

    public static String of(SysUser user) {
        if (user == null) {
            return "匿名网友";
        }
        String nickname = user.getNickname();
        if (nickname != null && !nickname.trim().isEmpty()) {
            return nickname;
        }
        String username = user.getUsername();
        return username == null || username.trim().isEmpty() ? "匿名网友" : username;
    }
}
