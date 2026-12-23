/**
 * 自定义主题与壁纸：主题色写入 CSS 变量（含 Element Plus 主色阶），
 * 壁纸只作用于页面背景，聊天面板保持白色以保证可读性。
 */
export const ACCENT_OPTIONS = [
  { id: 'indigo', label: '靛紫', color: '#4f46e5', color2: '#7c3aed', dot: 'linear-gradient(135deg,#6366f1,#8b5cf6)' },
  { id: 'ocean', label: '海蓝', color: '#0284c7', color2: '#0ea5e9', dot: 'linear-gradient(135deg,#38bdf8,#0284c7)' },
  { id: 'emerald', label: '松绿', color: '#059669', color2: '#10b981', dot: 'linear-gradient(135deg,#34d399,#059669)' },
  { id: 'rose', label: '玫瑰', color: '#e11d48', color2: '#f43f5e', dot: 'linear-gradient(135deg,#fb7185,#e11d48)' },
  { id: 'amber', label: '琥珀', color: '#d97706', color2: '#f59e0b', dot: 'linear-gradient(135deg,#fbbf24,#d97706)' },
  { id: 'slate', label: '石墨', color: '#475569', color2: '#64748b', dot: 'linear-gradient(135deg,#94a3b8,#475569)' }
]

export const WALLPAPER_OPTIONS = [
  {
    id: 'none',
    label: '默认',
    preview: 'linear-gradient(135deg,#eef2ff,#fdf2f8)'
  },
  {
    id: 'aurora',
    label: '极光',
    preview: 'radial-gradient(circle at 20% 20%,#c7d2fe,transparent 60%),radial-gradient(circle at 80% 10%,#fbcfe8,transparent 55%),#eef2ff',
    css:
      'radial-gradient(1100px 620px at 8% -12%, #dfe5ff 0%, transparent 60%),' +
      'radial-gradient(900px 520px at 102% -6%, #fbe4f0 0%, transparent 58%), #edf0f8'
  },
  {
    id: 'sunset',
    label: '晚霞',
    preview: 'linear-gradient(160deg,#fde68a,#f9a8d4,#c4b5fd)',
    css:
      'linear-gradient(165deg, rgba(253,230,138,0.55) 0%, rgba(249,168,212,0.45) 45%, rgba(196,181,253,0.55) 100%),' +
      ' #f7f2fb'
  },
  {
    id: 'mint',
    label: '薄荷',
    preview: 'linear-gradient(150deg,#d1fae5,#bfdbfe)',
    css:
      'radial-gradient(900px 540px at 0% 0%, #d1fae5 0%, transparent 60%),' +
      'radial-gradient(800px 500px at 100% 100%, #dbeafe 0%, transparent 58%), #f0f7f6'
  },
  {
    id: 'night',
    label: '星夜',
    preview: 'radial-gradient(circle at 30% 20%,#4338ca,transparent 50%),linear-gradient(160deg,#0f172a,#1e1b4b)',
    css:
      'radial-gradient(900px 520px at 12% 0%, rgba(99,102,241,0.45) 0%, transparent 60%),' +
      'radial-gradient(800px 480px at 100% 20%, rgba(168,85,247,0.28) 0%, transparent 58%),' +
      'linear-gradient(160deg,#0f172a 0%,#1e1b4b 100%)'
  },
  {
    id: 'grid',
    label: '网格',
    preview:
      'linear-gradient(#e2e8f0 1px,transparent 1px),linear-gradient(90deg,#e2e8f0 1px,transparent 1px),#f8fafc',
    css:
      'linear-gradient(rgba(148,163,184,0.16) 1px, transparent 1px),' +
      'linear-gradient(90deg, rgba(148,163,184,0.16) 1px, transparent 1px),' +
      'linear-gradient(160deg,#f8fafc,#eef2ff)'
  }
]

export const DEFAULT_PREFERENCE = { accent: 'indigo', wallpaper: 'none', wallpaperImage: '' }

export function normalizePreference(input) {
  const pref = { ...DEFAULT_PREFERENCE, ...(input || {}) }
  if (!ACCENT_OPTIONS.some((item) => item.id === pref.accent)) pref.accent = 'indigo'
  if (!WALLPAPER_OPTIONS.some((item) => item.id === pref.wallpaper)) pref.wallpaper = 'none'
  pref.wallpaperImage = pref.wallpaperImage || ''
  return pref
}

function mix(hex, target, ratio) {
  const from = parseHex(hex)
  const to = parseHex(target)
  const channel = (index) => Math.round(from[index] + (to[index] - from[index]) * ratio)
  return `rgb(${channel(0)}, ${channel(1)}, ${channel(2)})`
}

function parseHex(hex) {
  const value = hex.replace('#', '')
  const full = value.length === 3 ? value.split('').map((char) => char + char).join('') : value
  return [0, 2, 4].map((offset) => parseInt(full.slice(offset, offset + 2), 16))
}

export function applyAppearance(input) {
  const pref = normalizePreference(input)
  const accent = ACCENT_OPTIONS.find((item) => item.id === pref.accent) || ACCENT_OPTIONS[0]
  const root = document.documentElement
  root.style.setProperty('--chat-accent', accent.color)
  root.style.setProperty('--chat-accent-2', accent.color2)
  root.style.setProperty('--chat-accent-soft', mix(accent.color, '#ffffff', 0.9))
  root.style.setProperty('--el-color-primary', accent.color)
  root.style.setProperty('--el-color-primary-dark-2', mix(accent.color, '#000000', 0.2))
  root.style.setProperty('--el-color-primary-light-3', mix(accent.color, '#ffffff', 0.3))
  root.style.setProperty('--el-color-primary-light-5', mix(accent.color, '#ffffff', 0.5))
  root.style.setProperty('--el-color-primary-light-7', mix(accent.color, '#ffffff', 0.7))
  root.style.setProperty('--el-color-primary-light-8', mix(accent.color, '#ffffff', 0.8))
  root.style.setProperty('--el-color-primary-light-9', mix(accent.color, '#ffffff', 0.9))

  const body = document.body
  if (pref.wallpaper === 'custom' && pref.wallpaperImage) {
    const safe = pref.wallpaperImage.replace(/"/g, '%22').replace(/\n/g, '')
    body.style.background = `linear-gradient(160deg, rgba(15,23,42,0.18), rgba(15,23,42,0.06)), url("${safe}") center / cover no-repeat fixed, #edf0f8`
  } else if (pref.wallpaper === 'grid') {
    body.style.background =
      'linear-gradient(rgba(148,163,184,0.18) 1px, transparent 1px) 0 0 / 28px 28px,' +
      'linear-gradient(90deg, rgba(148,163,184,0.18) 1px, transparent 1px) 0 0 / 28px 28px,' +
      'linear-gradient(160deg,#f8fafc,#eef2ff)'
  } else {
    const wallpaper = WALLPAPER_OPTIONS.find((item) => item.id === pref.wallpaper)
    body.style.background = wallpaper && wallpaper.css ? wallpaper.css : ''
  }
  const meta = document.querySelector('meta[name="theme-color"]')
  if (meta) meta.setAttribute('content', accent.color)
}
