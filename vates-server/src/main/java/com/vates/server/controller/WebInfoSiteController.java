package com.vates.server.controller;

import com.vates.server.common.Result;
import com.vates.server.common.ServerStatusService;
import com.vates.server.common.UserRole;
import com.vates.server.dto.WebInfoRequests;
import com.vates.server.entity.WebInfo;
import com.vates.server.service.SiteInfoService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import java.util.Map;

/**
 * 站点信息域接口：站点配置、站长信息、访问埋点与统计、推送节奏。
 * URL 与改造前保持一致（/webInfo/**、/admin/webInfo/**）。
 */
@RestController
public class WebInfoSiteController extends BaseController {

    private final SiteInfoService siteInfoService;
    private final ServerStatusService serverStatusService;

    public WebInfoSiteController(SiteInfoService siteInfoService, ServerStatusService serverStatusService) {
        this.siteInfoService = siteInfoService;
        this.serverStatusService = serverStatusService;
    }

    /** 站点信息（访问统计由前台路由切换时调用 /webInfo/recordVisit 上报） */
    @GetMapping("/webInfo/getWebInfo")
    public Result<WebInfo> getWebInfo() {
        return Result.ok(siteInfoService.getWebInfo());
    }

    /** 访问埋点：前台每次路由切换上报当前路径与来源主机名 */
    @PostMapping("/webInfo/recordVisit")
    public Result<Void> recordVisit(@RequestBody(required = false) WebInfoRequests.RecordVisit params,
                                    HttpServletRequest request) {
        siteInfoService.recordVisit(request, params == null ? null : params.getPath(),
                params == null ? null : params.getReferrer(), currentUserId());
        return Result.ok();
    }

    /** 服务状态：返回服务器处理器 / 内存 / 存储 / 系统版本，数据来自 5 秒一次的缓存采样 */
    @GetMapping("/webInfo/serverStatus")
    public Result<Map<String, Object>> getServerStatus() {
        return Result.ok(serverStatusService.getSnapshot());
    }

    /** 随机头像：从后台「随机头像」配置中随机取一张，未配置时回落到本地匿名头像 */
    @GetMapping("/webInfo/getRandomAvatar")
    public Result<String> getRandomAvatar() {
        return Result.ok(siteInfoService.getRandomAvatar());
    }

    /** 站长信息：头像卡片上的站长名称取站长账号的昵称 */
    @GetMapping("/webInfo/getBossInfo")
    public Result<Map<String, Object>> getBossInfo() {
        return Result.ok(siteInfoService.getBossInfo());
    }

    /** 更新站点信息（部分字段更新） */
    @PostMapping("/webInfo/updateWebInfo")
    public Result<Void> updateWebInfo(@RequestBody WebInfo webInfo) {
        siteInfoService.updateWebInfo(webInfo, currentRole() == UserRole.AI_OWNER);
        return Result.ok();
    }

    /** 后台获取站点信息 */
    @GetMapping("/admin/webInfo/getAdminWebInfo")
    public Result<WebInfo> getAdminWebInfo() {
        return Result.ok(siteInfoService.getAdminWebInfo());
    }

    /** 访问统计明细（管理员及以上；IP 做脱敏处理） */
    @GetMapping("/webInfo/getHistoryInfo")
    public Result<Map<String, Object>> getHistoryInfo() {
        return Result.ok(siteInfoService.getHistoryInfo());
    }

    /** 前台页脚访问量摘要（公开，只返回聚合计数） */
    @GetMapping("/webInfo/getVisitSummary")
    public Result<Map<String, Object>> getVisitSummary() {
        return Result.ok(siteInfoService.getVisitSummary());
    }

    /** 站点统计：关于页「站点统计」的聚合数据（公开只读） */
    @GetMapping("/webInfo/getAnalytics")
    public Result<Map<String, Object>> getAnalytics(
            @RequestParam(value = "range", required = false, defaultValue = "30") Integer range) {
        return Result.ok(siteInfoService.getAnalytics(range));
    }

    /** 推送节奏：GitHub 公开仓库 master 分支的提交记录 */
    @GetMapping("/webInfo/getPushRhythm")
    public Result<Map<String, Object>> getPushRhythm() {
        return Result.ok(siteInfoService.getPushRhythm());
    }
}
