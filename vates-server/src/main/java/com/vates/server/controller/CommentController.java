package com.vates.server.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.vates.server.common.ApiException;
import com.vates.server.common.IpLocationUtil;
import com.vates.server.common.Result;
import com.vates.server.common.UserAgentUtil;
import com.vates.server.common.UserRole;
import com.vates.server.entity.Article;
import com.vates.server.entity.Comment;
import com.vates.server.entity.CommentLike;
import com.vates.server.entity.SysUser;
import com.vates.server.mapper.ArticleMapper;
import com.vates.server.mapper.CommentLikeMapper;
import com.vates.server.mapper.CommentMapper;
import com.vates.server.mapper.SysUserMapper;
import javax.servlet.http.HttpServletRequest;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 评论模块：前台楼层+子评论树、评论数、发表评论 + 后台管理（/admin/comment/**）
 */
@RestController
public class CommentController extends BaseController {

    private final CommentMapper commentMapper;
    private final CommentLikeMapper commentLikeMapper;
    private final SysUserMapper userMapper;
    private final ArticleMapper articleMapper;
    private final IpLocationUtil ipLocationUtil;

    /** 楼层主评论默认带回的第一页子评论数量 */
    private static final int CHILD_PAGE_SIZE = 10;
    /** 游客留言邮箱格式 */
    private static final java.util.regex.Pattern EMAIL_PATTERN =
            java.util.regex.Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    /** 游客留言个人网址：仅允许 http/https 绝对地址 */
    private static final java.util.regex.Pattern WEBSITE_PATTERN =
            java.util.regex.Pattern.compile("^https?://[^\\s]{1,190}$", java.util.regex.Pattern.CASE_INSENSITIVE);
    /** 游客留言频率限制：同一 IP 15 秒内只允许 1 条 */
    private static final long GUEST_INTERVAL_MS = 15_000L;
    private static final Map<String, Long> GUEST_LAST_POST = new java.util.concurrent.ConcurrentHashMap<>();

    public CommentController(CommentMapper commentMapper, CommentLikeMapper commentLikeMapper,
                             SysUserMapper userMapper, ArticleMapper articleMapper,
                             IpLocationUtil ipLocationUtil) {
        this.commentMapper = commentMapper;
        this.commentLikeMapper = commentLikeMapper;
        this.userMapper = userMapper;
        this.articleMapper = articleMapper;
        this.ipLocationUtil = ipLocationUtil;
    }

    /** 游客留言频率限制：同一 IP 15 秒内只允许 1 条 */
    private void checkGuestRate(String ip) {
        long now = System.currentTimeMillis();
        String key = ip == null ? "unknown" : ip;
        Long last = GUEST_LAST_POST.get(key);
        if (last != null && now - last < GUEST_INTERVAL_MS) {
            throw new ApiException("留言太频繁，请稍后再试！");
        }
        GUEST_LAST_POST.put(key, now);
        if (GUEST_LAST_POST.size() > 2000) {
            GUEST_LAST_POST.entrySet().removeIf(entry -> now - entry.getValue() > GUEST_INTERVAL_MS);
        }
    }

    /** 游客头像：按填写的邮箱生成 Gravatar（cravatar 国内镜像，无头像时回落 identicon）
     *  s=200：评论头像最大显示 52px，覆盖 3x 屏（前端还会按 srcset 改写 s 参数） */
    private String gravatarUrl(String email) {
        String hash = org.springframework.util.DigestUtils
                .md5DigestAsHex(email.trim().toLowerCase().getBytes(java.nio.charset.StandardCharsets.UTF_8));
        return "https://cravatar.cn/avatar/" + hash + "?s=200&d=identicon&r=g";
    }

    /** 评论总数 */
    @GetMapping("/comment/getCommentCount")
    public Result<Long> getCommentCount(@RequestParam("source") String source,
                                        @RequestParam("type") String type) {
        return Result.ok(commentMapper.selectCount(new QueryWrapper<Comment>()
                .eq("source", source).eq("comment_type", type)));
    }

    /**
     * 评论列表：
     * floorCommentId 为空 → 分页返回楼层主评论，每层带第一页子评论
     * floorCommentId 不为空 → 分页返回该楼层的子评论
     */
    @PostMapping("/comment/listComment")
    public Result<Page<Comment>> listComment(@RequestBody Map<String, Object> params) {
        long current = longVal(params.get("current"), 1L);
        long size = longVal(params.get("size"), 10L);
        String source = strVal(params.get("source"));
        String commentType = strVal(params.get("commentType"));
        String sortType = strVal(params.get("sortType"));
        Long floorCommentId = params.get("floorCommentId") == null ? null : longVal(params.get("floorCommentId"), null);

        Page<Comment> page = new Page<>(current, size);
        QueryWrapper<Comment> wrapper = new QueryWrapper<>();
        wrapper.eq("source", source).eq("comment_type", commentType);
        if (floorCommentId == null) {
            wrapper.isNull("floor_comment_id");
            wrapper.orderByDesc("is_top");
            // 排序方式：time_asc=正序(旧→新) / time_desc=倒序(新→旧，默认) / hot=热度(点赞数多→少)
            if ("time_asc".equals(sortType)) {
                wrapper.orderByAsc("create_time");
            } else if ("hot".equals(sortType)) {
                wrapper.orderByDesc("like_count");
                wrapper.orderByDesc("create_time");
            } else {
                wrapper.orderByDesc("create_time");
            }
        } else {
            wrapper.eq("floor_comment_id", floorCommentId);
            wrapper.orderByAsc("create_time");
        }
        Page<Comment> result = commentMapper.selectPage(page, wrapper);
        fillParentUsername(result.getRecords());
        fillNickname(result.getRecords());
        fillLiked(result.getRecords());

        if (floorCommentId == null && !result.getRecords().isEmpty()) {
            // 一次性取出所有楼层的子评论，再在内存中按楼层分组取第一页，
            // 避免每个楼层单独查一次（原来每页最多 1 + 10 次列表查询 + 若干用户查询）
            List<Long> floorIds = result.getRecords().stream().map(Comment::getId).collect(Collectors.toList());
            List<Comment> allChildren = commentMapper.selectList(new QueryWrapper<Comment>()
                    .in("floor_comment_id", floorIds)
                    .orderByAsc("create_time"));
            Map<Long, List<Comment>> childrenByFloor = allChildren.stream()
                    .collect(Collectors.groupingBy(Comment::getFloorCommentId,
                            java.util.LinkedHashMap::new, Collectors.toList()));
            List<Comment> firstPageChildren = new java.util.ArrayList<>();
            for (Comment floor : result.getRecords()) {
                List<Comment> children = childrenByFloor.getOrDefault(floor.getId(), new java.util.ArrayList<>());
                List<Comment> pageChildren = children.size() > CHILD_PAGE_SIZE
                        ? new java.util.ArrayList<>(children.subList(0, CHILD_PAGE_SIZE)) : children;
                floor.setChildComments(pageChildren);
                floor.setChildTotal(children.size());
                floor.setChildCurrent(1);
                firstPageChildren.addAll(pageChildren);
            }
            fillParentUsername(firstPageChildren);
            fillNickname(firstPageChildren);
            fillLiked(firstPageChildren);
        }
        return Result.ok(result);
    }

    /** 点赞/取消评论：按用户维度只保留一条记录，重复点击不会累加 */
    @Transactional
    @PostMapping("/comment/likeComment")
    public Result<Map<String, Object>> likeComment(@RequestBody Map<String, Object> params) {
        Long userId = currentUserId();
        if (userId == null) {
            throw new ApiException("请先登录！");
        }
        Long commentId = params.get("commentId") == null ? null : longVal(params.get("commentId"), null);
        if (commentId == null) {
            throw new ApiException("评论不存在！");
        }
        Comment comment = commentMapper.selectById(commentId);
        if (comment == null) {
            throw new ApiException("评论不存在！");
        }
        QueryWrapper<CommentLike> wrapper = new QueryWrapper<CommentLike>()
                .eq("comment_id", commentId)
                .eq("user_id", userId);
        CommentLike existing = commentLikeMapper.selectOne(wrapper);
        boolean liked;
        if (existing != null) {
            commentLikeMapper.deleteById(existing.getId());
            liked = false;
        } else {
            CommentLike like = new CommentLike();
            like.setCommentId(commentId);
            like.setUserId(userId);
            like.setCreateTime(new Date());
            commentLikeMapper.insert(like);
            liked = true;
        }
        long likeCount = commentLikeMapper.selectCount(new QueryWrapper<CommentLike>()
                .eq("comment_id", commentId));
        // like_count 列同步为实际用户点赞数，保证 hot 排序与展示一致；只更新这一列
        UpdateWrapper<Comment> likeUpdate = new UpdateWrapper<>();
        likeUpdate.eq("id", commentId).set("like_count", (int) likeCount);
        commentMapper.update(null, likeUpdate);
        Map<String, Object> data = new HashMap<>();
        data.put("liked", liked);
        data.put("likeCount", likeCount);
        return Result.ok(data);
    }

    /** 批量填充当前用户对评论的点赞状态 */
    private void fillLiked(List<Comment> records) {
        if (records == null || records.isEmpty()) {
            return;
        }
        for (Comment comment : records) {
            comment.setLiked(false);
        }
        Long userId = currentUserId();
        if (userId == null) {
            return;
        }
        List<Long> ids = records.stream().map(Comment::getId).collect(Collectors.toList());
        List<CommentLike> likes = commentLikeMapper.selectList(new QueryWrapper<CommentLike>()
                .in("comment_id", ids)
                .eq("user_id", userId));
        Set<Long> likedIds = likes.stream().map(CommentLike::getCommentId).collect(Collectors.toSet());
        for (Comment comment : records) {
            comment.setLiked(likedIds.contains(comment.getId()));
        }
    }

    /** 发表评论（楼层或回复） */
    @Transactional
    @PostMapping("/comment/saveComment")
    public Result<Comment> saveComment(@RequestBody Map<String, Object> params, HttpServletRequest request) {
        Long userId = currentUserId();
        SysUser user = userId == null ? null : userMapper.selectById(userId);
        String content = strVal(params.get("commentContent"));
        String source = strVal(params.get("source"));
        String commentType = strVal(params.get("commentType"));
        if (content == null || content.isEmpty() || source == null || commentType == null) {
            throw new ApiException("评论内容不完整！");
        }

        // 留言页主留言支持游客发表：必须填昵称 + 邮箱（服务端校验邮箱格式，头像走 Gravatar）；
        // 文章评论与楼中楼回复仍要求登录，保持原有校验与 300 语义
        boolean messageType = "message".equals(commentType);
        boolean guest = messageType && params.get("floorCommentId") == null && user == null;
        if (user == null && !guest) {
            return Result.tokenInvalid("登录已失效");
        }
        if (messageType && content.length() > 300) {
            throw new ApiException("留言内容不能超过300字！");
        }

        String guestNickname = null;
        String guestEmail = null;
        String guestWebsite = null;
        if (guest) {
            guestNickname = strVal(params.get("nickname"));
            if (guestNickname == null || guestNickname.trim().isEmpty()) {
                throw new ApiException("请填写昵称！");
            }
            guestNickname = guestNickname.trim();
            if (guestNickname.length() > 20) {
                throw new ApiException("昵称不能超过20个字！");
            }
            guestEmail = strVal(params.get("email"));
            if (guestEmail == null || guestEmail.trim().isEmpty()) {
                throw new ApiException("请填写邮箱！");
            }
            guestEmail = guestEmail.trim();
            if (!EMAIL_PATTERN.matcher(guestEmail).matches() || guestEmail.length() > 100) {
                throw new ApiException("邮箱格式不正确！");
            }
            guestWebsite = strVal(params.get("website"));
            if (guestWebsite != null && !guestWebsite.trim().isEmpty()) {
                guestWebsite = guestWebsite.trim();
                if (guestWebsite.length() > 200 || !WEBSITE_PATTERN.matcher(guestWebsite).matches()) {
                    throw new ApiException("网址格式不正确（需以 http:// 或 https:// 开头）！");
                }
            } else {
                guestWebsite = null;
            }
        }

        String ip = clientIp(request);
        if (guest) {
            // 游客留言按 IP 做轻量频率限制，避免被刷
            checkGuestRate(ip);
        }

        // 文章评论：校验目标文章存在且允许评论，避免给不可见/关闭评论的文章刷评论
        Article targetArticle = null;
        if ("article".equals(commentType)) {
            targetArticle = articleMapper.selectById(parseId(source));
            if (targetArticle == null) {
                throw new ApiException("文章不存在！");
            }
            if (Boolean.FALSE.equals(targetArticle.getViewStatus())) {
                throw new ApiException("文章不可见，无法评论！");
            }
            if (Boolean.FALSE.equals(targetArticle.getCommentStatus())) {
                throw new ApiException("该文章已关闭评论！");
            }
        }

        Comment comment = new Comment();
        if (guest) {
            comment.setUserId(0L);
            comment.setUsername(guestNickname);
            comment.setAvatar(gravatarUrl(guestEmail));
            comment.setEmail(guestEmail);
            comment.setWebsite(guestWebsite);
            comment.setIsAnonymous(1);
        } else {
            comment.setUserId(user.getId());
            comment.setUsername(user.getUsername());
            comment.setAvatar(user.getAvatar());
            comment.setIsAnonymous(0);
        }
        comment.setCommentContent(content);
        comment.setSource(source);
        comment.setCommentType(commentType);
        comment.setFloorCommentId(params.get("floorCommentId") == null ? null : longVal(params.get("floorCommentId"), null));
        Long parentCommentId = params.get("parentCommentId") == null ? null : longVal(params.get("parentCommentId"), null);
        comment.setParentCommentId(parentCommentId);
        if (parentCommentId != null) {
            // 被回复人由服务端根据父评论推导，忽略客户端传入的 parentUserId
            Comment parent = commentMapper.selectById(parentCommentId);
            if (parent == null) {
                throw new ApiException("回复的评论不存在！");
            }
            comment.setParentUserId(parent.getUserId());
        } else {
            comment.setParentUserId(params.get("parentUserId") == null ? null : longVal(params.get("parentUserId"), null));
        }
        comment.setIp(ip);
        comment.setLocation(ipLocationUtil.resolve(ip));
        String userAgent = request.getHeader("User-Agent");
        comment.setBrowser(resolveBrowser(userAgent));
        comment.setOs(resolveOs(userAgent));
        comment.setCreateTime(new Date());
        comment.setNickname(guest ? guestNickname : user.getNickname());
        commentMapper.insert(comment);

        // 文章评论数维护：只更新计数列，避免把整篇文章正文重写一遍
        if ("article".equals(commentType) && targetArticle != null) {
            UpdateWrapper<Article> counter = new UpdateWrapper<>();
            counter.eq("id", targetArticle.getId()).setSql("comment_count = IFNULL(comment_count, 0) + 1");
            articleMapper.update(null, counter);
        }
        return Result.ok(comment);
    }

    /** 置顶 / 取消置顶留言：仅站长可操作 */
    @PostMapping("/comment/topComment")
    public Result<Void> topComment(@RequestBody Map<String, Object> params) {
        Long userId = currentUserId();
        if (userId == null) {
            throw new ApiException("登录已失效");
        }
        if (currentRole() != UserRole.BOSS) {
            throw new ApiException("权限不足，仅站长可置顶留言");
        }
        Long id = longVal(params.get("id"), null);
        Object topValue = params.get("top");
        if (id == null || topValue == null) {
            throw new ApiException("参数不完整！");
        }
        boolean top = Boolean.parseBoolean(String.valueOf(topValue));
        Comment comment = commentMapper.selectById(id);
        if (comment == null) {
            throw new ApiException("留言不存在！");
        }
        if (comment.getFloorCommentId() != null) {
            throw new ApiException("仅支持置顶主留言！");
        }
        UpdateWrapper<Comment> wrapper = new UpdateWrapper<>();
        wrapper.eq("id", id);
        if (top) {
            wrapper.set("is_top", 1).set("top_time", new Date());
        } else {
            wrapper.set("is_top", 0).set("top_time", null);
        }
        commentMapper.update(null, wrapper);
        return Result.ok();
    }

    // ==================== 后台管理 ====================

    @PostMapping("/admin/comment/boss/list")
    public Result<Page<Comment>> bossList(@RequestBody Map<String, Object> params) {
        return adminPage(params);
    }

    @PostMapping("/admin/comment/user/list")
    public Result<Page<Comment>> userList(@RequestBody Map<String, Object> params) {
        return adminPage(params);
    }

    @Transactional
    @GetMapping("/admin/comment/boss/deleteComment")
    public Result<Void> bossDelete(@RequestParam("id") Long id) {
        return doDelete(id);
    }

    @Transactional
    @GetMapping("/admin/comment/user/deleteComment")
    public Result<Void> userDelete(@RequestParam("id") Long id) {
        return doDelete(id);
    }

    private Result<Page<Comment>> adminPage(Map<String, Object> params) {
        Page<Comment> page = new Page<>(longVal(params.get("current"), 1L), longVal(params.get("size"), 10L));
        QueryWrapper<Comment> wrapper = new QueryWrapper<>();
        if (params.get("source") != null && !String.valueOf(params.get("source")).isEmpty()) {
            wrapper.eq("source", strVal(params.get("source")));
        }
        if (params.get("commentType") != null && !String.valueOf(params.get("commentType")).isEmpty()) {
            wrapper.eq("comment_type", strVal(params.get("commentType")));
        }
        wrapper.orderByDesc("create_time");
        Page<Comment> result = commentMapper.selectPage(page, wrapper);
        // 后台列表额外提供昵称、游客邮箱与 IP（实体中 email/ip 带 @JsonIgnore，避免前台接口泄露）
        fillNickname(result.getRecords());
        result.getRecords().forEach(item -> {
            item.setIpAddress(item.getIp());
            item.setEmailAddress(item.getEmail());
        });
        return Result.ok(result);
    }

    /** 删除评论：楼层评论连同其全部子评论一并删除，并同步文章评论数 */
    private Result<Void> doDelete(Long id) {
        Comment comment = commentMapper.selectById(id);
        if (comment == null) {
            throw new ApiException("评论不存在！");
        }
        long deleted = 1;
        commentMapper.deleteById(id);
        if (comment.getFloorCommentId() == null) {
            List<Comment> children = commentMapper.selectList(
                    new QueryWrapper<Comment>().eq("floor_comment_id", id));
            if (!children.isEmpty()) {
                deleted += children.size();
                commentMapper.delete(new QueryWrapper<Comment>().eq("floor_comment_id", id));
            }
        }
        if ("article".equals(comment.getCommentType())) {
            Article article = articleMapper.selectById(parseId(comment.getSource()));
            if (article != null) {
                UpdateWrapper<Article> counter = new UpdateWrapper<>();
                counter.eq("id", article.getId())
                        .setSql("comment_count = GREATEST(IFNULL(comment_count, 0) - " + deleted + ", 0)");
                articleMapper.update(null, counter);
            }
        }
        return Result.ok();
    }

    /** 填充子评论展示用的 parentUsername（@回复人） */
    private void fillParentUsername(List<Comment> comments) {
        if (comments == null || comments.isEmpty()) {
            return;
        }
        List<Long> parentUserIds = comments.stream()
                .filter(c -> c.getParentUserId() != null && !c.getParentUserId().equals(c.getUserId()))
                .map(Comment::getParentUserId).distinct().collect(Collectors.toList());
        if (parentUserIds.isEmpty()) {
            return;
        }
        Map<Long, SysUser> userMap = userMapper.selectBatchIds(parentUserIds).stream()
                .collect(Collectors.toMap(SysUser::getId, Function.identity()));
        for (Comment c : comments) {
            if (c.getParentUserId() != null && !c.getParentUserId().equals(c.getUserId())) {
                SysUser parent = userMap.get(c.getParentUserId());
                c.setParentUsername(parent == null ? ""
                        : (parent.getNickname() != null && !parent.getNickname().isEmpty()
                                ? parent.getNickname() : parent.getUsername()));
            }
        }
    }

    /** 填充评论者昵称：从 sys_user 取 nickname，缺失时不填（前端回落 username） */
    private void fillNickname(List<Comment> comments) {
        if (comments == null || comments.isEmpty()) {
            return;
        }
        List<Long> userIds = comments.stream()
                .filter(c -> c.getUserId() != null && c.getUserId() > 0)
                .map(Comment::getUserId).distinct().collect(Collectors.toList());
        if (userIds.isEmpty()) {
            return;
        }
        Map<Long, SysUser> userMap = userMapper.selectBatchIds(userIds).stream()
                .collect(Collectors.toMap(SysUser::getId, Function.identity()));
        for (Comment c : comments) {
            SysUser u = userMap.get(c.getUserId());
            if (u != null) {
                c.setNickname(u.getNickname());
                c.setUserType(UserRole.normalize(u.getUserType()));
            }
        }
    }

    private Long parseId(String source) {
        try {
            return Long.parseLong(source);
        } catch (Exception e) {
            return null;
        }
    }

    private String strVal(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    /** 从 User-Agent 解析浏览器名称+版本（如 Chrome151.0） */
    private String resolveBrowser(String ua) {
        return UserAgentUtil.resolveBrowser(ua);
    }

    /** 从 User-Agent 解析操作系统名称+版本（如 Windows 10 / macOS 10.15.7 / Android 13 / iOS 17.1） */
    private String resolveOs(String ua) {
        return UserAgentUtil.resolveOs(ua);
    }

    /** 取客户端真实 IP：X-Forwarded-For 首段 > X-Real-IP > remoteAddr */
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

    private Long longVal(Object value, Long def) {
        if (value == null) return def;
        if (value instanceof Number) return ((Number) value).longValue();
        try {
            return Long.parseLong(String.valueOf(value));
        } catch (Exception e) {
            return def;
        }
    }
}
