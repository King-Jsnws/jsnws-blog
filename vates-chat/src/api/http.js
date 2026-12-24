/**
 * 真实后端适配器（HTTP + 原生 WebSocket），对接 vates-server：
 * - 统一响应体 { code, message, data }，code === 200 或 0 表示成功
 * - 鉴权头 Authorization: <vates-ui-v3 的 userToken>
 * - WebSocket 帧格式 { type, payload }，握手用 ?token= 鉴权
 */
import { createEmitter } from './emitter'
import { apiBase, wsURL } from './config'
import { getToken } from '@/utils/auth'

function buildURL(baseURL, path, query) {
  let url = `${baseURL.replace(/\/$/, '')}${path}`
  if (query) {
    const params = new URLSearchParams()
    Object.entries(query).forEach(([key, value]) => {
      if (value !== undefined && value !== null && value !== '') params.set(key, value)
    })
    const qs = params.toString()
    if (qs) url += `${url.includes('?') ? '&' : '?'}${qs}`
  }
  return url
}

function authError(message) {
  const error = new Error(message || '登录已失效，请重新登录')
  error.code = 300
  return error
}

/** 后端只保存相对路径时补全为 vates-server 地址（图片、文件等） */
export function resolveMedia(url) {
  if (!url || typeof url !== 'string') return url
  if (url.startsWith('/')) return `${apiBase}${url}`
  return url
}

function normalizeMessage(message) {
  if (!message) return message
  if (message.attachment) {
    message.attachment.url = resolveMedia(message.attachment.url)
  }
  return message
}

function normalizeMember(member) {
  if (member) member.avatar = resolveMedia(member.avatar)
  return member
}

function normalizeSong(song) {
  if (!song) return song
  song.url = resolveMedia(song.url)
  song.cover = resolveMedia(song.cover)
  if (song.requester) song.requester.avatar = resolveMedia(song.requester.avatar)
  return song
}

function normalizePlayer(view) {
  if (!view) return view
  view.library = (view.library || []).map((track) => {
    track.url = resolveMedia(track.url)
    track.cover = resolveMedia(track.cover)
    return track
  })
  view.queue = (view.queue || []).map(normalizeSong)
  view.history = (view.history || []).map(normalizeSong)
  view.state = view.state || { song: null, playing: false, positionMs: 0, updatedAt: Date.now() }
  view.state.song = normalizeSong(view.state.song)
  return view
}

function normalizeShareItem(item) {
  if (!item) return item
  item.cover = resolveMedia(item.cover)
  return item
}

function normalizeRoomInfo(info) {
  if (!info) return info
  info.topMembers = (info.topMembers || []).map(normalizeMember)
  return info
}

export function createHttpRest({ baseURL = apiBase } = {}) {
  async function request(path, { method = 'GET', query, body, formData } = {}) {
    const headers = { Accept: 'application/json' }
    const token = getToken()
    if (token) headers.Authorization = token

    let payload
    if (formData) {
      payload = formData
    } else if (body !== undefined) {
      headers['Content-Type'] = 'application/json'
      payload = JSON.stringify(body)
    }

    let response
    try {
      response = await fetch(buildURL(baseURL, path, query), { method, headers, body: payload })
    } catch (error) {
      throw new Error('网络连接失败，请确认 vates-server 已启动')
    }
    if (response.status === 401) throw authError()
    if (!response.ok) throw new Error(`请求失败（HTTP ${response.status}）`)

    const json = await response.json()
    if (json.code === 300) throw authError(json.message)
    if (json.code !== 200 && json.code !== 0) throw new Error(json.message || '请求失败')
    return json.data
  }

  return {
    getSelf: () => request('/chat/me'),
    listRooms: () => request('/chat/rooms'),
    listMembers: (roomId) => request('/chat/members', { query: { roomId } }).then((list) => (list || []).map(normalizeMember)),
    getMessages: ({ roomId, before, limit = 24 }) =>
      request('/chat/messages', { query: { roomId, before, limit } }).then((page) => {
        page.items = (page.items || []).map(normalizeMessage)
        return page
      }),
    getThread: ({ roomId, rootId }) =>
      request('/chat/messages/thread', { query: { roomId, rootId } }).then((view) => {
        view.root = normalizeMessage(view.root)
        view.replies = (view.replies || []).map(normalizeMessage)
        return view
      }),
    listPins: (roomId) =>
      request('/chat/messages/pins', { query: { roomId } }).then((list) => (list || []).map(normalizeMessage)),
    search: ({ roomId, keyword }) =>
      request('/chat/search', { query: { roomId, keyword } }).then((result) => {
        result.items = (result.items || []).map(normalizeMessage)
        return result
      }),
    sendMessage: (payload) => request('/chat/messages', { method: 'POST', body: payload }).then(normalizeMessage),
    revokeMessage: (payload) => request('/chat/messages/revoke', { method: 'POST', body: payload }),
    toggleReaction: (payload) => request('/chat/messages/reaction', { method: 'POST', body: payload }),
    pinMessage: (payload) => request('/chat/messages/pin', { method: 'POST', body: payload }),
    vote: (payload) => request('/chat/messages/vote', { method: 'POST', body: payload }),
    markRead: (roomId) => request('/chat/rooms/read', { method: 'POST', body: { roomId } }),
    memberCard: (userId) => request(`/chat/members/${encodeURIComponent(userId)}/card`),
    uploadFile: (file) => {
      const formData = new FormData()
      formData.append('file', file)
      return request('/chat/upload', { method: 'POST', formData }).then((attachment) => {
        attachment.url = resolveMedia(attachment.url)
        return attachment
      })
    },

    /* ---- 点歌台 ---- */
    getMusic: (roomId) => request('/chat/music', { query: { roomId } }).then(normalizePlayer),
    requestSong: ({ roomId, musicId }) =>
      request('/chat/music/request', { method: 'POST', body: { roomId, musicId } }).then(normalizePlayer),
    controlPlayer: (payload) =>
      request('/chat/music/control', { method: 'POST', body: payload }).then(normalizePlayer),

    /* ---- 房间命名歌单 ---- */
    listPlaylists: (roomId) => request('/chat/playlists', { query: { roomId } }),
    createPlaylist: ({ roomId, name }) =>
      request('/chat/playlists', { method: 'POST', body: { roomId, name } }),
    renamePlaylist: ({ playlistId, name }) =>
      request('/chat/playlists/rename', { method: 'POST', body: { playlistId, name } }),
    deletePlaylist: ({ playlistId }) =>
      request('/chat/playlists/delete', { method: 'POST', body: { playlistId } }),
    addPlaylistSong: ({ playlistId, musicId }) =>
      request('/chat/playlists/songs/add', { method: 'POST', body: { playlistId, musicId } }),
    removePlaylistSong: ({ playlistId, musicId }) =>
      request('/chat/playlists/songs/remove', { method: 'POST', body: { playlistId, musicId } }),

    /* ---- 房间信息 ---- */
    roomInfo: (roomId) =>
      request(`/chat/rooms/${encodeURIComponent(roomId)}/info`).then(normalizeRoomInfo),

    /* ---- 分享卡片 ---- */
    shareFeed: ({ type, keyword }) =>
      request('/chat/share/feed', { query: { type, keyword } }).then((feed) => {
        feed.items = (feed.items || []).map(normalizeShareItem)
        return feed
      }),

    /* ---- 外观偏好 ---- */
    getPreferences: () => request('/chat/preferences'),
    savePreferences: (payload) => request('/chat/preferences', { method: 'PUT', body: payload }),

    /* ---- Web Push ---- */
    pushKeys: () => request('/chat/push/keys'),
    pushStatus: () => request('/chat/push/status'),
    subscribePush: (payload) => request('/chat/push/subscribe', { method: 'POST', body: payload }),
    unsubscribePush: (endpoint) => request('/chat/push/unsubscribe', { method: 'POST', body: { endpoint } }),
    testPush: () => request('/chat/push/test', { method: 'POST', body: {} }),
    pushCryptoCheck: () => request('/chat/push/crypto-check')
  }
}

export function createWsRealtime({ url = wsURL } = {}) {
  const emitter = createEmitter()
  let socket = null
  let closedByUser = false
  let retry = 0
  let heartbeat = null
  let reconnectTimer = null
  let connectResolve = null
  const joinedRooms = new Set()

  function stopHeartbeat() {
    if (heartbeat) {
      clearInterval(heartbeat)
      heartbeat = null
    }
  }

  function send(type, payload) {
    if (socket && socket.readyState === WebSocket.OPEN) {
      socket.send(JSON.stringify({ type, payload }))
    }
  }

  function scheduleReconnect() {
    const delay = Math.min(1000 * 2 ** retry, 15000)
    retry += 1
    reconnectTimer = setTimeout(open, delay)
  }

  function open() {
    const token = getToken()
    const target = token ? `${url}${url.includes('?') ? '&' : '?'}token=${encodeURIComponent(token)}` : url
    socket = new WebSocket(target)
    emitter.emit('status', { state: 'connecting' })

    socket.onopen = () => {
      retry = 0
      // 断线重连后服务端订阅关系已丢失，需要重新加入之前打开过的房间
      joinedRooms.forEach((roomId) => send('room.join', { roomId }))
      emitter.emit('status', { state: 'connected' })
      heartbeat = setInterval(() => send('ping', { at: Date.now() }), 25000)
      if (connectResolve) {
        connectResolve()
        connectResolve = null
      }
    }

    socket.onmessage = (event) => {
      try {
        const frame = JSON.parse(event.data)
        if (frame.type === 'pong') return
        emitter.emit(frame.type, frame.payload)
      } catch (error) {
        console.warn('[chat] 无法解析 WebSocket 帧', error)
      }
    }

    socket.onclose = () => {
      stopHeartbeat()
      emitter.emit('status', { state: closedByUser ? 'closed' : 'disconnected' })
      if (!closedByUser) scheduleReconnect()
    }

    socket.onerror = () => {
      emitter.emit('error', { message: 'WebSocket 连接异常' })
    }
  }

  return {
    connect() {
      if (socket && socket.readyState === WebSocket.OPEN) return Promise.resolve()
      closedByUser = false
      return new Promise((resolve) => {
        connectResolve = resolve
        open()
        setTimeout(resolve, 4000)
      })
    },
    disconnect() {
      closedByUser = true
      clearTimeout(reconnectTimer)
      stopHeartbeat()
      joinedRooms.clear()
      if (socket) socket.close(1000, 'client close')
      emitter.clear()
    },
    joinRoom(roomId) {
      joinedRooms.add(roomId)
      send('room.join', { roomId })
    },
    sendTyping(roomId, typing) {
      send('typing', { roomId, typing })
    },
    on: emitter.on,
    off: emitter.off
  }
}

export function createHttpTransport() {
  return {
    mode: 'http',
    rest: createHttpRest({ baseURL: apiBase }),
    realtime: createWsRealtime({ url: wsURL })
  }
}
