/**
 * 全站背景图选取规则：后台明确指定的背景图优先（默认图视为未配置），
 * 其次从资源管理「随机背景」分类（type=randomBackground）的已启用资源里随机取一张，
 * 最后回退本地默认图。随机背景与文章封面使用的「随机封面」（randomCover）互不影响。
 */
export const DEFAULT_BACKGROUND = '/images/home-default-bg.webp'

const LEGACY_DEFAULT_BACKGROUND = '/images/home-default-bg.jpg'

function normalize(url) {
  return url === LEGACY_DEFAULT_BACKGROUND ? DEFAULT_BACKGROUND : url
}

function hasValue(value) {
  return value !== undefined && value !== null && String(value).trim() !== ''
}

/** 从后台配置中随机取一张背景图；未配置随机背景时回退到指定背景图/本地默认图 */
export function pickSiteBackground(webInfo = {}, fallback = DEFAULT_BACKGROUND) {
  const backgrounds = Array.isArray(webInfo.randomBackground)
    ? webInfo.randomBackground.filter(hasValue)
    : []
  const configured = hasValue(webInfo.backgroundImage) ? String(webInfo.backgroundImage).trim() : ''

  // 后台明确指定的非默认背景图优先级最高
  if (configured && normalize(configured) !== DEFAULT_BACKGROUND) {
    return normalize(configured)
  }
  if (backgrounds.length) {
    return backgrounds[Math.floor(Math.random() * backgrounds.length)]
  }
  return normalize(configured) || fallback
}
