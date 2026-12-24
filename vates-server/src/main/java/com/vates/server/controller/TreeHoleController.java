package com.vates.server.controller;

import com.vates.server.common.ClientIpUtil;
import com.vates.server.common.Result;
import com.vates.server.dto.PageRequests;
import com.vates.server.dto.WebInfoRequests;
import com.vates.server.entity.TreeHole;
import com.vates.server.service.TreeHoleService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;

/**
 * 树洞（留言墙）域接口：公开列表、匿名发言与后台删除。
 */
@RestController
public class TreeHoleController extends BaseController {

    private final TreeHoleService treeHoleService;

    public TreeHoleController(TreeHoleService treeHoleService) {
        this.treeHoleService = treeHoleService;
    }

    /**
     * 树洞列表：前台不返回邮箱。
     * 不带 pageNum/pageSize 时返回完整数组（兼容旧调用）；
     * 带任一参数时返回分页结构 {records,total,current,size,pages}。
     */
    @GetMapping("/webInfo/listTreeHole")
    public Result<Object> listTreeHole(@RequestParam(value = "pageNum", required = false) Integer pageNum,
                                      @RequestParam(value = "pageSize", required = false) Integer pageSize) {
        if (pageNum == null && pageSize == null) {
            return Result.ok(treeHoleService.list());
        }
        return Result.ok(treeHoleService.page(PageRequests.normalizePageNum(pageNum),
                PageRequests.normalizePageSize(pageSize)));
    }

    /** 保存树洞（游客可用；头像只由服务端决定） */
    @PostMapping("/webInfo/saveTreeHole")
    public Result<TreeHole> saveTreeHole(@RequestBody WebInfoRequests.SaveTreeHole params, HttpServletRequest request) {
        return Result.ok(treeHoleService.save(params, ClientIpUtil.resolve(request), currentUserId()));
    }

    /** 删除树洞（管理员） */
    @PostMapping("/webInfo/deleteTreeHole")
    public Result<Void> deleteTreeHole(@RequestParam("id") Long id) {
        treeHoleService.delete(id);
        return Result.ok();
    }
}
