package com.vates.server.controller;

import com.vates.server.common.Result;
import com.vates.server.dto.WebInfoRequests;
import com.vates.server.entity.LoveAlbum;
import com.vates.server.service.LoveAlbumService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 爱情相册域接口：相册分组、别名详情、元信息与私密访问。
 */
@RestController
public class LoveAlbumController {

    private final LoveAlbumService loveAlbumService;

    public LoveAlbumController(LoveAlbumService loveAlbumService) {
        this.loveAlbumService = loveAlbumService;
    }

    /** 相册分组（照片墙封面） */
    @GetMapping("/webInfo/listAdminLovePhoto")
    public Result<List<Map<String, Object>>> listAdminLovePhoto() {
        return Result.ok(loveAlbumService.listAlbums());
    }

    /** 按别名查询相册（前台详情直达） */
    @GetMapping("/webInfo/getLoveAlbumBySlug")
    public Result<Map<String, Object>> getLoveAlbumBySlug(@RequestParam("slug") String slug) {
        return Result.ok(loveAlbumService.getBySlug(slug));
    }

    /** 后台读取相册简介与私密设置（含密码，仅管理员） */
    @GetMapping("/webInfo/listLoveAlbumMeta")
    public Result<List<LoveAlbum>> listLoveAlbumMeta() {
        return Result.ok(loveAlbumService.listMeta());
    }

    /** 保存相册简介、别名与私密设置（管理员） */
    @PostMapping("/webInfo/saveLoveAlbum")
    public Result<Void> saveLoveAlbum(@RequestBody LoveAlbum loveAlbum) {
        loveAlbumService.save(loveAlbum);
        return Result.ok();
    }

    /** 打开相册：公开直接返回空 token，私密校验密码后返回 token */
    @PostMapping("/webInfo/openLoveAlbum")
    public Result<Map<String, Object>> openLoveAlbum(@RequestBody WebInfoRequests.OpenAlbum params) {
        return Result.ok(loveAlbumService.open(params.getClassify(), params.getPassword()));
    }
}
