/**
 * 运行时配置：vates-chat 不再依赖独立 chat server，默认直连 vates-server（8081）。
 */
const env = import.meta.env || {}
const host = typeof location === 'undefined' ? 'localhost' : location.hostname

export const apiBase = (env.VITE_CHAT_API_BASE || `http://${host}:8081`).replace(/\/$/, '')

export const wsURL =
  env.VITE_CHAT_WS_URL || `${location.protocol === 'https:' ? 'wss:' : 'ws:'}//${host}:8081/ws/chat`

export const TOKEN_KEY = 'userToken'
