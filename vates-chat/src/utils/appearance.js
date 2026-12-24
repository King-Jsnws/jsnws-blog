/**
 * 自定义主题与壁纸：主题色写入 CSS 变量（含 Element Plus 主色阶），
 * 壁纸作用于页面底色与中栏消息区，左右面板保持白色以保证可读性。
 */
/**
 * 自绘壁纸插画：SVG 数据 URI（远山、柔光、漂浮光斑），不依赖外部素材。
 * 用三层波浪 + 光源构成层次，配合半透明面板形成玻璃拟态。
 */
const ILLUSTRATION =
  'url("data:image/svg+xml,%3Csvg xmlns=\'http://www.w3.org/2000/svg\' viewBox=\'0 0 1440 900\' preserveAspectRatio=\'xMidYMid slice\'%3E' +
  '%3Cdefs%3E%3ClinearGradient id=\'sky\' x1=\'0\' y1=\'0\' x2=\'0\' y2=\'1\'%3E' +
  '%3Cstop offset=\'0\' stop-color=\'%23f8fcfa\'/%3E%3Cstop offset=\'1\' stop-color=\'%23e7f3ec\'/%3E%3C/linearGradient%3E' +
  '%3CradialGradient id=\'sun\'%3E%3Cstop offset=\'0\' stop-color=\'%23fdf2d6\' stop-opacity=\'.95\'/%3E' +
  '%3Cstop offset=\'1\' stop-color=\'%23fdf2d6\' stop-opacity=\'0\'/%3E%3C/radialGradient%3E' +
  '%3ClinearGradient id=\'hill1\' x1=\'0\' y1=\'0\' x2=\'0\' y2=\'1\'%3E%3Cstop offset=\'0\' stop-color=\'%23dcefe5\'/%3E%3Cstop offset=\'1\' stop-color=\'%23cfe9dd\'/%3E%3C/linearGradient%3E' +
  '%3ClinearGradient id=\'hill2\' x1=\'0\' y1=\'0\' x2=\'0\' y2=\'1\'%3E%3Cstop offset=\'0\' stop-color=\'%23c8e4d7\'/%3E%3Cstop offset=\'1\' stop-color=\'%23b6dccb\'/%3E%3C/linearGradient%3E' +
  '%3C/defs%3E' +
  '%3Crect width=\'1440\' height=\'900\' fill=\'url(%23sky)\'/%3E' +
  '%3Ccircle cx=\'1110\' cy=\'168\' r=\'300\' fill=\'url(%23sun)\'/%3E' +
  '%3Cpath d=\'M0 512 C 238 422 432 568 712 506 S 1178 424 1440 504 L1440 900 L0 900 Z\' fill=\'url(%23hill1)\' opacity=\'.85\'/%3E' +
  '%3Cpath d=\'M0 632 C 262 568 482 674 766 620 S 1200 572 1440 634 L1440 900 L0 900 Z\' fill=\'url(%23hill2)\' opacity=\'.75\'/%3E' +
  '%3Cpath d=\'M0 742 C 302 694 562 774 862 730 S 1242 700 1440 750 L1440 900 L0 900 Z\' fill=\'%23a9d3c2\' opacity=\'.55\'/%3E' +
  '%3Ccircle cx=\'236\' cy=\'212\' r=\'96\' fill=\'%23ffffff\' opacity=\'.42\'/%3E' +
  '%3Ccircle cx=\'402\' cy=\'132\' r=\'44\' fill=\'%23ffffff\' opacity=\'.3\'/%3E' +
  '%3Ccircle cx=\'996\' cy=\'330\' r=\'130\' fill=\'%23f4fbf7\' opacity=\'.5\'/%3E' +
  '%3Ccircle cx=\'1210\' cy=\'470\' r=\'56\' fill=\'%23ffffff\' opacity=\'.22\'/%3E' +
  '%3Cpath d=\'M120 96 q 60 -34 120 0 q -60 34 -120 0 Z\' fill=\'%23ffffff\' opacity=\'.18\'/%3E' +
  '%3Cpath d=\'M1080 92 q 70 -40 140 0 q -70 40 -140 0 Z\' fill=\'%23ffffff\' opacity=\'.14\'/%3E' +
  '%3C/svg%3E")'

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
    preview: ILLUSTRATION + ', #eef6f2',
    css:
      ILLUSTRATION +
      ', radial-gradient(1200px 700px at 50% -10%, rgba(255, 255, 255, 0.4) 0%, transparent 62%),' +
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
