package com.jsnws.server.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.jsnws.server.common.Result;
import com.jsnws.server.entity.Friend;
import com.jsnws.server.entity.FriendFeedItem;
import com.jsnws.server.mapper.FriendFeedItemMapper;
import com.jsnws.server.mapper.FriendMapper;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 朋友圈：友链 RSS/Atom 抓取到的文章更新。
 * 前台只读，数据来自 FriendMonitorJob 定时抓取入库，不返回任何静态快照。
 */
@RestController
public class FriendFeedController {

    private final FriendFeedItemMapper feedItemMapper;
    private final FriendMapper friendMapper;

    public FriendFeedController(FriendFeedItemMapper feedItemMapper, FriendMapper friendMapper) {
        this.feedItemMapper = feedItemMapper;
        this.friendMapper = friendMapper;
    }

    /** 前台分页列表：按发布时间倒序，并联友链名称 / 头像 / 站点地址 / 角色 */
    @PostMapping("/friendFeed/list")
    public Result<Map<String, Object>> list(@RequestBody(required = false) Map<String, Object> params) {
        long current = params == null || params.get("current") == null
                ? 1 : Long.parseLong(String.valueOf(params.get("current")));
        long size = params == null || params.get("size") == null
                ? 20 : Long.parseLong(String.valueOf(params.get("size")));
        if (current < 1) {
            current = 1;
        }
        if (size < 1) {
            size = 20;
        }
        if (size > 50) {
            size = 50;
        }

        Page<FriendFeedItem> page = new Page<>(current, size);
        feedItemMapper.selectPage(page, new QueryWrapper<FriendFeedItem>()
                .orderByDesc("published_at").orderByDesc("id"));

        Set<Long> friendIds = page.getRecords().stream()
                .map(FriendFeedItem::getFriendId)
                .collect(Collectors.toSet());
        Map<Long, Friend> friendMap = new HashMap<>();
        if (!friendIds.isEmpty()) {
            for (Friend friend : friendMapper.selectBatchIds(friendIds)) {
                friendMap.put(friend.getId(), friend);
            }
        }

        List<Map<String, Object>> records = new ArrayList<>();
        for (FriendFeedItem item : page.getRecords()) {
            Friend friend = friendMap.get(item.getFriendId());
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", item.getId());
            row.put("friendId", item.getFriendId());
            row.put("friendTitle", friend == null ? "未知站点" : friend.getTitle());
            row.put("avatar", friend == null ? null : friend.getAvatar());
            row.put("friendUrl", friend == null ? null : friend.getUrl());
            row.put("title", item.getTitle());
            row.put("link", item.getLink());
            row.put("summary", item.getSummary());
            row.put("publishedAt", item.getPublishedAt());
            row.put("role", roleOf(friend));
            records.add(row);
        }

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("records", records);
        data.put("total", page.getTotal());
        data.put("current", page.getCurrent());
        data.put("size", page.getSize());
        data.put("pages", page.getPages());
        return Result.ok(data);
    }

    /** 随机一篇：前端「换一篇 / 自动随机」使用 */
    @GetMapping("/friendFeed/random")
    public Result<Map<String, Object>> random() {
        FriendFeedItem item = feedItemMapper.selectOne(new QueryWrapper<FriendFeedItem>()
                .last("ORDER BY RAND() LIMIT 1"));
        if (item == null) {
            return Result.ok(null);
        }
        Friend friend = friendMapper.selectById(item.getFriendId());
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("title", item.getTitle());
        row.put("link", item.getLink());
        row.put("summary", item.getSummary());
        row.put("publishedAt", item.getPublishedAt());
        row.put("friendTitle", friend == null ? "未知站点" : friend.getTitle());
        row.put("avatar", friend == null ? null : friend.getAvatar());
        row.put("friendUrl", friend == null ? null : friend.getUrl());
        row.put("role", roleOf(friend));
        return Result.ok(row);
    }

    /** 头部统计：总更新数、有更新的友链来源、订阅情况与最近更新时间 */
    @GetMapping("/friendFeed/stats")
    public Result<Map<String, Object>> stats() {
        long total = feedItemMapper.selectCount(null);

        List<Object> sourceIds = feedItemMapper.selectObjs(new QueryWrapper<FriendFeedItem>()
                .select("DISTINCT friend_id"));
        long sources = sourceIds == null ? 0 : sourceIds.size();

        List<Friend> approved = friendMapper.selectList(new QueryWrapper<Friend>().eq("status", 1));
        List<String> unsubscribed = new ArrayList<>();
        long rssFriends = 0;
        for (Friend friend : approved) {
            String rssUrl = friend.getRssUrl();
            if (rssUrl == null || rssUrl.trim().isEmpty()) {
                unsubscribed.add(friend.getTitle());
            } else {
                rssFriends++;
            }
        }

        FriendFeedItem latest = feedItemMapper.selectOne(new QueryWrapper<FriendFeedItem>()
                .select("published_at").orderByDesc("published_at").last("LIMIT 1"));

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("total", total);
        data.put("sources", sources);
        data.put("approvedFriends", approved.size());
        data.put("rssFriends", rssFriends);
        data.put("unsubscribed", unsubscribed);
        data.put("lastUpdatedAt", latest == null ? null : latest.getPublishedAt());
        return Result.ok(data);
    }

    /** 友链角色：本站主理人（tier=2）/ 推荐友链（recommended=1 或 tier=1）/ 优秀友链（tier=3）/ 普通友链 */
    private String roleOf(Friend friend) {
        if (friend == null) {
            return null;
        }
        if (Integer.valueOf(2).equals(friend.getTier())) {
            return "own";
        }
        if (Integer.valueOf(1).equals(friend.getRecommended()) || Integer.valueOf(1).equals(friend.getTier())) {
            return "recommended";
        }
        if (Integer.valueOf(3).equals(friend.getTier())) {
            return "excellent";
        }
        return "normal";
    }
}
