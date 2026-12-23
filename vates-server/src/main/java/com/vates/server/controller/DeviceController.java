package com.vates.server.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.vates.server.common.ApiException;
import com.vates.server.common.Result;
import com.vates.server.entity.Device;
import com.vates.server.mapper.DeviceMapper;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Date;
import java.util.List;

/**
 * 我的设备：前台展示与后台设备管理共用，数据全部来自后台手工配置。
 */
@RestController
public class DeviceController {

    private final DeviceMapper deviceMapper;

    public DeviceController(DeviceMapper deviceMapper) {
        this.deviceMapper = deviceMapper;
    }

    /** 前台设备列表（公开，按排序值升序） */
    @GetMapping("/webInfo/listDevice")
    public Result<List<Device>> listDevice() {
        return Result.ok(deviceMapper.selectList(
                new QueryWrapper<Device>().orderByAsc("sort").orderByAsc("id")));
    }

    /** 后台设备列表（与前台同一份数据，管理员可见） */
    @GetMapping("/webInfo/listAdminDevice")
    public Result<List<Device>> listAdminDevice() {
        return listDevice();
    }

    /** 新增设备（管理员） */
    @PostMapping("/webInfo/saveDevice")
    public Result<Void> saveDevice(@RequestBody Device device) {
        normalize(device);
        device.setId(null);
        device.setCreateTime(new Date());
        deviceMapper.insert(device);
        return Result.ok();
    }

    /** 更新设备（管理员） */
    @PostMapping("/webInfo/updateDevice")
    public Result<Void> updateDevice(@RequestBody Device device) {
        if (device.getId() == null || deviceMapper.selectById(device.getId()) == null) {
            throw new ApiException("设备不存在！");
        }
        normalize(device);
        deviceMapper.updateById(device);
        return Result.ok();
    }

    /** 删除设备（管理员） */
    @PostMapping("/webInfo/deleteDevice")
    public Result<Void> deleteDevice(@RequestParam("id") Long id) {
        deviceMapper.deleteById(id);
        return Result.ok();
    }

    private void normalize(Device device) {
        if (device.getName() == null || device.getName().trim().isEmpty()) {
            throw new ApiException("设备名称不能为空！");
        }
        device.setName(device.getName().trim());
        if (device.getSubtitle() != null) device.setSubtitle(device.getSubtitle().trim());
        if (device.getSpecs() != null) device.setSpecs(device.getSpecs().trim());
        if (device.getDeviceSystem() != null) device.setDeviceSystem(device.getDeviceSystem().trim());
        if (device.getDescription() != null) device.setDescription(device.getDescription().trim());
        if (device.getImage() != null) device.setImage(device.getImage().trim());
        if (device.getCategory() == null || device.getCategory().trim().isEmpty()) {
            device.setCategory("主力设备");
        } else {
            device.setCategory(device.getCategory().trim());
        }
        if (device.getIcon() == null || device.getIcon().trim().isEmpty()) {
            device.setIcon("laptop");
        }
        if (device.getSort() == null) {
            device.setSort(0);
        }
    }
}
