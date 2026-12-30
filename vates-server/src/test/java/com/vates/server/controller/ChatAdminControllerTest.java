package com.vates.server.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

/**
 * 聊天室管理代理单元测试：用本地 HttpServer 模拟聊天服务，验证请求头、query/body 透传与失败兜底
 */
class ChatAdminControllerTest {

    private static final String TOKEN = "chat-admin-token-for-test";

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final List<String> recorded = new ArrayList<>();

    private HttpServer server;
    private MockMvc mockMvc;
    private String baseUrl;

    @BeforeEach
    void setUp() throws Exception {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            String body = readBody(exchange.getRequestBody());
            recorded.add(exchange.getRequestMethod() + " " + exchange.getRequestURI()
                    + " token=" + exchange.getRequestHeaders().getFirst("X-Chat-Admin-Token")
                    + " body=" + body);
            byte[] payload = "{\"code\":0,\"message\":\"ok\",\"data\":{\"from\":\"chat\"}}"
                    .getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, payload.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(payload);
            }
        });
        server.start();
        baseUrl = "http://127.0.0.1:" + server.getAddress().getPort();

        ChatAdminController controller = new ChatAdminController(objectMapper);
        ReflectionTestUtils.setField(controller, "chatBaseUrl", baseUrl);
        ReflectionTestUtils.setField(controller, "chatAdminToken", TOKEN);
        mockMvc = MockMvcBuilders.standaloneSetup(controller).build();
    }

    @AfterEach
    void tearDown() {
        server.stop(0);
    }

    @Test
    @DisplayName("GET 转发到 /api/chat/admin/**，带管理密钥并原样带上 query；聊天服务 code=0 归一为 200")
    void getForwardsTokenAndQuery() throws Exception {
        String response = mockMvc.perform(get("/webInfo/chatAdmin/room/delete?id=7"))
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        JsonNode node = objectMapper.readTree(response);
        assertEquals(200, node.get("code").asInt());
        assertEquals("操作成功", node.get("message").asText());
        assertEquals("chat", node.get("data").get("from").asText());
        assertEquals("GET /api/chat/admin/room/delete?id=7 token=" + TOKEN + " body=", recorded.get(0));
    }

    @Test
    @DisplayName("非 0 错误码原样透传，HTTP 状态也保持不变")
    void nonZeroCodePassesThrough() throws Exception {
        HttpServer failing = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        failing.createContext("/", exchange -> {
            byte[] payload = "{\"code\":1001,\"message\":\"房间不存在\",\"data\":null}"
                    .getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(400, payload.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(payload);
            }
        });
        failing.start();
        try {
            ChatAdminController controller = new ChatAdminController(objectMapper);
            ReflectionTestUtils.setField(controller, "chatBaseUrl",
                    "http://127.0.0.1:" + failing.getAddress().getPort());
            ReflectionTestUtils.setField(controller, "chatAdminToken", TOKEN);
            MockMvc local = MockMvcBuilders.standaloneSetup(controller).build();

            String response = local.perform(get("/webInfo/chatAdmin/rooms"))
                    .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
            JsonNode node = objectMapper.readTree(response);
            assertEquals(1001, node.get("code").asInt());
            assertEquals("房间不存在", node.get("message").asText());
            assertEquals(400, local.perform(get("/webInfo/chatAdmin/rooms"))
                    .andReturn().getResponse().getStatus());
        } finally {
            failing.stop(0);
        }
    }

    @Test
    @DisplayName("聊天服务直接返回 code=200 时 message 不被改写")
    void alreadyNormalizedBodyIsKept() throws Exception {
        HttpServer ok = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        ok.createContext("/", exchange -> {
            byte[] payload = "{\"code\":200,\"message\":\"已有结构\",\"data\":[1,2]}"
                    .getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, payload.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(payload);
            }
        });
        ok.start();
        try {
            ChatAdminController controller = new ChatAdminController(objectMapper);
            ReflectionTestUtils.setField(controller, "chatBaseUrl",
                    "http://127.0.0.1:" + ok.getAddress().getPort());
            ReflectionTestUtils.setField(controller, "chatAdminToken", TOKEN);
            MockMvc local = MockMvcBuilders.standaloneSetup(controller).build();

            String response = local.perform(get("/webInfo/chatAdmin/stats"))
                    .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
            JsonNode node = objectMapper.readTree(response);
            assertEquals(200, node.get("code").asInt());
            assertEquals("已有结构", node.get("message").asText());
            assertEquals(2, node.get("data").size());
        } finally {
            ok.stop(0);
        }
    }

    @Test
    @DisplayName("POST 原样透传请求体，响应体 data 结构保持不变")
    void postForwardsBody() throws Exception {
        String response = mockMvc.perform(post("/webInfo/chatAdmin/room/save")
                        .contentType("application/json")
                        .content("{\"name\":\"大厅\",\"sort\":1}"))
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        JsonNode node = objectMapper.readTree(response);
        assertEquals(200, node.get("code").asInt());
        assertEquals("chat", node.get("data").get("from").asText());
        assertEquals("POST /api/chat/admin/room/save token=" + TOKEN + " body={\"name\":\"大厅\",\"sort\":1}",
                recorded.get(0));
    }

    @Test
    @DisplayName("成员操作接口按映射转发到对应子路径")
    void memberActionsMapToSubPaths() throws Exception {
        for (String action : new String[]{"mute", "unmute", "ban", "unban", "kick"}) {
            mockMvc.perform(post("/webInfo/chatAdmin/member/" + action)
                    .contentType("application/json").content("{\"userId\":9}"));
        }
        assertEquals(5, recorded.size());
        assertTrue(recorded.get(0).startsWith("POST /api/chat/admin/member/mute token=" + TOKEN));
        assertTrue(recorded.get(4).startsWith("POST /api/chat/admin/member/kick token=" + TOKEN));
    }

    @Test
    @DisplayName("未配置管理密钥时提示未配置，且不请求聊天服务")
    void missingTokenReturnsNotConfigured() throws Exception {
        ChatAdminController controller = new ChatAdminController(objectMapper);
        ReflectionTestUtils.setField(controller, "chatBaseUrl", baseUrl);
        ReflectionTestUtils.setField(controller, "chatAdminToken", "");
        MockMvc local = MockMvcBuilders.standaloneSetup(controller).build();

        String response = local.perform(get("/webInfo/chatAdmin/stats"))
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        JsonNode node = objectMapper.readTree(response);
        assertEquals(500, node.get("code").asInt());
        assertEquals("聊天服务未配置", node.get("message").asText());
        assertTrue(recorded.isEmpty());
    }

    @Test
    @DisplayName("聊天服务不可达时返回统一错误，不暴露内部地址")
    void unavailableServiceReturnsUnifiedError() throws Exception {
        ChatAdminController controller = new ChatAdminController(objectMapper);
        ReflectionTestUtils.setField(controller, "chatBaseUrl", "http://127.0.0.1:1");
        ReflectionTestUtils.setField(controller, "chatAdminToken", TOKEN);
        MockMvc local = MockMvcBuilders.standaloneSetup(controller).build();

        String response = local.perform(get("/webInfo/chatAdmin/rooms"))
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        JsonNode node = objectMapper.readTree(response);
        assertEquals(500, node.get("code").asInt());
        assertEquals("聊天服务不可用", node.get("message").asText());
        assertTrue(node.get("data").isNull());
    }

    private static String readBody(InputStream in) {
        try {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[1024];
            int read;
            while ((read = in.read(buffer)) != -1) {
                out.write(buffer, 0, read);
            }
            return new String(out.toByteArray(), StandardCharsets.UTF_8);
        } catch (Exception e) {
            return "";
        }
    }
}
