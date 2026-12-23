package com.vates.server.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.vates.server.common.ApiException;
import com.vates.server.common.Result;
import com.vates.server.common.UserRole;
import com.vates.server.dto.WeiYanRequests;
import com.vates.server.entity.SysUser;
import com.vates.server.entity.TreeHole;
import com.vates.server.entity.WeiYan;
import com.vates.server.entity.WeiYanLike;
import com.vates.server.mapper.SysUserMapper;
import com.vates.server.mapper.TreeHoleMapper;
import com.vates.server.mapper.WeiYanLikeMapper;
import com.vates.server.mapper.WeiYanMapper;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 随笔模块（前端 weiYan/news）：文章页留言 + 爱情页随笔 + 后台树洞管理
 */
@RestController
public class WeiYanController extends BaseController {

    private final WeiYanMapper weiYanMapper;
    private final WeiYanLikeMapper weiYanLikeMapper;
    private final TreeHoleMapper treeHoleMapper;
    private final SysUserMapper userMapper;

    public WeiYanController(WeiYanMapper weiYanMapper, WeiYanLikeMapper weiYanLikeMapper,
                            TreeHoleMapper treeHoleMapper, SysUserMapper userMapper) {
        this.weiYanMapper = weiYanMapper;
        this.weiYanLikeMapper = weiYanLikeMapper;
        this.treeHoleMapper = treeHoleMapper;
        this.userMapper = userMapper;
    }

    /** 随笔分页（爱情页按 userId 过滤站长的随笔） */
    @PostMapping("/weiYan/listWeiYan")
    public Result<Page<WeiYan>> listWeiYan(@RequestBody WeiYanRequests.ListQuery params) {
        long current = params.getCurrent() == null ? 1 : params.getCurrent();
        long size = params.getSize() == null ? 10 : params.getSize();
        Page<WeiYan> page = new Page<>(current, size);
        QueryWrapper<WeiYan> wrapper = new QueryWrapper<>();
        if (params.getUserId() != null) {
            wrapper.eq("user_id", params.getUserId());
        }
        wrapper.orderByDesc("create_time");
        Page<WeiYan> result = weiYanMapper.selectPage(page, wrapper);
        fillLikeInfo(result.getRecords());
        return Result.ok(result);
    }

    /** 随笔点赞/取消：按用户维度只保留一条记录，返回最新点赞数与当前状态 */
    @PostMapping("/weiYan/like")
    public Result<Map<String, Object>> likeWeiYan(@RequestBody WeiYanRequests.Like params) {
        Long userId = currentUserId();
        if (userId == null) {
            throw new ApiException("请先登录！");
        }
        Long weiYanId = params.getWeiYanId();
        if (weiYanId == null) {
            throw new ApiException("随笔不存在！");
        }
        if (weiYanMapper.selectById(weiYanId) == null) {
            throw new ApiException("随笔不存在！");
        }
        QueryWrapper<WeiYanLike> wrapper = new QueryWrapper<WeiYanLike>()
                .eq("wei_yan_id", weiYanId)
                .eq("user_id", userId);
        WeiYanLike existing = weiYanLikeMapper.selectOne(wrapper);
        boolean liked;
        if (existing != null) {
            weiYanLikeMapper.deleteById(existing.getId());
            liked = false;
        } else {
            WeiYanLike like = new WeiYanLike();
            like.setWeiYanId(weiYanId);
            like.setUserId(userId);
            like.setCreateTime(new Date());
            weiYanLikeMapper.insert(like);
            liked = true;
        }
        long likeCount = weiYanLikeMapper.selectCount(new QueryWrapper<WeiYanLike>()
                .eq("wei_yan_id", weiYanId));
        Map<String, Object> data = new HashMap<>();
        data.put("liked", liked);
        data.put("likeCount", likeCount);
        return Result.ok(data);
    }

    /** 批量填充当前页随笔的点赞数与当前用户点赞状态 */
    private void fillLikeInfo(List<WeiYan> records) {
        if (records == null || records.isEmpty()) {
            return;
        }
        List<Long> ids = new ArrayList<>();
        for (WeiYan weiYan : records) {
            weiYan.setLikeCount(0L);
            weiYan.setLiked(false);
            ids.add(weiYan.getId());
        }
        List<WeiYanLike> likes = weiYanLikeMapper.selectList(new QueryWrapper<WeiYanLike>()
                .in("wei_yan_id", ids));
        Long userId = currentUserId();
        Map<Long, Long> counts = new HashMap<>();
        Set<Long> likedIds = new HashSet<>();
        for (WeiYanLike like : likes) {
            counts.put(like.getWeiYanId(), counts.getOrDefault(like.getWeiYanId(), 0L) + 1);
            if (userId != null && userId.equals(like.getUserId())) {
                likedIds.add(like.getWeiYanId());
            }
        }
        for (WeiYan weiYan : records) {
            weiYan.setLikeCount(counts.getOrDefault(weiYan.getId(), 0L));
            weiYan.setLiked(likedIds.contains(weiYan.getId()));
        }
    }

    /** 发表随笔/留言（前端会传格式化好的 createTime 字符串） */
    @PostMapping("/weiYan/saveNews")
    public Result<WeiYan> saveNews(@RequestBody WeiYanRequests.SaveNews params) {
        Long userId = currentUserId();
        // 随笔仅允许主理人发布：前端入口隐藏只是体验层，这里按登录角色强制校验
        if (currentRole() != UserRole.BOSS) {
            throw new ApiException("仅本站主理人可发布随笔！");
        }
        String content = params.getContent();
        if (content == null || content.isEmpty()) {
            throw new ApiException("内容不能为空！");
        }
        WeiYan weiYan = new WeiYan();
        weiYan.setUserId(userId);
        weiYan.setContent(content);
        weiYan.setSource(params.getSource());
        String createTime = params.getCreateTime();
        if (createTime != null && !createTime.isEmpty()) {
            try {
                weiYan.setCreateTime(new SimpleDateFormat("yyyy-MM-dd HH:mm").parse(createTime));
            } catch (ParseException e) {
                weiYan.setCreateTime(new Date());
            }
        } else {
            weiYan.setCreateTime(new Date());
        }
        weiYanMapper.insert(weiYan);
        return Result.ok(weiYan);
    }

    /** 文章页留言分页（按 source 过滤） */
    @PostMapping("/weiYan/listNews")
    public Result<Page<WeiYan>> listNews(@RequestBody WeiYanRequests.NewsQuery params) {
        long current = params.getCurrent() == null ? 1 : params.getCurrent();
        long size = params.getSize() == null ? 10 : params.getSize();
        Page<WeiYan> page = new Page<>(current, size);
        QueryWrapper<WeiYan> wrapper = new QueryWrapper<>();
        if (params.getSource() != null) {
            wrapper.eq("source", params.getSource());
        }
        wrapper.orderByDesc("create_time");
        return Result.ok(weiYanMapper.selectPage(page, wrapper));
    }

    /** 删除随笔（本人或站长） */
    @PostMapping("/weiYan/deleteWeiYan")
    public Result<Void> deleteWeiYan(@RequestParam("id") Long id) {
        WeiYan weiYan = weiYanMapper.selectById(id);
        if (weiYan == null) {
            throw new ApiException("记录不存在！");
        }
        Long userId = currentUserId();
        if (currentRole() != UserRole.BOSS && !userId.equals(weiYan.getUserId())) {
            throw new ApiException("无权删除！");
        }
        weiYanMapper.deleteById(id);
        return Result.ok();
    }

    // ==================== 后台管理 ====================

    /** 树洞分页（管理员） */
    @PostMapping("/admin/treeHole/boss/list")
    public Result<Page<TreeHole>> bossList(@RequestBody WeiYanRequests.AdminListQuery params) {
        long current = params.getCurrent() == null ? 1 : params.getCurrent();
        long size = params.getSize() == null ? 10 : params.getSize();
        Page<TreeHole> page = new Page<>(current, size);
        QueryWrapper<TreeHole> wrapper = new QueryWrapper<>();
        String searchKey = trimToNull(params.getSearchKey());
        if (searchKey != null) {
            wrapper.like("message", searchKey);
        }
        wrapper.orderByDesc("create_time");
        Page<TreeHole> result = treeHoleMapper.selectPage(page, wrapper);
        // 后台列表额外提供 IP 字段（实体中 ip 带 @JsonIgnore，避免前台接口泄露）
        result.getRecords().forEach(item -> item.setIpAddress(item.getIp()));
        return Result.ok(result);
    }

    /** 留言墙（树洞）后台分页：支持按分类筛选、按昵称/留言内容搜索 */
    @PostMapping("/admin/treeHole/list")
    public Result<Page<TreeHole>> wallList(@RequestBody WeiYanRequests.WallQuery params) {
        long current = params.getCurrent() == null ? 1 : params.getCurrent();
        long size = params.getSize() == null ? 10 : params.getSize();
        Page<TreeHole> page = new Page<>(current, size);
        QueryWrapper<TreeHole> wrapper = new QueryWrapper<>();
        String category = trimToNull(params.getCategory());
        if (category != null) {
            wrapper.eq("category", category);
        }
        String keyword = trimToNull(params.getKeyword());
        if (keyword != null) {
            wrapper.and(w -> w.like("nickname", keyword).or().like("message", keyword));
        }
        wrapper.orderByDesc("create_time");
        Page<TreeHole> result = treeHoleMapper.selectPage(page, wrapper);
        fillWallDisplay(result.getRecords());
        return Result.ok(result);
    }

    /** 删除单条留言墙留言（仅后台） */
    @PostMapping("/admin/treeHole/delete")
    public Result<Void> deleteWallMessage(@RequestParam("id") Long id) {
        if (treeHoleMapper.selectById(id) == null) {
            throw new ApiException("留言不存在！");
        }
        treeHoleMapper.deleteById(id);
        return Result.ok();
    }

    /**
     * 后台列表展示：历史留言没有 nickname 时按关联用户补齐展示名，
     * 并填充仅后台可见的 IP（实体 ip 带 @JsonIgnore，不会随前台接口泄露）。
     */
    private void fillWallDisplay(List<TreeHole> records) {
        if (records == null || records.isEmpty()) {
            return;
        }
        List<Long> userIds = records.stream().map(TreeHole::getUserId)
                .filter(Objects::nonNull).distinct().collect(Collectors.toList());
        Map<Long, SysUser> userMap = new HashMap<>();
        if (!userIds.isEmpty()) {
            userMapper.selectBatchIds(userIds).forEach(user -> userMap.put(user.getId(), user));
        }
        for (TreeHole item : records) {
            SysUser user = userMap.get(item.getUserId());
            if (item.getNickname() == null || item.getNickname().trim().isEmpty()) {
                item.setNickname(displayName(user));
            }
            item.setIpAddress(item.getIp());
            // 留言墙未单独采集网址，后台列展示关联账号的个人网址（游客留言为空）
            if (user != null) {
                item.setWebsite(user.getWebsite());
            }
        }
    }

    /** 留言展示名：昵称优先、账号兜底，无关联用户时记为匿名网友 */
    private String displayName(SysUser user) {
        if (user == null) {
            return "匿名网友";
        }
        if (user.getNickname() != null && !user.getNickname().trim().isEmpty()) {
            return user.getNickname();
        }
        String username = user.getUsername();
        return username == null || username.trim().isEmpty() ? "匿名网友" : username;
    }

    /** 去空格并转 null，空字符串按未传处理 */
    private String trimToNull(Object value) {
        if (value == null) {
            return null;
        }
        String trimmed = String.valueOf(value).trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
