package com.vates.server.controller;

import com.vates.server.common.Result;
import com.vates.server.dto.ChatDtos;
import com.vates.server.entity.ChatUser;
import com.vates.server.entity.SysUser;
import com.vates.server.mapper.SysUserMapper;
import com.vates.server.service.ChatService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * 聊天室 REST：统一 {code,message,data} 返回；/chat/** 未在白名单内，由 AuthInterceptor 强制登录。
 */
@RestController
@RequestMapping("/chat")
public class ChatController extends BaseController {

    private final ChatService chatService;
    private final SysUserMapper userMapper;

    public ChatController(ChatService chatService, SysUserMapper userMapper) {
        this.chatService = chatService;
        this.userMapper = userMapper;
    }

    private ChatUser me() {
        SysUser sysUser = currentUser(userMapper);
        return chatService.ensureUser(sysUser.getId());
    }

    @GetMapping("/me")
    public Result<ChatDtos.UserView> meInfo() {
        ChatUser user = me();
        ChatDtos.UserView view = new ChatDtos.UserView();
        view.id = user.getId();
        view.name = user.getName();
        view.avatar = user.getAvatar();
        view.role = user.getRole();
        view.title = user.getTitle();
        view.online = true;
        return Result.ok(view);
    }

    @GetMapping("/rooms")
    public Result<List<ChatDtos.RoomSummary>> rooms() {
        return Result.ok(chatService.rooms(me()));
    }

    @GetMapping("/members")
    public Result<List<ChatDtos.MemberView>> members(@RequestParam String roomId) {
        return Result.ok(chatService.members(roomId, me()));
    }

    @GetMapping("/members/{userId}/card")
    public Result<ChatDtos.MemberCard> memberCard(@PathVariable String userId,
                                                  @RequestParam(required = false) String roomId) {
        ChatUser viewer = me();
        return Result.ok(chatService.memberCard(userId, viewer));
    }

    @GetMapping("/messages")
    public Result<ChatDtos.MessagePage> messages(@RequestParam String roomId,
                                                 @RequestParam(required = false) String before,
                                                 @RequestParam(defaultValue = "20") int limit) {
        return Result.ok(chatService.messages(roomId, before, limit, me()));
    }

    @GetMapping("/messages/thread")
    public Result<ChatDtos.ThreadView> thread(@RequestParam String roomId, @RequestParam String rootId) {
        return Result.ok(chatService.thread(roomId, rootId, me()));
    }

    @GetMapping("/messages/pins")
    public Result<List<ChatDtos.MessageView>> pins(@RequestParam String roomId) {
        return Result.ok(chatService.pins(roomId, me()));
    }

    @GetMapping("/search")
    public Result<ChatDtos.SearchResult> search(@RequestParam(required = false) String roomId,
                                                @RequestParam String keyword) {
        return Result.ok(chatService.search(roomId, keyword, me()));
    }

    @PostMapping("/messages")
    public Result<ChatDtos.MessageView> send(@RequestBody ChatDtos.SendRequest request) {
        return Result.ok(chatService.send(me(), request));
    }

    @PostMapping("/messages/revoke")
    public Result<Boolean> revoke(@RequestBody ChatDtos.RevokeRequest request) {
        return Result.ok(chatService.revoke(me(), request.roomId, request.messageId));
    }

    @PostMapping("/messages/reaction")
    public Result<List<ChatDtos.Reaction>> reaction(@RequestBody ChatDtos.ReactionRequest request) {
        return Result.ok(chatService.react(me(), request.roomId, request.messageId, request.emoji));
    }

    @PostMapping("/messages/pin")
    public Result<Boolean> pin(@RequestBody ChatDtos.PinRequest request) {
        return Result.ok(chatService.pin(me(), request.roomId, request.messageId, request.pinned));
    }

    @PostMapping("/messages/vote")
    public Result<ChatDtos.PollView> vote(@RequestBody ChatDtos.VoteRequest request) {
        return Result.ok(chatService.vote(me(), request.roomId, request.messageId, request.optionIndex));
    }

    @PostMapping("/rooms/read")
    public Result<Boolean> read(@RequestBody ChatDtos.ReadRequest request) {
        return Result.ok(chatService.markRead(me(), request.roomId));
    }

    @PostMapping("/upload")
    public Result<ChatDtos.Attachment> upload(@RequestParam("file") MultipartFile file) {
        me();
        return Result.ok(chatService.upload(file));
    }
}
