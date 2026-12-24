package com.vates.server.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.vates.server.common.AnonymousAvatars;
import com.vates.server.common.ApiException;
import com.vates.server.common.UserDisplayNames;
import com.vates.server.dto.WebInfoRequests;
import com.vates.server.entity.SysUser;
import com.vates.server.entity.TreeHole;
import com.vates.server.mapper.SysUserMapper;
import com.vates.server.mapper.TreeHoleMapper;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * 树洞（留言墙）域：公开列表、匿名发言与后台删除。
 */
@Service
public class TreeHoleService {

    /** 树洞匿名发言频率限制：同一 IP 10 秒内只允许 1 条 */
    private static final long TREE_HOLE_INTERVAL_MS = 10_000L;
    private static final int TREE_HOLE_MAX_LENGTH = 200;
    private static final int TREE_HOLE_NAME_MAX_LENGTH = 32;
    private static final int TREE_HOLE_EMAIL_MAX_LENGTH = 128;

    /** 留言分类（与前端留言墙筛选标签一一对应） */
    private static final Set<String> TREE_HOLE_CATEGORIES =
            new HashSet<>(java.util.Arrays.asList("info", "suggest", "bug", "features", "other"));

    /** 留言墙便签配色：统一主题蓝色系五档浅蓝 */
    private static final Set<String> TREE_HOLE_COLORS =
            new HashSet<>(java.util.Arrays.asList("blue1", "blue2", "blue3", "blue4", "blue5"));

    private static final Pattern TREE_HOLE_EMAIL_PATTERN =
            Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");

    private static final Map<String, Long> TREE_HOLE_LAST_POST = new ConcurrentHashMap<>();

    private final TreeHoleMapper treeHoleMapper;
    private final SysUserMapper userMapper;
    private final SiteInfoService siteInfoService;

    public TreeHoleService(TreeHoleMapper treeHoleMapper, SysUserMapper userMapper, SiteInfoService siteInfoService) {
        this.treeHoleMapper = treeHoleMapper;
        this.userMapper = userMapper;
        this.siteInfoService = siteInfoService;
    }

    /** 树洞列表：nickname 为展示字段，按 user_id 关联用户实时补齐；邮箱只在后台可见 */
    public List<TreeHole> list() {
        List<TreeHole> list = treeHoleMapper.selectList(new QueryWrapper<TreeHole>()
                .orderByDesc("create_time").orderByDesc("id"));
        fillDisplayNames(list);
        return list;
    }

    /** 树洞分页：口径与 list() 完全一致，供前台分批加载 */
    public Page<TreeHole> page(long current, long size) {
        Page<TreeHole> page = treeHoleMapper.selectPage(new Page<>(current, size), new QueryWrapper<TreeHole>()
                .orderByDesc("create_time").orderByDesc("id"));
        fillDisplayNames(page.getRecords());
        return page;
    }

    /** 补齐展示昵称并清空邮箱（前台不可见） */
    private void fillDisplayNames(List<TreeHole> list) {
        Map<Long, SysUser> userMap = new HashMap<>();
        List<Long> userIds = list.stream().map(TreeHole::getUserId).filter(Objects::nonNull).distinct()
                .collect(Collectors.toList());
        if (!userIds.isEmpty()) {
            userMapper.selectBatchIds(userIds).forEach(u -> userMap.put(u.getId(), u));
        }
        for (TreeHole treeHole : list) {
            // 访客自填名称优先，未填时按关联用户补齐展示名
            if (treeHole.getNickname() == null || treeHole.getNickname().trim().isEmpty()) {
                treeHole.setNickname(UserDisplayNames.of(userMap.get(treeHole.getUserId())));
            }
            // 邮箱只给后台看，前台列表不返回
            treeHole.setEmail(null);
        }
    }

    /** 保存树洞（游客可用；头像只由服务端决定，忽略客户端传入） */
    public TreeHole save(WebInfoRequests.SaveTreeHole params, String ip, Long userId) {
        String message = params.getMessage() == null ? null : params.getMessage().trim();
        if (message == null || message.isEmpty()) {
            throw new ApiException("树洞内容不能为空！");
        }
        if (message.length() > TREE_HOLE_MAX_LENGTH) {
            throw new ApiException("树洞内容不能超过 " + TREE_HOLE_MAX_LENGTH + " 个字符！");
        }
        String nickname = trimToNull(params.getNickname());
        if (nickname != null && nickname.length() > TREE_HOLE_NAME_MAX_LENGTH) {
            throw new ApiException("名称不能超过 " + TREE_HOLE_NAME_MAX_LENGTH + " 个字符！");
        }
        String email = trimToNull(params.getEmail());
        if (email != null && (email.length() > TREE_HOLE_EMAIL_MAX_LENGTH
                || !TREE_HOLE_EMAIL_PATTERN.matcher(email).matches())) {
            throw new ApiException("邮箱格式不正确！");
        }
        String category = trimToNull(params.getCategory());
        if (category == null) {
            category = "other";
        } else if (!TREE_HOLE_CATEGORIES.contains(category)) {
            throw new ApiException("留言分类不正确！");
        }
        String color = trimToNull(params.getColor());
        if (color != null && !TREE_HOLE_COLORS.contains(color)) {
            throw new ApiException("留言墙颜色不正确！");
        }
        long now = System.currentTimeMillis();
        Long last = TREE_HOLE_LAST_POST.get(ip);
        if (last != null && now - last < TREE_HOLE_INTERVAL_MS) {
            throw new ApiException("发言太频繁，请稍后再试！");
        }
        SysUser user = userId == null ? null : userMapper.selectById(userId);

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
            treeHole.setAvatar(avatar == null || avatar.isEmpty() ? siteInfoService.pickRandomAvatar() : avatar);
        } else {
            String randomAvatar = siteInfoService.pickRandomAvatar();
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
            treeHole.setNickname(UserDisplayNames.of(user));
        }
        return treeHole;
    }

    public void delete(Long id) {
        treeHoleMapper.deleteById(id);
    }

    /** 仅去空格并转 null，长度校验交给调用方报错 */
    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
