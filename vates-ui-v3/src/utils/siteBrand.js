/**
 * 站点品牌信息：前台导航、后台侧栏、后台头部与浏览器标题共用同一套取值规则，
 * 避免各处写死站名/LOGO。数据源统一为 store.state.webInfo（后台「网站设置」）。
 */
const FALLBACK_NAME = 'Vates'

function isEmpty(value) {
  return value === undefined || value === null || String(value).trim() === ''
}

/** 站点名称：网站名称 → 网站标题 → 通用名 */
export function resolveSiteName(webInfo = {}) {
  if (!isEmpty(webInfo.webName)) {
    return String(webInfo.webName).trim()
  }
  const title = Array.isArray(webInfo.webTitle) ? webInfo.webTitle.join('') : webInfo.webTitle
  return isEmpty(title) ? FALLBACK_NAME : String(title).trim()
}

/** 站点头像地址（后台「网站设置 → 头像」）：未配置时返回空串，由调用方回退首字母 */
export function resolveSiteAvatar(webInfo = {}) {
  return isEmpty(webInfo.avatar) ? '' : String(webInfo.avatar).trim()
}

/** 头像回退：取站点名称首字母，名称缺失时用 V */
export function resolveSiteInitial(webInfo = {}) {
  const name = resolveSiteName(webInfo)
  return name ? name.charAt(0).toUpperCase() : 'V'
}

/** 浏览器标签页标题：独立配置的标签页标题 → 站点名称 */
export function resolveSiteTabTitle(webInfo = {}) {
  if (!isEmpty(webInfo.tabTitle)) {
    return String(webInfo.tabTitle).trim()
  }
  return resolveSiteName(webInfo)
}

/** 品牌跳转链接：后台「友链管理 → 本站友链信息 → 站点链接」，未配置时返回空串 */
export function resolveSiteHomeUrl(sysConfig = {}) {
  const raw = isEmpty(sysConfig.friendUrl) ? '' : String(sysConfig.friendUrl).trim()
  return /^https?:\/\//i.test(raw) ? raw : ''
}
