package com.vates.server.controller;

import com.vates.server.common.Result;
import com.vates.server.dto.ChatExtraDtos;
import com.vates.server.entity.ChatUser;
import com.vates.server.entity.SysUser;
import com.vates.server.mapper.SysUserMapper;
import com.vates.server.service.ChatMusicService;
import com.vates.server.service.ChatPlaylistService;
import com.vates.server.service.ChatPreferenceService;
import com.vates.server.service.ChatPushService;
import com.vates.server.service.ChatRoomInfoService;
import com.vates.server.service.ChatService;
import com.vates.server.service.ChatShareService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;

/**
 * 聊天室扩展接口：点歌台、房间统计、分享内容源、个人外观偏好、Web Push。
 * 与 ChatController 一致，统一 {code,message,data} 返回并由 AuthInterceptor 强制登录。
 */
@RestController
@RequestMapping("/chat")
public class ChatExtraController extends BaseController {

    private final ChatService chatService;
    private final ChatMusicService musicService;
    private final ChatRoomInfoService roomInfoService;
    private final ChatShareService shareService;
    private final ChatPreferenceService preferenceService;
    private final ChatPushService pushService;
    private final ChatPlaylistService playlistService;
    private final SysUserMapper userMapper;

    public ChatExtraController(ChatService chatService, ChatMusicService musicService,
                               ChatRoomInfoService roomInfoService, ChatShareService shareService,
                               ChatPreferenceService preferenceService, ChatPushService pushService,
                               ChatPlaylistService playlistService, SysUserMapper userMapper) {
        this.chatService = chatService;
        this.musicService = musicService;
        this.roomInfoService = roomInfoService;
        this.shareService = shareService;
        this.preferenceService = preferenceService;
        this.pushService = pushService;
        this.playlistService = playlistService;
        this.userMapper = userMapper;
    }

    private ChatUser me() {
        SysUser sysUser = currentUser(userMapper);
        return chatService.ensureUser(sysUser.getId());
    }

    /* ---------------- 点歌台 ---------------- */

    @GetMapping("/music")
    public Result<ChatExtraDtos.PlayerView> music(@RequestParam String roomId) {
        me();
        return Result.ok(musicService.view(roomId));
    }

    @PostMapping("/music/request")
    public Result<ChatExtraDtos.PlayerView> requestSong(@RequestBody ChatExtraDtos.RequestSongRequest request) {
        return Result.ok(musicService.request(me(), request));
    }

    @PostMapping("/music/control")
    public Result<ChatExtraDtos.PlayerView> control(@RequestBody ChatExtraDtos.PlayerControlRequest request) {
        return Result.ok(musicService.control(me(), request));
    }

    /* ---------------- 房间命名歌单 ---------------- */

    @GetMapping("/playlists")
    public Result<List<ChatExtraDtos.PlaylistView>> playlists(@RequestParam String roomId) {
        return Result.ok(playlistService.list(me(), roomId));
    }

    @PostMapping("/playlists")
    public Result<List<ChatExtraDtos.PlaylistView>> createPlaylist(@RequestBody ChatExtraDtos.PlaylistRequest request) {
        return Result.ok(playlistService.create(me(), request));
    }

    @PostMapping("/playlists/rename")
    public Result<List<ChatExtraDtos.PlaylistView>> renamePlaylist(@RequestBody ChatExtraDtos.PlaylistRequest request) {
        return Result.ok(playlistService.rename(me(), request));
    }

    @PostMapping("/playlists/delete")
    public Result<List<ChatExtraDtos.PlaylistView>> deletePlaylist(@RequestBody ChatExtraDtos.PlaylistRequest request) {
        return Result.ok(playlistService.delete(me(), request));
    }

    @PostMapping("/playlists/songs/add")
    public Result<List<ChatExtraDtos.PlaylistView>> addPlaylistSong(@RequestBody ChatExtraDtos.PlaylistRequest request) {
        return Result.ok(playlistService.addSong(me(), request));
    }

    @PostMapping("/playlists/songs/remove")
    public Result<List<ChatExtraDtos.PlaylistView>> removePlaylistSong(@RequestBody ChatExtraDtos.PlaylistRequest request) {
        return Result.ok(playlistService.removeSong(me(), request));
    }

    /* ---------------- 房间信息与统计 ---------------- */

    @GetMapping("/rooms/{roomId}/info")
    public Result<ChatExtraDtos.RoomInfo> roomInfo(@PathVariable String roomId) {
        me();
        return Result.ok(roomInfoService.info(roomId));
    }

    /* ---------------- 分享卡片内容源 ---------------- */

    @GetMapping("/share/feed")
    public Result<ChatExtraDtos.ShareFeed> shareFeed(@RequestParam(defaultValue = "article") String type,
                                                     @RequestParam(required = false) String keyword) {
        me();
        return Result.ok(shareService.feed(type, keyword));
    }

    /* ---------------- 个人外观偏好 ---------------- */

    @GetMapping("/preferences")
    public Result<ChatExtraDtos.PreferenceView> preferences() {
        return Result.ok(preferenceService.get(me().getId()));
    }

    @PutMapping("/preferences")
    public Result<ChatExtraDtos.PreferenceView> savePreferences(@RequestBody ChatExtraDtos.PreferenceView input) {
        return Result.ok(preferenceService.save(me().getId(), input));
    }

    /* ---------------- Web Push ---------------- */

    @GetMapping("/push/keys")
    public Result<ChatExtraDtos.PushKeys> pushKeys() {
        me();
        return Result.ok(pushService.keys());
    }

    @GetMapping("/push/status")
    public Result<ChatExtraDtos.PushStatus> pushStatus() {
        return Result.ok(pushService.status(me().getId()));
    }

    @PostMapping("/push/subscribe")
    public Result<ChatExtraDtos.PushStatus> subscribe(@RequestBody ChatExtraDtos.PushSubscribeRequest request,
                                                      HttpServletRequest servletRequest) {
        return Result.ok(pushService.subscribe(me().getId(), request,
                servletRequest.getHeader("User-Agent")));
    }

    @PostMapping("/push/unsubscribe")
    public Result<ChatExtraDtos.PushStatus> unsubscribe(@RequestBody Map<String, String> body) {
        return Result.ok(pushService.unsubscribe(me().getId(), body == null ? null : body.get("endpoint")));
    }

    @PostMapping("/push/test")
    public Result<ChatExtraDtos.PushTestResult> pushTest() {
        return Result.ok(pushService.test(me().getId()));
    }

    @GetMapping("/push/crypto-check")
    public Result<ChatExtraDtos.PushCryptoCheck> cryptoCheck() {
        me();
        return Result.ok(pushService.cryptoCheck());
    }
}
