package com.vates.server.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.vates.server.common.Result;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.ResponseErrorHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import javax.servlet.http.HttpServletRequest;

/**
 * 聊天室管理代理：后台只调用 vates-server，聊天服务的管理密钥仅在服务端使用，不下发前端。
 *
 * <p>请求转发到 {@code ${vates.chat.base-url}/api/chat/admin/**}，并附管理密钥请求头；
 * query 与请求体原样透传，聊天服务的响应体也原样返回；唯一改写是聊天服务的成功码 0
 * 归一为博客约定的 code=200（见 {@link #normalizeChatBody(String)}）。
 * 密钥未配置或聊天服务不可用时返回统一结果 {@code {code:500,message:...}}，不影响应用启动。
 *
 * <p>鉴权走 {@code AuthRules}：{@code /webInfo/chatAdmin} 及子路径登记为管理员接口，
 * AI 站长未登记在 AI 白名单内，故默认拒绝。
 */
@RestController
@RequestMapping("/webInfo/chatAdmin")
public class ChatAdminController extends BaseController {

    private static final Logger log = LoggerFactory.getLogger(ChatAdminController.class);

    /** 聊天服务管理接口前缀 */
    private static final String TARGET_PREFIX = "/api/chat/admin/";

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    @Value("${vates.chat.base-url:http://127.0.0.1:8082}")
    private String chatBaseUrl;

    @Value("${vates.chat.admin-token:}")
    private String chatAdminToken;

    public ChatAdminController(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
        // 连接 5s、读取 15s：聊天服务异常时不拖住后台页面
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(5000);
        factory.setReadTimeout(15000);
        this.restTemplate = new RestTemplate(factory);
        // 4xx/5xx 不抛异常：错误码与状态码由聊天服务决定，原样透传给前端
        this.restTemplate.setErrorHandler(new ResponseErrorHandler() {
            @Override
            public boolean hasError(ClientHttpResponse response) {
                return false;
            }

            @Override
            public void handleError(ClientHttpResponse response) {
            }
        });
    }

    /** 概览统计 */
    @GetMapping("/stats")
    public ResponseEntity<String> stats(HttpServletRequest request) {
        return proxy(HttpMethod.GET, "stats", request, null);
    }

    /** 房间列表 */
    @GetMapping("/rooms")
    public ResponseEntity<String> rooms(HttpServletRequest request) {
        return proxy(HttpMethod.GET, "rooms", request, null);
    }

    /** 新增房间 */
    @PostMapping("/room/save")
    public ResponseEntity<String> saveRoom(@RequestBody(required = false) String body, HttpServletRequest request) {
        return proxy(HttpMethod.POST, "room/save", request, body);
    }

    /** 更新房间 */
    @PostMapping("/room/update")
    public ResponseEntity<String> updateRoom(@RequestBody(required = false) String body, HttpServletRequest request) {
        return proxy(HttpMethod.POST, "room/update", request, body);
    }

    /** 删除房间（id 走 query 透传） */
    @GetMapping("/room/delete")
    public ResponseEntity<String> deleteRoom(HttpServletRequest request) {
        return proxy(HttpMethod.GET, "room/delete", request, null);
    }

    /** 消息列表 */
    @GetMapping("/messages")
    public ResponseEntity<String> messages(HttpServletRequest request) {
        return proxy(HttpMethod.GET, "messages", request, null);
    }

    /** 删除消息 */
    @PostMapping("/message/delete")
    public ResponseEntity<String> deleteMessage(@RequestBody(required = false) String body, HttpServletRequest request) {
        return proxy(HttpMethod.POST, "message/delete", request, body);
    }

    /** 成员列表 */
    @GetMapping("/members")
    public ResponseEntity<String> members(HttpServletRequest request) {
        return proxy(HttpMethod.GET, "members", request, null);
    }

    /** 成员禁言 */
    @PostMapping("/member/mute")
    public ResponseEntity<String> muteMember(@RequestBody(required = false) String body, HttpServletRequest request) {
        return proxy(HttpMethod.POST, "member/mute", request, body);
    }

    /** 成员解除禁言 */
    @PostMapping("/member/unmute")
    public ResponseEntity<String> unmuteMember(@RequestBody(required = false) String body, HttpServletRequest request) {
        return proxy(HttpMethod.POST, "member/unmute", request, body);
    }

    /** 成员封禁 */
    @PostMapping("/member/ban")
    public ResponseEntity<String> banMember(@RequestBody(required = false) String body, HttpServletRequest request) {
        return proxy(HttpMethod.POST, "member/ban", request, body);
    }

    /** 成员解封 */
    @PostMapping("/member/unban")
    public ResponseEntity<String> unbanMember(@RequestBody(required = false) String body, HttpServletRequest request) {
        return proxy(HttpMethod.POST, "member/unban", request, body);
    }

    /** 成员踢出 */
    @PostMapping("/member/kick")
    public ResponseEntity<String> kickMember(@RequestBody(required = false) String body, HttpServletRequest request) {
        return proxy(HttpMethod.POST, "member/kick", request, body);
    }

    /**
     * 统一转发：query 原样带上，POST 请求体原样带上，聊天服务的状态码与响应体原样返回。
     * 只有「密钥未配置」和「连不上 / 超时」两种情况改写为统一业务错误。
     */
    private ResponseEntity<String> proxy(HttpMethod method, String subPath, HttpServletRequest request, String body) {
        String token = chatAdminToken == null ? "" : chatAdminToken.trim();
        if (token.isEmpty()) {
            log.warn("聊天管理接口未配置密钥：{} {}", method, subPath);
            return json(Result.error("聊天服务未配置"));
        }
        String query = request.getQueryString();
        String url = trimTrailingSlash(chatBaseUrl) + TARGET_PREFIX + subPath + (query == null ? "" : "?" + query);
        HttpHeaders headers = new HttpHeaders();
        headers.set("X-Chat-Admin-Token", token);
        headers.setContentType(MediaType.APPLICATION_JSON);
        try {
            ResponseEntity<String> response = restTemplate.exchange(
                    url, method, new HttpEntity<>(body, headers), String.class);
            MediaType contentType = response.getHeaders().getContentType();
            return ResponseEntity.status(response.getStatusCode())
                    .contentType(contentType == null ? MediaType.APPLICATION_JSON : contentType)
                    .body(normalizeChatBody(response.getBody()));
        } catch (RestClientException e) {
            // 连接失败、超时、聊天服务返回非法响应都归为不可用，避免把内部地址暴露给前端
            log.warn("聊天服务调用失败：{} {} - {}", method, url, e.getMessage());
            return json(Result.error("聊天服务不可用"));
        }
    }

    /**
     * 聊天服务成功码是 0，博客前端拦截器按 code=200 判成功。
     * 这里只把 code=0 改写为统一成功结构，其余（非 0 错误码、非 JSON、缺 code 字段）原样返回，
     * HTTP 状态码与 data 结构保持不变。
     */
    private String normalizeChatBody(String body) {
        if (body == null || body.isEmpty()) {
            return body;
        }
        try {
            JsonNode node = objectMapper.readTree(body);
            if (node == null || !node.isObject() || !node.has("code") || !node.get("code").isNumber()
                    || node.get("code").asInt() != 0) {
                return body;
            }
            ObjectNode normalized = objectMapper.createObjectNode();
            normalized.put("code", 200);
            normalized.put("message", "操作成功");
            normalized.set("data", node.get("data"));
            return objectMapper.writeValueAsString(normalized);
        } catch (Exception e) {
            // 不是合法 JSON（例如流式或文件下载响应）就不要改写，按原样透传
            return body;
        }
    }

    /** 统一业务错误：沿用 HTTP 200 + code 的约定，与前端拦截器一致 */
    private ResponseEntity<String> json(Result<Void> result) {
        MediaType type = MediaType.APPLICATION_JSON;
        try {
            return ResponseEntity.ok().contentType(type).body(objectMapper.writeValueAsString(result));
        } catch (Exception e) {
            return ResponseEntity.ok().contentType(type).body("{\"code\":500,\"message\":\"聊天服务不可用\",\"data\":null}");
        }
    }

    private String trimTrailingSlash(String base) {
        String value = base == null ? "" : base.trim();
        while (value.endsWith("/")) {
            value = value.substring(0, value.length() - 1);
        }
        return value;
    }
}
