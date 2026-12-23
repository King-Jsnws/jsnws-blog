package com.vates.server.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.vates.server.dto.ChatExtraDtos;
import com.vates.server.entity.Article;
import com.vates.server.entity.Friend;
import com.vates.server.entity.SysUser;
import com.vates.server.entity.TreeHole;
import com.vates.server.mapper.ArticleMapper;
import com.vates.server.mapper.FriendMapper;
import com.vates.server.mapper.SysUserMapper;
import com.vates.server.mapper.TreeHoleMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * 分享卡片内容源：直接读取博客的文章、说说（树洞）与友链，
 * 保证聊天室里分享的是站内真实内容而不是演示假数据。
 */
@Service
public class ChatShareService {

    private static final int LIMIT = 20;

    private final ArticleMapper articleMapper;
    private final TreeHoleMapper treeHoleMapper;
    private final FriendMapper friendMapper;
    private final SysUserMapper sysUserMapper;

    @Value("${vates.site-url:http://localhost:8080}")
    private String siteUrl;

    public ChatShareService(ArticleMapper articleMapper, TreeHoleMapper treeHoleMapper,
                            FriendMapper friendMapper, SysUserMapper sysUserMapper) {
        this.articleMapper = articleMapper;
        this.treeHoleMapper = treeHoleMapper;
        this.friendMapper = friendMapper;
        this.sysUserMapper = sysUserMapper;
    }

    public ChatExtraDtos.ShareFeed feed(String type, String keyword) {
        String kind = type == null || type.isBlank() ? "article" : type;
        String search = keyword == null ? "" : keyword.trim().toLowerCase();
        ChatExtraDtos.ShareFeed feed = new ChatExtraDtos.ShareFeed();
        List<ChatExtraDtos.ShareItem> items;
        if ("note".equals(kind)) {
            items = notes();
        } else if ("link".equals(kind)) {
            items = links();
        } else {
            items = articles();
        }
        for (ChatExtraDtos.ShareItem item : items) {
            if (search.isEmpty()
                    || contains(item.title, search) || contains(item.summary, search)
                    || contains(item.author, search) || contains(item.meta, search)) {
                feed.items.add(item);
            }
        }
        if (feed.items.size() > LIMIT) {
            feed.items = new ArrayList<>(feed.items.subList(0, LIMIT));
        }
        feed.total = feed.items.size();
        return feed;
    }

    private List<ChatExtraDtos.ShareItem> articles() {
        List<ChatExtraDtos.ShareItem> list = new ArrayList<>();
        List<Article> rows = articleMapper.selectList(new QueryWrapper<Article>()
                .eq("view_status", true)
                .orderByDesc("is_top").orderByDesc("create_time").last("LIMIT " + LIMIT));
        for (Article article : rows) {
            ChatExtraDtos.ShareItem item = new ChatExtraDtos.ShareItem();
            item.kind = "article";
            item.refId = String.valueOf(article.getId());
            item.title = article.getArticleTitle();
            item.summary = summary(article.getArticleContent(), 110);
            item.cover = article.getArticleCover();
            item.url = siteUrl + "/article/" + (article.getSlug() == null ? article.getId() : article.getSlug());
            item.meta = "阅读 " + nvl(article.getViewCount()) + " · 评论 " + nvl(article.getCommentCount());
            item.author = authorName(article.getUserId());
            item.createdAt = iso(article.getCreateTime());
            list.add(item);
        }
        return list;
    }

    private List<ChatExtraDtos.ShareItem> notes() {
        List<ChatExtraDtos.ShareItem> list = new ArrayList<>();
        // tree_hole 在不同版本里可能有额外列，这里只取稳定列，避免历史库缺列时报错
        List<TreeHole> rows = treeHoleMapper.selectList(new QueryWrapper<TreeHole>()
                .select("id", "user_id", "avatar", "message", "create_time")
                .orderByDesc("create_time").last("LIMIT " + LIMIT));
        for (TreeHole note : rows) {
            ChatExtraDtos.ShareItem item = new ChatExtraDtos.ShareItem();
            item.kind = "note";
            item.refId = String.valueOf(note.getId());
            String message = note.getMessage() == null ? "" : note.getMessage();
            item.title = message.length() > 26 ? message.substring(0, 26) + "…" : message;
            item.summary = message;
            item.cover = note.getAvatar();
            item.url = siteUrl + "/treehole";
            item.meta = "说说";
            item.author = authorName(note.getUserId());
            item.createdAt = iso(note.getCreateTime());
            list.add(item);
        }
        return list;
    }

    private List<ChatExtraDtos.ShareItem> links() {
        List<ChatExtraDtos.ShareItem> list = new ArrayList<>();
        List<Friend> rows = friendMapper.selectList(new QueryWrapper<Friend>()
                .eq("status", 1)
                .orderByDesc("tier").orderByDesc("recommended").orderByDesc("create_time")
                .last("LIMIT " + LIMIT));
        for (Friend friend : rows) {
            ChatExtraDtos.ShareItem item = new ChatExtraDtos.ShareItem();
            item.kind = "link";
            item.refId = String.valueOf(friend.getId());
            item.title = friend.getTitle() == null ? friend.getUrl() : friend.getTitle();
            item.summary = friend.getIntroduction();
            item.cover = friend.getCover() == null || friend.getCover().isEmpty()
                    ? friend.getAvatar() : friend.getCover();
            item.url = friend.getUrl();
            String tags = friend.getTags() == null ? "" : friend.getTags().replace(",", " · ");
            item.meta = tags.isEmpty() ? "友情链接" : tags;
            item.author = "友链";
            list.add(item);
        }
        return list;
    }

    private String authorName(Long userId) {
        if (userId == null) {
            return "Vates";
        }
        SysUser user = sysUserMapper.selectById(userId);
        if (user == null) {
            return "Vates";
        }
        return user.getNickname() == null || user.getNickname().isBlank()
                ? user.getUsername() : user.getNickname();
    }

    private boolean contains(String value, String search) {
        return value != null && value.toLowerCase().contains(search);
    }

    private String summary(String raw, int limit) {
        if (raw == null) {
            return "";
        }
        String text = raw.replaceAll("<[^>]+>", " ")
                .replaceAll("[#>*`_\\[\\]()!-]", " ")
                .replaceAll("\\s+", " ").trim();
        return text.length() > limit ? text.substring(0, limit) + "…" : text;
    }

    private int nvl(Integer value) {
        return value == null ? 0 : value;
    }

    private String iso(java.util.Date date) {
        return date == null ? null : Instant.ofEpochMilli(date.getTime()).toString();
    }
}
