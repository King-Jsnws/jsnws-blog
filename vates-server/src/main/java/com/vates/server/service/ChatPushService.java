package com.vates.server.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.vates.server.chat.ChatPresence;
import com.vates.server.common.ApiException;
import com.vates.server.dto.ChatExtraDtos;
import com.vates.server.entity.ChatPushSubscription;
import com.vates.server.mapper.ChatPushSubscriptionMapper;
import com.vates.server.mapper.ChatRoomMemberMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.Cipher;
import javax.crypto.KeyAgreement;
import javax.crypto.Mac;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.io.File;
import java.math.BigInteger;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.security.AlgorithmParameters;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.SecureRandom;
import java.security.Signature;
import java.security.interfaces.ECPrivateKey;
import java.security.interfaces.ECPublicKey;
import java.security.spec.ECGenParameterSpec;
import java.security.spec.ECParameterSpec;
import java.security.spec.ECPoint;
import java.security.spec.ECPublicKeySpec;
import java.security.spec.PKCS8EncodedKeySpec;
import java.time.Duration;
import java.util.Arrays;
import java.util.Base64;
import java.util.Date;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * 标准 Web Push（VAPID + aes128gcm，RFC 8030 / 8291 / 8292）：
 * - 订阅信息落库，支持 mentions（仅 @ 与回复）与 all（全部房间消息）两种范围；
 * - 站点离线（WebSocket 不在线）的用户才会收到推送，避免与页面内通知重复；
 * - 推送在后台线程执行，失败只记日志，不影响聊天主流程。
 *
 * 注意：浏览器推送最终由 FCM 等推送服务投递，部署环境需要可访问对应外网；
 * 无法访问时仍可用页面内通知，/chat/push/crypto-check 可独立校验加密链路。
 */
@Service
public class ChatPushService {

    private static final Logger log = LoggerFactory.getLogger(ChatPushService.class);
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final Base64.Encoder URL_ENCODER = Base64.getUrlEncoder().withoutPadding();
    private static final Base64.Decoder URL_DECODER = Base64.getUrlDecoder();
    private static final ExecutorService EXECUTOR = Executors.newFixedThreadPool(2, runnable -> {
        Thread thread = new Thread(runnable, "chat-push");
        thread.setDaemon(true);
        return thread;
    });

    private final ChatPushSubscriptionMapper subscriptionMapper;
    private final ChatRoomMemberMapper memberMapper;
    private final ChatPresence presence;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(6))
            .build();

    @Value("${vates.upload-base-dir:./resource}")
    private String uploadBaseDir;

    @Value("${vates.push.subject:mailto:admin@vates.local}")
    private String pushSubject;

    @Value("${vates.push.vapid-private-key:}")
    private String configuredPrivateKey;

    @Value("${vates.push.vapid-public-key:}")
    private String configuredPublicKey;

    private volatile KeyPair keyPair;
    private volatile String publicKey;

    public ChatPushService(ChatPushSubscriptionMapper subscriptionMapper,
                           ChatRoomMemberMapper memberMapper, ChatPresence presence,
                           ObjectMapper objectMapper) {
        this.subscriptionMapper = subscriptionMapper;
        this.memberMapper = memberMapper;
        this.presence = presence;
        this.objectMapper = objectMapper;
    }

    /* ---------------- 订阅管理 ---------------- */

    public ChatExtraDtos.PushKeys keys() {
        ChatExtraDtos.PushKeys keys = new ChatExtraDtos.PushKeys();
        keys.publicKey = publicKey();
        keys.configured = true;
        return keys;
    }

    public ChatExtraDtos.PushStatus subscribe(String userId, ChatExtraDtos.PushSubscribeRequest request,
                                              String userAgent) {
        if (request == null || request.endpoint == null || request.endpoint.isBlank()
                || request.p256dh == null || request.auth == null) {
            throw new ApiException("订阅信息不完整");
        }
        String scope = "all".equals(request.scope) ? "all" : "mentions";
        ChatPushSubscription existing = subscriptionMapper.selectOne(new QueryWrapper<ChatPushSubscription>()
                .eq("endpoint", request.endpoint).last("LIMIT 1"));
        if (existing == null) {
            existing = new ChatPushSubscription();
            existing.setUserId(userId);
            existing.setEndpoint(request.endpoint);
            existing.setP256dh(request.p256dh);
            existing.setAuth(request.auth);
            existing.setScope(scope);
            existing.setUserAgent(trim(userAgent, 240));
            existing.setCreateTime(new Date());
            subscriptionMapper.insert(existing);
        } else {
            existing.setUserId(userId);
            existing.setP256dh(request.p256dh);
            existing.setAuth(request.auth);
            existing.setScope(scope);
            existing.setUserAgent(trim(userAgent, 240));
            subscriptionMapper.updateById(existing);
        }
        return status(userId);
    }

    public ChatExtraDtos.PushStatus unsubscribe(String userId, String endpoint) {
        if (endpoint != null && !endpoint.isBlank()) {
            subscriptionMapper.delete(new QueryWrapper<ChatPushSubscription>()
                    .eq("user_id", userId).eq("endpoint", endpoint));
        }
        return status(userId);
    }

    public ChatExtraDtos.PushStatus status(String userId) {
        ChatExtraDtos.PushStatus status = new ChatExtraDtos.PushStatus();
        status.supported = true;
        List<ChatPushSubscription> rows = subscriptionMapper.selectList(
                new QueryWrapper<ChatPushSubscription>().eq("user_id", userId));
        status.devices = rows.size();
        status.subscribed = !rows.isEmpty();
        status.scope = rows.isEmpty() ? "mentions" : rows.get(0).getScope();
        status.message = rows.isEmpty() ? "尚未订阅离线推送" : "已订阅 " + rows.size() + " 个设备";
        return status;
    }

    /* ---------------- 发送 ---------------- */

    public ChatExtraDtos.PushTestResult test(String userId) {
        ChatExtraDtos.PushTestResult result = new ChatExtraDtos.PushTestResult();
        List<ChatPushSubscription> rows = subscriptionMapper.selectList(
                new QueryWrapper<ChatPushSubscription>().eq("user_id", userId));
        result.devices = rows.size();
        if (rows.isEmpty()) {
            result.message = "当前账号还没有推送订阅";
            return result;
        }
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("title", "Vates Chat · 推送测试");
        payload.put("body", "如果你看到这条通知，说明离线推送链路已打通。");
        payload.put("url", "/chat/");
        payload.put("tag", "chat-test");
        for (ChatPushSubscription row : rows) {
            if (sendOne(row, payload)) {
                result.delivered += 1;
            } else {
                result.failed += 1;
            }
        }
        result.message = result.delivered > 0 ? "测试推送已投递"
                : "投递失败：请检查浏览器推送服务（FCM）网络连通性";
        return result;
    }

    /**
     * 新消息触发：@ 到的成员、被回复的成员立即异步推送；
     * scope=all 的订阅者在该房间且当前离线时也会收到。
     */
    public void notifyMessage(String roomId, String senderId, String senderName, String roomName,
                              String messageId, String preview, List<String> mentionIds,
                              String replyToUserId) {
        Set<String> targets = new HashSet<>();
        if (mentionIds != null) {
            targets.addAll(mentionIds);
        }
        if (replyToUserId != null && !replyToUserId.isBlank()) {
            targets.add(replyToUserId);
        }
        targets.remove(senderId);

        Map<String, ChatPushSubscription> perUser = new LinkedHashMap<>();
        for (String userId : targets) {
            for (ChatPushSubscription row : subscriptions(userId)) {
                perUser.putIfAbsent(userId + "@" + row.getId(), row);
            }
        }
        for (ChatPushSubscription row : subscriptionMapper.selectList(
                new QueryWrapper<ChatPushSubscription>().eq("scope", "all"))) {
            if (row.getUserId().equals(senderId) || presence.isOnline(row.getUserId())) {
                continue;
            }
            if (memberMapper.selectCount(new QueryWrapper<com.vates.server.entity.ChatRoomMember>()
                    .eq("room_id", roomId).eq("user_id", row.getUserId())) == 0) {
                continue;
            }
            perUser.putIfAbsent(row.getUserId() + "@" + row.getId(), row);
        }

        for (ChatPushSubscription row : perUser.values()) {
            if (presence.isOnline(row.getUserId())) {
                continue;
            }
            boolean mention = mentionIds != null && mentionIds.contains(row.getUserId());
            boolean reply = replyToUserId != null && replyToUserId.equals(row.getUserId());
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("title", mention ? senderName + " 提到了你"
                    : reply ? senderName + " 回复了你" : senderName + " 在「" + roomName + "」发言");
            payload.put("body", preview);
            payload.put("url", "/chat/?room=" + roomId + "&message=" + messageId);
            payload.put("tag", "chat-" + messageId);
            payload.put("roomId", roomId);
            CompletableFuture.runAsync(() -> sendOne(row, payload), EXECUTOR);
        }
    }

    private List<ChatPushSubscription> subscriptions(String userId) {
        return subscriptionMapper.selectList(
                new QueryWrapper<ChatPushSubscription>().eq("user_id", userId));
    }

    private boolean sendOne(ChatPushSubscription row, Map<String, Object> payload) {
        try {
            String json = objectMapper.writeValueAsString(payload);
            byte[] body = encrypt(json.getBytes(StandardCharsets.UTF_8), row.getP256dh(), row.getAuth());
            String endpoint = row.getEndpoint();
            String authorization = "vapid t=" + vapidToken(endpoint) + ", k=" + publicKey();
            HttpRequest request = HttpRequest.newBuilder(URI.create(endpoint))
                    .timeout(Duration.ofSeconds(8))
                    .header("Authorization", authorization)
                    .header("Content-Encoding", "aes128gcm")
                    .header("Content-Type", "application/octet-stream")
                    .header("TTL", "86400")
                    .header("Urgency", "normal")
                    .POST(HttpRequest.BodyPublishers.ofByteArray(body))
                    .build();
            HttpResponse<Void> response = httpClient.send(request, HttpResponse.BodyHandlers.discarding());
            int code = response.statusCode();
            if (code >= 200 && code < 300) {
                return true;
            }
            if (code == 404 || code == 410) {
                subscriptionMapper.deleteById(row.getId());
                log.info("推送订阅已失效，已清理 user={} status={}", row.getUserId(), code);
            } else {
                log.warn("Web Push 投递失败 user={} status={}", row.getUserId(), code);
            }
            return false;
        } catch (Exception error) {
            log.warn("Web Push 投递异常 user={}: {}", row.getUserId(), error.getMessage());
            return false;
        }
    }

    /* ---------------- 加密与签名 ---------------- */

    /** 自检：用临时客户端密钥走一遍 aes128gcm 加密/解密，验证推送载荷链路 */
    public ChatExtraDtos.PushCryptoCheck cryptoCheck() {
        ChatExtraDtos.PushCryptoCheck check = new ChatExtraDtos.PushCryptoCheck();
        try {
            KeyPair client = generateKeyPair();
            byte[] clientPublic = rawPublicKey((ECPublicKey) client.getPublic());
            byte[] authSecret = new byte[16];
            RANDOM.nextBytes(authSecret);
            String payload = "{\"title\":\"crypto-check\",\"body\":\"vates chat\"}";
            byte[] body = encrypt(payload.getBytes(StandardCharsets.UTF_8),
                    URL_ENCODER.encodeToString(clientPublic), URL_ENCODER.encodeToString(authSecret));
            check.encryption = body.length > 86;
            String decrypted = decrypt(body, (ECPrivateKey) client.getPrivate(), clientPublic, authSecret);
            check.decryption = payload.equals(decrypted);
            check.publicKey = publicKey();
            check.message = check.encryption && check.decryption ? "aes128gcm 加解密通过" : "加解密校验失败";
        } catch (Exception error) {
            check.message = "自检失败：" + error.getMessage();
        }
        return check;
    }

    private byte[] encrypt(byte[] plaintext, String p256dh, String authBase64) throws Exception {
        byte[] uaPublic = URL_DECODER.decode(p256dh);
        byte[] authSecret = URL_DECODER.decode(authBase64);
        if (uaPublic.length != 65 || authSecret.length != 16) {
            throw new IllegalArgumentException("订阅密钥长度不正确");
        }
        KeyPair ephemeral = generateKeyPair();
        byte[] asPublic = rawPublicKey((ECPublicKey) ephemeral.getPublic());

        KeyAgreement agreement = KeyAgreement.getInstance("ECDH");
        agreement.init(ephemeral.getPrivate());
        agreement.doPhase(publicKeyFromRaw(uaPublic), true);
        byte[] shared = agreement.generateSecret();

        byte[] info = concat("WebPush: info\u0000".getBytes(StandardCharsets.UTF_8), uaPublic, asPublic);
        byte[] ikm = hkdf(authSecret, shared, info, 32);
        byte[] prk = hmacSha256(authSecret, ikm);
        byte[] cek = hkdfExpand(prk, "Content-Encoding: aes128gcm\u0000".getBytes(StandardCharsets.UTF_8), 16);
        byte[] nonce = hkdfExpand(prk, "Content-Encoding: nonce\u0000".getBytes(StandardCharsets.UTF_8), 12);

        byte[] salt = new byte[16];
        RANDOM.nextBytes(salt);
        byte[] padded = new byte[plaintext.length + 1];
        System.arraycopy(plaintext, 0, padded, 0, plaintext.length);
        padded[plaintext.length] = 0x02;

        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(cek, "AES"), new GCMParameterSpec(128, nonce));
        byte[] ciphertext = cipher.doFinal(padded);

        byte[] header = new byte[16 + 4 + 1 + 65];
        System.arraycopy(salt, 0, header, 0, 16);
        header[16] = 0x00;
        header[17] = 0x10;
        header[18] = 0x00;
        header[19] = 0x00;
        header[20] = 65;
        System.arraycopy(asPublic, 0, header, 21, 65);
        return concat(header, ciphertext);
    }

    private String decrypt(byte[] body, ECPrivateKey privateKey, byte[] clientPublic, byte[] authSecret) throws Exception {
        byte[] salt = Arrays.copyOfRange(body, 0, 16);
        byte[] asPublic = Arrays.copyOfRange(body, 21, 86);
        byte[] ciphertext = Arrays.copyOfRange(body, 86, body.length);

        KeyAgreement agreement = KeyAgreement.getInstance("ECDH");
        agreement.init(privateKey);
        agreement.doPhase(publicKeyFromRaw(asPublic), true);
        byte[] shared = agreement.generateSecret();

        byte[] info = concat("WebPush: info\u0000".getBytes(StandardCharsets.UTF_8),
                clientPublic, asPublic);
        byte[] ikm = hkdf(authSecret, shared, info, 32);
        byte[] prk = hmacSha256(authSecret, ikm);
        byte[] cek = hkdfExpand(prk, "Content-Encoding: aes128gcm\u0000".getBytes(StandardCharsets.UTF_8), 16);
        byte[] nonce = hkdfExpand(prk, "Content-Encoding: nonce\u0000".getBytes(StandardCharsets.UTF_8), 12);

        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(cek, "AES"), new GCMParameterSpec(128, nonce));
        byte[] padded = cipher.doFinal(ciphertext);
        int end = padded.length;
        while (end > 0 && padded[end - 1] == 0) {
            end -= 1;
        }
        if (end > 0 && padded[end - 1] == 0x02) {
            end -= 1;
        }
        return new String(padded, 0, end, StandardCharsets.UTF_8);
    }

    private String vapidToken(String endpoint) throws Exception {
        URI uri = URI.create(endpoint);
        String aud = uri.getScheme() + "://" + uri.getAuthority();
        ObjectNode header = objectMapper.createObjectNode();
        header.put("typ", "JWT");
        header.put("alg", "ES256");
        ObjectNode claims = objectMapper.createObjectNode();
        claims.put("aud", aud);
        claims.put("exp", System.currentTimeMillis() / 1000 + 12 * 3600);
        claims.put("sub", pushSubject);
        String signingInput = base64Url(objectMapper.writeValueAsBytes(header)) + "."
                + base64Url(objectMapper.writeValueAsBytes(claims));
        Signature signature = Signature.getInstance("SHA256withECDSA");
        signature.initSign(keyPair().getPrivate());
        signature.update(signingInput.getBytes(StandardCharsets.US_ASCII));
        byte[] raw = derToRaw(signature.sign());
        return signingInput + "." + base64Url(raw);
    }

    private byte[] derToRaw(byte[] der) {
        int index = 2;
        if ((der[1] & 0xFF) > 0x80) {
            index = 2 + (der[1] & 0x7F);
        }
        int rLength = der[index + 1] & 0xFF;
        byte[] r = Arrays.copyOfRange(der, index + 2, index + 2 + rLength);
        int sOffset = index + 2 + rLength;
        int sLength = der[sOffset + 1] & 0xFF;
        byte[] s = Arrays.copyOfRange(der, sOffset + 2, sOffset + 2 + sLength);
        byte[] raw = new byte[64];
        copyFixed(r, raw, 0);
        copyFixed(s, raw, 32);
        return raw;
    }

    private void copyFixed(byte[] value, byte[] target, int offset) {
        int start = 0;
        while (start < value.length - 1 && value[start] == 0) {
            start += 1;
        }
        int length = value.length - start;
        if (length > 32) {
            start += length - 32;
            length = 32;
        }
        System.arraycopy(value, start, target, offset + 32 - length, length);
    }

    private byte[] hkdf(byte[] salt, byte[] ikm, byte[] info, int length) throws Exception {
        byte[] prk = hmacSha256(salt, ikm);
        return hkdfExpand(prk, info, length);
    }

    private byte[] hkdfExpand(byte[] prk, byte[] info, int length) throws Exception {
        byte[] output = new byte[length];
        byte[] previous = new byte[0];
        int offset = 0;
        int counter = 1;
        while (offset < length) {
            byte[] data = concat(previous, info, new byte[]{(byte) counter});
            previous = hmacSha256(prk, data);
            int copy = Math.min(previous.length, length - offset);
            System.arraycopy(previous, 0, output, offset, copy);
            offset += copy;
            counter += 1;
        }
        return output;
    }

    private byte[] hmacSha256(byte[] key, byte[] data) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(key.length == 0 ? new byte[1] : key, "HmacSHA256"));
        return mac.doFinal(data);
    }

    private byte[] concat(byte[]... parts) {
        int total = 0;
        for (byte[] part : parts) {
            total += part.length;
        }
        byte[] result = new byte[total];
        int offset = 0;
        for (byte[] part : parts) {
            System.arraycopy(part, 0, result, offset, part.length);
            offset += part.length;
        }
        return result;
    }

    private KeyPair generateKeyPair() throws Exception {
        KeyPairGenerator generator = KeyPairGenerator.getInstance("EC");
        generator.initialize(new ECGenParameterSpec("secp256r1"));
        return generator.generateKeyPair();
    }

    private PublicKey publicKeyFromRaw(byte[] raw) throws Exception {
        AlgorithmParameters parameters = AlgorithmParameters.getInstance("EC");
        parameters.init(new ECGenParameterSpec("secp256r1"));
        ECParameterSpec spec = parameters.getParameterSpec(ECParameterSpec.class);
        BigInteger x = new BigInteger(1, Arrays.copyOfRange(raw, 1, 33));
        BigInteger y = new BigInteger(1, Arrays.copyOfRange(raw, 33, 65));
        return KeyFactory.getInstance("EC").generatePublic(new ECPublicKeySpec(new ECPoint(x, y), spec));
    }

    private byte[] rawPublicKey(ECPublicKey key) {
        byte[] x = fixed32(key.getW().getAffineX());
        byte[] y = fixed32(key.getW().getAffineY());
        byte[] raw = new byte[65];
        raw[0] = 0x04;
        System.arraycopy(x, 0, raw, 1, 32);
        System.arraycopy(y, 0, raw, 33, 32);
        return raw;
    }

    private byte[] fixed32(BigInteger value) {
        byte[] bytes = value.toByteArray();
        byte[] result = new byte[32];
        int length = Math.min(bytes.length, 32);
        System.arraycopy(bytes, bytes.length - length, result, 32 - length, length);
        return result;
    }

    /* ---------------- 密钥 ---------------- */

    private String publicKey() {
        keyPair();
        return publicKey;
    }

    private KeyPair keyPair() {
        if (keyPair != null) {
            return keyPair;
        }
        synchronized (this) {
            if (keyPair != null) {
                return keyPair;
            }
            try {
                KeyPair pair;
                if (configuredPrivateKey != null && !configuredPrivateKey.isBlank()) {
                    byte[] encoded = Base64.getDecoder().decode(configuredPrivateKey);
                    PrivateKey privateKey = KeyFactory.getInstance("EC")
                            .generatePrivate(new PKCS8EncodedKeySpec(encoded));
                    pair = new KeyPair(derivePublicKey((ECPrivateKey) privateKey), privateKey);
                } else {
                    File file = new File(uploadBaseDir, "chat/vapid.json");
                    if (file.exists()) {
                        JsonNode node = objectMapper.readTree(file);
                        byte[] encoded = Base64.getDecoder().decode(node.path("privateKey").asText());
                        PrivateKey privateKey = KeyFactory.getInstance("EC")
                                .generatePrivate(new PKCS8EncodedKeySpec(encoded));
                        pair = new KeyPair(derivePublicKey((ECPrivateKey) privateKey), privateKey);
                    } else {
                        pair = generateKeyPair();
                        file.getParentFile().mkdirs();
                        ObjectNode node = objectMapper.createObjectNode();
                        node.put("privateKey", Base64.getEncoder().encodeToString(pair.getPrivate().getEncoded()));
                        node.put("publicKey", URL_ENCODER.encodeToString(rawPublicKey((ECPublicKey) pair.getPublic())));
                        node.put("createTime", new Date().toString());
                        Files.write(file.toPath(), objectMapper.writerWithDefaultPrettyPrinter()
                                .writeValueAsBytes(node));
                        log.info("已生成 Web Push VAPID 密钥：{}", file.getAbsolutePath());
                    }
                }
                keyPair = pair;
                publicKey = configuredPublicKey != null && !configuredPublicKey.isBlank()
                        ? configuredPublicKey : URL_ENCODER.encodeToString(rawPublicKey((ECPublicKey) pair.getPublic()));
            } catch (Exception error) {
                throw new IllegalStateException("VAPID 密钥初始化失败：" + error.getMessage(), error);
            }
        }
        return keyPair;
    }

    /**
     * 从私钥推导公钥：secp256r1 的基点标量乘法，Java 标准库没有直接 API，
     * 这里用 BouncyCastle 之外的方式——借助 KeyFactory 无法推导，所以私钥文件同时保存公钥。
     * 配置文件只给私钥时要求同时提供公钥。
     */
    private PublicKey derivePublicKey(ECPrivateKey privateKey) throws Exception {
        if (configuredPublicKey != null && !configuredPublicKey.isBlank()) {
            return publicKeyFromRaw(URL_DECODER.decode(configuredPublicKey));
        }
        File file = new File(uploadBaseDir, "chat/vapid.json");
        if (file.exists()) {
            JsonNode node = objectMapper.readTree(file);
            String stored = node.path("publicKey").asText("");
            if (!stored.isBlank()) {
                return publicKeyFromRaw(URL_DECODER.decode(stored));
            }
        }
        throw new IllegalStateException("缺少 VAPID 公钥：请同时配置 VATES_PUSH_VAPID_PUBLIC_KEY");
    }

    private String base64Url(byte[] value) {
        return URL_ENCODER.encodeToString(value);
    }

    private String trim(String value, int max) {
        if (value == null) {
            return "";
        }
        return value.length() > max ? value.substring(0, max) : value;
    }
}
