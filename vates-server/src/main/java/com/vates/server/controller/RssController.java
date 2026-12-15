package com.vates.server.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.vates.server.entity.Article;
import com.vates.server.entity.Label;
import com.vates.server.entity.Sort;
import com.vates.server.entity.WebInfo;
import com.vates.server.mapper.ArticleMapper;
import com.vates.server.mapper.LabelMapper;
import com.vates.server.mapper.SortMapper;
import com.vates.server.mapper.WebInfoMapper;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.regex.Pattern;

/**
 * 站点订阅源：RSS 2.0（/rss.xml）与 Atom 1.0（/atom.xml），只读现有文章表，不新增表与依赖。
 * 默认仅收录已发布（view_status=1）且无访问密码的文章，按发布时间倒序；两者内容口径一致。
 */
@RestController
public class RssController {

    /** 站点正式域名，订阅源内所有链接均使用该绝对地址 */
    private static final String SITE_URL = "https://jsnws.com";

    private static final int DEFAULT_LIMIT = 20;
    private static final int MAX_LIMIT = 50;
    private static final int SUMMARY_LENGTH = 200;

    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");
    private static final DateTimeFormatter RFC_1123 =
            DateTimeFormatter.ofPattern("EEE, dd MMM yyyy HH:mm:ss Z", Locale.US);
    /** Atom 时间格式：RFC 3339（秒级，不带小数），如 2026-12-11T19:40:00+08:00 */
    private static final DateTimeFormatter ISO_OFFSET =
            DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ssXXX", Locale.US);

    private static final Pattern FENCED_CODE = Pattern.compile("(?s)```.*?```");
    private static final Pattern IMAGE = Pattern.compile("!\\[[^\\]]*]\\([^)]*\\)");
    private static final Pattern LINK = Pattern.compile("\\[([^\\]]*)]\\([^)]*\\)");
    private static final Pattern HTML_TAG = Pattern.compile("<[^>]+>");
    private static final Pattern INLINE_CODE = Pattern.compile("`([^`]*)`");
    private static final Pattern LINE_MARKER = Pattern.compile("(?m)^\\s{0,3}(#{1,6}\\s*|>\\s*|[-*+]\\s+|\\d+\\.\\s+)");
    private static final Pattern EMPHASIS = Pattern.compile("[*_~]{1,3}");
    private static final Pattern SPACES = Pattern.compile("[ \\t\\x0B\\f\\r\\n]+");

    private final ArticleMapper articleMapper;
    private final WebInfoMapper webInfoMapper;
    private final SortMapper sortMapper;
    private final LabelMapper labelMapper;

    public RssController(ArticleMapper articleMapper, WebInfoMapper webInfoMapper,
                         SortMapper sortMapper, LabelMapper labelMapper) {
        this.articleMapper = articleMapper;
        this.webInfoMapper = webInfoMapper;
        this.sortMapper = sortMapper;
        this.labelMapper = labelMapper;
    }

    /**
     * @param limit 条数上限，默认 20，最大 50；非法值回落到默认值
     */
    @GetMapping(value = "/rss.xml", produces = "application/rss+xml;charset=UTF-8")
    public ResponseEntity<String> rss(@RequestParam(value = "limit", required = false) Integer limit) {
        int size = normalizeLimit(limit);
        List<Article> articles = loadArticles(size);

        Map<Long, Sort> sortMap = sortMapper.selectList(new QueryWrapper<Sort>().select("id", "sort_name", "slug"))
                .stream().collect(Collectors.toMap(Sort::getId, Function.identity()));
        Map<Long, Label> labelMap = labelMapper.selectList(new QueryWrapper<Label>().select("id", "label_name", "slug"))
                .stream().collect(Collectors.toMap(Label::getId, Function.identity()));

        WebInfo webInfo = loadWebInfo();
        String channelTitle = channelTitle(webInfo);
        String channelDescription = channelDescription(webInfo, channelTitle);

        StringBuilder xml = new StringBuilder(1024 + articles.size() * 512);
        xml.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
        xml.append("<rss version=\"2.0\" xmlns:atom=\"http://www.w3.org/2005/Atom\">\n");
        xml.append("  <channel>\n");
        xml.append("    <title>").append(escapeXml(channelTitle)).append("</title>\n");
        xml.append("    <link>").append(SITE_URL).append("/</link>\n");
        xml.append("    <description>").append(escapeXml(channelDescription)).append("</description>\n");
        xml.append("    <language>zh-CN</language>\n");
        xml.append("    <lastBuildDate>").append(RFC_1123.format(java.time.ZonedDateTime.now(ZONE))).append("</lastBuildDate>\n");
        xml.append("    <generator>Vates-Server</generator>\n");
        xml.append("    <atom:link href=\"").append(SITE_URL).append("/rss.xml\" rel=\"self\" type=\"application/rss+xml\"/>\n");

        for (Article article : articles) {
            String slug = article.getSlug();
            String path = slug == null || slug.trim().isEmpty() ? String.valueOf(article.getId()) : slug.trim();
            String link = SITE_URL + "/article/" + path;
            String summary = summarize(article.getArticleContent());
            xml.append("    <item>\n");
            xml.append("      <title>").append(escapeXml(article.getArticleTitle())).append("</title>\n");
            xml.append("      <link>").append(link).append("</link>\n");
            xml.append("      <guid isPermaLink=\"true\">").append(link).append("</guid>\n");
            xml.append("      <pubDate>")
                    .append(article.getCreateTime() == null
                            ? RFC_1123.format(java.time.ZonedDateTime.now(ZONE))
                            : RFC_1123.format(article.getCreateTime().toInstant().atZone(ZONE)))
                    .append("</pubDate>\n");
            xml.append("      <description>").append(escapeXml(summary.isEmpty() ? article.getArticleTitle() : summary))
                    .append("</description>\n");
            // 分类 / 标签使用 slug 地址，兼容阅读器展示与跳转
            Sort sort = article.getSortId() == null ? null : sortMap.get(article.getSortId());
            if (sort != null) {
                xml.append("      <category domain=\"").append(SITE_URL).append("/categories/")
                        .append(taxonomyPath(sort.getSlug(), sort.getId())).append("\">")
                        .append(escapeXml(sort.getSortName())).append("</category>\n");
            }
            Label label = article.getLabelId() == null ? null : labelMap.get(article.getLabelId());
            if (label != null) {
                xml.append("      <category domain=\"").append(SITE_URL).append("/tags/")
                        .append(taxonomyPath(label.getSlug(), label.getId())).append("\">")
                        .append(escapeXml(label.getLabelName())).append("</category>\n");
            }
            xml.append("    </item>\n");
        }

        xml.append("  </channel>\n");
        xml.append("</rss>\n");

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("application/rss+xml;charset=UTF-8"))
                .cacheControl(CacheControl.maxAge(10, TimeUnit.MINUTES).cachePublic())
                .body(xml.toString());
    }

    /**
     * Atom 1.0 订阅，内容与 /rss.xml 一致：标题、链接、更新时间、摘要。
     *
     * @param limit 条数上限，默认 20，最大 50；非法值回落到默认值
     */
    @GetMapping(value = "/atom.xml", produces = "application/atom+xml;charset=UTF-8")
    public ResponseEntity<String> atom(@RequestParam(value = "limit", required = false) Integer limit) {
        int size = normalizeLimit(limit);
        List<Article> articles = loadArticles(size);

        Map<Long, Sort> sortMap = sortMapper.selectList(new QueryWrapper<Sort>().select("id", "sort_name", "slug"))
                .stream().collect(Collectors.toMap(Sort::getId, Function.identity()));
        Map<Long, Label> labelMap = labelMapper.selectList(new QueryWrapper<Label>().select("id", "label_name", "slug"))
                .stream().collect(Collectors.toMap(Label::getId, Function.identity()));

        WebInfo webInfo = loadWebInfo();
        String channelTitle = channelTitle(webInfo);
        String channelDescription = channelDescription(webInfo, channelTitle);
        String authorName = firstNotBlank(webInfo == null ? null : webInfo.getReadmeAuthorName(),
                webInfo == null ? null : webInfo.getWebName(), channelTitle);
        String updated = ISO_OFFSET.format(java.time.ZonedDateTime.now(ZONE));

        StringBuilder xml = new StringBuilder(1024 + articles.size() * 512);
        xml.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
        xml.append("<feed xmlns=\"http://www.w3.org/2005/Atom\">\n");
        xml.append("  <title>").append(escapeXml(channelTitle)).append("</title>\n");
        xml.append("  <subtitle>").append(escapeXml(channelDescription)).append("</subtitle>\n");
        xml.append("  <link href=\"").append(SITE_URL).append("/\" rel=\"alternate\" type=\"text/html\"/>\n");
        xml.append("  <link href=\"").append(SITE_URL).append("/atom.xml\" rel=\"self\" type=\"application/atom+xml\"/>\n");
        xml.append("  <id>").append(SITE_URL).append("/</id>\n");
        xml.append("  <updated>").append(updated).append("</updated>\n");
        xml.append("  <generator uri=\"").append(SITE_URL).append("/\">Vates-Server</generator>\n");
        xml.append("  <author>\n");
        xml.append("    <name>").append(escapeXml(authorName)).append("</name>\n");
        xml.append("    <uri>").append(SITE_URL).append("/</uri>\n");
        xml.append("  </author>\n");

        for (Article article : articles) {
            String slug = article.getSlug();
            String path = slug == null || slug.trim().isEmpty() ? String.valueOf(article.getId()) : slug.trim();
            String link = SITE_URL + "/article/" + path;
            String summary = summarize(article.getArticleContent());
            // Atom 的 updated 为必填：无更新时间字段时用发布时间兜底
            String time = article.getCreateTime() == null
                    ? updated
                    : ISO_OFFSET.format(article.getCreateTime().toInstant().atZone(ZONE));
            xml.append("  <entry>\n");
            xml.append("    <title>").append(escapeXml(article.getArticleTitle())).append("</title>\n");
            xml.append("    <link href=\"").append(link).append("\" rel=\"alternate\" type=\"text/html\"/>\n");
            xml.append("    <id>").append(link).append("</id>\n");
            xml.append("    <published>").append(time).append("</published>\n");
            xml.append("    <updated>").append(time).append("</updated>\n");
            xml.append("    <author>\n");
            xml.append("      <name>").append(escapeXml(authorName)).append("</name>\n");
            xml.append("      <uri>").append(SITE_URL).append("/</uri>\n");
            xml.append("    </author>\n");
            xml.append("    <summary type=\"text\">")
                    .append(escapeXml(summary.isEmpty() ? article.getArticleTitle() : summary))
                    .append("</summary>\n");
            Sort sort = article.getSortId() == null ? null : sortMap.get(article.getSortId());
            if (sort != null) {
                xml.append("    <category term=\"").append(escapeXml(sort.getSortName()))
                        .append("\" scheme=\"").append(SITE_URL).append("/categories/")
                        .append(taxonomyPath(sort.getSlug(), sort.getId())).append("\"/>\n");
            }
            Label label = article.getLabelId() == null ? null : labelMap.get(article.getLabelId());
            if (label != null) {
                xml.append("    <category term=\"").append(escapeXml(label.getLabelName()))
                        .append("\" scheme=\"").append(SITE_URL).append("/tags/")
                        .append(taxonomyPath(label.getSlug(), label.getId())).append("\"/>\n");
            }
            xml.append("  </entry>\n");
        }

        xml.append("</feed>\n");

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("application/atom+xml;charset=UTF-8"))
                .cacheControl(CacheControl.maxAge(10, TimeUnit.MINUTES).cachePublic())
                .body(xml.toString());
    }

    /** 公开文章：已发布、无访问密码，按发布时间倒序 */
    private List<Article> loadArticles(int size) {
        return articleMapper.selectList(new QueryWrapper<Article>()
                .eq("view_status", true)
                // 有访问密码的文章不进入订阅源，避免摘要泄露正文
                .and(w -> w.isNull("password").or().eq("password", ""))
                .orderByDesc("create_time")
                .orderByDesc("id")
                .last("LIMIT " + size));
    }

    private WebInfo loadWebInfo() {
        return webInfoMapper.selectById(1L);
    }

    private String channelTitle(WebInfo webInfo) {
        return firstNotBlank(webInfo == null ? null : webInfo.getWebName(),
                webInfo == null ? null : webInfo.getTabTitle(), "博客");
    }

    private String channelDescription(WebInfo webInfo, String channelTitle) {
        return firstNotBlank(webInfo == null ? null : webInfo.getDescription(),
                webInfo == null ? null : webInfo.getFooter(), channelTitle);
    }

    /** 分类 / 标签路径段：优先 slug，历史数据缺失时回退数字 id */
    private String taxonomyPath(String slug, Long id) {
        return slug == null || slug.trim().isEmpty() ? String.valueOf(id) : slug.trim();
    }

    private int normalizeLimit(Integer limit) {
        if (limit == null || limit < 1) {
            return DEFAULT_LIMIT;
        }
        return Math.min(limit, MAX_LIMIT);
    }

    /** 把 Markdown 正文压成一段纯文本摘要 */
    private String summarize(String content) {
        if (content == null || content.isEmpty()) {
            return "";
        }
        String text = FENCED_CODE.matcher(content).replaceAll(" ");
        text = IMAGE.matcher(text).replaceAll("");
        text = LINK.matcher(text).replaceAll("$1");
        text = HTML_TAG.matcher(text).replaceAll(" ");
        text = INLINE_CODE.matcher(text).replaceAll("$1");
        text = LINE_MARKER.matcher(text).replaceAll("");
        text = EMPHASIS.matcher(text).replaceAll("");
        text = SPACES.matcher(text).replaceAll(" ").trim();
        text = unescapeBasic(text);
        return truncate(text, SUMMARY_LENGTH);
    }

    /** 常见 HTML 实体还原，避免后续转义出现 &amp;amp; 之类的双重编码 */
    private String unescapeBasic(String text) {
        return text.replace("&nbsp;", " ")
                .replace("&lt;", "<")
                .replace("&gt;", ">")
                .replace("&quot;", "\"")
                .replace("&#39;", "'")
                .replace("&amp;", "&");
    }

    /** 按码点截断，避免截断 emoji 等代理对字符 */
    private String truncate(String text, int maxCodePoints) {
        if (text.codePointCount(0, text.length()) <= maxCodePoints) {
            return text;
        }
        int end = text.offsetByCodePoints(0, maxCodePoints);
        return text.substring(0, end) + "…";
    }

    private static String firstNotBlank(String... values) {
        for (String value : values) {
            if (value != null && !value.trim().isEmpty()) {
                return value.trim();
            }
        }
        return "";
    }

    private static String escapeXml(String text) {
        if (text == null || text.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder(text.length() + 16);
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            switch (c) {
                case '&':
                    sb.append("&amp;");
                    break;
                case '<':
                    sb.append("&lt;");
                    break;
                case '>':
                    sb.append("&gt;");
                    break;
                case '"':
                    sb.append("&quot;");
                    break;
                case '\'':
                    sb.append("&apos;");
                    break;
                default:
                    // XML 1.0 不允许的控制字符统一替换为空格
                    sb.append(c < 0x20 && c != '\n' && c != '\r' && c != '\t' ? ' ' : c);
            }
        }
        return sb.toString();
    }
}
