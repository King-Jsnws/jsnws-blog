package com.vates.server.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.vates.server.common.Result;
import com.vates.server.dto.WebInfoRequests;
import com.vates.server.entity.ResourcePath;
import com.vates.server.service.ResourcePathService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 资源路径域接口：收藏夹、照片墙/音乐分页与后台维护。
 */
@RestController
public class ResourcePathController {

    private final ResourcePathService resourcePathService;

    public ResourcePathController(ResourcePathService resourcePathService) {
        this.resourcePathService = resourcePathService;
    }

    /** 收藏夹：{分类: [条目]} */
    @GetMapping("/webInfo/listCollect")
    public Result<Map<String, List<Map<String, Object>>>> listCollect() {
        return Result.ok(resourcePathService.listCollect());
    }

    /** 资源路径分页（前台照片墙/音乐，只返回已启用资源） */
    @PostMapping("/webInfo/listResourcePath")
    public Result<Page<ResourcePath>> listResourcePath(@RequestBody WebInfoRequests.ResourcePathQuery params) {
        return Result.ok(resourcePathService.page(params, true));
    }

    /** 后台资源路径分页（管理员，可按 status 筛选） */
    @PostMapping("/webInfo/listAdminResourcePath")
    public Result<Page<ResourcePath>> listAdminResourcePath(@RequestBody WebInfoRequests.ResourcePathQuery params) {
        return Result.ok(resourcePathService.page(params, false));
    }

    /** 音乐分类页（type=funny 的资源路径） */
    @PostMapping("/webInfo/listFunny")
    public Result<Page<ResourcePath>> listFunny(@RequestBody WebInfoRequests.ResourcePathQuery params) {
        return Result.ok(resourcePathService.listFunny(params));
    }

    /** 新增资源路径（管理员） */
    @PostMapping("/webInfo/saveResourcePath")
    public Result<Void> saveResourcePath(@RequestBody ResourcePath resourcePath) {
        resourcePathService.save(resourcePath);
        return Result.ok();
    }

    /** 更新资源路径（管理员，也用于状态切换） */
    @PostMapping("/webInfo/updateResourcePath")
    public Result<Void> updateResourcePath(@RequestBody ResourcePath resourcePath) {
        resourcePathService.update(resourcePath);
        return Result.ok();
    }

    /** 删除资源路径（管理员） */
    @PostMapping("/webInfo/deleteResourcePath")
    public Result<Void> deleteResourcePath(@RequestParam("id") Long id) {
        resourcePathService.delete(id);
        return Result.ok();
    }
}
