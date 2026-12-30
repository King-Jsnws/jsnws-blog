package com.vates.server.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.vates.server.common.AesUtil;
import com.vates.server.common.AuthRules;
import com.vates.server.common.GlobalExceptionHandler;
import com.vates.server.common.TokenUtil;
import com.vates.server.entity.SysUser;
import com.vates.server.mapper.SysUserMapper;
import com.vates.server.mapper.WebInfoMapper;
import com.vates.server.service.CommenterCardService;
import com.vates.server.service.MailService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

/**
 * /user/me（聊天服务身份校验）单元测试：只返回精简字段，失效或禁用一律 300
 */
@ExtendWith(MockitoExtension.class)
class UserControllerMeTest {

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    @Mock
    private SysUserMapper userMapper;
    @Mock
    private WebInfoMapper webInfoMapper;
    @Mock
    private CommenterCardService commenterCardService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        TokenUtil tokenUtil = new TokenUtil();
        ReflectionTestUtils.setField(tokenUtil, "secret", "unit-test-token-secret");
        ReflectionTestUtils.setField(tokenUtil, "expire", 3600_000L);
        AesUtil aesUtil = new AesUtil();
        ReflectionTestUtils.setField(aesUtil, "key", "sarasarasarasara");

        UserController controller = new UserController(userMapper, webInfoMapper, tokenUtil, aesUtil,
                OBJECT_MAPPER, new MailService(null, null, OBJECT_MAPPER, false), commenterCardService);
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    @DisplayName("已登录：只返回 id/nickname/username/avatar/userType")
    void returnsMinimalProfile() throws Exception {
        when(userMapper.selectById(2L)).thenReturn(user(2L, "normal", "普通用户", 4, true));

        JsonNode body = request(2L);

        assertEquals(200, body.get("code").asInt());
        assertEquals("操作成功", body.get("message").asText());
        JsonNode data = body.get("data");
        assertEquals(2L, data.get("id").asLong());
        assertEquals("normal", data.get("username").asText());
        assertEquals("普通用户", data.get("nickname").asText());
        assertEquals(4, data.get("userType").asInt());
        assertTrue(data.has("avatar"));
        assertEquals(5, data.size(), "只应返回 5 个字段");
        assertFalse(data.has("password"), "不应返回密码");
        assertFalse(data.has("email"), "不应返回邮箱");
        assertFalse(data.has("account"), "不应返回登录账号");
        assertFalse(data.has("phoneNumber"), "不应返回手机号");
    }

    @Test
    @DisplayName("无 token（拦截器未写入 userId）：返回 300 登录已失效")
    void anonymousGetsTokenInvalid() throws Exception {
        JsonNode body = request(null);
        assertEquals(300, body.get("code").asInt());
        assertEquals("登录已失效", body.get("message").asText());
    }

    @Test
    @DisplayName("用户已被删除：返回 300 登录已失效")
    void missingUserGetsTokenInvalid() throws Exception {
        when(userMapper.selectById(9L)).thenReturn(null);
        JsonNode body = request(9L);
        assertEquals(300, body.get("code").asInt());
        assertEquals("登录已失效", body.get("message").asText());
    }

    @Test
    @DisplayName("用户被禁用：返回 300 登录已失效")
    void disabledUserGetsTokenInvalid() throws Exception {
        when(userMapper.selectById(3L)).thenReturn(user(3L, "disabled", "已禁用", 4, false));
        JsonNode body = request(3L);
        assertEquals(300, body.get("code").asInt());
        assertEquals("登录已失效", body.get("message").asText());
    }

    @Test
    @DisplayName("/user/me 不属管理员接口，且 AI 站长可按现有规则访问")
    void authRulesForMe() {
        assertFalse(AuthRules.isAdminPath("/user/me"));
        assertFalse(AuthRules.isPublic("/user/me"));
        assertTrue(AuthRules.canAiUseApi("/user/me"));
    }

    private JsonNode request(Long userId) throws Exception {
        var builder = get("/user/me");
        if (userId != null) {
            builder = builder.requestAttr("userId", userId);
        }
        String response = mockMvc.perform(builder)
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        return OBJECT_MAPPER.readTree(response);
    }

    private SysUser user(Long id, String username, String nickname, int type, boolean enabled) {
        SysUser user = new SysUser();
        user.setId(id);
        user.setUsername(username);
        user.setNickname(nickname);
        user.setAvatar("http://localhost:8080/images/default-avatar.jpg");
        user.setUserType(type);
        user.setUserStatus(enabled);
        user.setPassword("cipher");
        user.setEmail(username + "@jsnws.com");
        user.setAccount(username + "@jsnws.com");
        return user;
    }
}
