// 全站主题（白天 / 黑夜）统一入口
// 约定：html.dark 同时驱动 Element Plus 官方暗色变量与项目自定义变量（color.css / admin.css）
const STORAGE_KEY = 'theme'

export const THEME_LIGHT = 'light'
export const THEME_DARK = 'dark'

// 自动主题：按北京当地天文日出/日落判断（北京时间 UTC+8），不是写死 18:00。
const BEIJING = {lat: 39.9042, lng: 116.4074}
let sunCache = {key: '', sunrise: null, sunset: null}

// 太阳事件计算（NOAA 简化公式），返回 UTC 时间戳；高纬度极昼/极夜返回 null
function sunEvent(dayStartUtc, lat, lng, sunrise) {
  const rad = Math.PI / 180
  const dayOfYear = Math.floor((dayStartUtc - Date.UTC(new Date(dayStartUtc).getUTCFullYear(), 0, 0)) / 86400000)
  const lngHour = lng / 15
  const t = dayOfYear + ((sunrise ? 6 : 18) - lngHour) / 24
  const M = 0.9856 * t - 3.289
  let L = M + 1.916 * Math.sin(M * rad) + 0.02 * Math.sin(2 * M * rad) + 282.634
  L = (L + 360) % 360
  let RA = Math.atan(0.91764 * Math.tan(L * rad)) / rad
  RA = (RA + 360) % 360
  RA += Math.floor(L / 90) * 90 - Math.floor(RA / 90) * 90
  RA /= 15
  const sinDec = 0.39782 * Math.sin(L * rad)
  const cosDec = Math.cos(Math.asin(sinDec))
  const cosH = (Math.cos(90.833 * rad) - sinDec * Math.sin(lat * rad)) / (cosDec * Math.cos(lat * rad))
  if (cosH > 1 || cosH < -1) {
    return null
  }
  let H = sunrise ? 360 - Math.acos(cosH) / rad : Math.acos(cosH) / rad
  H /= 15
  const localMean = H + RA - 0.06571 * t - 6.622
  let ut = (localMean - lngHour) % 24
  if (ut < 0) ut += 24
  return dayStartUtc + Math.round(ut * 60) * 60000
}

function beijingSunTimes(now = new Date()) {
  // 用北京当地日期取当天日出/日落，避免跨日误差
  const beijingNow = new Date(now.getTime() + 8 * 3600000)
  const year = beijingNow.getUTCFullYear()
  const month = beijingNow.getUTCMonth()
  const date = beijingNow.getUTCDate()
  const key = year + '-' + month + '-' + date
  if (sunCache.key === key) {
    return sunCache
  }
  const dayStart = Date.UTC(year, month, date)
  sunCache = {
    key,
    sunrise: sunEvent(dayStart, BEIJING.lat, BEIJING.lng, true),
    sunset: sunEvent(dayStart, BEIJING.lat, BEIJING.lng, false)
  }
  return sunCache
}

function isNightTime(now = new Date()) {
  const times = beijingSunTimes(now)
  if (times.sunrise == null || times.sunset == null) {
    // 极端情况兜底：按 18:00 - 06:00（北京时间）
    const hour = new Date(now.getTime() + 8 * 3600000).getUTCHours()
    return hour >= 18 || hour < 6
  }
  const ts = now.getTime()
  return ts < times.sunrise || ts >= times.sunset
}

export function getStoredTheme() {
  try {
    const value = localStorage.getItem(STORAGE_KEY)
    return value === THEME_DARK || value === THEME_LIGHT ? value : ''
  } catch (e) {
    return ''
  }
}

// 用户手动切换过的主题优先，未切换过则沿用旧行为按时间自动判断
export function resolveTheme() {
  return getStoredTheme() || (isNightTime() ? THEME_DARK : THEME_LIGHT)
}

// 只应用，不写本地存储（用于首屏恢复用户已保存的主题）
export function applyTheme(theme) {
  const isDark = theme === THEME_DARK
  const root = document.documentElement
  root.classList.toggle('dark', isDark)
  root.setAttribute('data-theme', isDark ? THEME_DARK : THEME_LIGHT)
  return isDark ? THEME_DARK : THEME_LIGHT
}

// 用户主动切换：应用并持久化，刷新 / 切换路由后保持
export function setTheme(theme) {
  const next = applyTheme(theme)
  try {
    localStorage.setItem(STORAGE_KEY, next)
  } catch (e) {
    // localStorage 不可用时仅当次生效
  }
  return next
}

export function toggleTheme(theme) {
  return theme === THEME_DARK ? THEME_LIGHT : THEME_DARK
}

// 按时段自动切换：仅在用户没有手动选择过主题时生效，手动选择始终优先，二者不会互相覆盖。
// 返回取消函数，页面卸载时调用。
export function startAutoTheme(onChange) {
  const sync = () => {
    if (getStoredTheme()) {
      return
    }
    const next = isNightTime() ? THEME_DARK : THEME_LIGHT
    const applied = applyTheme(next)
    if (typeof onChange === 'function') {
      onChange(applied)
    }
  }
  sync()
  const timer = setInterval(sync, 30 * 1000)
  return () => clearInterval(timer)
}
