package com.jsnws.server.common;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.Base64;

/**
 * 轻量 HMAC-SHA256 token：base64url(userId.expireAt.passwordFingerprint) + "." + base64url(signature)
 * 无状态，不需要服务端存储。
 * <p>
 * passwordFingerprint 是当前密码密文的 HMAC，密码一旦修改指纹即变化，旧 token 自动失效；
 * 账号被禁用时由鉴权拦截器额外校验 user_status。
 */
@Component
public class TokenUtil {

    /** 历史默认密钥：一旦检测到仍在使用则拒绝启动 */
    public static final String INSECURE_DEFAULT_SECRET = "jsnws-blog-token-secret-2026";

    @Value("${jsnws.token-secret:}")
    private String secret;

    @Value("${jsnws.token-expire}")
    private long expire;

    /**
     * 启动时校验签名密钥：未配置或仍为默认值直接失败，避免用可预测密钥签发 token。
     */
    @PostConstruct
    public void validateSecret() {
        String value = secret == null ? "" : secret.trim();
        if (value.isEmpty()) {
            throw new IllegalStateException(
                    "缺少 token 签名密钥：请通过环境变量 JSNWS_TOKEN_SECRET 配置 jsnws.token-secret");
        }
        if (INSECURE_DEFAULT_SECRET.equals(value)) {
            throw new IllegalStateException(
                    "token 签名密钥不能使用默认值：请通过环境变量 JSNWS_TOKEN_SECRET 配置独立的高强度密钥");
        }
    }

    /**
     * 生成 token。password 为用户当前密码密文，用于生成随密码变化而变化的指纹。
     */
    public String create(Long userId, String password) {
        long expireAt = System.currentTimeMillis() + expire;
        String payload = userId + "." + expireAt + "." + fingerprint(password);
        String head = Base64.getUrlEncoder().withoutPadding()
                .encodeToString(payload.getBytes(StandardCharsets.UTF_8));
        return head + "." + sign(head);
    }

    /**
     * 校验 token，有效返回 userId，无效返回 null
     */
    public Long verify(String token) {
        TokenPayload payload = verifyPayload(token);
        return payload == null ? null : payload.getUserId();
    }

    /**
     * 校验 token 并返回载荷。签名、有效期或格式任一不合法都返回 null。
     */
    public TokenPayload verifyPayload(String token) {
        if (token == null || token.isEmpty()) {
            return null;
        }
        int index = token.indexOf('.');
        if (index <= 0 || index == token.length() - 1) {
            return null;
        }
        String head = token.substring(0, index);
        String signPart = token.substring(index + 1);
        if (!constantTimeEquals(signPart, sign(head))) {
            return null;
        }
        try {
            String payload = new String(Base64.getUrlDecoder().decode(head), StandardCharsets.UTF_8);
            String[] parts = payload.split("\\.");
            // 旧 token 只有 userId.expireAt，没有密码指纹，统一视为失效，强制重新登录
            if (parts.length != 3) {
                return null;
            }
            long expireAt = Long.parseLong(parts[1]);
            if (System.currentTimeMillis() > expireAt) {
                return null;
            }
            return new TokenPayload(Long.parseLong(parts[0]), parts[2]);
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * 判断 token 中的密码指纹是否与当前密码匹配（常量时间比较）。
     */
    public boolean matchesPassword(String tokenFingerprint, String password) {
        return constantTimeEquals(fingerprint(password), tokenFingerprint);
    }

    /**
     * 密码指纹：用 token 密钥对密码密文做 HMAC，避免指纹可直接被离线枚举。
     */
    public String fingerprint(String password) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] digest = mac.doFinal((password == null ? "" : password).getBytes(StandardCharsets.UTF_8));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(Arrays.copyOf(digest, 16));
        } catch (Exception e) {
            throw new ApiException("token 签名失败");
        }
    }

    private String sign(String head) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return Base64.getUrlEncoder().withoutPadding()
                    .encodeToString(mac.doFinal(head.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new ApiException("token 签名失败");
        }
    }

    private boolean constantTimeEquals(String left, String right) {
        if (left == null || right == null) {
            return false;
        }
        return MessageDigest.isEqual(left.getBytes(StandardCharsets.UTF_8), right.getBytes(StandardCharsets.UTF_8));
    }

    /** 校验通过后的 token 载荷 */
    public static class TokenPayload {
        private final Long userId;
        private final String passwordFingerprint;

        public TokenPayload(Long userId, String passwordFingerprint) {
            this.userId = userId;
            this.passwordFingerprint = passwordFingerprint;
        }

        public Long getUserId() {
            return userId;
        }

        public String getPasswordFingerprint() {
            return passwordFingerprint;
        }
    }
}
