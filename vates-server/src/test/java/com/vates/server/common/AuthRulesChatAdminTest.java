package com.vates.server.common;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 聊天室管理代理的鉴权归类：管理员放行（含子路径），AI 站长与匿名不放行
 */
class AuthRulesChatAdminTest {

    @Test
    @DisplayName("chatAdmin 前缀下所有子路径都算管理员接口")
    void chatAdminPathsAreAdminPaths() {
        assertTrue(AuthRules.isAdminPath("/webInfo/chatAdmin"));
        assertTrue(AuthRules.isAdminPath("/webInfo/chatAdmin/stats"));
        assertTrue(AuthRules.isAdminPath("/webInfo/chatAdmin/room/save"));
        assertTrue(AuthRules.isAdminPath("/webInfo/chatAdmin/member/kick"));
    }

    @Test
    @DisplayName("形近路径不会被误判为管理员接口")
    void lookAlikePathsAreNotAdminPaths() {
        assertFalse(AuthRules.isAdminPath("/webInfo/chatAdminX"));
        assertFalse(AuthRules.isAdminPath("/webInfo/chatAdminX/stats"));
        assertFalse(AuthRules.isAdminPath("/webInfo/chatAdminn"));
    }

    @Test
    @DisplayName("聊天室管理接口对匿名与 AI 站长都不开放")
    void chatAdminIsNotPublicNorAiAllowed() {
        assertFalse(AuthRules.isPublic("/webInfo/chatAdmin/stats"));
        assertFalse(AuthRules.canAiUseApi("/webInfo/chatAdmin/stats"));
        assertFalse(AuthRules.canAiUseApi("/webInfo/chatAdmin/member/ban"));
        assertFalse(AuthRules.isAuthorPath("/webInfo/chatAdmin/stats"));
        assertFalse(AuthRules.isBossOnlyPath("/webInfo/chatAdmin/stats"));
    }
}
