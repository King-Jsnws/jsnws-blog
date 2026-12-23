/**
 * Web Push 客户端：注册 /chat/sw.js、申请权限、创建标准 Push 订阅并交给 vates-server 保存。
 * 推送最终由浏览器推送服务（Chrome 为 FCM）投递，需要外网可达；失败时回退为页面内通知。
 */
import { chatApi } from '@/api'

export function pushSupported() {
  return (
    typeof window !== 'undefined' &&
    'serviceWorker' in navigator &&
    'PushManager' in window &&
    'Notification' in window
  )
}

export function notificationPermission() {
  return typeof Notification === 'undefined' ? 'denied' : Notification.permission
}

async function ensureRegistration() {
  const base = import.meta.env.BASE_URL || '/chat/'
  const registration = await navigator.serviceWorker.register(`${base}sw.js`, { scope: base })
  await withTimeout(navigator.serviceWorker.ready, 8000, 'Service Worker 启动超时')
  return registration
}

function withTimeout(promise, ms, message) {
  let timer
  const timeout = new Promise((resolve, reject) => {
    timer = setTimeout(() => reject(new Error(message)), ms)
  })
  return Promise.race([promise, timeout]).finally(() => clearTimeout(timer))
}

function urlBase64ToUint8Array(base64String) {
  const padding = '='.repeat((4 - (base64String.length % 4)) % 4)
  const base64 = (base64String + padding).replace(/-/g, '+').replace(/_/g, '/')
  const raw = window.atob(base64)
  const output = new Uint8Array(raw.length)
  for (let index = 0; index < raw.length; index += 1) output[index] = raw.charCodeAt(index)
  return output
}

export async function currentSubscription() {
  if (!pushSupported()) return null
  try {
    const registration = await navigator.serviceWorker.getRegistration(
      import.meta.env.BASE_URL || '/chat/'
    )
    if (!registration) return null
    return registration.pushManager.getSubscription()
  } catch (error) {
    return null
  }
}

export async function requestNotificationPermission() {
  if (typeof Notification === 'undefined') return 'denied'
  if (Notification.permission === 'granted') return 'granted'
  try {
    return await withTimeout(
      Notification.requestPermission(),
      8000,
      '通知权限申请超时，请在地址栏允许本站通知'
    )
  } catch (error) {
    throw new Error(error.message)
  }
}

export async function enablePush(scope = 'mentions') {
  if (!pushSupported()) {
    throw new Error('当前浏览器不支持 Web Push（需要 Chrome/Edge 等 Chromium 内核）')
  }
  const permission = await requestNotificationPermission()
  if (permission !== 'granted') {
    throw new Error('浏览器未授予通知权限，请在地址栏权限设置中允许通知')
  }
  const registration = await ensureRegistration()
  const keys = await chatApi.rest.pushKeys()
  if (!keys?.publicKey) throw new Error('服务端未生成 VAPID 公钥')
  let subscription = await registration.pushManager.getSubscription()
  if (!subscription) {
    try {
      subscription = await withTimeout(
        registration.pushManager.subscribe({
          userVisibleOnly: true,
          applicationServerKey: urlBase64ToUint8Array(keys.publicKey)
        }),
        12000,
        '推送服务连接超时：当前网络可能无法访问浏览器推送服务（Chrome 为 FCM）'
      )
    } catch (error) {
      throw new Error(
        error.message.includes('超时')
          ? error.message
          : `创建推送订阅失败：${error.message}`
      )
    }
  }
  const json = subscription.toJSON()
  return chatApi.rest.subscribePush({
    endpoint: json.endpoint,
    p256dh: json.keys?.p256dh,
    auth: json.keys?.auth,
    scope: scope === 'all' ? 'all' : 'mentions'
  })
}

export async function disablePush() {
  const subscription = await currentSubscription()
  if (subscription) {
    const endpoint = subscription.endpoint
    await subscription.unsubscribe().catch(() => {})
    return chatApi.rest.unsubscribePush(endpoint)
  }
  return chatApi.rest.unsubscribePush(null)
}

/** 页面内兜底：通过 Service Worker 发一条本地通知，验证通知样式与点击行为 */
export async function showLocalNotification(title, body, url = '/chat/') {
  if (!pushSupported() || Notification.permission !== 'granted') return false
  const registration = await ensureRegistration()
  await registration.showNotification(title, {
    body,
    icon: `${import.meta.env.BASE_URL || '/chat/'}favicon.svg`,
    badge: `${import.meta.env.BASE_URL || '/chat/'}favicon.svg`,
    tag: `chat-local-${Date.now()}`,
    data: { url }
  })
  return true
}
