/**
 * 公开文章接口：分页拉全量文章
 * 归档、图谱页面都需要完整文章列表，这里统一封装，
 * 逐页请求直到达到 total 或没有更多数据。
 *
 * 默认走轻量接口（不返回正文，只带字数统计），避免把这些页面的统计需求
 * 变成"下载整站文章正文"；需要正文时传 {full: true}。
 *
 * 同一份数据在 15 秒内复用，并发请求复用同一个 Promise：
 * 归档/分类/图谱/关于等页面以及侧栏经常连续切换，避免重复拉取。
 */
const CACHE_TTL = 15000
const cache = new Map()
const inflight = new Map()

export function fetchAllArticles(http, constant, options = {}) {
  const size = options.size || 100
  const maxPage = options.maxPage || 20
  const url = constant.baseURL + (options.full ? '/article/listArticle' : '/article/listArticleBrief')
  const key = url + '|' + size + '|' + maxPage

  const hit = cache.get(key)
  if (hit && Date.now() - hit.at < CACHE_TTL) {
    return Promise.resolve(hit.articles.slice())
  }
  const pending = inflight.get(key)
  if (pending) {
    return pending.then((articles) => articles.slice())
  }

  const articles = []

  const loadPage = (current) => {
    return http.post(url, {
      current,
      size,
      total: 0,
      searchKey: '',
      sortId: null,
      labelId: null
    }).then((res) => {
      const data = res && res.data
      if (!data || !Array.isArray(data.records) || data.records.length === 0) {
        return articles
      }
      articles.push(...data.records)
      const total = Number(data.total) || 0
      if (articles.length < total && current < maxPage) {
        return loadPage(current + 1)
      }
      return articles
    })
  }

  const task = loadPage(1).then((list) => {
    cache.set(key, {at: Date.now(), articles: list.slice()})
    return list
  }).finally(() => {
    inflight.delete(key)
  })
  inflight.set(key, task)
  return task.then((list) => list.slice())
}
