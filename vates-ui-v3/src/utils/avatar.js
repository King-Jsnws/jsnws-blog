/**
 * 头像取图工具：保证任何位置的头像都按「CSS 显示尺寸 × 设备像素比」取图。
 *
 * 三类头像来源分别处理：
 *  1. Gravatar 系（gravatar.com / cravatar.cn / weavatar.com / libravatar.org）
 *     支持 `s` 边长参数，按 1x / 2x / 3x 生成 srcset，small 屏幕不放大。
 *  2. 本站用户上传头像：后端保存的是原始上传图（普遍 1000px 以上），
 *     天然大于任何头像显示尺寸，再改尺寸只会损失画质，因此原样返回。
 *  3. 站点默认头像：public/images 下预生成了 180 / 360 / 540 三档 webp。
 */

// 支持 s 参数指定正方形边长的服务
const SIZED_HOSTS = ['gravatar.com', 'cravatar.cn', 'weavatar.com', 'libravatar.org']

// Gravatar 官方上限 2048，头像最大显示不超过 200px，640 足够且不会拖慢加载
const MAX_SIZE = 640

function toUrl(url) {
  if (!url || typeof url !== 'string') return null
  const base = typeof location === 'undefined' ? 'https://jsnws.com' : location.origin
  try {
    return new URL(url, base)
  } catch (e) {
    return null
  }
}

function clampSize(size) {
  const n = Math.round(Number(size) || 0)
  if (n < 1) return 1
  return n > MAX_SIZE ? MAX_SIZE : n
}

// 该地址是否能通过 URL 参数调整返回尺寸
function canResize(url) {
  const u = toUrl(url)
  if (!u || (u.protocol !== 'https:' && u.protocol !== 'http:')) {
    return false
  }
  const host = u.hostname.toLowerCase()
  return SIZED_HOSTS.some((h) => host === h || host.endsWith('.' + h))
}

// 把 Gravatar 类地址的 s 参数改成 size 边长，其它地址原样返回
function withSize(url, size) {
  if (!canResize(url)) {
    return url
  }
  const u = toUrl(url)
  u.searchParams.set('s', String(clampSize(size)))
  return u.toString()
}

/** 不写 srcset 时的单一地址：按 3x 取，保证高分屏不放大 */
function src(url, cssSize, dpr = 3) {
  if (!url) {
    return url
  }
  return withSize(url, clampSize(cssSize) * dpr)
}

// 站点默认头像：658×652 原图派生，1x/2x/3x 对应 180/360/540
const DEFAULT_AVATAR = '/images/default-avatar-360.webp'
const DEFAULT_AVATAR_SRCSET =
  '/images/default-avatar-180.webp 1x, /images/default-avatar-360.webp 2x, /images/default-avatar-540.webp 3x'

// 历史数据里的默认头像仍是低分辨率单图，命中后改用高清多档
const DEFAULT_AVATAR_PATTERN = /\/images\/default-avatar(?:-\d+)?\.(?:webp|jpe?g|png)(?:[?#].*)?$/i

function isDefaultAvatar(url) {
  return typeof url === 'string' && DEFAULT_AVATAR_PATTERN.test(url)
}

/**
 * 生成 srcset（1x / 2x / 3x 三档）。
 * 默认头像使用预生成的三档；不支持改尺寸的地址返回空串，调用方保留原 src 即可。
 */
function srcSet(url, cssSize) {
  if (isDefaultAvatar(url)) {
    return DEFAULT_AVATAR_SRCSET
  }
  if (!canResize(url)) {
    return ''
  }
  const base = clampSize(cssSize)
  return [1, 2, 3]
    .map((dpr) => `${withSize(url, base * dpr)} ${dpr}x`)
    .join(', ')
}

export default {
  src,
  srcSet,
  withSize,
  canResize,
  DEFAULT_AVATAR,
  DEFAULT_AVATAR_SRCSET
}
