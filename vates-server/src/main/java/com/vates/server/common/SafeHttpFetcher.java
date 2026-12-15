package com.vates.server.common;

import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.InetAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Locale;

/**
 * 对外部地址的安全抓取（评论者卡片：个人网站在线状态 / RSS）。
 * <p>
 * SSRF 防护：
 * 1. 只允许 http/https 绝对地址，拒绝 userInfo、空 host；
 * 2. 解析域名后逐个校验 IP，内网 / 回环 / 链路本地 / 保留 / 组播地址一律拒绝；
 * 3. 手动跟随重定向，最多 3 跳，每一跳都重新做协议与地址校验；
 * 4. 连接与读取超时均受控；
 * 5. 响应体读取有上限，避免被超大响应拖垮内存。
 * <p>
 * 所有失败都静默返回 null，由调用方按「未知 / 离线」降级，不把异常抛给前台。
 */
@Component
public class SafeHttpFetcher {

    /** 最多跟随的重定向次数 */
    private static final int MAX_REDIRECTS = 3;
    /** 网站状态探测超时 */
    public static final Duration DEFAULT_TIMEOUT = Duration.ofSeconds(4);
    /** 默认响应体上限 512KB */
    public static final int DEFAULT_MAX_BYTES = 512 * 1024;

    private static final String USER_AGENT = "Mozilla/5.0 (compatible; vates-commenter-card)";

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(3))
            .followRedirects(HttpClient.Redirect.NEVER)
            .build();

    /** 抓取结果：status 为最终响应码；body 仅在 readBody=true 且 2xx 时非空 */
    public static class FetchResult {
        private final int status;
        private final byte[] body;

        FetchResult(int status, byte[] body) {
            this.status = status;
            this.body = body;
        }

        public int getStatus() {
            return status;
        }

        public byte[] getBody() {
            return body;
        }

        /** 2xx / 3xx 都视为站点在线（与产品约定一致） */
        public boolean isOnline() {
            return status >= 200 && status < 400;
        }
    }

    /**
     * 校验用户填写的个人网站地址：只允许 http/https 绝对地址。
     * 空值返回 null；非法时抛 IllegalArgumentException，由业务层转换成前台提示。
     */
    public static String validateWebsite(String raw) {
        if (raw == null) {
            return null;
        }
        String value = raw.trim();
        if (value.isEmpty()) {
            return null;
        }
        if (value.length() > 255) {
            throw new IllegalArgumentException("个人网站地址不能超过 255 个字符！");
        }
        if (value.chars().anyMatch(Character::isWhitespace)) {
            throw new IllegalArgumentException("个人网站地址不能包含空格！");
        }
        URI uri;
        try {
            uri = new URI(value);
        } catch (Exception e) {
            throw new IllegalArgumentException("个人网站地址格式不正确！");
        }
        String scheme = uri.getScheme();
        if (scheme == null || !("http".equalsIgnoreCase(scheme) || "https".equalsIgnoreCase(scheme))) {
            throw new IllegalArgumentException("个人网站只支持 http:// 或 https:// 地址！");
        }
        if (uri.getUserInfo() != null) {
            throw new IllegalArgumentException("个人网站地址不能包含账号密码信息！");
        }
        if (uri.getHost() == null || uri.getHost().trim().isEmpty()) {
            throw new IllegalArgumentException("个人网站地址缺少有效域名！");
        }
        return value;
    }

    /** 是否为可安全抓取的公网 http(s) 地址（不抛异常） */
    public static boolean isSafeHttpUrl(String url) {
        if (url == null) {
            return false;
        }
        try {
            URI uri = URI.create(url.trim());
            if (!isAllowedUri(uri) || uri.getUserInfo() != null) {
                return false;
            }
            return resolvesToPublicAddress(uri.getHost());
        } catch (Exception e) {
            return false;
        }
    }

    /** 抓取 URL，失败返回 null；readBody=false 时只取响应状态，不读取正文 */
    public FetchResult fetch(String url, boolean readBody, int maxBytes, Duration timeout) {
        if (url == null) {
            return null;
        }
        String current = url.trim();
        for (int hop = 0; hop <= MAX_REDIRECTS; hop++) {
            try {
                URI uri = URI.create(current);
                if (!isAllowedUri(uri) || uri.getUserInfo() != null) {
                    return null;
                }
                if (!resolvesToPublicAddress(uri.getHost())) {
                    return null;
                }
                HttpRequest request = HttpRequest.newBuilder(uri)
                        .timeout(timeout)
                        .header("User-Agent", USER_AGENT)
                        .header("Accept", "text/html,application/xhtml+xml,application/xml,"
                                + "application/rss+xml,application/atom+xml;q=0.9,*/*;q=0.5")
                        .GET()
                        .build();
                HttpResponse<InputStream> response = httpClient.send(request,
                        HttpResponse.BodyHandlers.ofInputStream());
                int status = response.statusCode();
                if (status >= 300 && status < 400) {
                    String location = response.headers().firstValue("Location").orElse(null);
                    closeQuietly(response.body());
                    if (location == null || location.trim().isEmpty()) {
                        return new FetchResult(status, null);
                    }
                    current = uri.resolve(location.trim()).toString();
                    continue;
                }
                byte[] body = null;
                if (readBody && status >= 200 && status < 300) {
                    body = readLimited(response.body(), maxBytes);
                } else {
                    closeQuietly(response.body());
                }
                return new FetchResult(status, body);
            } catch (Exception e) {
                return null;
            }
        }
        return null;
    }

    private static boolean isAllowedUri(URI uri) {
        if (uri == null || uri.getScheme() == null) {
            return false;
        }
        String scheme = uri.getScheme().toLowerCase(Locale.ROOT);
        return ("http".equals(scheme) || "https".equals(scheme))
                && uri.getHost() != null && !uri.getHost().trim().isEmpty();
    }

    /** 域名解析后所有地址都必须是公网地址；DNS 失败按不安全处理 */
    private static boolean resolvesToPublicAddress(String host) {
        if (host == null) {
            return false;
        }
        String value = host.trim().toLowerCase(Locale.ROOT);
        if ("localhost".equals(value) || value.endsWith(".localhost")
                || value.endsWith(".local") || value.endsWith(".internal")
                || "metadata.google.internal".equals(value)) {
            return false;
        }
        try {
            InetAddress[] addresses = InetAddress.getAllByName(value);
            if (addresses == null || addresses.length == 0) {
                return false;
            }
            for (InetAddress address : addresses) {
                if (!isPublicAddress(address)) {
                    return false;
                }
            }
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    /** 公网地址判定：回环、内网、链路本地、保留、组播、CGNAT 等全部拒绝 */
    private static boolean isPublicAddress(InetAddress address) {
        if (address == null) {
            return false;
        }
        if (address.isAnyLocalAddress() || address.isLoopbackAddress()
                || address.isLinkLocalAddress() || address.isSiteLocalAddress()
                || address.isMulticastAddress()) {
            return false;
        }
        byte[] bytes = address.getAddress();
        if (bytes.length == 4) {
            int first = bytes[0] & 0xff;
            int second = bytes[1] & 0xff;
            if (first == 0 || first == 10 || first == 127) {
                return false;
            }
            if (first == 169 && second == 254) {
                return false;
            }
            if (first == 172 && second >= 16 && second <= 31) {
                return false;
            }
            if (first == 192 && (second == 168 || second == 0)) {
                return false;
            }
            if (first == 198 && (second == 18 || second == 19)) {
                return false;
            }
            if (first == 100 && second >= 64 && second <= 127) {
                return false;
            }
            // 224+ 为组播 / 保留 / 广播
            return first < 224;
        }
        if (bytes.length == 16) {
            int first = bytes[0] & 0xff;
            // fc00::/7 唯一本地地址
            if ((first & 0xfe) == 0xfc) {
                return false;
            }
            return true;
        }
        return false;
    }

    /** 按上限读取响应体，超出部分直接丢弃，避免超大响应占用内存 */
    private static byte[] readLimited(InputStream input, int maxBytes) {
        if (input == null) {
            return null;
        }
        int limit = maxBytes > 0 ? maxBytes : DEFAULT_MAX_BYTES;
        try (InputStream in = input) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[8192];
            int total = 0;
            int len;
            while ((len = in.read(buffer)) != -1) {
                if (total + len > limit) {
                    int remain = limit - total;
                    if (remain > 0) {
                        out.write(buffer, 0, remain);
                    }
                    break;
                }
                out.write(buffer, 0, len);
                total += len;
            }
            return out.toByteArray();
        } catch (Exception e) {
            return null;
        }
    }

    private static void closeQuietly(InputStream input) {
        if (input != null) {
            try {
                input.close();
            } catch (Exception ignored) {
            }
        }
    }

    /** 把字节按 UTF-8 粗略解码，供 XML/HTML 解析前的特征判断 */
    public static String asText(byte[] body) {
        if (body == null) {
            return "";
        }
        return new String(body, StandardCharsets.UTF_8);
    }
}
