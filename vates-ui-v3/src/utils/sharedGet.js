/**
 * 同一 GET 接口的共享请求：并发调用复用同一个 Promise，短时间内重复调用直接复用结果。
 * 用于同一个页面里多个组件各自需要同一份公开数据（如访客汇总、更新日志）的场景，
 * 避免一个页面把同一接口请求多次。
 */
const inflight = new Map()
const resolved = new Map()
const DEFAULT_TTL = 15000

export function sharedGet(http, url, params = {}, ttl = DEFAULT_TTL) {
  const now = Date.now()
  // 同一接口不同参数（如分页 pageNum/pageSize）必须分开缓存，否则会拿到别的页的数据
  const key = Object.keys(params || {}).length ? url + "?" + JSON.stringify(params) : url
  const hit = resolved.get(key)
  if (hit && now - hit.time < ttl) {
    return Promise.resolve(hit.res)
  }
  const pending = inflight.get(key)
  if (pending) {
    return pending
  }
  const request = http.get(url, params)
    .then((res) => {
      inflight.delete(key)
      resolved.set(key, {time: Date.now(), res})
      return res
    })
    .catch((error) => {
      inflight.delete(key)
      throw error
    })
  inflight.set(key, request)
  return request
}
