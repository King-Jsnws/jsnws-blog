/**
 * 全站背景图选取规则：后台明确指定的背景图优先（默认图视为未配置），
 * 其次从资源管理「随机背景」分类（type=randomBackground）的已启用资源里随机取一张，
 * 最后回退本地默认图。随机背景与文章封面使用的「随机封面」（randomCover）互不影响。
 */
export const DEFAULT_BACKGROUND = '/images/home-default-bg.webp'

const LEGACY_DEFAULT_BACKGROUND = '/images/home-default-bg.jpg'

// 首页 hero 是否已经展示过一次：本地没有标记即视为首次访问
const HERO_VISITED_KEY = 'vatesHeroBackgroundVisited'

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

/**
 * 首页 hero 背景：首次访问固定展示后台「品牌素材 → 背景图」配置的那张，
 * 之后（刷新/再次进入）才走随机背景。判断是同步的，首帧直接拿到最终图，
 * 不会先渲染随机图再换回默认图。
 */
export function pickHeroBackground(webInfo = {}, fallback = DEFAULT_BACKGROUND) {
  if (hasVisitedHero()) {
    return pickSiteBackground(webInfo, fallback)
  }
  const configured = hasValue(webInfo.backgroundImage) ? normalize(String(webInfo.backgroundImage).trim()) : ''
  return configured || fallback
}

/** 标记首页 hero 已展示过：之后的访问走随机背景 */
export function markHeroVisited() {
  try {
    localStorage.setItem(HERO_VISITED_KEY, '1')
  } catch (e) {
    // 隐私模式等写入失败只会让下次仍显示默认图，不影响本次渲染
  }
}

function hasVisitedHero() {
  try {
    return localStorage.getItem(HERO_VISITED_KEY) === '1'
  } catch (e) {
    return false
  }
}
