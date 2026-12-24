/**
 * 自定义主题与壁纸：主题色写入 CSS 变量（含 Element Plus 主色阶），
 * 壁纸作用于页面底色与中栏消息区，左右面板保持白色以保证可读性。
 */
export const ACCENT_OPTIONS = [
  { id: 'teal', label: '青瓷', color: '#0f766e', color2: '#0d9488', dot: 'linear-gradient(135deg,#12968c,#0f766e)' },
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
    preview: 'radial-gradient(circle at 20% 0%,#d7ece7,transparent 65%),#fbfdfc',
    css:
      'radial-gradient(1300px 860px at 52% 34%, #d3ebe4 0%, transparent 70%),' +
      'linear-gradient(118deg, rgba(205, 233, 224, 0.6) 0%, rgba(246, 238, 221, 0.42) 56%, rgba(222, 238, 209, 0.58) 100%),' +
      'radial-gradient(1200px 760px at 0% -18%, #b7ded4 0%, transparent 62%),' +
      'radial-gradient(1000px 640px at 104% -4%, #d6e8c4 0%, transparent 58%),' +
      'radial-gradient(880px 600px at 78% 108%, #efdcc0 0%, transparent 62%),' +
      'linear-gradient(180deg, #f7fbf9 0%, #eaf5f0 100%)'
  },
  {
    id: 'aurora',
    label: '极光',
    preview:
      'radial-gradient(circle at 20% 20%,#bfe6dd,transparent 60%),radial-gradient(circle at 80% 10%,#e4f0d8,transparent 55%),#f4faf7',
    css:
      'radial-gradient(1100px 620px at 8% -12%, #cdeae3 0%, transparent 60%),' +
      'radial-gradient(900px 520px at 102% -6%, #e6f2dd 0%, transparent 58%), #f7fbf9'
  },
  {
    id: 'sunset',
    label: '晚霞',
    preview: 'linear-gradient(160deg,#fde68a,#f9a8d4,#c4b5fd)',
    css:
      'linear-gradient(165deg, rgba(253,230,138,0.42) 0%, rgba(249,168,212,0.34) 45%, rgba(196,181,253,0.42) 100%),' +
      ' #f9f6fa'
  },
  {
    id: 'mint',
    label: '薄荷',
    preview: 'linear-gradient(150deg,#d1fae5,#d9f0e8)',
    css:
      'radial-gradient(900px 540px at 0% 0%, #d7f2e8 0%, transparent 60%),' +
      'radial-gradient(800px 500px at 100% 100%, #e7f3ea 0%, transparent 58%), #f5faf8'
  },
  {
    id: 'night',
    label: '星夜',
    preview: 'radial-gradient(circle at 30% 20%,#0f766e,transparent 50%),linear-gradient(160deg,#0b1716,#12302c)',
    css:
      'radial-gradient(900px 520px at 12% 0%, rgba(15,118,110,0.5) 0%, transparent 60%),' +
      'radial-gradient(800px 480px at 100% 20%, rgba(13,148,136,0.26) 0%, transparent 58%),' +
      'linear-gradient(160deg,#0a1413 0%,#12302c 100%)'
  },
  {
    id: 'grid',
    label: '网格',
    preview:
      'linear-gradient(#e2e8e6 1px,transparent 1px),linear-gradient(90deg,#e2e8e6 1px,transparent 1px),#f8fbfa',
    css:
      'linear-gradient(rgba(120,160,150,0.14) 1px, transparent 1px),' +
      'linear-gradient(90deg, rgba(120,160,150,0.14) 1px, transparent 1px),' +
      'linear-gradient(160deg,#f8fbfa,#eff6f3)'
  }
]

export const DEFAULT_PREFERENCE = { accent: 'teal', wallpaper: 'none', wallpaperImage: '' }

export function normalizePreference(input) {
  const pref = { ...DEFAULT_PREFERENCE, ...(input || {}) }
  if (!ACCENT_OPTIONS.some((item) => item.id === pref.accent)) pref.accent = 'teal'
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
  root.style.setProperty('--chat-accent-line', mix(accent.color, '#ffffff', 0.74))
  root.style.setProperty('--el-color-primary', accent.color)
  root.style.setProperty('--el-color-primary-dark-2', mix(accent.color, '#000000', 0.2))
  root.style.setProperty('--el-color-primary-light-3', mix(accent.color, '#ffffff', 0.3))
  root.style.setProperty('--el-color-primary-light-5', mix(accent.color, '#ffffff', 0.5))
  root.style.setProperty('--el-color-primary-light-7', mix(accent.color, '#ffffff', 0.7))
  root.style.setProperty('--el-color-primary-light-8', mix(accent.color, '#ffffff', 0.8))
  root.style.setProperty('--el-color-primary-light-9', mix(accent.color, '#ffffff', 0.9))

  let canvas = ''
  if (pref.wallpaper === 'custom' && pref.wallpaperImage) {
    const safe = pref.wallpaperImage.replace(/"/g, '%22').replace(/\n/g, '')
    canvas = `linear-gradient(160deg, rgba(15,23,42,0.18), rgba(15,23,42,0.06)), url("${safe}") center / cover no-repeat fixed, #fbfdfc`
  } else if (pref.wallpaper === 'grid') {
    canvas =
      'linear-gradient(rgba(120,160,150,0.16) 1px, transparent 1px) 0 0 / 28px 28px,' +
      'linear-gradient(90deg, rgba(120,160,150,0.16) 1px, transparent 1px) 0 0 / 28px 28px,' +
      'linear-gradient(160deg,#f8fbfa,#eff6f3)'
  } else {
    const wallpaper = WALLPAPER_OPTIONS.find((item) => item.id === pref.wallpaper)
    canvas = wallpaper && wallpaper.css ? wallpaper.css : ''
  }

  root.style.setProperty('--chat-canvas', canvas || WALLPAPER_OPTIONS[0].css)
  document.body.style.background = canvas
  const meta = document.querySelector('meta[name="theme-color"]')
  if (meta) meta.setAttribute('content', accent.color)
}
