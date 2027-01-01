package com.vates.server.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.vates.server.common.AnonymousAvatars;
import com.vates.server.common.ApiException;
import com.vates.server.common.IpLocationUtil;
import com.vates.server.common.MaintenanceService;
import com.vates.server.common.Result;
import com.vates.server.common.ServerStatusService;
import com.vates.server.common.SlugUtil;
import com.vates.server.common.TokenUtil;
import com.vates.server.common.UserAgentUtil;
import com.vates.server.common.UserRole;
import com.vates.server.entity.Article;
import com.vates.server.entity.Comment;
import com.vates.server.entity.Friend;
import com.vates.server.entity.History;
import com.vates.server.entity.Label;
import com.vates.server.entity.LoveAlbum;
import com.vates.server.entity.ResourceInfo;
import com.vates.server.entity.ResourcePath;
import com.vates.server.entity.Sort;
import com.vates.server.entity.SysUser;
import com.vates.server.entity.TreeHole;
import com.vates.server.entity.WebInfo;
import com.vates.server.job.FriendMonitorJob;
import com.vates.server.mapper.ArticleMapper;
import com.vates.server.mapper.CommentMapper;
import com.vates.server.mapper.FriendMapper;
import com.vates.server.mapper.HistoryMapper;
import com.vates.server.mapper.LabelMapper;
import com.vates.server.mapper.LoveAlbumMapper;
import com.vates.server.mapper.ResourceMapper;
import com.vates.server.mapper.ResourcePathMapper;
import com.vates.server.mapper.SortMapper;
import com.vates.server.mapper.SysUserMapper;
import com.vates.server.mapper.TreeHoleMapper;
import com.vates.server.mapper.WebInfoMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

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
import java.util.Objects;
import java.util.TreeSet;
import java.util.stream.Collectors;

/**
 * 站点信息模块：站点配置、分类标签、赞赏、收藏、树洞、照片墙、友链、访问统计等
 */
@RestController
public class WebInfoController extends BaseController {

    private final WebInfoMapper webInfoMapper;
    private final SortMapper sortMapper;
    private final LabelMapper labelMapper;
    private final ArticleMapper articleMapper;
    private final SysUserMapper userMapper;
    private final TreeHoleMapper treeHoleMapper;
    private final ResourcePathMapper resourcePathMapper;
    private final ResourceMapper resourceMapper;
    private final LoveAlbumMapper loveAlbumMapper;
    private final FriendMapper friendMapper;
    private final FriendMonitorJob friendMonitorJob;
    private final HistoryMapper historyMapper;
    private final CommentMapper commentMapper;
    private final IpLocationUtil ipLocationUtil;
    private final TokenUtil tokenUtil;
    private final ObjectMapper objectMapper;
    private final ServerStatusService serverStatusService;
    private final MaintenanceService maintenanceService;

    @Value("${vates.boss-user-id}")
    private Long bossUserId;

    /** 推送节奏：GitHub 公开仓库 + 真实分支；匿名 API 每小时 60 次，服务端统一代理并缓存 15 分钟 */
    private static final Logger log = LoggerFactory.getLogger(WebInfoController.class);
    private static final String PUSH_REPO = "King-Jsnws/jsnws-blog";
    private static final String PUSH_BRANCH = "master";
    private static final int PUSH_WEEKS = 12;
    private static final long PUSH_CACHE_TTL_MS = 15 * 60 * 1000L;
    private static final ZoneId PUSH_ZONE = ZoneId.of("Asia/Shanghai");

    private final HttpClient pushHttpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();
    private final Object pushCacheLock = new Object();
    private volatile Map<String, Object> pushCache;
    private volatile long pushCacheAt = 0L;

    /** 页脚访问量摘要缓存：全站页面都会请求，整表聚合结果做 10 秒缓存 */
    private static final long VISIT_SUMMARY_CACHE_MS = 10_000L;
    private volatile Map<String, Object> visitSummaryCache;
    private volatile long visitSummaryCacheAt = 0L;

    /** 站点统计缓存：一次请求要执行十余条 history 聚合查询，按区间做 30 秒缓存 */
    private static final long ANALYTICS_CACHE_MS = 30_000L;
    private final java.util.concurrent.ConcurrentHashMap<Integer, AnalyticsSnapshot> analyticsCache =
            new java.util.concurrent.ConcurrentHashMap<>();

    private static final class AnalyticsSnapshot {
        final Map<String, Object> data;
        final long at;

        AnalyticsSnapshot(Map<String, Object> data, long at) {
            this.data = data;
            this.at = at;
        }
    }

    public WebInfoController(WebInfoMapper webInfoMapper, SortMapper sortMapper, LabelMapper labelMapper,
                             ArticleMapper articleMapper, SysUserMapper userMapper, TreeHoleMapper treeHoleMapper,
                             ResourcePathMapper resourcePathMapper, ResourceMapper resourceMapper,
                             LoveAlbumMapper loveAlbumMapper,
                             FriendMapper friendMapper,
                             FriendMonitorJob friendMonitorJob,
                             HistoryMapper historyMapper, CommentMapper commentMapper,
                             IpLocationUtil ipLocationUtil,
                             TokenUtil tokenUtil, ObjectMapper objectMapper,
                             ServerStatusService serverStatusService,
                             MaintenanceService maintenanceService) {
        this.webInfoMapper = webInfoMapper;
        this.sortMapper = sortMapper;
        this.labelMapper = labelMapper;
        this.articleMapper = articleMapper;
        this.userMapper = userMapper;
        this.treeHoleMapper = treeHoleMapper;
        this.resourcePathMapper = resourcePathMapper;
        this.resourceMapper = resourceMapper;
        this.loveAlbumMapper = loveAlbumMapper;
        this.friendMapper = friendMapper;
        this.friendMonitorJob = friendMonitorJob;
        this.historyMapper = historyMapper;
        this.commentMapper = commentMapper;
        this.ipLocationUtil = ipLocationUtil;
        this.tokenUtil = tokenUtil;
        this.objectMapper = objectMapper;
        this.serverStatusService = serverStatusService;
        this.maintenanceService = maintenanceService;
    }

    // ==================== 前台 ====================

    /** 站点信息（访问统计由前台路由切换时调用 /webInfo/recordVisit 上报） */
    @GetMapping("/webInfo/getWebInfo")
    public Result<WebInfo> getWebInfo() {
        WebInfo webInfo = webInfoMapper.selectById(1L);
        // 服务端兜底：环境变量强制开启时对外表现为“已开启”，避免维护状态锁死前台
        if (webInfo != null && maintenanceService.isForceOpen() && Boolean.FALSE.equals(webInfo.getStatus())) {
            webInfo.setStatus(true);
        }
        if (webInfo != null) {
            webInfo.setRandomBackground(randomBackgroundJson());
        }
        return Result.ok(webInfo);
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

    /** 访问埋点：前台每次路由切换上报当前路径与来源主机名 */
    @PostMapping("/webInfo/recordVisit")
    public Result<Void> recordVisit(@RequestBody(required = false) Map<String, Object> params,
                                    HttpServletRequest request) {
        String path = params == null ? null : strVal(params.get("path"));
        String referrer = params == null ? null : strVal(params.get("referrer"));
        recordHistory(request, path, referrer);
        return Result.ok();
    }

    /** 服务状态：返回服务器处理器 / 内存 / 存储 / 系统版本，数据来自 5 秒一次的缓存采样 */
    @GetMapping("/webInfo/serverStatus")
    public Result<Map<String, Object>> getServerStatus() {
        return Result.ok(serverStatusService.getSnapshot());
    }

    /** 随机头像：从后台「随机头像」配置中随机取一张，未配置时回落到本地匿名头像 */
    @GetMapping("/webInfo/getRandomAvatar")
    public Result<String> getRandomAvatar() {
        WebInfo webInfo = webInfoMapper.selectById(1L);
        String avatar = randomFrom(webInfo == null ? null : webInfo.getRandomAvatar());
        return Result.ok(avatar == null || avatar.isEmpty() ? AnonymousAvatars.random() : avatar);
    }

    /** 站长信息：web_info 表没有站长姓名字段，头像卡片上的站长名称取站长账号的昵称 */
    @GetMapping("/webInfo/getBossInfo")
    public Result<Map<String, Object>> getBossInfo() {
        SysUser boss = userMapper.selectById(bossUserId);
        if (boss == null) {
            return Result.ok(new LinkedHashMap<>());
        }
        Map<String, Object> map = new LinkedHashMap<>();
        String nickname = boss.getNickname();
        map.put("username", nickname == null || nickname.trim().isEmpty() ? boss.getUsername() : nickname);
        map.put("avatar", boss.getAvatar());
        map.put("introduction", boss.getIntroduction());
        return Result.ok(map);
    }

    /** 分类信息（含分类文章数、标签及标签文章数），按 priority 升序 */
    @GetMapping("/webInfo/getSortInfo")
    public Result<List<Sort>> getSortInfo() {
        List<Sort> sorts = sortMapper.selectList(new QueryWrapper<Sort>().orderByAsc("priority"));
        List<Label> labels = labelMapper.selectList(new QueryWrapper<Label>().orderByAsc("id"));
        Map<Long, List<Label>> labelMap = labels.stream().collect(Collectors.groupingBy(Label::getSortId));

        // 只 select 单列时，该列为 NULL 的行会被 MyBatis 映射成 null 元素，这里统一剔除；
        // 改为 SQL GROUP BY 聚合，避免把整表文章行拉到应用层计数
        Map<Long, Long> sortCounts = countMap(articleMapper.selectMaps(new QueryWrapper<Article>()
                .select("sort_id", "COUNT(*) AS total").isNotNull("sort_id").groupBy("sort_id")), "sort_id");
        Map<Long, Long> labelCounts = countMap(articleMapper.selectMaps(new QueryWrapper<Article>()
                .select("label_id", "COUNT(*) AS total").isNotNull("label_id").groupBy("label_id")), "label_id");

        for (Sort sort : sorts) {
            sort.setCountOfSort(sortCounts.getOrDefault(sort.getId(), 0L).intValue());
            List<Label> sortLabels = labelMap.getOrDefault(sort.getId(), new ArrayList<>());
            for (Label label : sortLabels) {
                label.setCountOfLabel(labelCounts.getOrDefault(label.getId(), 0L).intValue());
            }
            sort.setLabels(sortLabels);
        }
        return Result.ok(sorts);
    }

    /** 分类与标签（后台文章编辑、标签管理用；带文章数，标签管理页的「文章总数」列依赖它） */
    @GetMapping("/webInfo/listSortAndLabel")
    public Result<Map<String, Object>> listSortAndLabel() {
        List<Sort> sorts = sortMapper.selectList(new QueryWrapper<Sort>().orderByAsc("priority"));
        List<Label> labels = labelMapper.selectList(new QueryWrapper<Label>().orderByAsc("id"));
        Map<Long, Long> sortCounts = countMap(articleMapper.selectMaps(new QueryWrapper<Article>()
                .select("sort_id", "COUNT(*) AS total").isNotNull("sort_id").groupBy("sort_id")), "sort_id");
        Map<Long, Long> labelCounts = countMap(articleMapper.selectMaps(new QueryWrapper<Article>()
                .select("label_id", "COUNT(*) AS total").isNotNull("label_id").groupBy("label_id")), "label_id");
        for (Sort sort : sorts) {
            sort.setCountOfSort(sortCounts.getOrDefault(sort.getId(), 0L).intValue());
        }
        for (Label label : labels) {
            label.setCountOfLabel(labelCounts.getOrDefault(label.getId(), 0L).intValue());
        }
        Map<String, Object> data = new HashMap<>();
        data.put("sorts", sorts);
        data.put("labels", labels);
        return Result.ok(data);
    }

    /** 收藏夹：{分类: [条目]} */
    @GetMapping("/webInfo/listCollect")
    public Result<Map<String, List<Map<String, Object>>>> listCollect() {
        List<ResourcePath> list = resourcePathMapper.selectList(new QueryWrapper<ResourcePath>()
                .eq("type", "favorites").eq("status", true).orderByDesc("create_time"));
        Map<String, List<Map<String, Object>>> data = new LinkedHashMap<>();
        for (ResourcePath rp : list) {
            String key = rp.getClassify() == null || rp.getClassify().isEmpty() ? "默认" : rp.getClassify();
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", rp.getId());
            item.put("url", rp.getUrl());
            item.put("cover", rp.getCover());
            item.put("title", rp.getTitle());
            item.put("introduction", rp.getIntroduction());
            data.computeIfAbsent(key, k -> new ArrayList<>()).add(item);
        }
        return Result.ok(data);
    }

    /** 树洞列表：nickname 为展示字段，按 user_id 关联用户实时补齐（昵称优先、账号兜底，无用户记为匿名网友） */
    @GetMapping("/webInfo/listTreeHole")
    public Result<List<TreeHole>> listTreeHole() {
        List<TreeHole> list = treeHoleMapper.selectList(new QueryWrapper<TreeHole>().orderByDesc("create_time"));
        Map<Long, SysUser> userMap = new HashMap<>();
        List<Long> userIds = list.stream().map(TreeHole::getUserId).filter(Objects::nonNull).distinct()
                .collect(Collectors.toList());
        if (!userIds.isEmpty()) {
            userMapper.selectBatchIds(userIds).forEach(u -> userMap.put(u.getId(), u));
        }
        for (TreeHole treeHole : list) {
            // 访客自填名称优先，未填时按关联用户补齐展示名
            if (treeHole.getNickname() == null || treeHole.getNickname().trim().isEmpty()) {
                treeHole.setNickname(displayName(userMap.get(treeHole.getUserId())));
            }
            // 邮箱只给后台看，前台列表不返回
            treeHole.setEmail(null);
        }
        return Result.ok(list);
    }

    /** 树洞匿名发言频率限制：同一 IP 10 秒内只允许 1 条 */
    private static final long TREE_HOLE_INTERVAL_MS = 10_000L;
    private static final int TREE_HOLE_MAX_LENGTH = 200;
    private static final int TREE_HOLE_NAME_MAX_LENGTH = 32;
    private static final int TREE_HOLE_EMAIL_MAX_LENGTH = 128;
    /** 留言分类（与前端留言墙筛选标签一一对应） */
    private static final java.util.Set<String> TREE_HOLE_CATEGORIES =
            new java.util.HashSet<>(java.util.Arrays.asList("info", "suggest", "bug", "features", "other"));
    /** 留言墙便签配色：统一主题蓝色系五档浅蓝 */
    private static final java.util.Set<String> TREE_HOLE_COLORS =
            new java.util.HashSet<>(java.util.Arrays.asList("blue1", "blue2", "blue3", "blue4", "blue5"));
    private static final java.util.regex.Pattern TREE_HOLE_EMAIL_PATTERN =
            java.util.regex.Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    private static final Map<String, Long> TREE_HOLE_LAST_POST = new java.util.concurrent.ConcurrentHashMap<>();

    /** 保存树洞（游客可用；头像只由服务端决定，忽略客户端传入） */
    @PostMapping("/webInfo/saveTreeHole")
    public Result<TreeHole> saveTreeHole(@RequestBody Map<String, Object> params, HttpServletRequest request) {
        String message = params.get("message") == null ? null : String.valueOf(params.get("message")).trim();
        if (message == null || message.isEmpty()) {
            throw new ApiException("树洞内容不能为空！");
        }
        if (message.length() > TREE_HOLE_MAX_LENGTH) {
            throw new ApiException("树洞内容不能超过 " + TREE_HOLE_MAX_LENGTH + " 个字符！");
        }
        String nickname = trimToNull(params.get("nickname"));
        if (nickname != null && nickname.length() > TREE_HOLE_NAME_MAX_LENGTH) {
            throw new ApiException("名称不能超过 " + TREE_HOLE_NAME_MAX_LENGTH + " 个字符！");
        }
        String email = trimToNull(params.get("email"));
        if (email != null && (email.length() > TREE_HOLE_EMAIL_MAX_LENGTH
                || !TREE_HOLE_EMAIL_PATTERN.matcher(email).matches())) {
            throw new ApiException("邮箱格式不正确！");
        }
        String category = trimToNull(params.get("category"));
        if (category == null) {
            category = "other";
        } else if (!TREE_HOLE_CATEGORIES.contains(category)) {
            throw new ApiException("留言分类不正确！");
        }
        String color = trimToNull(params.get("color"));
        if (color != null && !TREE_HOLE_COLORS.contains(color)) {
            throw new ApiException("留言墙颜色不正确！");
        }
        String ip = clientIp(request);
        long now = System.currentTimeMillis();
        Long last = TREE_HOLE_LAST_POST.get(ip);
        if (last != null && now - last < TREE_HOLE_INTERVAL_MS) {
            throw new ApiException("发言太频繁，请稍后再试！");
        }
        Long userId = currentUserId();
        SysUser user = userId == null ? null : userMapper.selectById(userId);
        WebInfo webInfo = webInfoMapper.selectById(1L);

        TreeHole treeHole = new TreeHole();
        treeHole.setUserId(userId);
        treeHole.setMessage(message);
        treeHole.setNickname(nickname);
        treeHole.setEmail(email);
        treeHole.setCategory(category);
        treeHole.setColor(color);
        if (user != null) {
            // 登录用户一律使用库中头像，防止冒充他人
            String avatar = user.getAvatar();
            treeHole.setAvatar(avatar == null || avatar.isEmpty()
                    ? randomFrom(webInfo == null ? null : webInfo.getRandomAvatar())
                    : avatar);
        } else {
            String randomAvatar = randomFrom(webInfo == null ? null : webInfo.getRandomAvatar());
            // 未登录（匿名）发言：站点未配置随机头像时，沿用匿名留言的本地随机头像约定，
            // 避免 avatar 为 null 导致弹幕前端 v-if 不渲染头像
            treeHole.setAvatar(randomAvatar == null || randomAvatar.isEmpty()
                    ? AnonymousAvatars.random() : randomAvatar);
        }
        treeHole.setCreateTime(new Date());
        treeHole.setIp(ip);
        treeHoleMapper.insert(treeHole);
        TREE_HOLE_LAST_POST.put(ip, now);
        // 返回给发帖人：访客自填名称优先，未填时用关联用户展示名
        if (treeHole.getNickname() == null || treeHole.getNickname().trim().isEmpty()) {
            treeHole.setNickname(displayName(user));
        }
        return Result.ok(treeHole);
    }

    /** 弹幕/树洞展示名：昵称优先、账号兜底，无用户时与匿名留言称呼一致 */
    private String displayName(SysUser user) {
        if (user == null) {
            return "匿名网友";
        }
        String nickname = user.getNickname();
        if (nickname != null && !nickname.trim().isEmpty()) {
            return nickname;
        }
        String username = user.getUsername();
        return username == null || username.trim().isEmpty() ? "匿名网友" : username;
    }

    /** 相册分组（照片墙封面）：[{classify, count, introduction, isPrivate, covers}] */
    @GetMapping("/webInfo/listAdminLovePhoto")
    public Result<List<Map<String, Object>>> listAdminLovePhoto() {
        List<ResourcePath> list = resourcePathMapper.selectList(new QueryWrapper<ResourcePath>()
                .eq("type", "lovePhoto").eq("status", true).orderByDesc("create_time"));
        Map<String, LoveAlbum> albumMap = loveAlbumMapper.selectList(null).stream()
                .filter(album -> album.getClassify() != null)
                .collect(Collectors.toMap(LoveAlbum::getClassify, album -> album, (a, b) -> a));
        Map<String, Long> counts = list.stream()
                .collect(Collectors.groupingBy(rp -> rp.getClassify() == null ? "" : rp.getClassify(), Collectors.counting()));
        // 每个相册取最新三张封面；私密相册的封面照常展示，照片列表仍需密码
        Map<String, List<String>> covers = new LinkedHashMap<>();
        list.forEach(rp -> {
            String classify = rp.getClassify() == null ? "" : rp.getClassify();
            if (rp.getCover() == null || rp.getCover().isEmpty()) {
                return;
            }
            List<String> albumCovers = covers.computeIfAbsent(classify, key -> new ArrayList<>());
            if (albumCovers.size() < 3) {
                albumCovers.add(rp.getCover());
            }
        });
        List<Map<String, Object>> data = new ArrayList<>();
        counts.forEach((classify, count) -> {
            LoveAlbum album = albumMap.get(classify);
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("classify", classify);
            item.put("count", count.intValue());
            item.put("introduction", album == null || album.getIntroduction() == null ? "" : album.getIntroduction());
            item.put("title", album == null || album.getTitle() == null ? "" : album.getTitle());
            item.put("shootDate", album == null || album.getShootDate() == null ? "" : album.getShootDate());
            item.put("location", album == null || album.getLocation() == null ? "" : album.getLocation());
            item.put("tags", album == null || album.getTags() == null ? "" : album.getTags());
            item.put("slug", effectiveSlug(album, classify));
            item.put("isPrivate", isPrivateAlbum(album));
            item.put("covers", covers.getOrDefault(classify, new ArrayList<>()));
            data.add(item);
        });
        return Result.ok(data);
    }

    /** 相册别名兜底：后台没填时按分类名生成稳定的短别名 */
    private String effectiveSlug(LoveAlbum album, String classify) {
        if (album != null && album.getSlug() != null && !album.getSlug().trim().isEmpty()) {
            return album.getSlug().trim();
        }
        String name = classify == null || classify.trim().isEmpty() ? "album" : classify.trim();
        return "album-" + Integer.toUnsignedString(name.hashCode(), 36);
    }

    /** 规范化别名：小写、空白转连字符、只保留字母数字与连字符 */
    private String normalizeSlug(String raw) {
        if (raw == null) {
            return "";
        }
        String slug = raw.trim().toLowerCase()
                .replaceAll("\\s+", "-")
                .replaceAll("[^a-z0-9-]", "")
                .replaceAll("-{2,}", "-")
                .replaceAll("^-+|-+$", "");
        return slug;
    }

    /** 别名唯一化：与其它相册重复时自动追加 -2、-3… */
    private String uniqueSlug(String base, String classify) {
        String slug = base;
        int suffix = 2;
        while (true) {
            LoveAlbum exist = loveAlbumMapper.selectOne(new QueryWrapper<LoveAlbum>().eq("slug", slug));
            if (exist == null || classify.equals(exist.getClassify())) {
                return slug;
            }
            slug = base + "-" + suffix;
            suffix++;
        }
    }

    /** 按别名查询相册（前台详情直达） */
    @GetMapping("/webInfo/getLoveAlbumBySlug")
    public Result<Map<String, Object>> getLoveAlbumBySlug(@RequestParam("slug") String slug) {
        List<LoveAlbum> albums = loveAlbumMapper.selectList(null);
        List<String> classifies = resourcePathMapper.selectList(new QueryWrapper<ResourcePath>()
                        .eq("type", "lovePhoto").eq("status", true).select("DISTINCT classify"))
                .stream().map(ResourcePath::getClassify).filter(name -> name != null && !name.isEmpty())
                .collect(Collectors.toList());
        for (LoveAlbum album : albums) {
            if (album.getClassify() != null && !classifies.contains(album.getClassify())) {
                classifies.add(album.getClassify());
            }
        }
        for (String classify : classifies) {
            LoveAlbum album = albums.stream()
                    .filter(item -> classify.equals(item.getClassify()))
                    .findFirst().orElse(null);
            if (slug.equals(effectiveSlug(album, classify))) {
                Map<String, Object> data = new LinkedHashMap<>();
                data.put("classify", classify);
                data.put("slug", effectiveSlug(album, classify));
                data.put("introduction", album == null ? "" : album.getIntroduction());
                data.put("title", album == null || album.getTitle() == null ? "" : album.getTitle());
                data.put("shootDate", album == null || album.getShootDate() == null ? "" : album.getShootDate());
                data.put("location", album == null || album.getLocation() == null ? "" : album.getLocation());
                data.put("tags", album == null || album.getTags() == null ? "" : album.getTags());
                data.put("isPrivate", isPrivateAlbum(album));
                // 私密相册未解锁时也要有整页模糊背景：返回该相册最新一张照片的封面
                ResourcePath coverPhoto = resourcePathMapper.selectOne(new QueryWrapper<ResourcePath>()
                        .eq("type", "lovePhoto").eq("status", true).eq("classify", classify)
                        .isNotNull("cover").ne("cover", "").orderByDesc("create_time").last("LIMIT 1"));
                data.put("cover", coverPhoto == null ? "" : coverPhoto.getCover());
                return Result.ok(data);
            }
        }
        throw new ApiException("相册不存在！");
    }

    private boolean isPrivateAlbum(LoveAlbum album) {
        return album != null && album.getIsPrivate() != null && album.getIsPrivate() == 1;
    }

    /** 后台读取相册简介与私密设置（含密码，仅管理员） */
    @GetMapping("/webInfo/listLoveAlbumMeta")
    public Result<List<LoveAlbum>> listLoveAlbumMeta() {
        return Result.ok(loveAlbumMapper.selectList(new QueryWrapper<LoveAlbum>().orderByAsc("id")));
    }

    /** 保存相册简介、别名与私密设置（管理员） */
    @PostMapping("/webInfo/saveLoveAlbum")
    public Result<Void> saveLoveAlbum(@RequestBody LoveAlbum loveAlbum) {
        String classify = loveAlbum.getClassify() == null ? "" : loveAlbum.getClassify().trim();
        if (classify.isEmpty()) {
            throw new ApiException("相册分类不能为空！");
        }
        String introduction = loveAlbum.getIntroduction() == null ? "" : loveAlbum.getIntroduction().trim();
        String title = loveAlbum.getTitle() == null ? "" : loveAlbum.getTitle().trim();
        String shootDate = loveAlbum.getShootDate() == null ? "" : loveAlbum.getShootDate().trim();
        String location = loveAlbum.getLocation() == null ? "" : loveAlbum.getLocation().trim();
        String tags = loveAlbum.getTags() == null ? "" : loveAlbum.getTags().trim();
        boolean isPrivate = loveAlbum.getIsPrivate() != null && loveAlbum.getIsPrivate() == 1;
        String password = loveAlbum.getPassword() == null ? "" : loveAlbum.getPassword().trim();
        if (isPrivate && password.isEmpty()) {
            throw new ApiException("私密相册必须设置访问密码！");
        }
        LoveAlbum exist = loveAlbumMapper.selectOne(new QueryWrapper<LoveAlbum>().eq("classify", classify));
        // 别名留空时沿用已有别名，没有则按分类名生成兜底；重复时自动追加后缀
        String rawSlug = normalizeSlug(loveAlbum.getSlug());
        String baseSlug = rawSlug.isEmpty() ? effectiveSlug(exist, classify) : rawSlug;
        String slug = uniqueSlug(baseSlug, classify);
        if (exist == null) {
            LoveAlbum album = new LoveAlbum();
            album.setClassify(classify);
            album.setIntroduction(introduction);
            album.setTitle(title);
            album.setShootDate(shootDate);
            album.setLocation(location);
            album.setTags(tags);
            album.setSlug(slug);
            album.setIsPrivate(isPrivate ? 1 : 0);
            album.setPassword(isPrivate ? password : null);
            album.setCreateTime(new Date());
            album.setUpdateTime(new Date());
            loveAlbumMapper.insert(album);
        } else {
            exist.setIntroduction(introduction);
            exist.setTitle(title);
            exist.setShootDate(shootDate);
            exist.setLocation(location);
            exist.setTags(tags);
            exist.setSlug(slug);
            exist.setIsPrivate(isPrivate ? 1 : 0);
            exist.setPassword(isPrivate ? password : null);
            exist.setUpdateTime(new Date());
            loveAlbumMapper.updateById(exist);
        }
        return Result.ok();
    }

    /** 私密相册访问凭证：密码校验通过后发放短期 token，照片接口凭 token 才返回数据 */
    private static final Map<String, String> ALBUM_TOKENS = new java.util.concurrent.ConcurrentHashMap<>();
    private static final Map<String, Long> ALBUM_TOKEN_EXPIRE = new java.util.concurrent.ConcurrentHashMap<>();
    private static final long ALBUM_TOKEN_TTL_MS = 30 * 60 * 1000L;

    /** 打开相册：公开直接返回空 token，私密校验密码后返回 token */
    @PostMapping("/webInfo/openLoveAlbum")
    public Result<Map<String, Object>> openLoveAlbum(@RequestBody Map<String, Object> params) {
        String classify = strVal(params.get("classify"));
        String password = strVal(params.get("password"));
        Map<String, Object> data = new HashMap<>();
        LoveAlbum album = classify == null || classify.isEmpty() ? null
                : loveAlbumMapper.selectOne(new QueryWrapper<LoveAlbum>().eq("classify", classify));
        if (!isPrivateAlbum(album)) {
            data.put("token", "");
            return Result.ok(data);
        }
        if (password == null || !password.equals(album.getPassword())) {
            throw new ApiException("访问密码错误！");
        }
        String token = java.util.UUID.randomUUID().toString().replace("-", "");
        ALBUM_TOKENS.put(token, classify);
        ALBUM_TOKEN_EXPIRE.put(token, System.currentTimeMillis() + ALBUM_TOKEN_TTL_MS);
        data.put("token", token);
        return Result.ok(data);
    }

    /** 校验私密相册 token；公开相册或 token 有效时放行 */
    private void checkAlbumToken(String classify, String token) {
        if (classify == null || classify.isEmpty()) {
            return;
        }
        LoveAlbum album = loveAlbumMapper.selectOne(new QueryWrapper<LoveAlbum>().eq("classify", classify));
        if (!isPrivateAlbum(album)) {
            return;
        }
        Long expire = token == null ? null : ALBUM_TOKEN_EXPIRE.get(token);
        if (expire == null || expire < System.currentTimeMillis() || !classify.equals(ALBUM_TOKENS.get(token))) {
            throw new ApiException("私密相册访问已失效，请重新输入密码！");
        }
    }

    /** 资源路径分页（前台照片墙/音乐，只返回已启用资源） */
    @PostMapping("/webInfo/listResourcePath")
    public Result<Page<ResourcePath>> listResourcePath(@RequestBody Map<String, Object> params) {
        return pageResourcePath(params, true);
    }

    /** 后台资源路径分页（管理员，可按 status 筛选） */
    @PostMapping("/webInfo/listAdminResourcePath")
    public Result<Page<ResourcePath>> listAdminResourcePath(@RequestBody Map<String, Object> params) {
        return pageResourcePath(params, false);
    }

    private Result<Page<ResourcePath>> pageResourcePath(Map<String, Object> params, boolean onlyEnabled) {
        Page<ResourcePath> page = new Page<>(longVal(params.get("current"), 1), longVal(params.get("size"), 10));
        QueryWrapper<ResourcePath> wrapper = new QueryWrapper<>();
        String resourceType = strVal(params.get("resourceType"));
        if (resourceType != null && !resourceType.isEmpty()) {
            wrapper.eq("type", resourceType);
        }
        String classify = strVal(params.get("classify"));
        if (classify != null && !classify.isEmpty()) {
            wrapper.eq("classify", classify);
        }
        if (onlyEnabled && "lovePhoto".equals(resourceType)) {
            // 私密相册：指定相册时必须携带有效 token；未指定相册时整体排除私密相册
            if (classify != null && !classify.isEmpty()) {
                checkAlbumToken(classify, strVal(params.get("albumToken")));
            } else {
                List<String> privateClassifies = loveAlbumMapper.selectList(null).stream()
                        .filter(this::isPrivateAlbum)
                        .map(LoveAlbum::getClassify)
                        .filter(name -> name != null && !name.isEmpty())
                        .collect(Collectors.toList());
                if (!privateClassifies.isEmpty()) {
                    wrapper.and(w -> w.isNull("classify").or().notIn("classify", privateClassifies));
                }
            }
        }
        if (onlyEnabled) {
            // 前台强制只看启用资源，忽略客户端传入的 status
            wrapper.eq("status", true);
        } else if (params.get("status") != null) {
            wrapper.eq("status", Boolean.parseBoolean(strVal(params.get("status"))));
        }
        wrapper.orderByDesc("create_time");
        return Result.ok(resourcePathMapper.selectPage(page, wrapper));
    }

    /** 音乐分类页（type=funny 的资源路径） */
    @PostMapping("/webInfo/listFunny")
    public Result<Page<ResourcePath>> listFunny(@RequestBody Map<String, Object> params) {
        params.put("resourceType", "funny");
        return listResourcePath(params);
    }

    /** 新增资源路径（管理员） */
    @PostMapping("/webInfo/saveResourcePath")
    public Result<Void> saveResourcePath(@RequestBody ResourcePath resourcePath) {
        resourcePath.setId(null);
        if (resourcePath.getStatus() == null) {
            resourcePath.setStatus(true);
        }
        resourcePath.setCreateTime(new Date());
        resourcePathMapper.insert(resourcePath);
        return Result.ok();
    }

    /** 更新资源路径（管理员，也用于状态切换） */
    @PostMapping("/webInfo/updateResourcePath")
    public Result<Void> updateResourcePath(@RequestBody ResourcePath resourcePath) {
        if (resourcePath.getId() == null || resourcePathMapper.selectById(resourcePath.getId()) == null) {
            throw new ApiException("资源不存在！");
        }
        resourcePathMapper.updateById(resourcePath);
        return Result.ok();
    }

    /** 删除资源路径（管理员） */
    @GetMapping("/webInfo/deleteResourcePath")
    public Result<Void> deleteResourcePath(@RequestParam("id") Long id) {
        resourcePathMapper.deleteById(id);
        return Result.ok();
    }

    /** 友链申请（需登录，默认进入待审核）。档次由管理员审核后在后台设置，申请一律按普通档次入库 */
    @PostMapping("/webInfo/saveFriend")
    public Result<Void> saveFriend(@RequestBody Friend friend) {
        friend.setId(null);
        if (friend.getStatus() == null) {
            friend.setStatus(0);
        }
        friend.setTier(0);
        // 推荐、点击数、可用状态由管理员/探测任务维护，申请入库一律取默认值
        friend.setRecommended(0);
        friend.setClickCount(0);
        friend.setHealthStatus(0);
        friend.setCreateTime(new Date());
        friendMapper.insert(friend);
        return Result.ok();
    }

    /** 前台友链列表：仅展示已通过的友链，高档次在前 */
    @GetMapping("/webInfo/listFriend")
    public Result<List<Friend>> listFriend() {
        return Result.ok(friendMapper.selectList(new QueryWrapper<Friend>()
                .eq("status", 1).orderByDesc("tier").orderByAsc("id")));
    }

    /** 后台友链列表：可按审核状态筛选，待审核优先 */
    @GetMapping("/webInfo/listAdminFriend")
    public Result<List<Friend>> listAdminFriend(@RequestParam(value = "status", required = false) Integer status) {
        QueryWrapper<Friend> wrapper = new QueryWrapper<>();
        if (status != null) {
            wrapper.eq("status", status);
        }
        wrapper.orderByAsc("status").orderByDesc("create_time");
        return Result.ok(friendMapper.selectList(wrapper));
    }

    /** 友链审核：0 待审核、1 通过、2 拒绝 */
    @GetMapping("/webInfo/auditFriend")
    public Result<Void> auditFriend(@RequestParam("id") Long id,
                                    @RequestParam("status") Integer status) {
        if (status == null || status < 0 || status > 2) {
            throw new ApiException("审核状态不合法！");
        }
        Friend friend = friendMapper.selectById(id);
        if (friend == null) {
            throw new ApiException("友链不存在！");
        }
        friend.setStatus(status);
        friendMapper.updateById(friend);
        return Result.ok();
    }

    /** 修改友链（管理员） */
    @PostMapping("/webInfo/updateFriend")
    public Result<Void> updateFriend(@RequestBody Friend friend) {
        if (friend.getId() == null || friendMapper.selectById(friend.getId()) == null) {
            throw new ApiException("友链不存在！");
        }
        if (friend.getTitle() == null || friend.getTitle().trim().isEmpty()) {
            throw new ApiException("友链名称不能为空！");
        }
        if (friend.getUrl() == null || friend.getUrl().trim().isEmpty()) {
            throw new ApiException("友链地址不能为空！");
        }
        if (friend.getTier() != null && (friend.getTier() < 0 || friend.getTier() > 3)) {
            throw new ApiException("友链档次不合法！");
        }
        if (friend.getTags() != null && friend.getTags().trim().length() > 200) {
            throw new ApiException("标签总长度不能超过 200 个字符！");
        }
        if (friend.getRecommendLabel() != null && friend.getRecommendLabel().trim().length() > 40) {
            throw new ApiException("推荐文案不能超过 40 个字符！");
        }
        if (friend.getHealthStatus() != null && (friend.getHealthStatus() < 0 || friend.getHealthStatus() > 2)) {
            throw new ApiException("可用状态不合法！");
        }
        if (friend.getRssUrl() != null && !friend.getRssUrl().trim().isEmpty()
                && !friend.getRssUrl().trim().matches("(?i)^https?://.+")) {
            throw new ApiException("RSS 地址必须以 http:// 或 https:// 开头！");
        }
        if (friend.getRecommended() != null && friend.getRecommended() != 0 && friend.getRecommended() != 1) {
            throw new ApiException("推荐标记不合法！");
        }
        friendMapper.updateById(friend);
        return Result.ok();
    }

    /** 前台点击累计：只对已通过的友链 +1，不覆盖其他字段 */
    @PostMapping("/webInfo/friendClick")
    public Result<Integer> friendClick(@RequestParam("id") Long id) {
        Friend friend = friendMapper.selectById(id);
        if (friend == null || friend.getStatus() == null || friend.getStatus() != 1) {
            return Result.ok(0);
        }
        friendMapper.update(null, new UpdateWrapper<Friend>()
                .eq("id", id).setSql("click_count = click_count + 1"));
        Friend latest = friendMapper.selectById(id);
        return Result.ok(latest == null || latest.getClickCount() == null ? 0 : latest.getClickCount());
    }

    /** 后台手动触发友链探测与 RSS 抓取，返回本轮统计 */
    @GetMapping("/webInfo/runFriendProbe")
    public Result<Map<String, Object>> runFriendProbe() {
        return Result.ok(friendMonitorJob.runNow());
    }

    /** 后台推荐/取消推荐：只改推荐标记与文案，不改变档次分组 */
    @GetMapping("/webInfo/recommendFriend")
    public Result<Void> recommendFriend(@RequestParam("id") Long id,
                                        @RequestParam(value = "recommended", required = false) Integer recommended,
                                        @RequestParam(value = "label", required = false) String label) {
        if (friendMapper.selectById(id) == null) {
            throw new ApiException("友链不存在！");
        }
        int flag = (recommended == null || recommended == 0) ? 0 : 1;
        String labelText = label == null ? null : label.trim();
        if (labelText != null && labelText.length() > 40) {
            throw new ApiException("推荐文案不能超过 40 个字符！");
        }
        UpdateWrapper<Friend> wrapper = new UpdateWrapper<>();
        wrapper.eq("id", id).set("recommended", flag);
        if (flag == 0) {
            wrapper.set("recommend_label", null);
        } else if (labelText != null) {
            wrapper.set("recommend_label", labelText.isEmpty() ? null : labelText);
        }
        friendMapper.update(null, wrapper);
        return Result.ok();
    }

    /** 删除友链（管理员） */
    @GetMapping("/webInfo/deleteFriend")
    public Result<Void> deleteFriend(@RequestParam("id") Long id) {
        friendMapper.deleteById(id);
        return Result.ok();
    }

    // ==================== 分类/标签管理 ====================

    @PostMapping("/webInfo/saveSort")
    public Result<Void> saveSort(@RequestBody Sort sort) {
        sort.setId(null);
        sort.setSlug(resolveSortSlug(sort.getSlug(), sort.getSortName(), null));
        sort.setCreateTime(new Date());
        sortMapper.insert(sort);
        return Result.ok();
    }

    @PostMapping("/webInfo/updateSort")
    public Result<Void> updateSort(@RequestBody Sort sort) {
        if (sort.getId() == null || sortMapper.selectById(sort.getId()) == null) {
            throw new ApiException("分类不存在！");
        }
        sort.setSlug(resolveSortSlug(sort.getSlug(), sort.getSortName(), sort.getId()));
        sortMapper.updateById(sort);
        return Result.ok();
    }

    @Transactional
    @GetMapping("/webInfo/deleteSort")
    public Result<Void> deleteSort(@RequestParam("id") Long id) {
        sortMapper.deleteById(id);
        // 同步清理：该分类下的标签删除，文章分类置空
        labelMapper.delete(new QueryWrapper<Label>().eq("sort_id", id));
        List<Article> articles = articleMapper.selectList(new QueryWrapper<Article>().eq("sort_id", id));
        for (Article article : articles) {
            article.setSortId(null);
            articleMapper.updateById(article);
        }
        return Result.ok();
    }

    @PostMapping("/webInfo/saveLabel")
    public Result<Void> saveLabel(@RequestBody Label label) {
        label.setId(null);
        label.setSlug(resolveLabelSlug(label.getSlug(), label.getLabelName(), null));
        label.setCreateTime(new Date());
        labelMapper.insert(label);
        return Result.ok();
    }

    @PostMapping("/webInfo/updateLabel")
    public Result<Void> updateLabel(@RequestBody Label label) {
        if (label.getId() == null || labelMapper.selectById(label.getId()) == null) {
            throw new ApiException("标签不存在！");
        }
        label.setSlug(resolveLabelSlug(label.getSlug(), label.getLabelName(), label.getId()));
        labelMapper.updateById(label);
        return Result.ok();
    }

    /** 分类 slug：手填优先，留空按分类名生成拼音，冲突追加 -2/-3 */
    private String resolveSortSlug(String rawSlug, String name, Long excludeId) {
        String base = baseSlug(rawSlug, name);
        String candidate = base;
        int index = 2;
        while (true) {
            QueryWrapper<Sort> wrapper = new QueryWrapper<Sort>().eq("slug", candidate);
            if (excludeId != null) {
                wrapper.ne("id", excludeId);
            }
            if (sortMapper.selectCount(wrapper) == 0) {
                return candidate;
            }
            candidate = base + "-" + index;
            index++;
        }
    }

    /** 标签 slug：手填优先，留空按标签名生成拼音，冲突追加 -2/-3 */
    private String resolveLabelSlug(String rawSlug, String name, Long excludeId) {
        String base = baseSlug(rawSlug, name);
        String candidate = base;
        int index = 2;
        while (true) {
            QueryWrapper<Label> wrapper = new QueryWrapper<Label>().eq("slug", candidate);
            if (excludeId != null) {
                wrapper.ne("id", excludeId);
            }
            if (labelMapper.selectCount(wrapper) == 0) {
                return candidate;
            }
            candidate = base + "-" + index;
            index++;
        }
    }

    /** 手填 slug 非法时直接提示；留空时按名称自动转拼音 */
    private String baseSlug(String rawSlug, String name) {
        if (rawSlug != null && !rawSlug.trim().isEmpty()) {
            String manual = SlugUtil.fromManual(rawSlug);
            if (manual == null) {
                throw new ApiException("地址只支持小写字母、数字和连字符");
            }
            return manual;
        }
        return SlugUtil.fromTitle(name);
    }

    @Transactional
    @GetMapping("/webInfo/deleteLabel")
    public Result<Void> deleteLabel(@RequestParam("id") Long id) {
        labelMapper.deleteById(id);
        List<Article> articles = articleMapper.selectList(new QueryWrapper<Article>().eq("label_id", id));
        for (Article article : articles) {
            article.setLabelId(null);
            articleMapper.updateById(article);
        }
        return Result.ok();
    }

    // ==================== 站点信息管理 ====================

    /** 更新站点信息（部分字段更新） */
    @PostMapping("/webInfo/updateWebInfo")
    public Result<Void> updateWebInfo(@RequestBody WebInfo webInfo) {
        if (webInfo.getId() == null) {
            webInfo.setId(1L);
        }
        // AI 站长可以改站点基本信息，但不能关闭/恢复站点（status 仅站长可操作）
        if (currentRole() == UserRole.AI_OWNER && webInfo.getStatus() != null) {
            WebInfo exist = webInfoMapper.selectById(webInfo.getId());
            boolean currentStatus = exist != null && Boolean.TRUE.equals(exist.getStatus());
            if (currentStatus != webInfo.getStatus()) {
                throw new ApiException("AI 站长不能关闭或恢复站点！");
            }
            // 保持原值参与更新：只提交 status 时也不会生成空 SET 的 SQL
            webInfo.setStatus(currentStatus);
        }
        // 标签页标题：独立配置，trim 后限制 50 字符；空串表示不配置（前端回退站点名称），null 表示本次不修改
        if (webInfo.getTabTitle() != null) {
            String tabTitle = webInfo.getTabTitle().trim();
            if (tabTitle.length() > 50) {
                throw new ApiException("标签页标题不能超过 50 个字符！");
            }
            webInfo.setTabTitle(tabTitle);
        }
        webInfoMapper.updateById(webInfo);
        return Result.ok();
    }

    /** 后台获取站点信息 */
    @GetMapping("/admin/webInfo/getAdminWebInfo")
    public Result<WebInfo> getAdminWebInfo() {
        return Result.ok(webInfoMapper.selectById(1L));
    }

    /** 删除树洞（管理员） */
    @GetMapping("/webInfo/deleteTreeHole")
    public Result<Void> deleteTreeHole(@RequestParam("id") Long id) {
        treeHoleMapper.deleteById(id);
        return Result.ok();
    }

    // ==================== 访问统计 ====================

    /** 访问统计明细（管理员及以上；IP 做脱敏处理） */
    @GetMapping("/webInfo/getHistoryInfo")
    public Result<Map<String, Object>> getHistoryInfo() {
        SimpleDateFormat fmt = new SimpleDateFormat("yyyy-MM-dd");
        String today = fmt.format(new Date());
        java.util.Calendar calendar = java.util.Calendar.getInstance();
        calendar.add(java.util.Calendar.DATE, -1);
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
        return Result.ok(data);
    }

    /** 前台页脚访问量摘要（公开，只返回聚合计数，不含 IP 与用户明细） */
    @GetMapping("/webInfo/getVisitSummary")
    public Result<Map<String, Object>> getVisitSummary() {
        // 页脚在全站每个页面都会请求，而 COUNT(DISTINCT ip) 是整表聚合；
        // 做 10 秒的进程内缓存，避免每次浏览都扫一遍 history 表（计数允许秒级延迟）
        Map<String, Object> cached = visitSummaryCache;
        if (cached != null && System.currentTimeMillis() - visitSummaryCacheAt < VISIT_SUMMARY_CACHE_MS) {
            return Result.ok(cached);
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
        return Result.ok(data);
    }

    /** 站点统计：关于页「站点统计」的聚合数据（公开只读，仅返回聚合结果） */
    @GetMapping("/webInfo/getAnalytics")
    public Result<Map<String, Object>> getAnalytics(
            @RequestParam(value = "range", required = false, defaultValue = "30") Integer range) {
        int days = (range != null && (range == 7 || range == 30 || range == 90)) ? range : 30;
        AnalyticsSnapshot snapshot = analyticsCache.get(days);
        if (snapshot != null && System.currentTimeMillis() - snapshot.at < ANALYTICS_CACHE_MS) {
            return Result.ok(snapshot.data);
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
        return Result.ok(data);
    }

    /**
     * 推送节奏：GitHub 公开仓库 master 分支的提交记录，按周聚合为活动密度。
     * 服务端缓存 15 分钟，避免每次打开页面直连匿名 API（每小时 60 次限流）；
     * 拉取失败时返回上一次成功缓存并标记 stale，前端保留展示并提示，不白屏。
     */
    @GetMapping("/webInfo/getPushRhythm")
    public Result<Map<String, Object>> getPushRhythm() {
        Map<String, Object> cached = pushCache;
        if (cached != null && System.currentTimeMillis() - pushCacheAt < PUSH_CACHE_TTL_MS) {
            return Result.ok(pushWithState(cached, true, false, ""));
        }
        synchronized (pushCacheLock) {
            cached = pushCache;
            if (cached != null && System.currentTimeMillis() - pushCacheAt < PUSH_CACHE_TTL_MS) {
                return Result.ok(pushWithState(cached, true, false, ""));
            }
            try {
                Map<String, Object> fresh = fetchPushRhythm();
                pushCache = fresh;
                pushCacheAt = System.currentTimeMillis();
                return Result.ok(pushWithState(fresh, false, false, ""));
            } catch (Exception e) {
                log.warn("GitHub 推送记录拉取失败：{}", e.getMessage());
                if (cached != null) {
                    String fetchedAt = cached.get("fetchedAt") == null ? "" : String.valueOf(cached.get("fetchedAt"));
                    return Result.ok(pushWithState(cached, true, true,
                            "GitHub 暂时无法访问，展示 " + fetchedAt + " 同步的数据"));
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
                return Result.ok(empty);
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
        TreeSet<LocalDate> commitDays = new TreeSet<>();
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
                    : displayName(userMap.get(comment.getUserId()));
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

    /** 把 GROUP BY 查询结果转成 {分组 id: 数量} */
    private Map<Long, Long> countMap(List<Map<String, Object>> rows, String keyColumn) {
        Map<Long, Long> result = new HashMap<>();
        if (rows == null) {
            return result;
        }
        for (Map<String, Object> row : rows) {
            Object key = row.get(keyColumn);
            Object total = row.get("total");
            if (key instanceof Number && total instanceof Number) {
                result.put(((Number) key).longValue(), ((Number) total).longValue());
            }
        }
        return result;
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
    private void recordHistory(HttpServletRequest request, String path, String referrer) {
        try {
            String ip = clientIp(request);
            History history = new History();
            history.setIp(ip);
            history.setProvince(resolveProvince(ip));
            String safePath = trimToNull(path, 255);
            history.setPath(safePath);
            history.setUserAgent(trimToNull(request.getHeader("User-Agent"), 500));
            String source = trimToNull(referrer, 255);
            // 直接访问没有来源主机名，写入「直接」以便与历史缺失数据区分
            history.setReferrer(source == null ? "直接" : source);
            Long userId = currentUserId();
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

    /** 仅去空格并转 null，长度校验交给调用方报错（树洞访客名称/邮箱等） */
    private String trimToNull(Object value) {
        if (value == null) {
            return null;
        }
        String trimmed = String.valueOf(value).trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private String clientIp(HttpServletRequest request) {
        String ip = request.getHeader("X-Forwarded-For");
        if (ip != null && !ip.isEmpty() && !"unknown".equalsIgnoreCase(ip)) {
            int index = ip.indexOf(',');
            return index > 0 ? ip.substring(0, index).trim() : ip.trim();
        }
        ip = request.getHeader("X-Real-IP");
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getRemoteAddr();
        }
        return ip;
    }

    private String randomFrom(String jsonArray) {
        try {
            if (jsonArray != null && !jsonArray.isEmpty()) {
                List<String> list = objectMapper.readValue(jsonArray, new com.fasterxml.jackson.core.type.TypeReference<List<String>>() {});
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

    private long longVal(Object value, long def) {
        if (value == null) return def;
        if (value instanceof Number) return ((Number) value).longValue();
        try {
            return Long.parseLong(String.valueOf(value));
        } catch (Exception e) {
            return def;
        }
    }
}
