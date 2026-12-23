package com.vates.server.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.vates.server.common.ApiException;
import com.vates.server.entity.Friend;
import com.vates.server.job.FriendMonitorJob;
import com.vates.server.mapper.FriendMapper;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.List;
import java.util.Map;

/**
 * 友链域：申请、审核、前台展示、点击统计与存活/RSS 探测。
 */
@Service
public class FriendLinkService {

    private final FriendMapper friendMapper;
    private final FriendMonitorJob friendMonitorJob;

    public FriendLinkService(FriendMapper friendMapper, FriendMonitorJob friendMonitorJob) {
        this.friendMapper = friendMapper;
        this.friendMonitorJob = friendMonitorJob;
    }

    /** 友链申请（需登录，默认进入待审核） */
    public void save(Friend friend) {
        friend.setId(null);
        if (friend.getStatus() == null) {
            friend.setStatus(0);
        }
        friend.setTier(0);
        // 推荐、点击数、可用状态由管理员/探测任务维护，申请入库一律取默认值
        friend.setRecommended(0);
        friend.setClickCount(0);
        friend.setHealthStatus(0);
        friend.setCreateTime(new Date());
        friendMapper.insert(friend);
    }

    /** 前台友链列表：仅展示已通过的友链，高档次在前 */
    public List<Friend> listApproved() {
        return friendMapper.selectList(new QueryWrapper<Friend>()
                .eq("status", 1).orderByDesc("tier").orderByAsc("id"));
    }

    /** 后台友链列表：可按审核状态筛选，待审核优先 */
    public List<Friend> listAdmin(Integer status) {
        QueryWrapper<Friend> wrapper = new QueryWrapper<>();
        if (status != null) {
            wrapper.eq("status", status);
        }
        wrapper.orderByAsc("status").orderByDesc("create_time");
        return friendMapper.selectList(wrapper);
    }

    /** 友链审核：0 待审核、1 通过、2 拒绝 */
    public void audit(Long id, Integer status) {
        if (status == null || status < 0 || status > 2) {
            throw new ApiException("审核状态不合法！");
        }
        Friend friend = friendMapper.selectById(id);
        if (friend == null) {
            throw new ApiException("友链不存在！");
        }
        friend.setStatus(status);
        friendMapper.updateById(friend);
    }

    public void update(Friend friend) {
        if (friend.getId() == null || friendMapper.selectById(friend.getId()) == null) {
            throw new ApiException("友链不存在！");
        }
        if (friend.getTitle() == null || friend.getTitle().trim().isEmpty()) {
            throw new ApiException("友链名称不能为空！");
        }
        if (friend.getUrl() == null || friend.getUrl().trim().isEmpty()) {
            throw new ApiException("友链地址不能为空！");
        }
        if (friend.getTier() != null && (friend.getTier() < 0 || friend.getTier() > 3)) {
            throw new ApiException("友链档次不合法！");
        }
        if (friend.getTags() != null && friend.getTags().trim().length() > 200) {
            throw new ApiException("标签总长度不能超过 200 个字符！");
        }
        if (friend.getRecommendLabel() != null && friend.getRecommendLabel().trim().length() > 40) {
            throw new ApiException("推荐文案不能超过 40 个字符！");
        }
        if (friend.getHealthStatus() != null && (friend.getHealthStatus() < 0 || friend.getHealthStatus() > 2)) {
            throw new ApiException("可用状态不合法！");
        }
        if (friend.getRssUrl() != null && !friend.getRssUrl().trim().isEmpty()
                && !friend.getRssUrl().trim().matches("(?i)^https?://.+")) {
            throw new ApiException("RSS 地址必须以 http:// 或 https:// 开头！");
        }
        if (friend.getRecommended() != null && friend.getRecommended() != 0 && friend.getRecommended() != 1) {
            throw new ApiException("推荐标记不合法！");
        }
        friendMapper.updateById(friend);
    }

    /** 前台点击累计：只对已通过的友链 +1，不覆盖其他字段 */
    public Integer click(Long id) {
        Friend friend = friendMapper.selectById(id);
        if (friend == null || friend.getStatus() == null || friend.getStatus() != 1) {
            return 0;
        }
        friendMapper.update(null, new UpdateWrapper<Friend>()
                .eq("id", id).setSql("click_count = click_count + 1"));
        Friend latest = friendMapper.selectById(id);
        return latest == null || latest.getClickCount() == null ? 0 : latest.getClickCount();
    }

    /** 后台手动触发友链探测与 RSS 抓取，返回本轮统计 */
    public Map<String, Object> runProbe() {
        return friendMonitorJob.runNow();
    }

    /** 后台推荐/取消推荐：只改推荐标记与文案，不改变档次分组 */
    public void recommend(Long id, Integer recommended, String label) {
        if (friendMapper.selectById(id) == null) {
            throw new ApiException("友链不存在！");
        }
        int flag = (recommended == null || recommended == 0) ? 0 : 1;
        String labelText = label == null ? null : label.trim();
        if (labelText != null && labelText.length() > 40) {
            throw new ApiException("推荐文案不能超过 40 个字符！");
        }
        UpdateWrapper<Friend> wrapper = new UpdateWrapper<>();
        wrapper.eq("id", id).set("recommended", flag);
        if (flag == 0) {
            wrapper.set("recommend_label", null);
        } else if (labelText != null) {
            wrapper.set("recommend_label", labelText.isEmpty() ? null : labelText);
        }
        friendMapper.update(null, wrapper);
    }

    public void delete(Long id) {
        friendMapper.deleteById(id);
    }
}
