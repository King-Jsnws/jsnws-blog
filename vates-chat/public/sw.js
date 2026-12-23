/* Vates Chat Service Worker：Web Push 展示、点击聚焦聊天室、页面内兜底通知 */
const BASE = '/chat/'

self.addEventListener('install', () => {
  self.skipWaiting()
})

self.addEventListener('activate', (event) => {
  event.waitUntil(self.clients.claim())
})

self.addEventListener('push', (event) => {
  let payload = {}
  try {
    payload = event.data ? event.data.json() : {}
  } catch (error) {
    payload = { title: 'Vates Chat', body: event.data ? event.data.text() : '收到一条新消息' }
  }
  const title = payload.title || 'Vates Chat'
  const options = {
    body: payload.body || '你有一条新消息',
    icon: payload.icon || `${BASE}favicon.svg`,
    badge: `${BASE}favicon.svg`,
    tag: payload.tag || 'chat-message',
    renotify: true,
    data: { url: payload.url || BASE }
  }
  event.waitUntil(self.registration.showNotification(title, options))
})

self.addEventListener('notificationclick', (event) => {
  event.notification.close()
  const target = event.notification.data?.url || BASE
  event.waitUntil(
    self.clients.matchAll({ type: 'window', includeUncontrolled: true }).then((clients) => {
      const existing = clients.find((client) => client.url.includes(BASE))
      if (existing) {
        existing.postMessage({ type: 'chat:navigate', url: target })
        return existing.focus()
      }
      return self.clients.openWindow(target)
    })
  )
})

self.addEventListener('message', (event) => {
  const data = event.data || {}
  if (data.type !== 'chat:notify') return
  event.waitUntil(
    self.registration.showNotification(data.title || 'Vates Chat', {
      body: data.body || '',
      icon: `${BASE}favicon.svg`,
      badge: `${BASE}favicon.svg`,
      tag: data.tag || `chat-local-${Date.now()}`,
      data: { url: data.url || BASE }
    })
  )
})
