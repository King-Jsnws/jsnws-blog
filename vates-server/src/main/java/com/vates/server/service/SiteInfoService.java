package com.vates.server.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.vates.server.common.ApiException;
import com.vates.server.common.ClientIpUtil;
import com.vates.server.common.IpLocationUtil;
import com.vates.server.common.MaintenanceService;
import com.vates.server.common.UserAgentUtil;
import com.vates.server.common.UserDisplayNames;
import com.vates.server.common.UserRole;
import com.vates.server.entity.Article;
import com.vates.server.entity.Comment;
import com.vates.server.entity.History;
import com.vates.server.entity.ResourceInfo;
import com.vates.server.entity.SysUser;
import com.vates.server.entity.WebInfo;
import com.vates.server.mapper.ArticleMapper;
import com.vates.server.mapper.CommentMapper;
import com.vates.server.mapper.HistoryMapper;
import com.vates.server.mapper.ResourceMapper;
import com.vates.server.mapper.SysUserMapper;
import com.vates.server.mapper.WebInfoMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.servlet.http.HttpServletRequest;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.text.SimpleDateFormat;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * 站点信息域：站点配置、站长信息、访问埋点与统计、GitHub 推送节奏。
 */
@Service
public class SiteInfoService {

    private static final Logger log = LoggerFactory.getLogger(SiteInfoService.class);

    /** 推送节奏：GitHub 公开仓库 + 真实分支；匿名 API 每小时 60 次，服务端统一代理并缓存 15 分钟 */
    private static final String PUSH_REPO = "King-Jsnws/jsnws-blog";
    private static final String PUSH_BRANCH = "master";
    private static final int PUSH_WEEKS = 12;
    private static final long PUSH_CACHE_TTL_MS = 15 * 60 * 1000L;
    private static final ZoneId PUSH_ZONE = ZoneId.of("Asia/Shanghai");

    /** 页脚访问量摘要缓存：全站页面都会请求，整表聚合结果做 10 秒缓存 */
    private static final long VISIT_SUMMARY_CACHE_MS = 10_000L;

    /** 站点统计缓存：一次请求要执行十余条 history 聚合查询，按区间做 30 秒缓存 */
    private static final long ANALYTICS_CACHE_MS = 30_000L;

    private final WebInfoMapper webInfoMapper;
    private final ResourceMapper resourceMapper;
    private final SysUserMapper userMapper;
    private final HistoryMapper historyMapper;
    private final CommentMapper commentMapper;
    private final ArticleMapper articleMapper;
    private final IpLocationUtil ipLocationUtil;
    private final ObjectMapper objectMapper;
    private final MaintenanceService maintenanceService;

    @Value("${vates.boss-user-id}")
    private Long bossUserId;

    private final HttpClient pushHttpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();
    private final Object pushCacheLock = new Object();
    private volatile Map<String, Object> pushCache;
    private volatile long pushCacheAt = 0L;

    private volatile Map<String, Object> visitSummaryCache;
    private volatile long visitSummaryCacheAt = 0L;

    private final ConcurrentHashMap<Integer, AnalyticsSnapshot> analyticsCache = new ConcurrentHashMap<>();

    public SiteInfoService(WebInfoMapper webInfoMapper, ResourceMapper resourceMapper, SysUserMapper userMapper,
                           HistoryMapper historyMapper, CommentMapper commentMapper, ArticleMapper articleMapper,
                           IpLocationUtil ipLocationUtil, ObjectMapper objectMapper,
                           MaintenanceService maintenanceService) {
        this.webInfoMapper = webInfoMapper;
        this.resourceMapper = resourceMapper;
        this.userMapper = userMapper;
        this.historyMapper = historyMapper;
        this.commentMapper = commentMapper;
        this.articleMapper = articleMapper;
        this.ipLocationUtil = ipLocationUtil;
        this.objectMapper = objectMapper;
        this.maintenanceService = maintenanceService;
    }

    private static final class AnalyticsSnapshot {
        final Map<String, Object> data;
        final long at;

        AnalyticsSnapshot(Map<String, Object> data, long at) {
            this.data = data;
            this.at = at;
        }
    }

    /** 站点信息（访问统计由前台路由切换时调用 recordVisit 上报） */
    public WebInfo getWebInfo() {
        WebInfo webInfo = webInfoMapper.selectById(1L);
        // 服务端兜底：环境变量强制开启时对外表现为“已开启”，避免维护状态锁死前台
        if (webInfo != null && maintenanceService.isForceOpen() && Boolean.FALSE.equals(webInfo.getStatus())) {
            webInfo.setStatus(true);
        }
        if (webInfo != null) {
            webInfo.setRandomBackground(randomBackgroundJson());
        }
        return webInfo;
    }

    /** 站点随机背景：取资源管理里 type=randomBackground 且已启用的资源地址 */
    private String randomBackgroundJson() {
        List<String> paths = resourceMapper.selectList(new QueryWrapper<ResourceInfo>()
                        .eq("type", "randomBackground")
                        .eq("status", true)
                        .orderByDesc("create_time"))
                .stream()
                .map(ResourceInfo::getPath)
                .filter(path -> path != null && !path.trim().isEmpty())
                .collect(Collectors.toList());
        try {
            return objectMapper.writeValueAsString(paths);
        } catch (Exception e) {
            log.warn("序列化随机背景列表失败", e);
            return "[]";
        }
    }

    /** 随机头像：后台「随机头像」配置中随机取一张，未配置返回 null */
    public String pickRandomAvatar() {
        WebInfo webInfo = webInfoMapper.selectById(1L);
        return randomFrom(webInfo == null ? null : webInfo.getRandomAvatar());
    }

    public String getRandomAvatar() {
        String avatar = pickRandomAvatar();
        return avatar == null || avatar.isEmpty() ? com.vates.server.common.AnonymousAvatars.random() : avatar;
    }

    /** 站长信息：web_info 表没有站长姓名字段，头像卡片上的站长名称取站长账号的昵称 */
    public Map<String, Object> getBossInfo() {
        SysUser boss = userMapper.selectById(bossUserId);
        if (boss == null) {
            return new LinkedHashMap<>();
        }
        Map<String, Object> map = new LinkedHashMap<>();
        String nickname = boss.getNickname();
        map.put("username", nickname == null || nickname.trim().isEmpty() ? boss.getUsername() : nickname);
        map.put("avatar", boss.getAvatar());
        map.put("introduction", boss.getIntroduction());
        return map;
    }

    /** 更新站点信息（部分字段更新）；AI 站长不能修改站点开关 */
    public void updateWebInfo(WebInfo webInfo, boolean aiOwner) {
        if (webInfo.getId() == null) {
            webInfo.setId(1L);
        }
        if (aiOwner && webInfo.getStatus() != null) {
            WebInfo exist = webInfoMapper.selectById(webInfo.getId());
            boolean currentStatus = exist != null && Boolean.TRUE.equals(exist.getStatus());
            if (currentStatus != webInfo.getStatus()) {
                throw new ApiException("AI 站长不能关闭或恢复站点！");
            }
            // 保持原值参与更新：只提交 status 时也不会生成空 SET 的 SQL
            webInfo.setStatus(currentStatus);
        }
        // 标签页标题：独立配置，trim 后限制 50 字符；空串表示不配置，null 表示本次不修改
        if (webInfo.getTabTitle() != null) {
            String tabTitle = webInfo.getTabTitle().trim();
            if (tabTitle.length() > 50) {
                throw new ApiException("标签页标题不能超过 50 个字符！");
            }
            webInfo.setTabTitle(tabTitle);
        }
        webInfoMapper.updateById(webInfo);
    }

    public WebInfo getAdminWebInfo() {
        return webInfoMapper.selectById(1L);
    }

    /** 访问统计明细（IP 做脱敏处理） */
    public Map<String, Object> getHistoryInfo() {
        SimpleDateFormat fmt = new SimpleDateFormat("yyyy-MM-dd");
        String today = fmt.format(new Date());
        Calendar calendar = Calendar.getInstance();
        calendar.add(Calendar.DATE, -1);
        String yesterday = fmt.format(calendar.getTime());

        List<Map<String, Object>> topIp = historyMapper.topIp(10);
        for (Map<String, Object> row : topIp) {
            row.put("ip", maskIp(strVal(row.get("ip"))));
        }

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("ip_history_count", historyMapper.countIpHistory());
        data.put("ip_history_province", historyMapper.topProvince(10));
        data.put("ip_history_ip", topIp);
        data.put("ip_count_today", historyMapper.countIpOfDay(today));
        data.put("province_today", historyMapper.provinceOfDay(today, 10));
        data.put("username_today", historyMapper.usersOfDay(today, 50));
        data.put("ip_count_yest", historyMapper.countIpOfDay(yesterday));
        data.put("username_yest", historyMapper.usersOfDay(yesterday, 50));
        return data;
    }

    /** 前台页脚访问量摘要（公开，只返回聚合计数，不含 IP 与用户明细） */
    public Map<String, Object> getVisitSummary() {
        Map<String, Object> cached = visitSummaryCache;
        if (cached != null && System.currentTimeMillis() - visitSummaryCacheAt < VISIT_SUMMARY_CACHE_MS) {
            return cached;
        }
        SimpleDateFormat fmt = new SimpleDateFormat("yyyy-MM-dd");
        Map<String, Object> data = new LinkedHashMap<>();
        String today = fmt.format(new Date());
        data.put("ip_history_count", historyMapper.countIpHistory());
        data.put("ip_count_today", historyMapper.countIpOfDay(today));
        data.put("page_view_today", historyMapper.countPageViewOfDay(today));
        data.put("page_view_total", historyMapper.countPageViewHistory());
        visitSummaryCache = data;
        visitSummaryCacheAt = System.currentTimeMillis();
        return data;
    }

    /** 站点统计：关于页「站点统计」的聚合数据（公开只读，仅返回聚合结果） */
    public Map<String, Object> getAnalytics(Integer range) {
        int days = (range != null && (range == 7 || range == 30 || range == 90)) ? range : 30;
        AnalyticsSnapshot snapshot = analyticsCache.get(days);
        if (snapshot != null && System.currentTimeMillis() - snapshot.at < ANALYTICS_CACHE_MS) {
            return snapshot.data;
        }
        SimpleDateFormat fmt = new SimpleDateFormat("yyyy-MM-dd");

        Calendar calendar = Calendar.getInstance();
        calendar.set(Calendar.HOUR_OF_DAY, 0);
        calendar.set(Calendar.MINUTE, 0);
        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);
        Date todayStart = calendar.getTime();
        calendar.add(Calendar.DATE, 1);
        Date tomorrowStart = calendar.getTime();
        calendar.setTime(todayStart);
        calendar.add(Calendar.DATE, -(days - 1));
        Date rangeStart = calendar.getTime();
        String today = fmt.format(todayStart);

        Map<String, Object> data = new LinkedHashMap<>();

        // 概览：累计与今日
        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("visitors", nvl(historyMapper.countIpHistory()));
        summary.put("pageviews", nvl(historyMapper.countPageViewHistory()));
        summary.put("todayVisitors", nvl(historyMapper.countIpOfDay(today)));
        summary.put("todayPageviews", nvl(historyMapper.countPageViewOfDay(today)));
        data.put("summary", summary);

        // 访问脉冲：按所选区间补齐没有记录的日期
        List<Map<String, Object>> daily = historyMapper.dailyStats(rangeStart, tomorrowStart);
        Map<String, int[]> dailyMap = new HashMap<>();
        for (Map<String, Object> row : daily) {
            dailyMap.put(strVal(row.get("day")), new int[]{intVal(row.get("pv")), intVal(row.get("uv"))});
        }
        List<Map<String, Object>> traffic = new ArrayList<>();
        Calendar cursor = Calendar.getInstance();
        cursor.setTime(rangeStart);
        for (int i = 0; i < days; i++) {
            String day = fmt.format(cursor.getTime());
            int[] values = dailyMap.getOrDefault(day, new int[]{0, 0});
            Map<String, Object> point = new LinkedHashMap<>();
            point.put("date", day);
            point.put("pageviews", values[0]);
            point.put("visitors", values[1]);
            traffic.add(point);
            cursor.add(Calendar.DATE, 1);
        }
        data.put("traffic", traffic);

        // 本周期数据：固定近 30 天，同时返回前 30 天用于计算升降
        calendar.setTime(todayStart);
        calendar.add(Calendar.DATE, -29);
        Date periodStart = calendar.getTime();
        calendar.add(Calendar.DATE, -30);
        Date previousStart = calendar.getTime();

        int periodPv = nvl(historyMapper.countPageViewBetween(periodStart, tomorrowStart));
        int periodUv = nvl(historyMapper.countVisitorBetween(periodStart, tomorrowStart));
        List<Map<String, Object>> periodDaily = historyMapper.dailyStats(periodStart, tomorrowStart);
        int peak = 0;
        for (Map<String, Object> row : periodDaily) {
            peak = Math.max(peak, intVal(row.get("pv")));
        }
        Map<String, Object> period = new LinkedHashMap<>();
        period.put("available", periodPv > 0);
        period.put("pageviews", periodPv);
        period.put("visitors", periodUv);
        period.put("activeDays", periodDaily.size());
        period.put("peak", peak);
        period.put("days", 30);
        period.put("previousPageviews", nvl(historyMapper.countPageViewBetween(previousStart, periodStart)));
        period.put("previousVisitors", nvl(historyMapper.countVisitorBetween(previousStart, periodStart)));
        data.put("period", period);

        // 页面排行（近 30 天，只有存在 path 的记录才参与）
        data.put("pages", historyMapper.topPages(periodStart, 4));

        // 活跃时间热力图：周一=0 … 周日=6
        List<Map<String, Object>> cellRows = historyMapper.activityCells(periodStart);
        int[][] grid = new int[7][24];
        int activityTotal = 0;
        for (Map<String, Object> row : cellRows) {
            int weekday = intVal(row.get("wd"));
            int hour = intVal(row.get("hr"));
            int num = intVal(row.get("num"));
            if (weekday >= 0 && weekday < 7 && hour >= 0 && hour < 24) {
                grid[weekday][hour] += num;
                activityTotal += num;
            }
        }
        int maxCell = 0;
        int topWeekday = 0;
        int topHour = 0;
        int[] hourTotals = new int[24];
        int[] weekdayTotals = new int[7];
        for (int w = 0; w < 7; w++) {
            for (int h = 0; h < 24; h++) {
                int value = grid[w][h];
                if (value > maxCell) {
                    maxCell = value;
                }
                hourTotals[h] += value;
                weekdayTotals[w] += value;
                if (weekdayTotals[w] > weekdayTotals[topWeekday]) {
                    topWeekday = w;
                }
                if (hourTotals[h] > hourTotals[topHour]) {
                    topHour = h;
                }
            }
        }
        int night = 0;
        for (int h = 0; h < 24; h++) {
            if (h >= 22 || h <= 5) {
                night += hourTotals[h];
            }
        }
        List<List<Integer>> gridList = new ArrayList<>();
        for (int w = 0; w < 7; w++) {
            List<Integer> line = new ArrayList<>();
            for (int h = 0; h < 24; h++) {
                line.add(grid[w][h]);
            }
            gridList.add(line);
        }
        Map<String, Object> activity = new LinkedHashMap<>();
        activity.put("available", activityTotal > 0);
        activity.put("grid", gridList);
        activity.put("max", maxCell);
        activity.put("topHour", topHour);
        activity.put("topWeekday", topWeekday);
        activity.put("nightRatio", activityTotal == 0 ? 0 : Math.round(night * 100f / activityTotal));
        activity.put("todayVisitors", summary.get("todayVisitors"));
        data.put("activity", activity);

        // 设备与浏览器：按 UA 分组后服务端解析，只返回有数据的分类
        List<Map<String, Object>> uaRows = historyMapper.userAgentStats(periodStart);
        Map<String, Integer> deviceCounts = new LinkedHashMap<>();
        Map<String, Integer> browserCounts = new LinkedHashMap<>();
        for (Map<String, Object> row : uaRows) {
            String ua = strVal(row.get("ua"));
            if (ua == null || ua.isEmpty()) {
                continue;
            }
            int num = intVal(row.get("num"));
            String device = UserAgentUtil.device(ua);
            if (device != null) {
                deviceCounts.merge(device, num, Integer::sum);
            }
            String browser = UserAgentUtil.browserName(ua);
            browserCounts.merge(browser == null ? "其他" : browser, num, Integer::sum);
        }
        Map<String, Object> clients = new LinkedHashMap<>();
        clients.put("available", !deviceCounts.isEmpty() || !browserCounts.isEmpty());
        clients.put("devices", ranked(deviceCounts, 10));
        clients.put("browsers", ranked(browserCounts, 4));
        data.put("clients", clients);

        // 流量来源：只统计有 referrer 的记录（直接访问写入「直接」）
        List<Map<String, Object>> sourceRows = historyMapper.sourceStats(periodStart);
        List<Map<String, Object>> sources = new ArrayList<>();
        int sourceTotal = 0;
        for (Map<String, Object> row : sourceRows) {
            String referrer = strVal(row.get("referrer"));
            int num = intVal(row.get("num"));
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("name", referrer);
            item.put("value", num);
            sources.add(item);
            sourceTotal += num;
        }
        Map<String, Object> sourceData = new LinkedHashMap<>();
        sourceData.put("available", sourceTotal > 0);
        sourceData.put("total", sourceTotal);
        sourceData.put("items", sources);
        data.put("sources", sourceData);

        // 地域分布：只统计已解析出省份的记录，未覆盖的省份不补零
        List<Map<String, Object>> regionRows = historyMapper.regionStats(periodStart);
        List<Map<String, Object>> regions = new ArrayList<>();
        int regionTotal = 0;
        for (Map<String, Object> row : regionRows) {
            String province = strVal(row.get("province"));
            int num = intVal(row.get("num"));
            if (province == null || province.isEmpty() || num <= 0) {
                continue;
            }
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("name", province);
            item.put("value", num);
            regions.add(item);
            regionTotal += num;
        }
        Map<String, Object> regionData = new LinkedHashMap<>();
        regionData.put("available", regionTotal > 0);
        regionData.put("total", regionTotal);
        regionData.put("items", regions);
        data.put("region", regionData);

        // 最近评论：文章评论与留言板留言合并，按时间倒序取最新 8 条，昵称优先、账号兜底
        data.put("comments", latestComments(8));

        analyticsCache.put(days, new AnalyticsSnapshot(data, System.currentTimeMillis()));
        return data;
    }

    /**
     * 推送节奏：GitHub 公开仓库 master 分支的提交记录，按周聚合为活动密度。
     * 服务端缓存 15 分钟；拉取失败时返回上一次成功缓存并标记 stale。
     */
    public Map<String, Object> getPushRhythm() {
        Map<String, Object> cached = pushCache;
        if (cached != null && System.currentTimeMillis() - pushCacheAt < PUSH_CACHE_TTL_MS) {
            return pushWithState(cached, true, false, "");
        }
        synchronized (pushCacheLock) {
            cached = pushCache;
            if (cached != null && System.currentTimeMillis() - pushCacheAt < PUSH_CACHE_TTL_MS) {
                return pushWithState(cached, true, false, "");
            }
            try {
                Map<String, Object> fresh = fetchPushRhythm();
                pushCache = fresh;
                pushCacheAt = System.currentTimeMillis();
                return pushWithState(fresh, false, false, "");
            } catch (Exception e) {
                log.warn("GitHub 推送记录拉取失败：{}", e.getMessage());
                if (cached != null) {
                    String fetchedAt = cached.get("fetchedAt") == null ? "" : String.valueOf(cached.get("fetchedAt"));
                    return pushWithState(cached, true, true,
                            "GitHub 暂时无法访问，展示 " + fetchedAt + " 同步的数据");
                }
                Map<String, Object> empty = new LinkedHashMap<>();
                empty.put("available", false);
                empty.put("branch", PUSH_BRANCH);
                empty.put("repo", PUSH_REPO);
                empty.put("windowDays", PUSH_WEEKS * 7);
                empty.put("weeks", new ArrayList<>());
                empty.put("total", 0);
                empty.put("latest", null);
                empty.put("summary", null);
                empty.put("fetchedAt", "");
                empty.put("cached", false);
                empty.put("stale", true);
                empty.put("message", "GitHub 暂时无法访问，稍后会自动重试");
                return empty;
            }
        }
    }

    private Map<String, Object> pushWithState(Map<String, Object> source, boolean cached, boolean stale, String message) {
        Map<String, Object> out = new LinkedHashMap<>(source);
        out.put("cached", cached);
        out.put("stale", stale);
        out.put("message", message);
        return out;
    }

    /** 拉取 GitHub 提交并聚合为「最近 12 周」周桶，时间统一按北京时间归日 */
    private Map<String, Object> fetchPushRhythm() throws Exception {
        String url = "https://api.github.com/repos/" + PUSH_REPO + "/commits?sha=" + PUSH_BRANCH + "&per_page=100";
        HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(8))
                .header("User-Agent", "vates-site-stats")
                .header("Accept", "application/vnd.github+json")
                .GET()
                .build();
        HttpResponse<String> response = pushHttpClient.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() != 200) {
            throw new IllegalStateException("GitHub HTTP " + response.statusCode());
        }
        JsonNode root = objectMapper.readTree(response.body());
        if (!root.isArray()) {
            throw new IllegalStateException("GitHub 返回格式异常");
        }

        LocalDate today = LocalDate.now(PUSH_ZONE);
        LocalDate firstWeekStart = today.with(DayOfWeek.MONDAY).minusWeeks(PUSH_WEEKS - 1L);
        int[] counts = new int[PUSH_WEEKS];
        java.util.TreeSet<LocalDate> commitDays = new java.util.TreeSet<>();
        List<Map<String, Object>> commits = new ArrayList<>();
        Instant latestInstant = null;
        Map<String, Object> latest = null;

        for (JsonNode node : root) {
            JsonNode commit = node.path("commit");
            String rawDate = commit.path("committer").path("date").asText("");
            if (rawDate.isEmpty()) {
                rawDate = commit.path("author").path("date").asText("");
            }
            if (rawDate.isEmpty()) {
                continue;
            }
            Instant instant = Instant.parse(rawDate);
            LocalDate day = instant.atZone(PUSH_ZONE).toLocalDate();
            commitDays.add(day);
            int weekIndex = (int) ChronoUnit.WEEKS.between(firstWeekStart, day.with(DayOfWeek.MONDAY));
            if (weekIndex >= 0 && weekIndex < PUSH_WEEKS) {
                counts[weekIndex]++;
            }
            String sha = node.path("sha").asText("");
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("sha", sha.length() > 7 ? sha.substring(0, 7) : sha);
            item.put("date", day.toString());
            item.put("time", instant.atZone(PUSH_ZONE)
                    .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")));
            item.put("message", firstLine(commit.path("message").asText("")));
            commits.add(item);
            if (latestInstant == null || instant.isAfter(latestInstant)) {
                latestInstant = instant;
                latest = item;
            }
        }

        List<Map<String, Object>> weeks = new ArrayList<>();
        int total = 0;
        for (int i = 0; i < PUSH_WEEKS; i++) {
            LocalDate start = firstWeekStart.plusWeeks(i);
            Map<String, Object> week = new LinkedHashMap<>();
            week.put("start", start.toString());
            week.put("end", start.plusDays(6).toString());
            week.put("count", counts[i]);
            weeks.add(week);
            total += counts[i];
        }

        Map<String, Object> summary = null;
        if (!commits.isEmpty()) {
            LocalDate lastDay = latestInstant.atZone(PUSH_ZONE).toLocalDate();
            LocalDate previousDay = commitDays.lower(lastDay);
            summary = new LinkedHashMap<>();
            summary.put("lastGapDays", previousDay == null ? null : ChronoUnit.DAYS.between(previousDay, lastDay));
            summary.put("avgPerWeek", Math.round(total * 10.0 / PUSH_WEEKS) / 10.0);
            int streak = 0;
            LocalDate cursor = lastDay;
            while (commitDays.contains(cursor)) {
                streak++;
                cursor = cursor.minusDays(1);
            }
            summary.put("streakDays", streak);
            summary.put("lastDate", lastDay.toString());
        }

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("available", total > 0);
        data.put("branch", PUSH_BRANCH);
        data.put("repo", PUSH_REPO);
        data.put("windowDays", PUSH_WEEKS * 7);
        data.put("weeks", weeks);
        data.put("total", total);
        data.put("latest", latest);
        data.put("summary", summary);
        data.put("fetchedAt", LocalDateTime.now(PUSH_ZONE).format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")));
        return data;
    }

    private String firstLine(String text) {
        if (text == null) {
            return "";
        }
        int index = text.indexOf('\n');
        return index >= 0 ? text.substring(0, index).trim() : text.trim();
    }

    /** 最近评论：补全展示名、头像与所在页面 */
    private List<Map<String, Object>> latestComments(int limit) {
        List<Comment> comments = commentMapper.latestComments(limit);
        if (comments.isEmpty()) {
            return new ArrayList<>();
        }
        List<Long> userIds = new ArrayList<>();
        List<Long> articleIds = new ArrayList<>();
        for (Comment comment : comments) {
            if (comment.getUserId() != null) {
                userIds.add(comment.getUserId());
            }
            Long articleId = articleIdOf(comment);
            if (articleId != null) {
                articleIds.add(articleId);
            }
        }
        Map<Long, SysUser> userMap = new HashMap<>();
        if (!userIds.isEmpty()) {
            userMapper.selectBatchIds(userIds).forEach(user -> userMap.put(user.getId(), user));
        }
        Map<Long, String> titleMap = new HashMap<>();
        if (!articleIds.isEmpty()) {
            articleMapper.selectBatchIds(articleIds).forEach(article -> titleMap.put(article.getId(), article.getArticleTitle()));
        }

        List<Map<String, Object>> result = new ArrayList<>();
        for (Comment comment : comments) {
            String fallbackName = comment.getUsername();
            String name = comment.getUserId() == null
                    ? (fallbackName == null || fallbackName.trim().isEmpty() ? "匿名网友" : fallbackName)
                    : UserDisplayNames.of(userMap.get(comment.getUserId()));
            String avatar = comment.getIsAnonymous() != null && comment.getIsAnonymous() == 1
                    ? comment.getAnonymousAvatar() : comment.getAvatar();
            Long articleId = articleIdOf(comment);
            String pageTitle;
            String path;
            if (articleId != null) {
                pageTitle = titleMap.get(articleId);
                path = "/article/" + articleId;
            } else {
                pageTitle = "留言板";
                path = "/message";
            }
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", comment.getId());
            item.put("name", name);
            item.put("avatar", avatar);
            item.put("content", comment.getCommentContent());
            item.put("createTime", comment.getCreateTime());
            item.put("commentType", comment.getCommentType());
            // 身份徽章/名字配色所需字段：与文章评论区 Comment.vue 使用同一套判断条件
            SysUser author = comment.getUserId() == null ? null : userMap.get(comment.getUserId());
            item.put("userId", comment.getUserId());
            item.put("isAnonymous", comment.getIsAnonymous());
            item.put("userType", author == null ? null : UserRole.normalize(author.getUserType()));
            item.put("pageTitle", pageTitle);
            item.put("path", path);
            result.add(item);
        }
        return result;
    }

    private Long articleIdOf(Comment comment) {
        if (!"article".equals(comment.getCommentType()) || comment.getSource() == null) {
            return null;
        }
        try {
            return Long.parseLong(comment.getSource().trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** 计数列表：按数量倒序，可选把前 N 名之外的合并为「其他」 */
    private List<Map<String, Object>> ranked(Map<String, Integer> counts, int limit) {
        List<Map.Entry<String, Integer>> entries = new ArrayList<>(counts.entrySet());
        entries.sort((a, b) -> b.getValue() - a.getValue());
        List<Map<String, Object>> result = new ArrayList<>();
        int other = 0;
        for (int i = 0; i < entries.size(); i++) {
            if (i < limit) {
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("name", entries.get(i).getKey());
                item.put("value", entries.get(i).getValue());
                result.add(item);
            } else {
                other += entries.get(i).getValue();
            }
        }
        if (other > 0) {
            for (Map<String, Object> item : result) {
                if ("其他".equals(item.get("name"))) {
                    item.put("value", intVal(item.get("value")) + other);
                    return result;
                }
            }
            Map<String, Object> rest = new LinkedHashMap<>();
            rest.put("name", "其他");
            rest.put("value", other);
            result.add(rest);
        }
        return result;
    }

    private int nvl(Integer value) {
        return value == null ? 0 : value;
    }

    private int intVal(Object value) {
        if (value instanceof Number) {
            return ((Number) value).intValue();
        }
        try {
            return value == null ? 0 : Integer.parseInt(String.valueOf(value));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /** IP 脱敏：IPv4 隐藏最后一段，IPv6 隐藏最后一段 */
    private String maskIp(String ip) {
        if (ip == null || ip.isEmpty()) {
            return ip;
        }
        if (ip.indexOf('.') >= 0) {
            int idx = ip.lastIndexOf('.');
            return idx > 0 ? ip.substring(0, idx) + ".*" : ip;
        }
        int idx = ip.lastIndexOf(':');
        return idx > 0 ? ip.substring(0, idx) + ":*" : ip;
    }

    /** 埋点：记录访问（页面路径、User-Agent、来源主机名；省份由 ip2region 解析） */
    public void recordVisit(HttpServletRequest request, String path, String referrer, Long userId) {
        try {
            String ip = ClientIpUtil.resolve(request);
            History history = new History();
            history.setIp(ip);
            history.setProvince(resolveProvince(ip));
            history.setPath(trimToNull(path, 255));
            history.setUserAgent(trimToNull(request.getHeader("User-Agent"), 500));
            String source = trimToNull(referrer, 255);
            // 直接访问没有来源主机名，写入「直接」以便与历史缺失数据区分
            history.setReferrer(source == null ? "直接" : source);
            if (userId != null) {
                SysUser user = userMapper.selectById(userId);
                if (user != null) {
                    history.setUserId(user.getId());
                    history.setUsername(user.getUsername());
                    history.setAvatar(user.getAvatar());
                }
            }
            history.setCreateTime(new Date());
            historyMapper.insert(history);
        } catch (Exception ignored) {
        }
    }

    /** 省份：取 ip2region 结果第一段并去掉行政后缀；解析失败记为「未知」 */
    private String resolveProvince(String ip) {
        try {
            String location = ipLocationUtil.resolve(ip);
            if (location == null || location.trim().isEmpty() || "未知".equals(location)) {
                return "未知";
            }
            String province = location.split("·")[0].trim();
            province = province.replace("壮族自治区", "").replace("回族自治区", "")
                    .replace("维吾尔自治区", "").replace("特别行政区", "")
                    .replace("自治区", "").replace("省", "").replace("市", "");
            return province.isEmpty() ? "未知" : province;
        } catch (Exception e) {
            return "未知";
        }
    }

    private String trimToNull(String value, int maxLength) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        if (trimmed.isEmpty()) {
            return null;
        }
        return trimmed.length() > maxLength ? trimmed.substring(0, maxLength) : trimmed;
    }

    private String randomFrom(String jsonArray) {
        try {
            if (jsonArray != null && !jsonArray.isEmpty()) {
                List<String> list = objectMapper.readValue(jsonArray, new com.fasterxml.jackson.core.type.TypeReference<List<String>>() {
                });
                if (!list.isEmpty()) {
                    return list.get(new java.util.Random().nextInt(list.size()));
                }
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    private String strVal(Object value) {
        return value == null ? null : String.valueOf(value);
    }
}
