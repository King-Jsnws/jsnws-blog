/**
 * 浏览器桌面通知：只在用户开启且页面不在前台时弹；@提及会强制提示。
 */
let clickHandler = null

export function notify(title, { body = '', tag = '', force = false, onClick = null } = {}) {
  if (typeof Notification === 'undefined' || Notification.permission !== 'granted') return
  if (localStorage.getItem('chat-notify') !== 'on') return
  if (!force && !document.hidden) return
  try {
    const notification = new Notification(title, {
      body,
      tag,
      icon: '/chat/favicon.svg',
      silent: false
    })
    notification.onclick = () => {
      window.focus()
      if (typeof onClick === 'function') onClick()
      if (clickHandler) clickHandler()
      notification.close()
    }
    setTimeout(() => notification.close(), 8000)
  } catch (error) {
    console.warn('[chat] 桌面通知失败', error)
  }
}

export function setNotificationClickHandler(handler) {
  clickHandler = handler
}
