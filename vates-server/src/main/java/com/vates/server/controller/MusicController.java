package com.vates.server.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.vates.server.common.ApiException;
import com.vates.server.common.Result;
import com.vates.server.entity.Music;
import com.vates.server.entity.MusicPlaylist;
import com.vates.server.mapper.MusicMapper;
import com.vates.server.mapper.MusicPlaylistMapper;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 音乐模块：前台侧栏播放器、歌单与后台音乐/歌单管理共用
 */
@RestController
public class MusicController {

    private final MusicMapper musicMapper;
    private final MusicPlaylistMapper playlistMapper;

    public MusicController(MusicMapper musicMapper, MusicPlaylistMapper playlistMapper) {
        this.musicMapper = musicMapper;
        this.playlistMapper = playlistMapper;
    }

    /** 音乐列表（按排序值升序）；传 playlistId 时只返回该歌单下的歌曲 */
    @GetMapping("/webInfo/listMusic")
    public Result<List<Music>> listMusic(@RequestParam(value = "playlistId", required = false) Integer playlistId) {
        QueryWrapper<Music> wrapper = new QueryWrapper<>();
        if (playlistId != null) {
            wrapper.eq("playlist_id", playlistId);
        }
        wrapper.orderByAsc("sort").orderByAsc("id");
        return Result.ok(musicMapper.selectList(wrapper));
    }

    /** 公开歌单列表（带歌曲数量，按排序值升序） */
    @GetMapping("/webInfo/listPlaylists")
    public Result<List<PlaylistView>> listPlaylists() {
        Map<Integer, Long> counts = new HashMap<>();
        for (Map<String, Object> row : musicMapper.selectMaps(new QueryWrapper<Music>()
                .select("playlist_id", "COUNT(*) AS cnt")
                .isNotNull("playlist_id")
                .groupBy("playlist_id"))) {
            Object pid = row.get("playlist_id");
            Object cnt = row.get("cnt");
            if (pid instanceof Number && cnt instanceof Number) {
                counts.put(((Number) pid).intValue(), ((Number) cnt).longValue());
            }
        }
        List<PlaylistView> views = new ArrayList<>();
        for (MusicPlaylist playlist : playlistMapper.selectList(
                new QueryWrapper<MusicPlaylist>().orderByAsc("sort").orderByAsc("id"))) {
            views.add(new PlaylistView(playlist.getId(), playlist.getName(), playlist.getSort(),
                    counts.getOrDefault(playlist.getId().intValue(), 0L)));
        }
        return Result.ok(views);
    }

    /** 后台音乐分页（管理员），keyword 匹配歌曲名称、歌手、专辑 */
    @GetMapping("/webInfo/admin/listMusic")
    public Result<Page<Music>> adminListMusic(@RequestParam(value = "keyword", required = false) String keyword,
                                              @RequestParam(value = "pageNum", defaultValue = "1") long pageNum,
                                              @RequestParam(value = "pageSize", defaultValue = "10") long pageSize) {
        QueryWrapper<Music> wrapper = new QueryWrapper<>();
        if (keyword != null && !keyword.trim().isEmpty()) {
            String kw = keyword.trim();
            wrapper.and(w -> w.like("name", kw).or().like("artist", kw).or().like("album", kw));
        }
        wrapper.orderByAsc("sort").orderByAsc("id");
        Page<Music> page = new Page<>(pageNum < 1 ? 1 : pageNum, pageSize < 1 ? 10 : pageSize);
        return Result.ok(musicMapper.selectPage(page, wrapper));
    }

    /** 新增歌曲（管理员） */
    @PostMapping("/webInfo/saveMusic")
    public Result<Void> saveMusic(@RequestBody Music music) {
        normalize(music);
        music.setId(null);
        music.setCreateTime(new Date());
        musicMapper.insert(music);
        return Result.ok();
    }

    /** 更新歌曲（管理员） */
    @PostMapping("/webInfo/updateMusic")
    public Result<Void> updateMusic(@RequestBody Music music) {
        if (music.getId() == null || musicMapper.selectById(music.getId()) == null) {
            throw new ApiException("歌曲不存在！");
        }
        normalize(music);
        musicMapper.updateById(music);
        return Result.ok();
    }

    /** 删除歌曲（管理员） */
    @PostMapping("/webInfo/deleteMusic")
    public Result<Void> deleteMusic(@RequestParam("id") Long id) {
        musicMapper.deleteById(id);
        return Result.ok();
    }

    /** 歌曲批量排序（管理员） */
    @PostMapping("/webInfo/sortMusic")
    public Result<Void> sortMusic(@RequestBody List<SortItem> items) {
        validateSortItems(items);
        for (SortItem item : items) {
            Music music = new Music();
            music.setId(item.getId());
            music.setSort(item.getSort());
            musicMapper.updateById(music);
        }
        return Result.ok();
    }

    /** 新增歌单（管理员） */
    @PostMapping("/webInfo/savePlaylist")
    public Result<Void> savePlaylist(@RequestBody MusicPlaylist playlist) {
        normalizePlaylist(playlist);
        playlist.setId(null);
        playlist.setCreateTime(new Date());
        playlistMapper.insert(playlist);
        return Result.ok();
    }

    /** 更新歌单（管理员） */
    @PostMapping("/webInfo/updatePlaylist")
    public Result<Void> updatePlaylist(@RequestBody MusicPlaylist playlist) {
        if (playlist.getId() == null || playlistMapper.selectById(playlist.getId()) == null) {
            throw new ApiException("歌单不存在！");
        }
        normalizePlaylist(playlist);
        playlistMapper.updateById(playlist);
        return Result.ok();
    }

    /** 删除歌单（管理员）：歌单内歌曲仅解除归属，不删除歌曲 */
    @GetMapping("/webInfo/deletePlaylist")
    public Result<Void> deletePlaylist(@RequestParam("id") Long id) {
        musicMapper.update(null, new UpdateWrapper<Music>()
                .eq("playlist_id", id).set("playlist_id", null));
        playlistMapper.deleteById(id);
        return Result.ok();
    }

    /** 歌单批量排序（管理员） */
    @PostMapping("/webInfo/sortPlaylist")
    public Result<Void> sortPlaylist(@RequestBody List<SortItem> items) {
        validateSortItems(items);
        for (SortItem item : items) {
            MusicPlaylist playlist = new MusicPlaylist();
            playlist.setId(item.getId());
            playlist.setSort(item.getSort());
            playlistMapper.updateById(playlist);
        }
        return Result.ok();
    }

    private void normalize(Music music) {
        if (music.getName() == null || music.getName().trim().isEmpty()) {
            throw new ApiException("歌曲名称不能为空！");
        }
        music.setName(music.getName().trim());
        if (music.getUrl() == null || music.getUrl().trim().isEmpty()) {
            throw new ApiException("播放地址不能为空！");
        }
        music.setUrl(music.getUrl().trim());
        if (music.getSort() == null) {
            music.setSort(0);
        }
    }

    private void normalizePlaylist(MusicPlaylist playlist) {
        if (playlist.getName() == null || playlist.getName().trim().isEmpty()) {
            throw new ApiException("歌单名称不能为空！");
        }
        playlist.setName(playlist.getName().trim());
        if (playlist.getSort() == null) {
            playlist.setSort(0);
        }
    }

    private void validateSortItems(List<SortItem> items) {
        if (items == null || items.isEmpty()) {
            throw new ApiException("排序数据不能为空！");
        }
        for (SortItem item : items) {
            if (item == null || item.getId() == null || item.getSort() == null) {
                throw new ApiException("排序参数不完整！");
            }
        }
    }

    /** 公开歌单视图：id / name / sort / count */
    public static class PlaylistView {
        private Long id;
        private String name;
        private Integer sort;
        private Long count;

        public PlaylistView(Long id, String name, Integer sort, Long count) {
            this.id = id;
            this.name = name;
            this.sort = sort;
            this.count = count;
        }

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public Integer getSort() { return sort; }
        public void setSort(Integer sort) { this.sort = sort; }
        public Long getCount() { return count; }
        public void setCount(Long count) { this.count = count; }
    }

    /** 批量排序入参：[{id, sort}] */
    public static class SortItem {
        private Long id;
        private Integer sort;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public Integer getSort() { return sort; }
        public void setSort(Integer sort) { this.sort = sort; }
    }
}
