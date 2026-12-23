package com.vates.server.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.vates.server.common.ApiException;
import com.vates.server.dto.WebInfoRequests;
import com.vates.server.entity.ResourcePath;
import com.vates.server.mapper.ResourcePathMapper;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 资源路径域：收藏夹、照片墙/音乐分页与后台维护。
 */
@Service
public class ResourcePathService {

    private final ResourcePathMapper resourcePathMapper;
    private final LoveAlbumService loveAlbumService;

    public ResourcePathService(ResourcePathMapper resourcePathMapper, LoveAlbumService loveAlbumService) {
        this.resourcePathMapper = resourcePathMapper;
        this.loveAlbumService = loveAlbumService;
    }

    /** 收藏夹：{分类: [条目]} */
    public Map<String, List<Map<String, Object>>> listCollect() {
        List<ResourcePath> list = resourcePathMapper.selectList(new QueryWrapper<ResourcePath>()
                .eq("type", "favorites").eq("status", true).orderByDesc("create_time"));
        Map<String, List<Map<String, Object>>> data = new LinkedHashMap<>();
        for (ResourcePath rp : list) {
            String key = rp.getClassify() == null || rp.getClassify().isEmpty() ? "默认" : rp.getClassify();
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", rp.getId());
            item.put("url", rp.getUrl());
            item.put("cover", rp.getCover());
            item.put("title", rp.getTitle());
            item.put("introduction", rp.getIntroduction());
            data.computeIfAbsent(key, k -> new ArrayList<>()).add(item);
        }
        return data;
    }

    /** 资源路径分页；onlyEnabled=true 时强制只返回启用资源并校验私密相册 token */
    public Page<ResourcePath> page(WebInfoRequests.ResourcePathQuery params, boolean onlyEnabled) {
        long current = params.getCurrent() == null ? 1 : params.getCurrent();
        long size = params.getSize() == null ? 10 : params.getSize();
        Page<ResourcePath> page = new Page<>(current, size);
        QueryWrapper<ResourcePath> wrapper = new QueryWrapper<>();
        String resourceType = params.getResourceType();
        if (resourceType != null && !resourceType.isEmpty()) {
            wrapper.eq("type", resourceType);
        }
        String classify = params.getClassify();
        if (classify != null && !classify.isEmpty()) {
            wrapper.eq("classify", classify);
        }
        if (onlyEnabled && "lovePhoto".equals(resourceType)) {
            // 私密相册：指定相册时必须携带有效 token；未指定相册时整体排除私密相册
            if (classify != null && !classify.isEmpty()) {
                loveAlbumService.checkAlbumToken(classify, params.getAlbumToken());
            } else {
                List<String> privateClassifies = loveAlbumService.privateClassifies();
                if (!privateClassifies.isEmpty()) {
                    wrapper.and(w -> w.isNull("classify").or().notIn("classify", privateClassifies));
                }
            }
        }
        if (onlyEnabled) {
            // 前台强制只看启用资源，忽略客户端传入的 status
            wrapper.eq("status", true);
        } else if (params.getStatus() != null) {
            wrapper.eq("status", params.getStatus());
        }
        wrapper.orderByDesc("create_time");
        return resourcePathMapper.selectPage(page, wrapper);
    }

    /** 音乐分类页（type=funny 的资源路径） */
    public Page<ResourcePath> listFunny(WebInfoRequests.ResourcePathQuery params) {
        params.setResourceType("funny");
        return page(params, true);
    }

    public void save(ResourcePath resourcePath) {
        resourcePath.setId(null);
        if (resourcePath.getStatus() == null) {
            resourcePath.setStatus(true);
        }
        resourcePath.setCreateTime(new Date());
        resourcePathMapper.insert(resourcePath);
    }

    public void update(ResourcePath resourcePath) {
        if (resourcePath.getId() == null || resourcePathMapper.selectById(resourcePath.getId()) == null) {
            throw new ApiException("资源不存在！");
        }
        resourcePathMapper.updateById(resourcePath);
    }

    public void delete(Long id) {
        resourcePathMapper.deleteById(id);
    }
}
