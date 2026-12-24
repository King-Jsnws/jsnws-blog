import { chatApi } from '@/api'
import { messagePreview } from '@/utils/message'
import { notify } from '@/utils/notify'
import { clearToken } from '@/utils/auth'
import { normalizePreference, applyAppearance } from '@/utils/appearance'
import {
  pushSupported,
  enablePush as enableBrowserPush,
  disablePush as disableBrowserPush,
  currentSubscription,
  notificationPermission
} from '@/utils/push'

const PAGE_SIZE = 24
let bound = false
const typingTimers = new Map()
const typingKey = (roomId, userId) => `${roomId}:${userId}`

const sortMessages = (list) =>
  [...list].sort((a, b) => new Date(a.createdAt) - new Date(b.createdAt))

function mergeMessages(current = [], incoming = []) {
  const map = new Map(current.map((message) => [message.id, message]))
  incoming.forEach((message) => map.set(message.id, { ...map.get(message.id), ...message }))
  return sortMessages([...map.values()])
}

export default {
  namespaced: true,

  state: () => ({
    ready: false,
    error: '',
    authRequired: false,
    connection: 'connecting',
    self: { id: '', name: '', avatar: '', role: 'member', title: '' },
    rooms: [],
    activeRoomId: null,
    messages: {},
    history: {},
    members: {},
    typing: {},
    replyTarget: null,
    pinned: {},
    thread: { open: false, roomId: null, root: null, replies: [], loading: false },
    search: { open: false, loading: false, keyword: '', roomId: null, items: [], total: 0 },
    memberCard: { open: false, loading: false, data: null },
    notifications: localStorage.getItem('chat-notify') === 'on',
    unreadMentions: 0,
    focusMessageId: '',
    player: {
      roomId: null,
      library: [],
      state: {
        song: null,
        playing: false,
        positionMs: 0,
        updatedAt: 0,
        serverTime: 0,
        mode: 'list'
      },
      queue: [],
      history: [],
      playlists: [],
      playlistId: null,
      loading: false,
      panelOpen: false,
      needsGesture: false
    },
    roomInfo: { open: false, loading: false, data: null },
    settingsOpen: false,
    sharePicker: {
      open: false,
      loading: false,
      type: 'article',
      keyword: '',
      items: [],
      total: 0,
      selected: null
    },
    preferences: { accent: 'teal', wallpaper: 'none', wallpaperImage: '' },
    push: {
      supported: false,
      permission: 'default',
      subscribed: false,
      devices: 0,
      scope: 'mentions',
      checking: false,
      message: ''
    }
  }),

  getters: {
    activeRoom: (state) => state.rooms.find((room) => room.id === state.activeRoomId) || null,
    activeMessages: (state) => state.messages[state.activeRoomId] || [],
    activeMembers: (state) => state.members[state.activeRoomId] || [],
    onlineMembers: (state, getters) => getters.activeMembers.filter((member) => member.online),
    activeTyping: (state) => {
      const map = state.typing[state.activeRoomId] || {}
      return Object.values(map).filter((item) => item.userId !== state.self.id)
    },
    historyMeta: (state) =>
      state.history[state.activeRoomId] || { hasMore: false, loading: false, nextCursor: null },
    unreadTotal: (state) => state.rooms.reduce((total, room) => total + (room.unread || 0), 0),
    activePinned: (state) => state.pinned[state.activeRoomId] || [],
    canPin: (state) => state.self.role === 'owner' || state.self.role === 'admin',
    playerState: (state) => state.player.state,
    currentSong: (state) => state.player.state.song,
    playerQueue: (state) => state.player.queue,
    playerHistory: (state) => state.player.history,
    playerLibrary: (state) => state.player.library,
    playerPlaylists: (state) => state.player.playlists,
    activePlaylist: (state) =>
      state.player.playlists.find((item) => item.id === state.player.playlistId) || null,
    isPlayerPlaying: (state) => Boolean(state.player.state.playing && state.player.state.song),
    roomInfo: (state) => state.roomInfo.data,
    shareItems: (state) => state.sharePicker.items
  },

  mutations: {
    SET_READY(state, value) {
      state.ready = value
    },
    SET_ERROR(state, message) {
      state.error = message || ''
    },
    SET_AUTH_REQUIRED(state, value) {
      state.authRequired = value
    },
    SET_CONNECTION(state, value) {
      state.connection = value
    },
    SET_SELF(state, self) {
      state.self = { ...state.self, ...self }
    },
    SET_ROOMS(state, rooms) {
      state.rooms = rooms
    },
    PATCH_ROOM(state, patch) {
      const index = state.rooms.findIndex((room) => room.id === patch.id)
      if (index >= 0) state.rooms.splice(index, 1, { ...state.rooms[index], ...patch })
    },
    INCREMENT_UNREAD(state, { roomId, lastMessage }) {
      const room = state.rooms.find((item) => item.id === roomId)
      if (!room) return
      room.unread = (room.unread || 0) + 1
      if (lastMessage) room.lastMessage = lastMessage
    },
    SET_ACTIVE_ROOM(state, roomId) {
      state.activeRoomId = roomId
    },
    SET_MESSAGES(state, { roomId, messages }) {
      state.messages[roomId] = mergeMessages(state.messages[roomId], messages)
    },
    PREPEND_MESSAGES(state, { roomId, messages }) {
      state.messages[roomId] = mergeMessages(state.messages[roomId], messages)
    },
    UPSERT_MESSAGE(state, { roomId, message, tempId }) {
      const list = state.messages[roomId] || (state.messages[roomId] = [])
      if (tempId) {
        const tempIndex = list.findIndex((item) => item.id === tempId)
        if (tempIndex >= 0) list.splice(tempIndex, 1)
      }
      const index = list.findIndex((item) => item.id === message.id)
      if (index >= 0) list.splice(index, 1, { ...list[index], ...message })
      else list.push({ ...message })
      state.messages[roomId] = sortMessages(list)
    },
    PATCH_MESSAGE(state, { roomId, messageId, patch }) {
      const list = state.messages[roomId] || []
      const index = list.findIndex((item) => item.id === messageId)
      if (index >= 0) list.splice(index, 1, { ...list[index], ...patch })
      if (state.thread.root?.id === messageId) {
        state.thread.root = { ...state.thread.root, ...patch }
      }
      const replies = state.thread.replies || []
      const replyIndex = replies.findIndex((item) => item.id === messageId)
      if (replyIndex >= 0) replies.splice(replyIndex, 1, { ...replies[replyIndex], ...patch })
    },
    REMOVE_MESSAGE(state, { roomId, messageId }) {
      const list = state.messages[roomId] || []
      const index = list.findIndex((item) => item.id === messageId)
      if (index >= 0) list.splice(index, 1)
    },
    SET_MEMBERS(state, { roomId, members }) {
      members.forEach((member) => {
        if (member.id === state.self.id) member.online = true
      })
      state.members[roomId] = members
    },
    PATCH_MEMBER(state, { userId, patch }) {
      Object.values(state.members).forEach((members) => {
        const index = members.findIndex((member) => member.id === userId)
        if (index >= 0) members.splice(index, 1, { ...members[index], ...patch })
      })
    },
    SET_HISTORY(state, { roomId, hasMore, nextCursor, loading }) {
      state.history[roomId] = { hasMore, nextCursor, loading }
    },
    SET_HISTORY_LOADING(state, { roomId, loading }) {
      const meta = state.history[roomId] || { hasMore: true, nextCursor: null }
      state.history[roomId] = { ...meta, loading }
    },
    SET_TYPING(state, { roomId, userId, name }) {
      if (!state.typing[roomId]) state.typing[roomId] = {}
      state.typing[roomId][userId] = { userId, name, at: Date.now() }
    },
    CLEAR_TYPING_USER(state, { roomId, userId }) {
      if (state.typing[roomId]) delete state.typing[roomId][userId]
    },
    CLEAR_TYPING_ROOM(state, roomId) {
      state.typing[roomId] = {}
    },
    SET_REPLY_TARGET(state, target) {
      state.replyTarget = target
    },
    SET_PINNED(state, { roomId, messages }) {
      state.pinned[roomId] = messages
    },
    SET_THREAD(state, payload) {
      state.thread = { ...state.thread, ...payload }
    },
    SET_THREAD_REPLIES(state, replies) {
      state.thread.replies = replies
    },
    ADD_THREAD_REPLY(state, message) {
      if (state.thread.root && message.threadRootId === state.thread.root.id) {
        state.thread.replies = mergeMessages(state.thread.replies, [message])
        state.thread.root = { ...state.thread.root, threadCount: state.thread.replies.length }
      }
    },
    SET_SEARCH(state, payload) {
      state.search = { ...state.search, ...payload }
    },
    SET_MEMBER_CARD(state, payload) {
      state.memberCard = { ...state.memberCard, ...payload }
    },
    SET_NOTIFICATIONS(state, value) {
      state.notifications = value
      localStorage.setItem('chat-notify', value ? 'on' : 'off')
    },
    SET_UNREAD_MENTIONS(state, value) {
      state.unreadMentions = value
    },
    SET_FOCUS_MESSAGE(state, value) {
      state.focusMessageId = value || ''
    },
    INCREMENT_MENTION(state) {
      state.unreadMentions += 1
    },
    SET_PLAYER(state, view) {
      if (!view) return
      state.player.roomId = view.roomId || state.player.roomId
      state.player.library = view.library || []
      state.player.state = {
        ...state.player.state,
        ...(view.state || {}),
        updatedAt: (view.state && view.state.updatedAt) || Date.now()
      }
      state.player.queue = view.queue || []
      state.player.history = view.history || []
      state.player.loading = false
    },
    SET_PLAYER_LOADING(state, value) {
      state.player.loading = value
    },
    SET_PLAYER_PANEL(state, value) {
      state.player.panelOpen = value
    },
    SET_PLAYER_NEEDS_GESTURE(state, value) {
      state.player.needsGesture = value
    },
    SET_PLAYLISTS(state, list) {
      state.player.playlists = list || []
      if (state.player.playlistId && !state.player.playlists.some((item) => item.id === state.player.playlistId)) {
        state.player.playlistId = state.player.playlists[0]?.id || null
      }
      if (!state.player.playlistId && state.player.playlists.length) {
        state.player.playlistId = state.player.playlists[0].id
      }
    },
    SET_ACTIVE_PLAYLIST(state, playlistId) {
      state.player.playlistId = playlistId
    },
    RESET_PLAYER(state) {
      state.player.library = []
      state.player.queue = []
      state.player.history = []
      state.player.playlists = []
      state.player.playlistId = null
      state.player.state = {
        song: null,
        playing: false,
        positionMs: 0,
        updatedAt: 0,
        serverTime: 0,
        mode: 'list'
      }
      state.player.needsGesture = false
    },
    SET_ROOM_INFO(state, payload) {
      state.roomInfo = { ...state.roomInfo, ...payload }
    },
    SET_SETTINGS_OPEN(state, value) {
      state.settingsOpen = value
    },
    SET_SHARE_PICKER(state, payload) {
      state.sharePicker = { ...state.sharePicker, ...payload }
    },
    SET_PREFERENCES(state, pref) {
      state.preferences = pref
    },
    SET_PUSH(state, payload) {
      state.push = { ...state.push, ...payload }
    }
  },

  actions: {
    bindRealtime({ state, commit, dispatch }) {
      if (bound) return
      bound = true
      const { realtime } = chatApi

      realtime.on('status', (payload) => {
        commit('SET_CONNECTION', payload.state)
        if (payload.state !== 'connected') return
        const roomId = state.activeRoomId
        if (roomId && state.members[roomId]) {
          chatApi.rest
            .listMembers(roomId)
            .then((members) => commit('SET_MEMBERS', { roomId, members }))
            .catch(() => {})
        }
      })

      realtime.on('message.created', ({ roomId, message }) => {
        commit('CLEAR_TYPING_USER', { roomId, userId: message.sender.id })
        const selfMessage = message.sender.id === state.self.id

        if (message.threadRootId) {
          commit('ADD_THREAD_REPLY', message)
          const list = state.messages[roomId] || []
          const rootIndex = list.findIndex((item) => item.id === message.threadRootId)
          if (rootIndex >= 0) {
            const root = list[rootIndex]
            list.splice(rootIndex, 1, { ...root, threadCount: (root.threadCount || 0) + 1 })
          }
        } else {
          commit('UPSERT_MESSAGE', { roomId, message })
        }

        if (!selfMessage) {
          if (message.mentions?.includes(state.self.id)) {
            commit('INCREMENT_MENTION')
            notify(`@你 · ${message.sender.name}`, {
              body: messagePreview(message),
              tag: `chat-mention-${message.id}`,
              force: true,
              onClick: () => {
                dispatch('openRoom', roomId)
              }
            })
          } else if (roomId !== state.activeRoomId || document.hidden) {
            notify(message.sender.name, {
              body: messagePreview(message),
              tag: `chat-${message.id}`,
              onClick: () => {
                dispatch('openRoom', roomId)
              }
            })
          }
        }

        if (roomId === state.activeRoomId) {
          const room = state.rooms.find((item) => item.id === roomId)
          if (room?.unread) commit('PATCH_ROOM', { id: roomId, unread: 0 })
          dispatch('markRead', roomId)
        } else if (!selfMessage) {
          commit('INCREMENT_UNREAD', {
            roomId,
            lastMessage: {
              id: message.id,
              senderName: message.sender.name,
              senderId: message.sender.id,
              preview: messagePreview(message),
              createdAt: message.createdAt
            }
          })
        }
      })

      realtime.on('message.revoked', ({ roomId, messageId }) => {
        commit('PATCH_MESSAGE', {
          roomId,
          messageId,
          patch: { revoked: true, content: '', code: null, attachment: null, reactions: [], poll: null }
        })
      })

      realtime.on('message.pinned', ({ roomId, messageId, pinned }) => {
        commit('PATCH_MESSAGE', { roomId, messageId, patch: { pinned } })
        dispatch('loadPins', roomId)
      })

      realtime.on('reaction.updated', ({ roomId, messageId, reactions }) => {
        commit('PATCH_MESSAGE', { roomId, messageId, patch: { reactions } })
      })

      realtime.on('poll.updated', ({ roomId, messageId, poll }) => {
        commit('PATCH_MESSAGE', { roomId, messageId, patch: { poll } })
      })

      realtime.on('presence.updated', ({ userId, online, lastSeen }) => {
        commit('PATCH_MEMBER', { userId, patch: { online, lastSeen } })
        // 新成员（刚注册/刚进入聊天室）不在当前成员快照里，重新拉一次列表
        const roomId = state.activeRoomId
        const known = (state.members[roomId] || []).some((member) => member.id === userId)
        if (online && roomId && !known) {
          chatApi.rest
            .listMembers(roomId)
            .then((members) => commit('SET_MEMBERS', { roomId, members }))
            .catch(() => {})
        }
      })

      realtime.on('typing.updated', ({ roomId, userId, name, typing }) => {
        const key = typingKey(roomId, userId)
        clearTimeout(typingTimers.get(key))
        if (typing) {
          commit('SET_TYPING', { roomId, userId, name })
          typingTimers.set(
            key,
            setTimeout(() => {
              commit('CLEAR_TYPING_USER', { roomId, userId })
              typingTimers.delete(key)
            }, 6000)
          )
        } else {
          commit('CLEAR_TYPING_USER', { roomId, userId })
          typingTimers.delete(key)
        }
      })

      realtime.on('room.updated', (room) => {
        if (room?.id) commit('PATCH_ROOM', room)
      })

      realtime.on('player.updated', (view) => {
        if (!view) return
        if (view.roomId && view.roomId !== state.activeRoomId) return
        commit('SET_PLAYER', view)
      })
    },

    async bootstrap({ state, commit, dispatch }) {
      if (state.ready) return
      dispatch('bindRealtime')
      try {
        const [self, rooms] = await Promise.all([chatApi.rest.getSelf(), chatApi.rest.listRooms()])
        commit('SET_SELF', self)
        commit('SET_ROOMS', rooms)
        dispatch('loadPreferences')
        dispatch('refreshPushStatus')
        // REST 校验通过后再建立实时通道，避免 token 失效时反复重连
        chatApi.realtime.connect().catch(() => {})
        const params = new URLSearchParams(location.search)
        const wantedRoom = params.get('room')
        const initialRoom = rooms.find((room) => room.id === wantedRoom)
          || rooms.find((room) => room.id === 'r_frontend')
          || rooms[0]
        if (initialRoom) await dispatch('openRoom', initialRoom.id)
        const wantedMessage = params.get('message')
        if (wantedMessage) commit('SET_FOCUS_MESSAGE', wantedMessage)
      } catch (error) {
        if (error.code === 300) {
          // token 过期或账号已被删除：清掉本地登录态并停止重连，展示登录页
          clearToken()
          chatApi.realtime.disconnect()
          commit('SET_AUTH_REQUIRED', true)
        } else {
          commit('SET_ERROR', error.message || '初始化失败')
        }
      } finally {
        commit('SET_READY', true)
      }
    },

    async openRoom({ state, commit, dispatch }, roomId) {
      const room = state.rooms.find((item) => item.id === roomId)
      if (!room) return

      commit('SET_ACTIVE_ROOM', roomId)
      commit('SET_REPLY_TARGET', null)
      commit('CLEAR_TYPING_ROOM', roomId)
      commit('SET_UNREAD_MENTIONS', 0)
      commit('SET_THREAD', { open: false, roomId, root: null, replies: [], loading: false })
      chatApi.realtime.joinRoom(roomId)
      dispatch('markRead', roomId)
      dispatch('loadPins', roomId)
      dispatch('loadPlayer', roomId)

      const pending = []

      if (!state.messages[roomId]) {
        commit('SET_HISTORY_LOADING', { roomId, loading: true })
        pending.push(
          chatApi.rest
            .getMessages({ roomId, limit: PAGE_SIZE })
            .then((result) => {
              commit('SET_MESSAGES', { roomId, messages: result.items })
              commit('SET_HISTORY', {
                roomId,
                hasMore: result.hasMore,
                nextCursor: result.nextCursor,
                loading: false
              })
            })
            .catch((error) => {
              commit('SET_HISTORY_LOADING', { roomId, loading: false })
              commit('SET_ERROR', error.message)
            })
        )
      }

      if (!state.members[roomId]) {
        pending.push(
          chatApi.rest.listMembers(roomId).then((members) => commit('SET_MEMBERS', { roomId, members }))
        )
      }

      await Promise.all(pending)
    },

    async loadMore({ state, commit }, roomId = state.activeRoomId) {
      const meta = state.history[roomId]
      if (!meta || meta.loading || !meta.hasMore) return
      commit('SET_HISTORY_LOADING', { roomId, loading: true })
      try {
        const result = await chatApi.rest.getMessages({
          roomId,
          before: meta.nextCursor,
          limit: PAGE_SIZE
        })
        commit('PREPEND_MESSAGES', { roomId, messages: result.items })
        commit('SET_HISTORY', {
          roomId,
          hasMore: result.hasMore,
          nextCursor: result.nextCursor,
          loading: false
        })
      } catch (error) {
        commit('SET_HISTORY_LOADING', { roomId, loading: false })
        commit('SET_ERROR', error.message)
      }
    },

    async sendMessage(
      { state, commit },
      { type = 'text', content = '', code = null, attachment = null, mentions = [], poll = null, share = null, threadRootId = null }
    ) {
      const roomId = state.activeRoomId
      if (!roomId) return null
      const reply = state.replyTarget
      const base = {
        roomId,
        type,
        content,
        code,
        attachment,
        mentions,
        poll,
        share,
        replyToId: reply?.id || null,
        threadRootId
      }

      // 线程里的回复不进入主列表，也不做乐观插入，避免与广播重复
      if (threadRootId) {
        const message = await chatApi.rest.sendMessage(base)
        commit('ADD_THREAD_REPLY', message)
        commit('SET_REPLY_TARGET', null)
        return message
      }

      const optimistic = {
        id: `tmp_${Date.now()}_${Math.random().toString(36).slice(2, 6)}`,
        roomId,
        type,
        content,
        code,
        attachment,
        poll,
        share,
        mentions,
        sender: { ...state.self },
        replyTo: reply
          ? { id: reply.id, senderName: reply.senderName, summary: reply.summary }
          : null,
        reactions: [],
        threadCount: 0,
        revoked: false,
        createdAt: new Date().toISOString(),
        status: 'sending'
      }

      commit('UPSERT_MESSAGE', { roomId, message: optimistic })
      commit('SET_REPLY_TARGET', null)
      commit('PATCH_ROOM', {
        id: roomId,
        lastMessage: {
          id: optimistic.id,
          senderName: state.self.name,
          senderId: state.self.id,
          preview: messagePreview(optimistic),
          createdAt: optimistic.createdAt
        }
      })

      try {
        const message = await chatApi.rest.sendMessage(base)
        commit('UPSERT_MESSAGE', {
          roomId,
          message: { ...message, status: 'sent' },
          tempId: optimistic.id
        })
        return message
      } catch (error) {
        commit('PATCH_MESSAGE', {
          roomId,
          messageId: optimistic.id,
          patch: { status: 'failed', failReason: error.message }
        })
        throw error
      }
    },

    async revokeMessage({ state, commit }, messageId) {
      const roomId = state.activeRoomId
      await chatApi.rest.revokeMessage({ roomId, messageId })
      commit('PATCH_MESSAGE', {
        roomId,
        messageId,
        patch: { revoked: true, content: '', code: null, attachment: null, reactions: [], poll: null }
      })
    },

    async toggleReaction({ state, commit }, { messageId, emoji }) {
      const roomId = state.activeRoomId
      const reactions = await chatApi.rest.toggleReaction({ roomId, messageId, emoji })
      commit('PATCH_MESSAGE', { roomId, messageId, patch: { reactions } })
    },

    async togglePin({ state, commit, dispatch }, { message, pinned }) {
      const roomId = state.activeRoomId
      await chatApi.rest.pinMessage({ roomId, messageId: message.id, pinned })
      commit('PATCH_MESSAGE', { roomId, messageId: message.id, patch: { pinned } })
      await dispatch('loadPins', roomId)
    },

    async loadPins({ state, commit }, roomId = state.activeRoomId) {
      if (!roomId) return
      try {
        const messages = await chatApi.rest.listPins(roomId)
        commit('SET_PINNED', { roomId, messages })
      } catch (error) {
        // 置顶列表失败不影响主流程
      }
    },

    async openThread({ state, commit }, rootId) {
      const roomId = state.activeRoomId
      if (!roomId) return
      commit('SET_THREAD', { open: true, roomId, root: null, replies: [], loading: true })
      try {
        const view = await chatApi.rest.getThread({ roomId, rootId })
        commit('SET_THREAD', { root: view.root, replies: view.replies, loading: false })
      } catch (error) {
        commit('SET_THREAD', { loading: false, replies: [] })
        commit('SET_ERROR', error.message)
      }
    },

    closeThread({ commit }) {
      commit('SET_THREAD', { open: false, root: null, replies: [], loading: false })
      commit('SET_REPLY_TARGET', null)
    },

    async votePoll({ state, commit }, { messageId, optionIndex }) {
      const roomId = state.activeRoomId
      const poll = await chatApi.rest.vote({ roomId, messageId, optionIndex })
      commit('PATCH_MESSAGE', { roomId, messageId, patch: { poll } })
      return poll
    },

    async search({ state, commit }, keyword) {
      commit('SET_SEARCH', { open: true, loading: true, keyword })
      try {
        const result = await chatApi.rest.search({ keyword })
        commit('SET_SEARCH', { loading: false, items: result.items, total: result.total })
      } catch (error) {
        commit('SET_SEARCH', { loading: false, items: [], total: 0 })
        commit('SET_ERROR', error.message)
      }
    },

    closeSearch({ commit }) {
      commit('SET_SEARCH', { open: false, keyword: '', items: [], total: 0 })
    },

    async openMemberCard({ commit }, userId) {
      commit('SET_MEMBER_CARD', { open: true, loading: true, data: null })
      try {
        const data = await chatApi.rest.memberCard(userId)
        commit('SET_MEMBER_CARD', { loading: false, data })
      } catch (error) {
        commit('SET_MEMBER_CARD', { loading: false, data: null })
        commit('SET_ERROR', error.message)
      }
    },

    closeMemberCard({ commit }) {
      commit('SET_MEMBER_CARD', { open: false, data: null })
    },

    async setNotifications({ state, commit }, enabled) {
      if (!enabled) {
        commit('SET_NOTIFICATIONS', false)
        return false
      }
      if (!('Notification' in window)) {
        commit('SET_ERROR', '当前浏览器不支持桌面通知')
        return false
      }
      let permission = Notification.permission
      if (permission === 'default') {
        permission = await Notification.requestPermission()
      }
      const allowed = permission === 'granted'
      commit('SET_NOTIFICATIONS', allowed)
      return allowed
    },

    markRead({ commit }, roomId) {
      commit('PATCH_ROOM', { id: roomId, unread: 0 })
      chatApi.rest.markRead(roomId).catch(() => {})
    },

    setReplyTarget({ commit }, message) {
      if (!message) {
        commit('SET_REPLY_TARGET', null)
        return
      }
      commit('SET_REPLY_TARGET', {
        id: message.id,
        senderId: message.sender?.id,
        senderName: message.sender?.name || '',
        summary: messagePreview(message)
      })
    },

    setTyping({ state }, typing) {
      if (!state.activeRoomId) return
      chatApi.realtime.sendTyping(state.activeRoomId, typing)
    },

    uploadFile(_context, file) {
      return chatApi.rest.uploadFile(file)
    },

    /* ---------------- 点歌台 ---------------- */

    async loadPlayer({ state, commit, dispatch }, roomId = state.activeRoomId) {
      if (!roomId) return
      if (state.player.roomId !== roomId) commit('RESET_PLAYER')
      commit('SET_PLAYER_LOADING', true)
      try {
        const view = await chatApi.rest.getMusic(roomId)
        commit('SET_PLAYER', view)
      } catch (error) {
        commit('SET_PLAYER_LOADING', false)
      }
      dispatch('loadPlaylists', roomId)
    },

    async requestSong({ state, commit }, musicId) {
      const roomId = state.activeRoomId
      const view = await chatApi.rest.requestSong({ roomId, musicId })
      commit('SET_PLAYER', view)
      return view
    },

    async controlPlayer({ state, commit }, { action, positionMs, songId, mode }) {
      const roomId = state.activeRoomId
      if (!roomId) return null
      const view = await chatApi.rest.controlPlayer({ roomId, action, positionMs, songId, mode })
      commit('SET_PLAYER', view)
      return view
    },

    /* ---------------- 房间命名歌单 ---------------- */

    async loadPlaylists({ state, commit }, roomId = state.activeRoomId) {
      if (!roomId) return
      try {
        const list = await chatApi.rest.listPlaylists(roomId)
        commit('SET_PLAYLISTS', list)
      } catch (error) {
        // 歌单加载失败不影响播放主流程
      }
    },

    async createPlaylist({ state, commit }, name) {
      const list = await chatApi.rest.createPlaylist({ roomId: state.activeRoomId, name })
      commit('SET_PLAYLISTS', list)
      const latest = list[list.length - 1]
      if (latest) commit('SET_ACTIVE_PLAYLIST', latest.id)
      return latest
    },

    async renamePlaylist({ commit }, { playlistId, name }) {
      const list = await chatApi.rest.renamePlaylist({ playlistId, name })
      commit('SET_PLAYLISTS', list)
    },

    async deletePlaylist({ commit }, playlistId) {
      const list = await chatApi.rest.deletePlaylist({ playlistId })
      commit('SET_PLAYLISTS', list)
    },

    async addSongToPlaylist({ commit }, { playlistId, musicId }) {
      const list = await chatApi.rest.addPlaylistSong({ playlistId, musicId })
      commit('SET_PLAYLISTS', list)
    },

    async removeSongFromPlaylist({ commit }, { playlistId, musicId }) {
      const list = await chatApi.rest.removePlaylistSong({ playlistId, musicId })
      commit('SET_PLAYLISTS', list)
    },

    selectPlaylist({ commit }, playlistId) {
      commit('SET_ACTIVE_PLAYLIST', playlistId)
    },

    openPlayerPanel({ commit }) {
      commit('SET_PLAYER_PANEL', true)
    },

    closePlayerPanel({ commit }) {
      commit('SET_PLAYER_PANEL', false)
    },

    /* ---------------- 房间信息与统计 ---------------- */

    async openRoomInfo({ state, commit }) {
      const roomId = state.activeRoomId
      if (!roomId) return
      commit('SET_ROOM_INFO', { open: true, loading: true, data: null })
      try {
        const data = await chatApi.rest.roomInfo(roomId)
        commit('SET_ROOM_INFO', { open: true, loading: false, data })
      } catch (error) {
        commit('SET_ROOM_INFO', { open: true, loading: false, data: null })
        commit('SET_ERROR', error.message)
      }
    },

    closeRoomInfo({ commit }) {
      commit('SET_ROOM_INFO', { open: false, data: null })
    },

    /* ---------------- 分享卡片 ---------------- */

    async openSharePicker({ commit, dispatch }, type = 'article') {
      commit('SET_SHARE_PICKER', {
        open: true,
        type,
        keyword: '',
        items: [],
        total: 0,
        selected: null
      })
      await dispatch('loadShareFeed', { type, keyword: '' })
    },

    async loadShareFeed({ state, commit }, { type, keyword } = {}) {
      const picker = state.sharePicker
      const nextType = type || picker.type
      const nextKeyword = keyword === undefined ? picker.keyword : keyword
      commit('SET_SHARE_PICKER', { loading: true, type: nextType, keyword: nextKeyword, selected: null })
      try {
        const feed = await chatApi.rest.shareFeed({ type: nextType, keyword: nextKeyword })
        commit('SET_SHARE_PICKER', { loading: false, items: feed.items, total: feed.total })
      } catch (error) {
        commit('SET_SHARE_PICKER', { loading: false, items: [], total: 0 })
        commit('SET_ERROR', error.message)
      }
    },

    closeSharePicker({ commit }) {
      commit('SET_SHARE_PICKER', { open: false, selected: null, items: [], keyword: '' })
    },

    async sendShare({ dispatch }, item) {
      const share = {
        kind: item.kind,
        refId: item.refId,
        title: item.title,
        summary: item.summary,
        cover: item.cover,
        url: item.url,
        meta: item.meta,
        author: item.author
      }
      return dispatch('sendMessage', { type: 'share', content: item.title, share })
    },

    /* ---------------- 主题与壁纸 ---------------- */

    async loadPreferences({ commit }) {
      try {
        const pref = normalizePreference(await chatApi.rest.getPreferences())
        commit('SET_PREFERENCES', pref)
        applyAppearance(pref)
      } catch (error) {
        // 偏好接口失败时沿用默认外观
      }
    },

    async savePreferences({ commit }, input) {
      const pref = normalizePreference(input)
      commit('SET_PREFERENCES', pref)
      applyAppearance(pref)
      const saved = normalizePreference(await chatApi.rest.savePreferences(pref))
      commit('SET_PREFERENCES', saved)
      applyAppearance(saved)
      return saved
    },

    /* ---------------- Web Push / 离线通知 ---------------- */

    async refreshPushStatus({ commit }) {
      const supported = pushSupported()
      const permission = notificationPermission()
      commit('SET_PUSH', { supported, permission })
      if (!supported) return
      try {
        const [status, subscription] = await Promise.all([
          chatApi.rest.pushStatus(),
          currentSubscription()
        ])
        commit('SET_PUSH', {
          subscribed: Boolean(status.subscribed && subscription),
          devices: status.devices || 0,
          scope: status.scope || 'mentions',
          message: status.message || ''
        })
      } catch (error) {
        // 未登录或后端不可用时保持未订阅状态
      }
    },

    async enableOfflinePush({ state, commit }, scope) {
      commit('SET_PUSH', { checking: true })
      try {
        const status = await enableBrowserPush(scope || state.push.scope)
        commit('SET_PUSH', {
          checking: false,
          subscribed: true,
          devices: status.devices || 1,
          scope: status.scope || scope || 'mentions',
          permission: notificationPermission(),
          message: status.message || '已开启离线推送'
        })
        return status
      } catch (error) {
        commit('SET_PUSH', { checking: false, permission: notificationPermission() })
        throw error
      }
    },

    async disableOfflinePush({ commit }) {
      commit('SET_PUSH', { checking: true })
      try {
        const status = await disableBrowserPush()
        commit('SET_PUSH', {
          checking: false,
          subscribed: false,
          devices: status.devices || 0,
          message: status.message || '已关闭离线推送'
        })
        return status
      } catch (error) {
        commit('SET_PUSH', { checking: false })
        throw error
      }
    },

    testOfflinePush() {
      return chatApi.rest.testPush()
    },

    pushCryptoCheck() {
      return chatApi.rest.pushCryptoCheck()
    }
  }
}
