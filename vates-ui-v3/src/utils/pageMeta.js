/**
 * 页面元信息：路由标题与描述的唯一来源。
 *
 * - 运行时：router.afterEach 调 applyDocumentMeta，保证每个路由都写 document.title 与 description，
 *   并同步 og:title / og:description / og:url；
 * - 构建时：scripts/gen-static-shells.js 读同一份 src/assets/data/page-meta.json，
 *   为静态路由生成带正确标题/描述的 index.html 副本，爬虫不必执行 JS 也能拿到标题。
 *
 * 标题统一按「页面名 · 标签页标题」拼接，首页只用标签页标题；标签页标题来自后台
 * 「网站设置」的 tabTitle，未配置时回落到站点名称（见 utils/siteBrand.js）。
 */
import pageMeta from "../assets/data/page-meta.json";
import { resolveSiteTabTitle } from "./siteBrand";

/** 去掉非根路径末尾的斜杠：/about/ 与 /about 视为同一页，避免标题表匹配不到退化成站点名 */
function normalizePath(path) {
  if (!path) {
    return "/";
  }
  const trimmed = String(path).replace(/\/+$/, "");
  return trimmed === "" ? "/" : trimmed;
}

/** 取路由对应的元信息：优先精确路径，其次路由名（动态路由如 /article/:slug） */
export function resolvePageMeta(route) {
  if (!route) {
    return {};
  }
  return pageMeta.pages[normalizePath(route.path)] || pageMeta.names[route.name] || {};
}

/** 拼最终标题：首页/无条目用标签页标题，其余为「页面名 · 标签页标题」 */
export function resolvePageTitle(route, webInfo) {
  const base = resolveSiteTabTitle(webInfo) || pageMeta.site.title;
  const page = resolvePageMeta(route);
  if (!page.title || normalizePath(route && route.path) === "/") {
    return base;
  }
  return page.title + " · " + base;
}

/** 改写入已存在的 meta 标签，匹配不到就补一个，避免重复标签 */
function setMeta(selector, attr, value) {
  if (typeof document === "undefined" || !value) {
    return;
  }
  let tag = document.head.querySelector(selector);
  if (!tag) {
    tag = document.createElement("meta");
    const matched = selector.match(/\[([\w:-]+)="([^"]+)"\]/);
    if (!matched) {
      return;
    }
    tag.setAttribute(matched[1], matched[2]);
    document.head.appendChild(tag);
  }
  tag.setAttribute(attr, value);
}

/**
 * 路由切换后同步浏览器标题与分享信息。
 * webInfo 变化（后台改了标签页标题）时，布局组件也用当前路由再调一次。
 */
export function applyDocumentMeta(route, webInfo) {
  if (typeof document === "undefined" || !route || !route.name) {
    // 首帧时路由可能还没解析完（START_LOCATION 只有 path="/"、没有 name），
    // 此时不能写标题，否则会把首屏 HTML 里的路由标题覆盖成站点标题
    return;
  }
  const page = resolvePageMeta(route);
  const title = resolvePageTitle(route, webInfo);
  const description = page.description || pageMeta.site.description;
  document.title = title;
  setMeta('meta[name="description"]', "content", description);
  setMeta('meta[property="og:title"]', "content", title);
  setMeta('meta[property="og:description"]', "content", description);
  setMeta('meta[property="og:url"]', "content", pageMeta.ogUrl + normalizePath(route.path));
}
