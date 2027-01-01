package com.vates.server.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.vates.server.common.ApiException;
import com.vates.server.common.Result;
import com.vates.server.common.SlugUtil;
import com.vates.server.common.UserRole;
import com.vates.server.entity.Article;
import com.vates.server.entity.Comment;
import com.vates.server.entity.Label;
import com.vates.server.entity.Sort;
import com.vates.server.entity.SysUser;
import com.vates.server.mapper.ArticleMapper;
import com.vates.server.mapper.CommentMapper;
import com.vates.server.mapper.LabelMapper;
import com.vates.server.mapper.SortMapper;
import com.vates.server.mapper.SysUserMapper;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * 文章模块：前台列表/详情 + 后台管理（/admin/article/**）
 */
@RestController
public class ArticleController extends BaseController {

    private final ArticleMapper articleMapper;
    private final SortMapper sortMapper;
    private final LabelMapper labelMapper;
    private final CommentMapper commentMapper;
    private final SysUserMapper userMapper;

    /** 归档字数统计口径：与前端 ArchiveSidebar.wordCount 保持一致 */
    private static final Pattern WORD_CODE_BLOCK = Pattern.compile("(?s)```.*?```");
    private static final Pattern WORD_IMAGE = Pattern.compile("!\\[[^\\]]*\\]\\([^)]*\\)");
    private static final Pattern WORD_LINK = Pattern.compile("\\[[^\\]]*\\]\\([^)]*\\)");
    private static final Pattern WORD_MARK = Pattern.compile("[#>*`\\-_~|]");
    private static final Pattern WORD_SPACE = Pattern.compile("(?U)[\\s\\uFEFF]+");

    /** 字数按文章 id 缓存，文章内容变更时失效，避免每次统计都重跑正则 */
    private final java.util.concurrent.ConcurrentHashMap<Long, Integer> wordCountCache =
            new java.util.concurrent.ConcurrentHashMap<>();

    public ArticleController(ArticleMapper articleMapper, SortMapper sortMapper,
                             LabelMapper labelMapper, CommentMapper commentMapper,
                             SysUserMapper userMapper) {
        this.articleMapper = articleMapper;
        this.sortMapper = sortMapper;
        this.labelMapper = labelMapper;
        this.commentMapper = commentMapper;
        this.userMapper = userMapper;
    }

    /** 前台文章分页列表（仅可见文章） */
    @PostMapping("/article/listArticle")
    public Result<Page<Article>> listArticle(@RequestBody Map<String, Object> params) {
        return Result.ok(queryPublicArticles(params));
    }

    /**
     * 轻量文章分页：过滤与排序和 /article/listArticle 完全一致，但不返回正文，
     * 只额外返回按前端归档口径计算的字数，供归档/分类/图谱/关于页的统计使用，
     * 避免这些页面为了字数统计把所有文章正文都拉到浏览器。
     */
    @PostMapping("/article/listArticleBrief")
    public Result<Page<Article>> listArticleBrief(@RequestBody Map<String, Object> params) {
        Page<Article> result = queryPublicArticles(params);
        for (Article article : result.getRecords()) {
            article.setWordCount(wordCountCache.computeIfAbsent(article.getId(),
                    id -> wordCount(article.getArticleContent())));
            article.setArticleContent(null);
        }
        return Result.ok(result);
    }

    private Page<Article> queryPublicArticles(Map<String, Object> params) {
        Page<Article> page = new Page<>(longVal(params.get("current"), 1L), longVal(params.get("size"), 10L));
        QueryWrapper<Article> wrapper = new QueryWrapper<>();
        wrapper.eq("view_status", true);
        String searchKey = strVal(params.get("searchKey"));
        if (searchKey != null && !searchKey.isEmpty()) {
            wrapper.like("article_title", searchKey);
        }
        if (params.get("sortId") != null) {
            wrapper.eq("sort_id", longVal(params.get("sortId"), null));
        }
        if (params.get("labelId") != null) {
            wrapper.eq("label_id", longVal(params.get("labelId"), null));
        }
        if (params.get("recommendStatus") != null) {
            wrapper.eq("recommend_status", boolVal(params.get("recommendStatus")));
        }
        if (params.get("userId") != null) {
            wrapper.eq("user_id", longVal(params.get("userId"), null));
        }
        // 置顶文章排在最前，其余按发布时间倒序
        wrapper.orderByDesc("is_top").orderByDesc("create_time");
        Page<Article> result = articleMapper.selectPage(page, wrapper);
        fillSortAndLabel(result.getRecords());
        stripPasswords(result.getRecords());
        return result;
    }

    /** 首页分类文章：{sortId: [文章...]}，每个分类取最近 6 篇 */
    @GetMapping("/article/listSortArticle")
    public Result<Map<String, List<Article>>> listSortArticle() {
        List<Sort> sorts = sortMapper.selectList(new QueryWrapper<Sort>().orderByAsc("priority"));
        // 只取每个分类的前 6 篇，避免把整张文章表（含正文）加载到应用层
        List<Article> all = articleMapper.listTopPerSort();
        Map<Long, List<Article>> bySort = all.stream()
                .filter(article -> article.getSortId() != null)
                .collect(Collectors.groupingBy(Article::getSortId));

        List<List<Article>> perSort = new java.util.ArrayList<>();
        List<Article> visible = new java.util.ArrayList<>();
        for (Sort sort : sorts) {
            List<Article> list = bySort.getOrDefault(sort.getId(), new java.util.ArrayList<>())
                    .stream().limit(6).collect(Collectors.toList());
            perSort.add(list);
            visible.addAll(list);
        }
        // 分类/标签信息与密码脱敏对全部文章只做一次批量处理
        fillSortAndLabel(visible);
        stripPasswords(visible);

        Map<String, List<Article>> data = new HashMap<>();
        for (int i = 0; i < sorts.size(); i++) {
            data.put(String.valueOf(sorts.get(i).getId()), perSort.get(i));
        }
        return Result.ok(data);
    }

    /** 文章详情（按 id，兼容旧数字地址；不可见文章必须校验密码），成功后浏览量 +1 */
    @GetMapping("/article/getArticleById")
    public Result<Article> getArticleById(@RequestParam("id") Long id,
                                          @RequestParam(value = "password", required = false) String password) {
        Article article = articleMapper.selectById(id);
        if (article == null) {
            throw new ApiException("文章不存在！");
        }
        return Result.ok(loadArticleDetail(article, password));
    }

    /** 文章详情（按 slug，站内正式地址 /article/{slug}） */
    @GetMapping("/article/getArticleBySlug")
    public Result<Article> getArticleBySlug(@RequestParam("slug") String slug,
                                            @RequestParam(value = "password", required = false) String password) {
        String key = slug == null ? "" : slug.trim();
        if (key.isEmpty()) {
            throw new ApiException("文章不存在！");
        }
        Article article = articleMapper.selectOne(new QueryWrapper<Article>()
                .eq("slug", key).last("LIMIT 1"));
        if (article == null) {
            throw new ApiException("文章不存在！");
        }
        return Result.ok(loadArticleDetail(article, password));
    }

    /** 两个详情接口共用的密码校验、浏览量累加与展示字段填充 */
    private Article loadArticleDetail(Article article, String password) {
        Long id = article.getId();
        if (Boolean.FALSE.equals(article.getViewStatus())) {
            // 不可见文章必须提供正确密码，未授权一律不返回
            if (article.getPassword() == null || article.getPassword().isEmpty()
                    || password == null || !article.getPassword().equals(password)) {
                throw new ApiException("文章不可见，请输入访问密码！");
            }
        } else if (article.getPassword() != null && !article.getPassword().isEmpty()) {
            if (password == null || !article.getPassword().equals(password)) {
                throw new ApiException("密码错误" + (article.getTips() == null ? "" : article.getTips()));
            }
        }
        article.setViewCount((article.getViewCount() == null ? 0 : article.getViewCount()) + 1);
        // 浏览量只更新计数列，避免每次阅读都把正文等大字段整行重写
        UpdateWrapper<Article> viewIncrement = new UpdateWrapper<>();
        viewIncrement.eq("id", id).setSql("view_count = IFNULL(view_count, 0) + 1");
        articleMapper.update(null, viewIncrement);
        fillSortAndLabel(java.util.Collections.singletonList(article));
        // 详情页需要展示作者：优先昵称，未设置昵称时退回用户名
        SysUser author = article.getUserId() == null ? null : userMapper.selectById(article.getUserId());
        String authorName = null;
        if (author != null) {
            authorName = author.getNickname() == null || author.getNickname().trim().isEmpty()
                    ? author.getUsername() : author.getNickname();
        }
        article.setUsername(authorName == null ? "匿名" : authorName);
        article.setPassword(null);
        return article;
    }

    /** 新增文章（主理人 / 管理员 / AI 站长 / 作者） */
    @PostMapping("/article/saveArticle")
    public Result<Void> saveArticle(@RequestBody Article article) {
        int role = currentRole();
        if (role > UserRole.ADMIN && role != UserRole.AI_OWNER) {
            // 作者及以下不能自设推荐/可见/评论状态
            article.setRecommendStatus(false);
            article.setViewStatus(true);
            article.setCommentStatus(true);
            article.setIsTop(false);
            article.setPassword(null);
            article.setTips(null);
        }
        checkPasswordRule(article);
        article.setId(null);
        article.setSlug(resolveSlug(article.getSlug(), article.getArticleTitle(), null));
        Long userId = currentUserId();
        article.setUserId(userId);
        if (article.getViewCount() == null) article.setViewCount(0);
        if (article.getLikeCount() == null) article.setLikeCount(0);
        if (article.getCommentCount() == null) article.setCommentCount(0);
        if (article.getIsTop() == null) article.setIsTop(false);
        if (article.getHasVideo() == null) article.setHasVideo(article.getVideoUrl() != null && !article.getVideoUrl().isEmpty());
        article.setCreateTime(new Date());
        articleMapper.insert(article);
        return Result.ok();
    }

    /** 更新文章（主理人可改任意文章，作者只能改自己的） */
    @PostMapping("/article/updateArticle")
    public Result<Void> updateArticle(@RequestBody Article article) {
        Article exist = article.getId() == null ? null : articleMapper.selectById(article.getId());
        if (exist == null) {
            throw new ApiException("文章不存在！");
        }
        Long userId = currentUserId();
        if (userId == null) {
            throw new ApiException("登录已失效");
        }
        boolean isBoss = currentRole() == UserRole.BOSS;
        // AI 站长是站点级内容编辑，可修改任意文章
        boolean canEditAll = isBoss || currentRole() == UserRole.AI_OWNER;
        if (!canEditAll && !userId.equals(exist.getUserId())) {
            throw new ApiException("只能修改自己发布的文章！");
        }
        if (!isBoss) {
            // 作者及以下只能改内容字段，状态字段保持数据库原值，避免越权上推荐/改可见性
            article.setRecommendStatus(exist.getRecommendStatus());
            article.setViewStatus(exist.getViewStatus());
            article.setCommentStatus(exist.getCommentStatus());
            article.setIsTop(exist.getIsTop());
        } else {
            checkPasswordRule(article);
        }
        // 作者不能通过请求体把文章改挂到别人名下
        article.setUserId(exist.getUserId());
        article.setSlug(resolveSlug(article.getSlug(), article.getArticleTitle(), article.getId()));
        articleMapper.updateById(article);
        wordCountCache.remove(article.getId());
        return Result.ok();
    }

    /** 删除文章（管理员，同时清理评论） */
    @Transactional
    @GetMapping("/article/deleteArticle")
    public Result<Void> deleteArticle(@RequestParam("id") Long id) {
        Article article = articleMapper.selectById(id);
        if (article == null) {
            throw new ApiException("文章不存在！");
        }
        articleMapper.deleteById(id);
        wordCountCache.remove(id);
        List<Comment> comments = commentMapper.selectList(
                new QueryWrapper<Comment>().eq("source", String.valueOf(id)).eq("comment_type", "article"));
        if (!comments.isEmpty()) {
            commentMapper.delete(new QueryWrapper<Comment>()
                    .eq("source", String.valueOf(id)).eq("comment_type", "article"));
        }
        return Result.ok();
    }

    // ==================== 后台管理 ====================

    /** 全部文章分页（管理员-站长） */
    @PostMapping("/admin/article/boss/list")
    public Result<Page<Article>> bossList(@RequestBody Map<String, Object> params) {
        return adminPage(params, null);
    }

    /** 当前管理员自己的文章分页（管理员-普通） */
    @PostMapping("/admin/article/user/list")
    public Result<Page<Article>> userList(@RequestBody Map<String, Object> params) {
        return adminPage(params, currentUserId());
    }

    /** 后台获取文章（主理人可看任意，作者只能看自己的） */
    @GetMapping("/admin/article/getArticleById")
    public Result<Article> adminGetArticle(@RequestParam("id") Long id) {
        Article article = articleMapper.selectById(id);
        if (article == null) {
            throw new ApiException("文章不存在！");
        }
        Long userId = currentUserId();
        int role = currentRole();
        if (userId != null && role != UserRole.BOSS && role != UserRole.AI_OWNER
                && !userId.equals(article.getUserId())) {
            throw new ApiException("只能查看自己发布的文章！");
        }
        fillSortAndLabel(java.util.Collections.singletonList(article));
        fillAuthorNames(java.util.Collections.singletonList(article));
        return Result.ok(article);
    }

    /** 切换文章状态（可见/可评论/推荐/置顶）：GET 查询参数 */
    @GetMapping("/admin/article/changeArticleStatus")
    public Result<Void> changeArticleStatus(@RequestParam("articleId") Long articleId,
                                            @RequestParam(value = "viewStatus", required = false) Boolean viewStatus,
                                            @RequestParam(value = "commentStatus", required = false) Boolean commentStatus,
                                            @RequestParam(value = "recommendStatus", required = false) Boolean recommendStatus,
                                            @RequestParam(value = "isTop", required = false) Boolean isTop) {
        return applyArticleStatus(articleId, viewStatus, commentStatus, recommendStatus, isTop);
    }

    /**
     * 切换文章状态（POST + JSON 提交）：线上旧版前端用 POST 调这个开关，
     * 原先只映射了 GET 导致一直 405，这里补上同样的 POST 入口，两种方法都生效。
     */
    @PostMapping("/admin/article/changeArticleStatus")
    public Result<Void> changeArticleStatusByPost(@RequestBody(required = false) Map<String, Object> body) {
        Map<String, Object> params = body == null ? new HashMap<>() : body;
        return applyArticleStatus(longVal(params.get("articleId"), null),
                boolVal(params.get("viewStatus")),
                boolVal(params.get("commentStatus")),
                boolVal(params.get("recommendStatus")),
                boolVal(params.get("isTop")));
    }

    private Result<Void> applyArticleStatus(Long articleId, Boolean viewStatus, Boolean commentStatus,
                                            Boolean recommendStatus, Boolean isTop) {
        if (articleId == null) {
            throw new ApiException("参数不完整！");
        }
        Article article = articleMapper.selectById(articleId);
        if (article == null) {
            throw new ApiException("文章不存在！");
        }
        if (Boolean.FALSE.equals(viewStatus)
                && (article.getPassword() == null || article.getPassword().isEmpty())) {
            throw new ApiException("设为不可见前请先在编辑页设置访问密码！");
        }
        if (viewStatus != null) article.setViewStatus(viewStatus);
        if (commentStatus != null) article.setCommentStatus(commentStatus);
        if (recommendStatus != null) article.setRecommendStatus(recommendStatus);
        if (isTop != null) article.setIsTop(isTop);
        articleMapper.updateById(article);
        return Result.ok();
    }

    private Result<Page<Article>> adminPage(Map<String, Object> params, Long userId) {
        Page<Article> page = new Page<>(longVal(params.get("current"), 1L), longVal(params.get("size"), 10L));
        QueryWrapper<Article> wrapper = new QueryWrapper<>();
        String searchKey = strVal(params.get("searchKey"));
        if (searchKey != null && !searchKey.isEmpty()) {
            wrapper.like("article_title", searchKey);
        }
        if (params.get("sortId") != null) {
            wrapper.eq("sort_id", longVal(params.get("sortId"), null));
        }
        if (params.get("labelId") != null) {
            wrapper.eq("label_id", longVal(params.get("labelId"), null));
        }
        if (params.get("recommendStatus") != null) {
            wrapper.eq("recommend_status", boolVal(params.get("recommendStatus")));
        }
        if (userId != null) {
            wrapper.eq("user_id", userId);
        }
        wrapper.orderByDesc("create_time");
        Page<Article> result = articleMapper.selectPage(page, wrapper);
        fillSortAndLabel(result.getRecords());
        fillAuthorNames(result.getRecords());
        return Result.ok(result);
    }

    /**
     * 解析文章 slug：手填优先，留空时按标题自动生成；
     * 与已有文章冲突时追加 -2、-3，更新时排除自身。
     */
    private String resolveSlug(String rawSlug, String title, Long excludeId) {
        String base;
        if (rawSlug != null && !rawSlug.trim().isEmpty()) {
            base = SlugUtil.fromManual(rawSlug);
            if (base == null) {
                throw new ApiException("文章地址只支持小写字母、数字和连字符");
            }
        } else {
            base = SlugUtil.fromTitle(title);
        }
        String candidate = base;
        int index = 2;
        while (true) {
            QueryWrapper<Article> wrapper = new QueryWrapper<Article>().eq("slug", candidate);
            if (excludeId != null) {
                wrapper.ne("id", excludeId);
            }
            if (articleMapper.selectCount(wrapper) == 0) {
                return candidate;
            }
            candidate = base + "-" + index;
            index++;
        }
    }

    private void checkPasswordRule(Article article) {
        if (Boolean.FALSE.equals(article.getViewStatus())
                && (article.getPassword() == null || article.getPassword().isEmpty())) {
            throw new ApiException("文章不可见时必须输入密码！");
        }
    }

    /** 公开响应中剔除文章访问密码 */
    private void stripPasswords(List<Article> articles) {
        if (articles == null) {
            return;
        }
        for (Article article : articles) {
            article.setPassword(null);
        }
    }

    /** 为文章列表填充关联的 sort/label 对象 */
    private void fillSortAndLabel(List<Article> articles) {
        if (articles == null || articles.isEmpty()) {
            return;
        }
        List<Long> sortIds = articles.stream().map(Article::getSortId).filter(Objects::nonNull).distinct().collect(Collectors.toList());
        List<Long> labelIds = articles.stream().map(Article::getLabelId).filter(Objects::nonNull).distinct().collect(Collectors.toList());
        Map<Long, Sort> sortMap = sortIds.isEmpty() ? new HashMap<>()
                : sortMapper.selectBatchIds(sortIds).stream().collect(Collectors.toMap(Sort::getId, Function.identity()));
        Map<Long, Label> labelMap = labelIds.isEmpty() ? new HashMap<>()
                : labelMapper.selectBatchIds(labelIds).stream().collect(Collectors.toMap(Label::getId, Function.identity()));
        for (Article article : articles) {
            article.setSort(sortMap.get(article.getSortId()));
            article.setLabel(labelMap.get(article.getLabelId()));
        }
    }

    /**
     * 为文章列表/详情填充作者展示名：后台「作者」列、前台文章详情的「作者」都取这里的 username。
     * 昵称优先，未设置昵称时退回账号，账号也不存在时记为「匿名」。
     */
    private void fillAuthorNames(List<Article> articles) {
        if (articles == null || articles.isEmpty()) {
            return;
        }
        List<Long> userIds = articles.stream().map(Article::getUserId)
                .filter(Objects::nonNull).distinct().collect(Collectors.toList());
        Map<Long, SysUser> userMap = userIds.isEmpty() ? new HashMap<>()
                : userMapper.selectBatchIds(userIds).stream().collect(Collectors.toMap(SysUser::getId, Function.identity()));
        for (Article article : articles) {
            SysUser author = userMap.get(article.getUserId());
            String name = null;
            if (author != null) {
                name = author.getNickname() == null || author.getNickname().trim().isEmpty()
                        ? author.getUsername() : author.getNickname();
            }
            article.setUsername(name == null || name.trim().isEmpty() ? "匿名" : name);
        }
    }

    /**
     * 与前端 ArchiveSidebar.wordCount 完全一致的字数口径：
     * 去掉代码块、图片/链接语法、markdown 符号与空白后按 UTF-16 长度计数。
     */
    private int wordCount(String content) {
        if (content == null || content.isEmpty()) {
            return 0;
        }
        String text = WORD_CODE_BLOCK.matcher(content).replaceAll("");
        text = WORD_IMAGE.matcher(text).replaceAll("");
        text = WORD_LINK.matcher(text).replaceAll("");
        text = WORD_MARK.matcher(text).replaceAll("");
        text = WORD_SPACE.matcher(text).replaceAll("");
        return text.length();
    }

    private String strVal(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    private Long longVal(Object value, Long def) {
        if (value == null) return def;
        if (value instanceof Number) return ((Number) value).longValue();
        try {
            return Long.parseLong(String.valueOf(value));
        } catch (Exception e) {
            return def;
        }
    }

    private Boolean boolVal(Object value) {
        if (value == null) return null;
        if (value instanceof Boolean) return (Boolean) value;
        return Boolean.parseBoolean(String.valueOf(value));
    }
}
