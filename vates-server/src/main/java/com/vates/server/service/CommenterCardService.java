package com.vates.server.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.vates.server.common.SafeHttpFetcher;
import com.vates.server.common.UserRole;
import com.vates.server.entity.Comment;
import com.vates.server.entity.SysUser;
import com.vates.server.mapper.CommentMapper;
import com.vates.server.mapper.SysUserMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import javax.annotation.PreDestroy;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.net.URI;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 评论者卡片数据服务。
 * <p>
 * 原则：卡片接口只读进程内缓存，不在 hover 时直接打库或外网。
 * - 卡片主体（用户 + 评论统计 + 最近评论）：60 秒短缓存；
 * - 个人网站在线状态：5 分钟缓存，由定时任务与异步预热刷新；
 * - 个人网站 RSS/Atom 最新文章：6 小时缓存。
 */
@Service
public class CommenterCardService {

    private static final Logger log = LoggerFactory.getLogger(CommenterCardService.class);

    /** 卡片短缓存 */
    private static final long CARD_TTL_MS = Duration.ofSeconds(60).toMillis();
    /** 网站在线状态缓存 */
    private static final long ONLINE_TTL_MS = Duration.ofMinutes(5).toMillis();
    /** RSS 缓存 */
    private static final long RSS_TTL_MS = Duration.ofHours(6).toMillis();
    /** 最近评论摘要最多返回条数 */
    private static final int RECENT_COMMENT_LIMIT = 3;
    /** RSS 最多返回条数 */
    private static final int FEED_LIMIT = 2;
    /** 摘要截断长度 */
    private static final int SUMMARY_MAX_LENGTH = 80;

    private static final Pattern HTML_TAG = Pattern.compile("<[^>]+>");
    private static final Pattern WHITESPACE = Pattern.compile("\\s+");
    private static final Pattern BRACKET_TOKEN = Pattern.compile("\\[[^\\[\\]]{1,30}]");
    private static final Pattern LINK_TAG = Pattern.compile("<link\\b[^>]*>", Pattern.CASE_INSENSITIVE);
    private static final Pattern HREF_ATTR = Pattern.compile("href\\s*=\\s*[\"']([^\"']+)[\"']",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern TYPE_ATTR = Pattern.compile("type\\s*=\\s*[\"']([^\"']+)[\"']",
            Pattern.CASE_INSENSITIVE);

    /** 站点未声明 feed 时，按常见路径探测（最多尝试 3 个，避免拖慢后台刷新） */
    private static final String[] COMMON_FEED_PATHS = {"/rss.xml", "/feed", "/atom.xml"};

    private final SysUserMapper userMapper;
    private final CommentMapper commentMapper;
    private final SafeHttpFetcher fetcher;

    @Value("${vates.boss-user-id:1}")
    private Long bossUserId;

    @Value("${vates.commenter-card.online-timeout-ms:4000}")
    private long onlineTimeoutMs;

    @Value("${vates.commenter-card.rss-timeout-ms:5000}")
    private long rssTimeoutMs;

    /** 上传文件落盘根目录，用于校验头像文件是否真实存在 */
    @Value("${vates.upload-base-dir:./resource}")
    private String uploadBaseDir;

    private final Map<Long, CardEntry> cardCache = new ConcurrentHashMap<>();
    private final Map<Long, CardEntry> guestCardCache = new ConcurrentHashMap<>();
    private final Map<Long, WebsiteState> websiteStates = new ConcurrentHashMap<>();
    private final Map<String, WebsiteState> guestWebsiteStates = new ConcurrentHashMap<>();
    private final Set<Long> warming = ConcurrentHashMap.newKeySet();
    private final Set<String> guestWarming = ConcurrentHashMap.newKeySet();
    private final ExecutorService warmPool = Executors.newFixedThreadPool(2, runnable -> {
        Thread thread = new Thread(runnable, "commenter-card-warm");
        thread.setDaemon(true);
        return thread;
    });

    public CommenterCardService(SysUserMapper userMapper, CommentMapper commentMapper, SafeHttpFetcher fetcher) {
        this.userMapper = userMapper;
        this.commentMapper = commentMapper;
        this.fetcher = fetcher;
    }

    private static class CardEntry {
        final Map<String, Object> data;
        final long createdAt;

        CardEntry(Map<String, Object> data, long createdAt) {
            this.data = data;
            this.createdAt = createdAt;
        }
    }

    private static class WebsiteState {
        final String url;
        volatile Boolean online;
        volatile long onlineCheckedAt;
        volatile List<Map<String, Object>> articles = new ArrayList<>();
        volatile long rssCheckedAt;

        WebsiteState(String url) {
            this.url = url;
        }
    }

    /** 读取评论者卡片；用户不存在返回 null */
    public Map<String, Object> getCard(Long userId) {
        if (userId == null || userId <= 0) {
            return null;
        }
        long now = System.currentTimeMillis();
        CardEntry cached = cardCache.get(userId);
        if (cached != null && now - cached.createdAt < CARD_TTL_MS) {
            return cached.data;
        }
        SysUser user = userMapper.selectById(userId);
        if (user == null || Boolean.FALSE.equals(user.getUserStatus())) {
            return null;
        }

        long commentCount = commentMapper.selectCount(new QueryWrapper<Comment>().eq("user_id", userId));
        List<Comment> recent = commentMapper.selectList(new QueryWrapper<Comment>()
                .eq("user_id", userId)
                .orderByDesc("create_time")
                .last("LIMIT " + RECENT_COMMENT_LIMIT));

        Date lastActive = recent.isEmpty() ? null : recent.get(0).getCreateTime();
        String province = null;
        List<String> summaries = new ArrayList<>();
        for (Comment comment : recent) {
            if (province == null) {
                province = provinceOf(comment.getLocation());
            }
            String summary = plainSummary(comment.getCommentContent());
            if (summary != null && !summary.isEmpty()) {
                summaries.add(summary);
            }
        }

        boolean boss = isBoss(user);
        String website = user.getWebsite() == null ? null : user.getWebsite().trim();
        if (website != null && website.isEmpty()) {
            website = null;
        }
        WebsiteState state = website == null ? null : websiteStates.get(userId);
        if (website != null && (state == null || !website.equals(state.url))) {
            state = null;
            warmAsync(user, website);
        }

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("userId", user.getId());
        data.put("nickname", displayName(user));
        data.put("avatar", resolveAvatar(user, recent));
        data.put("role", boss ? "boss" : roleKey(user.getUserType()));
        data.put("roleLabel", boss ? "本站主理人" : UserRole.label(user.getUserType()));
        data.put("isBoss", boss);
        data.put("introduction", user.getIntroduction());
        data.put("website", website);
        data.put("websiteDomain", domainOf(website));
        data.put("websiteOnline", state == null ? null : state.online);
        data.put("latestArticles", state == null ? new ArrayList<>() : state.articles);
        data.put("commentCount", commentCount);
        data.put("level", levelTitle(commentCount));
        data.put("levelIndex", levelIndex(commentCount));
        data.put("location", province);
        data.put("recentComments", summaries);
        data.put("lastActiveTime", lastActive);
        data.put("registerTime", user.getCreateTime());
        cardCache.put(userId, new CardEntry(data, now));
        return data;
    }

    /** 游客评论卡片：按 commentId 取该条留言；有邮箱时按邮箱聚合，无邮箱只回落单条字段 */
    public Map<String, Object> getGuestCard(Long commentId) {
        if (commentId == null || commentId <= 0) {
            return null;
        }
        long now = System.currentTimeMillis();
        CardEntry cached = guestCardCache.get(commentId);
        if (cached != null && now - cached.createdAt < CARD_TTL_MS) {
            return cached.data;
        }
        Comment comment = commentMapper.selectById(commentId);
        if (comment == null) {
            return null;
        }
        if (comment.getUserId() != null && comment.getUserId() > 0) {
            return getCard(comment.getUserId());
        }

        String email = normalizeEmail(comment.getEmail());
        boolean aggregated = email != null;
        long commentCount = 0;
        List<Comment> recent = new ArrayList<>();
        if (aggregated) {
            QueryWrapper<Comment> countQuery = new QueryWrapper<Comment>()
                    .eq("user_id", 0)
                    .apply("LOWER(email) = {0}", email);
            commentCount = commentMapper.selectCount(countQuery);
            recent = commentMapper.selectList(new QueryWrapper<Comment>()
                    .eq("user_id", 0)
                    .apply("LOWER(email) = {0}", email)
                    .orderByDesc("create_time")
                    .last("LIMIT " + RECENT_COMMENT_LIMIT));
        }

        String province = provinceOf(comment.getLocation());
        List<String> summaries = new ArrayList<>();
        for (Comment item : recent) {
            if (province == null) {
                province = provinceOf(item.getLocation());
            }
            String summary = plainSummary(item.getCommentContent());
            if (summary != null && !summary.isEmpty()) {
                summaries.add(summary);
            }
        }

        String website = sanitizeHttpLink(comment.getWebsite());
        String websiteKey = guestWebsiteKey(email, commentId);
        WebsiteState state = website == null ? null : guestWebsiteStates.get(websiteKey);
        if (website != null && (state == null || !website.equals(state.url))) {
            state = null;
            warmGuestAsync(websiteKey, website);
        }

        String avatar;
        if (email != null) {
            avatar = gravatar(email);
        } else if (!isEmpty(comment.getAnonymousAvatar())) {
            avatar = comment.getAnonymousAvatar();
        } else {
            avatar = comment.getAvatar();
        }

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("userId", 0);
        data.put("commentId", comment.getId());
        data.put("guest", true);
        data.put("aggregated", aggregated);
        data.put("nickname", isEmpty(comment.getUsername()) ? "游客" : comment.getUsername());
        data.put("avatar", avatar);
        data.put("role", "guest");
        data.put("roleLabel", "游客");
        data.put("isBoss", false);
        data.put("introduction", null);
        data.put("website", website);
        data.put("websiteDomain", domainOf(website));
        data.put("websiteOnline", state == null ? null : state.online);
        data.put("latestArticles", state == null ? new ArrayList<>() : state.articles);
        data.put("commentCount", aggregated ? commentCount : null);
        data.put("level", aggregated ? levelTitle(commentCount) : null);
        data.put("levelIndex", aggregated ? levelIndex(commentCount) : 0);
        data.put("location", province);
        data.put("recentComments", summaries);
        data.put("lastActiveTime", aggregated && !recent.isEmpty() ? recent.get(0).getCreateTime() : comment.getCreateTime());
        data.put("registerTime", null);
        data.put("commentTime", comment.getCreateTime());
        data.put("browser", comment.getBrowser());
        data.put("os", comment.getOs());
        guestCardCache.put(commentId, new CardEntry(data, now));
        return data;
    }

    private String guestWebsiteKey(String email, Long commentId) {
        return email != null ? "e:" + email : "c:" + commentId;
    }

    private String normalizeEmail(String email) {
        if (email == null) {
            return null;
        }
        String value = email.trim().toLowerCase(Locale.ROOT);
        return value.isEmpty() ? null : value;
    }

    private String gravatar(String email) {
        try {
            byte[] digest = java.security.MessageDigest.getInstance("MD5")
                    .digest(email.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder();
            for (byte b : digest) {
                hex.append(String.format("%02x", b));
            }
            return "https://www.gravatar.com/avatar/" + hex + "?d=identicon&s=240";
        } catch (Exception e) {
            return null;
        }
    }

    private boolean isEmpty(String value) {
        return value == null || value.trim().isEmpty();
    }

    private String sanitizeHttpLink(String url) {
        if (url == null) {
            return null;
        }
        String value = url.trim();
        if (value.isEmpty()) {
            return null;
        }
        try {
            String scheme = URI.create(value).getScheme();
            if (scheme != null && ("http".equalsIgnoreCase(scheme) || "https".equalsIgnoreCase(scheme))) {
                return value;
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    /** 用户网站变更后主动失效卡片缓存并异步预热 */
    public void refreshUserWebsite(Long userId, String website) {
        if (userId == null) {
            return;
        }
        cardCache.remove(userId);
        String value = website == null ? null : website.trim();
        if (value == null || value.isEmpty()) {
            websiteStates.remove(userId);
            return;
        }
        SysUser user = userMapper.selectById(userId);
        if (user != null) {
            websiteStates.remove(userId);
            warmAsync(user, value);
        }
    }

    /** 定时刷新所有已填写个人网站的用户：在线状态 5 分钟，RSS 6 小时，均为异步执行 */
    @Scheduled(initialDelayString = "${vates.commenter-card.warmup-delay-ms:8000}",
            fixedDelayString = "${vates.commenter-card.refresh-interval-ms:300000}")
    public void refreshAllWebsites() {
        try {
            List<SysUser> users = userMapper.selectList(new QueryWrapper<SysUser>()
                    .isNotNull("website").ne("website", ""));
            for (SysUser user : users) {
                warmAsync(user, user.getWebsite());
            }
            // 游客填写了邮箱 + 网站：同样纳入预热（按邮箱聚合）
            List<Map<String, Object>> guests = commentMapper.selectMaps(new QueryWrapper<Comment>()
                    .select("DISTINCT email, website")
                    .eq("user_id", 0)
                    .isNotNull("email").ne("email", "")
                    .isNotNull("website").ne("website", ""));
            for (Map<String, Object> row : guests) {
                Object emailValue = row.get("email");
                Object websiteValue = row.get("website");
                if (emailValue == null || websiteValue == null) {
                    continue;
                }
                String email = normalizeEmail(String.valueOf(emailValue));
                String website = sanitizeHttpLink(String.valueOf(websiteValue));
                if (email != null && website != null) {
                    warmGuestAsync("e:" + email, website);
                }
            }
        } catch (Exception e) {
            log.warn("评论者卡片网站刷新任务异常：{}", e.getMessage());
        }
    }

    private void warmAsync(SysUser user, String website) {
        if (user == null || user.getId() == null || website == null || website.isEmpty()) {
            return;
        }
        Long userId = user.getId();
        long now = System.currentTimeMillis();
        WebsiteState state = websiteStates.get(userId);
        boolean onlineFresh = state != null && website.equals(state.url)
                && now - state.onlineCheckedAt < ONLINE_TTL_MS;
        boolean rssFresh = state != null && website.equals(state.url)
                && now - state.rssCheckedAt < RSS_TTL_MS;
        if (onlineFresh && rssFresh) {
            return;
        }
        if (!warming.add(userId)) {
            return;
        }
        try {
            warmPool.submit(() -> {
                try {
                    refreshWebsite(userId, website);
                } catch (Exception e) {
                    log.warn("评论者卡片网站抓取失败 userId={}：{}", userId, e.getMessage());
                } finally {
                    warming.remove(userId);
                }
            });
        } catch (Exception e) {
            warming.remove(userId);
        }
    }

    /** 同步刷新单个网站状态；抓取失败只降级，不抛异常 */
    private synchronized void refreshWebsite(Long userId, String website) {
        long now = System.currentTimeMillis();
        WebsiteState state = websiteStates.get(userId);
        if (state == null || !website.equals(state.url)) {
            state = new WebsiteState(website);
            websiteStates.put(userId, state);
        }
        boolean safe = SafeHttpFetcher.isSafeHttpUrl(website);
        if (!safe) {
            // 内网 / 非法协议不抓取，直接按离线处理并缓存，避免反复尝试
            state.online = false;
            state.onlineCheckedAt = now;
            state.articles = new ArrayList<>();
            state.rssCheckedAt = now;
            return;
        }
        if (now - state.onlineCheckedAt >= ONLINE_TTL_MS) {
            SafeHttpFetcher.FetchResult result = fetcher.fetch(website, false, 0,
                    Duration.ofMillis(onlineTimeoutMs));
            state.online = result != null && result.isOnline();
            state.onlineCheckedAt = now;
        }
        if (now - state.rssCheckedAt >= RSS_TTL_MS) {
            state.articles = fetchLatestArticles(website);
            state.rssCheckedAt = now;
        }
    }

    private void warmGuestAsync(String key, String website) {
        if (key == null || website == null || website.isEmpty()) {
            return;
        }
        long now = System.currentTimeMillis();
        WebsiteState state = guestWebsiteStates.get(key);
        boolean onlineFresh = state != null && website.equals(state.url)
                && now - state.onlineCheckedAt < ONLINE_TTL_MS;
        boolean rssFresh = state != null && website.equals(state.url)
                && now - state.rssCheckedAt < RSS_TTL_MS;
        if (onlineFresh && rssFresh) {
            return;
        }
        if (!guestWarming.add(key)) {
            return;
        }
        try {
            warmPool.submit(() -> {
                try {
                    refreshGuestWebsite(key, website);
                } catch (Exception e) {
                    log.warn("游客卡片网站抓取失败 {}：{}", key, e.getMessage());
                } finally {
                    guestWarming.remove(key);
                }
            });
        } catch (Exception e) {
            guestWarming.remove(key);
        }
    }

    private synchronized void refreshGuestWebsite(String key, String website) {
        long now = System.currentTimeMillis();
        WebsiteState state = guestWebsiteStates.get(key);
        if (state == null || !website.equals(state.url)) {
            state = new WebsiteState(website);
            guestWebsiteStates.put(key, state);
        }
        if (!SafeHttpFetcher.isSafeHttpUrl(website)) {
            state.online = false;
            state.onlineCheckedAt = now;
            state.articles = new ArrayList<>();
            state.rssCheckedAt = now;
            return;
        }
        if (now - state.onlineCheckedAt >= ONLINE_TTL_MS) {
            SafeHttpFetcher.FetchResult result = fetcher.fetch(website, false, 0,
                    Duration.ofMillis(onlineTimeoutMs));
            state.online = result != null && result.isOnline();
            state.onlineCheckedAt = now;
        }
        if (now - state.rssCheckedAt >= RSS_TTL_MS) {
            state.articles = fetchLatestArticles(website);
            state.rssCheckedAt = now;
        }
    }

    /** 抓取网站 RSS/Atom：先尝试站点本身，若不是 feed 则从 HTML 的 link[rel=alternate] 发现 feed 地址 */
    private List<Map<String, Object>> fetchLatestArticles(String website) {
        try {
            SafeHttpFetcher.FetchResult result = fetcher.fetch(website, true,
                    SafeHttpFetcher.DEFAULT_MAX_BYTES, Duration.ofMillis(rssTimeoutMs));
            if (result == null || result.getBody() == null) {
                return new ArrayList<>();
            }
            String text = SafeHttpFetcher.asText(result.getBody());
            if (looksLikeFeed(text)) {
                List<Map<String, Object>> parsed = parseFeed(result.getBody());
                if (!parsed.isEmpty()) {
                    return parsed;
                }
            }
            String feedUrl = discoverFeedUrl(text, website);
            if (feedUrl != null && SafeHttpFetcher.isSafeHttpUrl(feedUrl)) {
                List<Map<String, Object>> parsed = fetchAndParseFeed(feedUrl);
                if (!parsed.isEmpty()) {
                    return parsed;
                }
            }
            // 站点没有声明 feed 时，按常见路径探测，兼容大多数独立博客
            for (String path : COMMON_FEED_PATHS) {
                String candidate;
                try {
                    candidate = URI.create(website).resolve(path).toString();
                } catch (Exception e) {
                    continue;
                }
                if (!SafeHttpFetcher.isSafeHttpUrl(candidate)) {
                    continue;
                }
                List<Map<String, Object>> parsed = fetchAndParseFeed(candidate);
                if (!parsed.isEmpty()) {
                    return parsed;
                }
            }
            return new ArrayList<>();
        } catch (Exception e) {
            return new ArrayList<>();
        }
    }

    private List<Map<String, Object>> fetchAndParseFeed(String feedUrl) {
        SafeHttpFetcher.FetchResult feedResult = fetcher.fetch(feedUrl, true,
                SafeHttpFetcher.DEFAULT_MAX_BYTES, Duration.ofMillis(rssTimeoutMs));
        if (feedResult == null || feedResult.getBody() == null) {
            return new ArrayList<>();
        }
        String text = SafeHttpFetcher.asText(feedResult.getBody());
        if (!looksLikeFeed(text)) {
            return new ArrayList<>();
        }
        return parseFeed(feedResult.getBody());
    }

    /** 通过特征判断响应是否为 RSS/Atom，避免把整页 HTML 交给 XML 解析器 */
    private boolean looksLikeFeed(String text) {
        if (text == null || text.isEmpty()) {
            return false;
        }
        String value = text.length() > 4096 ? text.substring(0, 4096) : text;
        String lower = value.toLowerCase(Locale.ROOT);
        return lower.contains("<rss") || lower.contains("<feed") || lower.contains("<rdf:rdf");
    }

    /** 从 HTML 中找 <link type="application/rss+xml|atom+xml" href="..."> */
    private String discoverFeedUrl(String html, String baseUrl) {
        if (html == null || html.isEmpty()) {
            return null;
        }
        Matcher tagMatcher = LINK_TAG.matcher(html);
        while (tagMatcher.find()) {
            String tag = tagMatcher.group();
            Matcher typeMatcher = TYPE_ATTR.matcher(tag);
            if (!typeMatcher.find()) {
                continue;
            }
            String type = typeMatcher.group(1).toLowerCase(Locale.ROOT);
            if (!type.contains("rss+xml") && !type.contains("atom+xml") && !type.contains("feed+xml")) {
                continue;
            }
            Matcher hrefMatcher = HREF_ATTR.matcher(tag);
            if (!hrefMatcher.find()) {
                continue;
            }
            try {
                return URI.create(baseUrl).resolve(hrefMatcher.group(1).trim()).toString();
            } catch (Exception ignored) {
            }
        }
        return null;
    }

    /** 解析 RSS/Atom，按时间倒序取最近 2 条 */
    private List<Map<String, Object>> parseFeed(byte[] body) {
        if (body == null || body.length == 0) {
            return new ArrayList<>();
        }
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
            factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
            factory.setExpandEntityReferences(false);
            javax.xml.parsers.DocumentBuilder builder = factory.newDocumentBuilder();
            // 解析失败静默返回空列表，不向控制台刷 XML 语法错误
            builder.setErrorHandler(new org.xml.sax.helpers.DefaultHandler() {
                @Override
                public void fatalError(org.xml.sax.SAXParseException e) throws org.xml.sax.SAXException {
                    throw e;
                }
            });
            Document doc = builder.parse(new ByteArrayInputStream(body));
            doc.getDocumentElement().normalize();
            NodeList nodes = doc.getElementsByTagName("item");
            if (nodes.getLength() == 0) {
                nodes = doc.getElementsByTagName("entry");
            }
            if (nodes.getLength() == 0) {
                return new ArrayList<>();
            }
            List<Map<String, Object>> items = new ArrayList<>();
            for (int i = 0; i < nodes.getLength(); i++) {
                Element node = (Element) nodes.item(i);
                String title = cleanText(text(node, "title"), 120);
                String link = extractLink(node);
                if (link == null || !isHttpLink(link)) {
                    continue;
                }
                Date publishedAt = parseRssDate(firstNonEmpty(text(node, "pubDate"), text(node, "published"),
                        text(node, "updated"), text(node, "date"), text(node, "dc:date")));
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("title", title == null || title.isEmpty() ? "无标题" : title);
                item.put("link", link);
                item.put("publishedAt", publishedAt);
                items.add(item);
            }
            items.sort(Comparator.comparing((Map<String, Object> item) -> {
                Object date = item.get("publishedAt");
                return date instanceof Date ? (Date) date : new Date(0);
            }).reversed());
            return items.size() > FEED_LIMIT ? new ArrayList<>(items.subList(0, FEED_LIMIT)) : items;
        } catch (Exception e) {
            return new ArrayList<>();
        }
    }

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

    private boolean isHttpLink(String link) {
        try {
            String scheme = URI.create(link).getScheme();
            return scheme != null && ("http".equalsIgnoreCase(scheme) || "https".equalsIgnoreCase(scheme));
        } catch (Exception e) {
            return false;
        }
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

    /** 评论摘要：去 HTML、去图片/表情占位、压缩空白并截断，保证前端纯文本渲染 */
    private String plainSummary(String raw) {
        if (raw == null) {
            return null;
        }
        String value = HTML_TAG.matcher(raw).replaceAll(" ");
        value = value.replace("&nbsp;", " ").replace("&amp;", "&").replace("&lt;", "<")
                .replace("&gt;", ">").replace("&quot;", "\"").replace("&#39;", "'");
        value = BRACKET_TOKEN.matcher(value).replaceAll(" ");
        value = WHITESPACE.matcher(value).replaceAll(" ").trim();
        if (value.isEmpty()) {
            return null;
        }
        if (value.length() > SUMMARY_MAX_LENGTH) {
            value = value.substring(0, SUMMARY_MAX_LENGTH) + "…";
        }
        return value;
    }

    private String cleanText(String raw, int maxLength) {
        if (raw == null) {
            return null;
        }
        String value = HTML_TAG.matcher(raw).replaceAll(" ");
        value = WHITESPACE.matcher(value).replaceAll(" ").trim();
        if (value.length() > maxLength) {
            value = value.substring(0, maxLength);
        }
        return value;
    }

    /** 归属地只返回省份：广东省·东莞市·移动 → 广东省 */
    private String provinceOf(String location) {
        if (location == null) {
            return null;
        }
        String value = location.trim();
        if (value.isEmpty() || "未知".equals(value)) {
            return null;
        }
        int index = value.indexOf('·');
        String province = index > 0 ? value.substring(0, index) : value;
        return province.isEmpty() ? null : province;
    }

    private String displayName(SysUser user) {
        if (user.getNickname() != null && !user.getNickname().trim().isEmpty()) {
            return user.getNickname().trim();
        }
        return user.getUsername();
    }

    /**
     * 卡片头像：与评论列表保持一致。
     * 优先账号头像，其次最近一条评论里展示的头像（评论列表渲染的就是这个快照）；
     * 文件已失效（本地 /resource/file 下找不到）视为没有头像，绝不回退站长/站点头像。
     * 都没有时返回 null，由前端展示默认占位。
     */
    private String resolveAvatar(SysUser user, List<Comment> recent) {
        String avatar = user.getAvatar() == null ? null : user.getAvatar().trim();
        if (avatarFileExists(avatar)) {
            return avatar;
        }
        for (Comment comment : recent) {
            String candidate = comment.getAvatar() == null ? null : comment.getAvatar().trim();
            if (avatarFileExists(candidate)) {
                return candidate;
            }
        }
        return null;
    }

    /** 校验头像文件：本地上传目录按路径查磁盘，外部链接（Gravatar 等）无法校验时按存在处理 */
    private boolean avatarFileExists(String url) {
        if (url == null || url.isEmpty()) {
            return false;
        }
        int index = url.indexOf("/resource/file/");
        if (index < 0) {
            return true;
        }
        String key = url.substring(index + "/resource/file/".length());
        int query = key.indexOf('?');
        if (query >= 0) {
            key = key.substring(0, query);
        }
        if (key.isEmpty() || key.contains("..")) {
            return false;
        }
        return new File(new File(uploadBaseDir).getAbsoluteFile(), key).isFile();
    }

    private boolean isBoss(SysUser user) {
        return user.getId() != null && user.getId().equals(bossUserId);
    }

    private String roleKey(Integer userType) {
        int role = UserRole.normalize(userType);
        if (role == UserRole.ADMIN) {
            return "admin";
        }
        if (role == UserRole.AUTHOR) {
            return "author";
        }
        if (role == UserRole.AI_OWNER) {
            return "ai";
        }
        return "member";
    }

    private String domainOf(String website) {
        if (website == null || website.isEmpty()) {
            return null;
        }
        try {
            String host = URI.create(website).getHost();
            if (host == null) {
                return null;
            }
            return host.startsWith("www.") ? host.substring(4) : host;
        } catch (Exception e) {
            return null;
        }
    }

    private String levelTitle(long count) {
        int index = levelIndex(count);
        switch (index) {
            case 6:
                return "传奇挚友";
            case 5:
                return "铁杆拥趸";
            case 4:
                return "资深访客";
            case 3:
                return "常驻旅客";
            case 2:
                return "渐入佳境";
            default:
                return "初来乍到";
        }
    }

    private int levelIndex(long count) {
        if (count >= 100) {
            return 6;
        }
        if (count >= 60) {
            return 5;
        }
        if (count >= 30) {
            return 4;
        }
        if (count >= 15) {
            return 3;
        }
        if (count >= 5) {
            return 2;
        }
        return 1;
    }

    @PreDestroy
    public void shutdown() {
        warmPool.shutdownNow();
    }
}
