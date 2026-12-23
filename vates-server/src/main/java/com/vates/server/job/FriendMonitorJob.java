package com.vates.server.job;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.vates.server.entity.Friend;
import com.vates.server.entity.FriendFeedItem;
import com.vates.server.mapper.FriendFeedItemMapper;
import com.vates.server.mapper.FriendMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import javax.xml.parsers.DocumentBuilderFactory;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 友链监测任务：响应时间 + 可用状态、RSS 最近更新。
 * <p>
 * 只探测公网 http(s) 地址；单个站点异常只影响自身，不中断整轮。
 * 探测失败不写任何估算值：响应时间保留上一次成功值，可用状态按“首次失败时间 + 阈值”流转。
 */
@Component
public class FriendMonitorJob {

    private static final Logger log = LoggerFactory.getLogger(FriendMonitorJob.class);
    private static final Pattern IPV4 = Pattern.compile("^172\\.(\\d+)\\..*");

    private static final Pattern HTML_TAG = Pattern.compile("<[^>]+>");
    private static final Pattern WHITESPACE = Pattern.compile("\\s+");

    private final FriendMapper friendMapper;
    private final FriendFeedItemMapper feedItemMapper;
    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();

    @Value("${vates.friend-probe.enabled:true}")
    private boolean probeEnabled;
    @Value("${vates.friend-probe.timeout-ms:5000}")
    private long probeTimeoutMs;
    @Value("${vates.friend-probe.offline-threshold-ms:1800000}")
    private long offlineThresholdMs;

    @Value("${vates.friend-rss.enabled:true}")
    private boolean rssEnabled;
    @Value("${vates.friend-rss.timeout-ms:8000}")
    private long rssTimeoutMs;

    /** 定时任务总开关：与追番同步共用 vates.schedule.enabled，手动 runNow 不受影响 */
    @Value("${vates.schedule.enabled:true}")
    private boolean scheduleEnabled;

    public FriendMonitorJob(FriendMapper friendMapper, FriendFeedItemMapper feedItemMapper) {
        this.friendMapper = friendMapper;
        this.feedItemMapper = feedItemMapper;
    }

    @Scheduled(initialDelayString = "${vates.friend-probe.initial-delay-ms:60000}",
            fixedDelayString = "${vates.friend-probe.interval-ms:1800000}")
    public void scheduledProbe() {
        if (!scheduleEnabled || !probeEnabled) {
            return;
        }
        try {
            probeAll();
        } catch (Exception e) {
            log.error("友链可用性探测任务异常：{}", e.getMessage());
        }
    }

    @Scheduled(initialDelayString = "${vates.friend-rss.initial-delay-ms:120000}",
            fixedDelayString = "${vates.friend-rss.interval-ms:7200000}")
    public void scheduledRss() {
        if (!scheduleEnabled || !rssEnabled) {
            return;
        }
        try {
            refreshAllRss();
        } catch (Exception e) {
            log.error("友链 RSS 任务异常：{}", e.getMessage());
        }
    }

    /** 后台手动触发，返回本轮统计（不影响定时任务） */
    public synchronized Map<String, Object> runNow() {
        Map<String, Object> result = new LinkedHashMap<>();
        if (probeEnabled) {
            result.put("probe", probeAll());
        } else {
            result.put("probe", "disabled");
        }
        if (rssEnabled) {
            result.put("rss", refreshAllRss());
        } else {
            result.put("rss", "disabled");
        }
        return result;
    }

    /** 探测所有已通过友链：真实 GET 首包耗时，失败不写耗时、只记录失败起点 */
    public synchronized Map<String, Integer> probeAll() {
        List<Friend> friends = friendMapper.selectList(new QueryWrapper<Friend>().eq("status", 1));
        Map<String, Integer> stat = new LinkedHashMap<>();
        stat.put("checked", 0);
        stat.put("ok", 0);
        stat.put("failed", 0);
        stat.put("skipped", 0);
        for (Friend friend : friends) {
            if (!isSafeHttpUrl(friend.getUrl())) {
                stat.put("skipped", stat.get("skipped") + 1);
                continue;
            }
            // 人工标记为违规的友链不做自动流转
            if (friend.getHealthStatus() != null && friend.getHealthStatus() == 2) {
                stat.put("skipped", stat.get("skipped") + 1);
                continue;
            }
            stat.put("checked", stat.get("checked") + 1);
            long begin = System.nanoTime();
            try {
                HttpRequest request = HttpRequest.newBuilder(URI.create(friend.getUrl().trim()))
                        .timeout(Duration.ofMillis(probeTimeoutMs))
                        .header("User-Agent", "Mozilla/5.0 (compatible; vates-friend-probe)")
                        .GET()
                        .build();
                HttpResponse<InputStream> response = httpClient.send(request, HttpResponse.BodyHandlers.ofInputStream());
                long cost = (System.nanoTime() - begin) / 1_000_000L;
                try (InputStream body = response.body()) {
                    // 只取响应头，读完即关，避免下载整页
                } catch (Exception ignored) {
                }
                friendMapper.update(null, new UpdateWrapper<Friend>()
                        .eq("id", friend.getId())
                        .set("latency_ms", (int) Math.min(cost, 99999L))
                        .set("latency_checked_at", new Date())
                        .set("health_status", 0)
                        .set("offline_since", null));
                stat.put("ok", stat.get("ok") + 1);
            } catch (Exception e) {
                stat.put("failed", stat.get("failed") + 1);
                markOffline(friend, e);
            }
        }
        log.info("友链探测完成：共 {} 条，成功 {}，失败 {}，跳过 {}", stat.get("checked"), stat.get("ok"),
                stat.get("failed"), stat.get("skipped"));
        return stat;
    }

    /** 失败流转：首次失败只记起点；超过阈值仍未恢复才标记“短暂失联”；成功时自动恢复 */
    private void markOffline(Friend friend, Exception e) {
        Date now = new Date();
        Date since = friend.getOfflineSince();
        if (since == null) {
            friendMapper.update(null, new UpdateWrapper<Friend>()
                    .eq("id", friend.getId())
                    .set("offline_since", now));
            log.warn("友链「{}」探测失败，记录失联起点：{}", friend.getTitle(), e.getMessage());
            return;
        }
        if (now.getTime() - since.getTime() >= offlineThresholdMs
                && (friend.getHealthStatus() == null || friend.getHealthStatus() == 0)) {
            friendMapper.update(null, new UpdateWrapper<Friend>()
                    .eq("id", friend.getId())
                    .set("health_status", 1));
            log.warn("友链「{}」持续失联超过 {} 分钟，标记为短暂失联", friend.getTitle(), offlineThresholdMs / 60000);
        } else {
            log.warn("友链「{}」仍然失联：{}", friend.getTitle(), e.getMessage());
        }
    }

    /** 抓取所有已通过友链的 RSS 最近文章，失败保留旧值不覆盖 */
    public synchronized Map<String, Integer> refreshAllRss() {
        List<Friend> friends = friendMapper.selectList(new QueryWrapper<Friend>().eq("status", 1));
        Map<String, Integer> stat = new LinkedHashMap<>();
        stat.put("checked", 0);
        stat.put("ok", 0);
        stat.put("failed", 0);
        stat.put("skipped", 0);
        stat.put("items", 0);
        for (Friend friend : friends) {
            String rssUrl = friend.getRssUrl();
            if (rssUrl == null || rssUrl.trim().isEmpty() || !isSafeHttpUrl(rssUrl)) {
                stat.put("skipped", stat.get("skipped") + 1);
                continue;
            }
            stat.put("checked", stat.get("checked") + 1);
            int saved = refreshOneRss(friend);
            if (saved >= 0) {
                stat.put("ok", stat.get("ok") + 1);
                stat.put("items", stat.get("items") + saved);
            } else {
                stat.put("failed", stat.get("failed") + 1);
            }
        }
        log.info("友链 RSS 完成：共 {} 条，成功 {}，失败 {}，跳过 {}，入库条目 {}",
                stat.get("checked"), stat.get("ok"), stat.get("failed"), stat.get("skipped"), stat.get("items"));
        return stat;
    }

    /**
     * 抓取单条友链 RSS/Atom 的全部条目并入库。
     * 以 friend_id + guid 去重：已存在的条目更新标题/链接/摘要/时间，新条目插入。
     *
     * @return 本次成功解析的条目数；抓取或解析失败返回 -1（保留库里的旧数据）
     */
    private int refreshOneRss(Friend friend) {
        String rssUrl = friend.getRssUrl().trim();
        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(rssUrl))
                    .timeout(Duration.ofMillis(rssTimeoutMs))
                    .header("User-Agent", "Mozilla/5.0 (compatible; vates-friend-rss)")
                    .GET()
                    .build();
            HttpResponse<byte[]> response = httpClient.send(request, HttpResponse.BodyHandlers.ofByteArray());
            if (response.statusCode() >= 400) {
                log.warn("友链「{}」RSS 返回 {}，保留原值", friend.getTitle(), response.statusCode());
                return -1;
            }
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
            factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
            factory.setExpandEntityReferences(false);
            Document doc = factory.newDocumentBuilder().parse(new ByteArrayInputStream(response.body()));
            doc.getDocumentElement().normalize();

            // RSS 用 item，Atom 用 entry，两者结构不同但都按同一套字段提取
            NodeList nodes = doc.getElementsByTagName("item");
            if (nodes.getLength() == 0) {
                nodes = doc.getElementsByTagName("entry");
            }
            if (nodes.getLength() == 0) {
                log.warn("友链「{}」RSS 未找到任何条目，保留原值", friend.getTitle());
                return -1;
            }

            List<FriendFeedItem> parsed = new ArrayList<>();
            Date newest = null;
            String newestTitle = null;
            for (int i = 0; i < nodes.getLength(); i++) {
                Element node = (Element) nodes.item(i);
                String link = extractLink(node);
                if (link == null || link.isEmpty()) {
                    continue;
                }
                String title = text(node, "title");
                String guid = firstNonEmpty(text(node, "guid"), text(node, "id"), link);
                if (guid == null) {
                    continue;
                }
                String dateText = firstNonEmpty(text(node, "pubDate"), text(node, "published"),
                        text(node, "updated"), text(node, "date"), text(node, "dc:date"));
                Date publishedAt = parseRssDate(dateText);
                if (publishedAt == null) {
                    // 没有可用时间的条目无法排序，跳过而不是伪造当前时间
                    continue;
                }
                String summary = cleanSummary(firstNonEmpty(text(node, "description"), text(node, "summary"),
                        text(node, "content:encoded"), text(node, "content")));

                FriendFeedItem item = new FriendFeedItem();
                item.setFriendId(friend.getId());
                item.setGuid(truncate(guid, 255));
                item.setTitle(truncate(title == null || title.trim().isEmpty() ? "无标题" : title, 500));
                item.setLink(truncate(link, 1000));
                item.setSummary(summary);
                item.setPublishedAt(publishedAt);
                parsed.add(item);

                if (newest == null || publishedAt.after(newest)) {
                    newest = publishedAt;
                    newestTitle = item.getTitle();
                }
            }
            if (parsed.isEmpty()) {
                log.warn("友链「{}」RSS 没有可入库的有效条目，保留原值", friend.getTitle());
                return -1;
            }

            // 一次性取回该友链已有条目，按 guid 比对后更新或新增，避免逐条查询
            List<FriendFeedItem> existing = feedItemMapper.selectList(
                    new QueryWrapper<FriendFeedItem>().eq("friend_id", friend.getId()));
            Map<String, FriendFeedItem> existingByGuid = new HashMap<>();
            for (FriendFeedItem old : existing) {
                existingByGuid.put(old.getGuid(), old);
            }
            Date now = new Date();
            for (FriendFeedItem item : parsed) {
                FriendFeedItem old = existingByGuid.get(item.getGuid());
                if (old == null) {
                    item.setCreateTime(now);
                    feedItemMapper.insert(item);
                } else {
                    old.setTitle(item.getTitle());
                    old.setLink(item.getLink());
                    old.setSummary(item.getSummary());
                    old.setPublishedAt(item.getPublishedAt());
                    feedItemMapper.updateById(old);
                }
            }

            // 友链自己的「最近更新」仍取时间最新的一条，供友链列表展示
            friendMapper.update(null, new UpdateWrapper<Friend>()
                    .eq("id", friend.getId())
                    .set("rss_updated_at", newest)
                    .set("rss_title", truncate(newestTitle, 200)));
            return parsed.size();
        } catch (Exception e) {
            log.warn("友链「{}」RSS 抓取失败，保留原值：{}", friend.getTitle(), e.getMessage());
            return -1;
        }
    }

    /** RSS 的 link 是文本节点，Atom 的 link 在 href 属性上，优先取 rel=alternate */
    private String extractLink(Element node) {
        String direct = text(node, "link");
        if (direct != null) {
            return direct;
        }
        NodeList links = node.getElementsByTagName("link");
        String fallback = null;
        for (int i = 0; i < links.getLength(); i++) {
            Element link = (Element) links.item(i);
            String href = link.getAttribute("href");
            if (href == null || href.trim().isEmpty()) {
                continue;
            }
            String rel = link.getAttribute("rel");
            if (rel == null || rel.trim().isEmpty() || "alternate".equalsIgnoreCase(rel.trim())) {
                return href.trim();
            }
            if (fallback == null) {
                fallback = href.trim();
            }
        }
        return fallback;
    }

    /** 去掉摘要里的 HTML 标签与常见实体，压缩空白后截断，供前端两行展示 */
    private String cleanSummary(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            return null;
        }
        String value = HTML_TAG.matcher(raw).replaceAll(" ");
        value = value.replace("&nbsp;", " ").replace("&amp;", "&").replace("&lt;", "<")
                .replace("&gt;", ">").replace("&quot;", "\"").replace("&#39;", "'").replace("&#8217;", "'");
        value = WHITESPACE.matcher(value).replaceAll(" ").trim();
        return value.isEmpty() ? null : truncate(value, 500);
    }

    private String truncate(String value, int maxLength) {
        if (value == null) {
            return null;
        }
        return value.length() > maxLength ? value.substring(0, maxLength) : value;
    }

    private String text(Element parent, String tag) {
        NodeList nodes = parent.getElementsByTagName(tag);
        if (nodes.getLength() == 0) {
            return null;
        }
        String value = nodes.item(0).getTextContent();
        return value == null || value.trim().isEmpty() ? null : value.trim();
    }

    private String firstNonEmpty(String... values) {
        for (String value : values) {
            if (value != null && !value.trim().isEmpty()) {
                return value.trim();
            }
        }
        return null;
    }

    private Date parseRssDate(String raw) {
        if (raw == null) {
            return null;
        }
        String text = raw.trim();
        try {
            return Date.from(ZonedDateTime.parse(text, DateTimeFormatter.RFC_1123_DATE_TIME).toInstant());
        } catch (Exception ignored) {
        }
        try {
            return Date.from(OffsetDateTime.parse(text, DateTimeFormatter.ISO_OFFSET_DATE_TIME).toInstant());
        } catch (Exception ignored) {
        }
        try {
            return Date.from(Instant.parse(text));
        } catch (Exception ignored) {
        }
        try {
            return Date.from(LocalDateTime.parse(text, DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"))
                    .atZone(ZoneId.of("Asia/Shanghai")).toInstant());
        } catch (Exception ignored) {
        }
        try {
            return Date.from(LocalDateTime.parse(text, DateTimeFormatter.ISO_LOCAL_DATE_TIME)
                    .atZone(ZoneId.of("Asia/Shanghai")).toInstant());
        } catch (Exception ignored) {
        }
        try {
            return Date.from(LocalDate.parse(text, DateTimeFormatter.ofPattern("yyyy-MM-dd"))
                    .atStartOfDay(ZoneId.of("Asia/Shanghai")).toInstant());
        } catch (Exception ignored) {
        }
        return null;
    }

    /** 只允许公网 http(s)：跳过内网、本机、非法协议 */
    private boolean isSafeHttpUrl(String url) {
        if (url == null || url.trim().isEmpty()) {
            return false;
        }
        try {
            URI uri = URI.create(url.trim());
            String scheme = uri.getScheme();
            if (scheme == null || !("http".equalsIgnoreCase(scheme) || "https".equalsIgnoreCase(scheme))) {
                return false;
            }
            String host = uri.getHost();
            if (host == null) {
                return false;
            }
            host = host.toLowerCase();
            if ("localhost".equals(host) || host.endsWith(".local") || host.endsWith(".internal")) {
                return false;
            }
            if (host.matches("\\d+(\\.\\d+){3}")) {
                if (host.startsWith("10.") || host.startsWith("127.") || host.startsWith("192.168.")
                        || host.startsWith("169.254.") || host.startsWith("0.")) {
                    return false;
                }
                Matcher matcher = IPV4.matcher(host);
                if (matcher.matches()) {
                    int second = Integer.parseInt(matcher.group(1));
                    if (second >= 16 && second <= 31) {
                        return false;
                    }
                }
            }
            return !host.contains(":");
        } catch (Exception e) {
            return false;
        }
    }
}
