package com.vates.server.ws;

import com.vates.server.common.TokenUtil;
import com.vates.server.entity.SysUser;
import com.vates.server.mapper.SysUserMapper;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.server.HandshakeInterceptor;

import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;

/**
 * WebSocket 握手鉴权：浏览器无法自定义请求头，token 通过 ?token= 传入，
 * 与 REST 一样走 TokenUtil 校验（签名、有效期、密码指纹、账号状态）。
 */
@Component
public class ChatHandshakeInterceptor implements HandshakeInterceptor {

    private final TokenUtil tokenUtil;
    private final SysUserMapper userMapper;

    public ChatHandshakeInterceptor(TokenUtil tokenUtil, SysUserMapper userMapper) {
        this.tokenUtil = tokenUtil;
        this.userMapper = userMapper;
    }

    @Override
    public boolean beforeHandshake(ServerHttpRequest request, ServerHttpResponse response,
                                   WebSocketHandler wsHandler, Map<String, Object> attributes) {
        String token = tokenOf(request.getURI());
        TokenUtil.TokenPayload payload = tokenUtil.verifyPayload(token);
        if (payload == null) {
            response.setStatusCode(HttpStatus.UNAUTHORIZED);
            return false;
        }
        SysUser user = userMapper.selectById(payload.getUserId());
        if (user == null || Boolean.FALSE.equals(user.getUserStatus())
                || !tokenUtil.matchesPassword(payload.getPasswordFingerprint(), user.getPassword())) {
            response.setStatusCode(HttpStatus.UNAUTHORIZED);
            return false;
        }
        attributes.put(ChatWebSocketHandler.ATTR_SYS_USER_ID, user.getId());
        return true;
    }

    @Override
    public void afterHandshake(ServerHttpRequest request, ServerHttpResponse response,
                               WebSocketHandler wsHandler, Exception exception) {
        // 无需额外处理
    }

    private String tokenOf(URI uri) {
        if (uri == null || uri.getQuery() == null) {
            return "";
        }
        for (String part : uri.getQuery().split("&")) {
            if (part.startsWith("token=")) {
                return URLDecoder.decode(part.substring("token=".length()), StandardCharsets.UTF_8);
            }
        }
        return "";
    }
}
