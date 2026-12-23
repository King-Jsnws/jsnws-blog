const pad = (value) => String(value).padStart(2, '0')

export function formatTime(iso) {
  if (!iso) return ''
  const date = new Date(iso)
  return `${pad(date.getHours())}:${pad(date.getMinutes())}`
}

export function startOfDay(date) {
  return new Date(date.getFullYear(), date.getMonth(), date.getDate()).getTime()
}

export function formatDayLabel(iso) {
  const date = new Date(iso)
  const diff = Math.round((startOfDay(new Date()) - startOfDay(date)) / 86400000)
  if (diff === 0) return '今天'
  if (diff === 1) return '昨天'
  if (diff > 1 && diff < 7) return `星期${'日一二三四五六'[date.getDay()]}`
  return `${date.getFullYear()} 年 ${date.getMonth() + 1} 月 ${date.getDate()} 日`
}

export function formatListTime(iso) {
  if (!iso) return ''
  const date = new Date(iso)
  const diff = Math.round((startOfDay(new Date()) - startOfDay(date)) / 86400000)
  if (diff === 0) return formatTime(iso)
  if (diff === 1) return '昨天'
  if (diff < 7) return `星期${'日一二三四五六'[date.getDay()]}`
  return `${date.getMonth() + 1}/${date.getDate()}`
}

export function formatDistance(iso) {
  if (!iso) return '刚刚'
  const diff = Date.now() - new Date(iso).getTime()
  if (diff < 60 * 1000) return '刚刚'
  if (diff < 3600 * 1000) return `${Math.floor(diff / 60000)} 分钟前`
  if (diff < 24 * 3600 * 1000) return `${Math.floor(diff / 3600000)} 小时前`
  if (diff < 7 * 24 * 3600 * 1000) return `${Math.floor(diff / 86400000)} 天前`
  return formatListTime(iso)
}

export function formatFileSize(bytes) {
  if (!bytes && bytes !== 0) return ''
  if (bytes < 1024) return `${bytes} B`
  if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} KB`
  return `${(bytes / 1024 / 1024).toFixed(1)} MB`
}

export function minutesBetween(a, b) {
  return Math.abs(new Date(a).getTime() - new Date(b).getTime()) / 60000
}
