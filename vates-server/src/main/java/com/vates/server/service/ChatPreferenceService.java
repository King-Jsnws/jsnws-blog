package com.vates.server.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.vates.server.common.ApiException;
import com.vates.server.dto.ChatExtraDtos;
import com.vates.server.entity.ChatUserPreference;
import com.vates.server.mapper.ChatUserPreferenceMapper;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Date;

/** 聊天室个人外观偏好（主题色、壁纸），按登录用户持久化，换设备也能恢复 */
@Service
public class ChatPreferenceService {

    private final ChatUserPreferenceMapper preferenceMapper;
    private final ObjectMapper objectMapper;

    public ChatPreferenceService(ChatUserPreferenceMapper preferenceMapper, ObjectMapper objectMapper) {
        this.preferenceMapper = preferenceMapper;
        this.objectMapper = objectMapper;
    }

    public ChatExtraDtos.PreferenceView get(String userId) {
        ChatUserPreference row = preferenceMapper.selectById(userId);
        ChatExtraDtos.PreferenceView view = new ChatExtraDtos.PreferenceView();
        if (row == null || row.getPreferences() == null || row.getPreferences().isBlank()) {
            return view;
        }
        try {
            JsonNode node = objectMapper.readTree(row.getPreferences());
            view.accent = node.path("accent").asText("");
            view.wallpaper = node.path("wallpaper").asText("");
            view.wallpaperImage = node.path("wallpaperImage").asText("");
        } catch (Exception ignored) {
            // 偏好 JSON 损坏时返回默认值
        }
        view.updatedAt = row.getUpdateTime() == null ? null
                : Instant.ofEpochMilli(row.getUpdateTime().getTime()).toString();
        return view;
    }

    public ChatExtraDtos.PreferenceView save(String userId, ChatExtraDtos.PreferenceView input) {
        if (input == null) {
            throw new ApiException("偏好内容不能为空");
        }
        ObjectNode node = objectMapper.createObjectNode();
        node.put("accent", trim(input.accent, 40));
        node.put("wallpaper", trim(input.wallpaper, 40));
        node.put("wallpaperImage", trim(input.wallpaperImage, 500));

        ChatUserPreference row = preferenceMapper.selectById(userId);
        if (row == null) {
            row = new ChatUserPreference();
            row.setUserId(userId);
            row.setPreferences(node.toString());
            row.setUpdateTime(new Date());
            preferenceMapper.insert(row);
        } else {
            row.setPreferences(node.toString());
            row.setUpdateTime(new Date());
            preferenceMapper.updateById(row);
        }
        return get(userId);
    }

    private String trim(String value, int max) {
        if (value == null) {
            return "";
        }
        String result = value.trim();
        return result.length() > max ? result.substring(0, max) : result;
    }
}
