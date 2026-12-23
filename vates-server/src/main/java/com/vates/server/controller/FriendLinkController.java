package com.vates.server.controller;

import com.vates.server.common.Result;
import com.vates.server.entity.Friend;
import com.vates.server.service.FriendLinkService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 友链域接口：申请、审核、前台展示、点击统计与存活/RSS 探测。
 */
@RestController
public class FriendLinkController {

    private final FriendLinkService friendLinkService;

    public FriendLinkController(FriendLinkService friendLinkService) {
        this.friendLinkService = friendLinkService;
    }

    /** 友链申请（需登录，默认进入待审核） */
    @PostMapping("/webInfo/saveFriend")
    public Result<Void> saveFriend(@RequestBody Friend friend) {
        friendLinkService.save(friend);
        return Result.ok();
    }

    /** 前台友链列表：仅展示已通过的友链，高档次在前 */
    @GetMapping("/webInfo/listFriend")
    public Result<List<Friend>> listFriend() {
        return Result.ok(friendLinkService.listApproved());
    }

    /** 后台友链列表：可按审核状态筛选，待审核优先 */
    @GetMapping("/webInfo/listAdminFriend")
    public Result<List<Friend>> listAdminFriend(@RequestParam(value = "status", required = false) Integer status) {
        return Result.ok(friendLinkService.listAdmin(status));
    }

    /** 友链审核：0 待审核、1 通过、2 拒绝 */
    @PostMapping("/webInfo/auditFriend")
    public Result<Void> auditFriend(@RequestParam("id") Long id,
                                    @RequestParam("status") Integer status) {
        friendLinkService.audit(id, status);
        return Result.ok();
    }

    /** 修改友链（管理员） */
    @PostMapping("/webInfo/updateFriend")
    public Result<Void> updateFriend(@RequestBody Friend friend) {
        friendLinkService.update(friend);
        return Result.ok();
    }

    /** 前台点击累计：只对已通过的友链 +1 */
    @PostMapping("/webInfo/friendClick")
    public Result<Integer> friendClick(@RequestParam("id") Long id) {
        return Result.ok(friendLinkService.click(id));
    }

    /** 后台手动触发友链探测与 RSS 抓取，返回本轮统计 */
    @PostMapping("/webInfo/runFriendProbe")
    public Result<Map<String, Object>> runFriendProbe() {
        return Result.ok(friendLinkService.runProbe());
    }

    /** 后台推荐/取消推荐：只改推荐标记与文案 */
    @PostMapping("/webInfo/recommendFriend")
    public Result<Void> recommendFriend(@RequestParam("id") Long id,
                                        @RequestParam(value = "recommended", required = false) Integer recommended,
                                        @RequestParam(value = "label", required = false) String label) {
        friendLinkService.recommend(id, recommended, label);
        return Result.ok();
    }

    /** 删除友链（管理员） */
    @PostMapping("/webInfo/deleteFriend")
    public Result<Void> deleteFriend(@RequestParam("id") Long id) {
        friendLinkService.delete(id);
        return Result.ok();
    }
}
