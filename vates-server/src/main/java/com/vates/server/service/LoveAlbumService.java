package com.vates.server.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.vates.server.common.ApiException;
import com.vates.server.entity.LoveAlbum;
import com.vates.server.entity.ResourcePath;
import com.vates.server.mapper.LoveAlbumMapper;
import com.vates.server.mapper.ResourcePathMapper;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * 爱情相册域：相册元信息、别名、私密密码与访问凭证。
 */
@Service
public class LoveAlbumService {

    private static final Map<String, String> ALBUM_TOKENS = new ConcurrentHashMap<>();
    private static final Map<String, Long> ALBUM_TOKEN_EXPIRE = new ConcurrentHashMap<>();
    private static final long ALBUM_TOKEN_TTL_MS = 30 * 60 * 1000L;

    private final LoveAlbumMapper loveAlbumMapper;
    private final ResourcePathMapper resourcePathMapper;

    public LoveAlbumService(LoveAlbumMapper loveAlbumMapper, ResourcePathMapper resourcePathMapper) {
        this.loveAlbumMapper = loveAlbumMapper;
        this.resourcePathMapper = resourcePathMapper;
    }

    /** 相册分组（照片墙封面）：[{classify, count, introduction, isPrivate, covers}] */
    public List<Map<String, Object>> listAlbums() {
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
        return data;
    }

    /** 按别名查询相册（前台详情直达） */
    public Map<String, Object> getBySlug(String slug) {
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
                return data;
            }
        }
        throw new ApiException("相册不存在！");
    }

    /** 后台读取相册简介与私密设置（含密码，仅管理员） */
    public List<LoveAlbum> listMeta() {
        return loveAlbumMapper.selectList(new QueryWrapper<LoveAlbum>().orderByAsc("id"));
    }

    /** 保存相册简介、别名与私密设置（管理员） */
    public void save(LoveAlbum loveAlbum) {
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
    }

    /** 打开相册：公开直接返回空 token，私密校验密码后返回 token */
    public Map<String, Object> open(String classify, String password) {
        Map<String, Object> data = new HashMap<>();
        LoveAlbum album = classify == null || classify.isEmpty() ? null
                : loveAlbumMapper.selectOne(new QueryWrapper<LoveAlbum>().eq("classify", classify));
        if (!isPrivateAlbum(album)) {
            data.put("token", "");
            return data;
        }
        if (password == null || !password.equals(album.getPassword())) {
            throw new ApiException("访问密码错误！");
        }
        String token = UUID.randomUUID().toString().replace("-", "");
        ALBUM_TOKENS.put(token, classify);
        ALBUM_TOKEN_EXPIRE.put(token, System.currentTimeMillis() + ALBUM_TOKEN_TTL_MS);
        data.put("token", token);
        return data;
    }

    /** 校验私密相册 token；公开相册或 token 有效时放行 */
    public void checkAlbumToken(String classify, String token) {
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

    /** 私密相册分类列表，供照片列表默认排除 */
    public List<String> privateClassifies() {
        return loveAlbumMapper.selectList(null).stream()
                .filter(this::isPrivateAlbum)
                .map(LoveAlbum::getClassify)
                .filter(name -> name != null && !name.isEmpty())
                .collect(Collectors.toList());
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
        return raw.trim().toLowerCase()
                .replaceAll("\\s+", "-")
                .replaceAll("[^a-z0-9-]", "")
                .replaceAll("-{2,}", "-")
                .replaceAll("^-+|-+$", "");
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

    private boolean isPrivateAlbum(LoveAlbum album) {
        return album != null && album.getIsPrivate() != null && album.getIsPrivate() == 1;
    }
}
