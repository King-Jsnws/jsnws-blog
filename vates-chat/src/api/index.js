/**
 * 聊天室数据适配层入口：对接 vates-server 的 /chat REST 与 /ws/chat。
 *
 * REST 契约（均返回 Promise，失败抛出 Error；code=300 表示登录失效）：
 *   getSelf() -> User
 *   listRooms() -> RoomSummary[]
 *   listMembers(roomId) -> Member[]
 *   getMessages({ roomId, before, limit }) -> { items, hasMore, nextCursor }
 *   getThread({ roomId, rootId }) -> { root, replies }
 *   listPins(roomId) -> Message[]
 *   search({ roomId, keyword }) -> { items, total }
 *   sendMessage({ roomId, type, content, code, attachment, replyToId, threadRootId, mentions, poll }) -> Message
 *   revokeMessage / toggleReaction / pinMessage / vote / markRead / uploadFile / memberCard
 *
 * WebSocket 事件：
 *   message.created / message.revoked / reaction.updated / poll.updated /
 *   message.pinned / mention.created / presence.updated / typing.updated / room.updated
 */
import { createHttpTransport } from './http'

export const chatMode = 'http'

export const chatApi = createHttpTransport()
