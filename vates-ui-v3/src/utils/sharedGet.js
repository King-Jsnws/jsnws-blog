/**
 * 同一 GET 接口的共享请求：并发调用复用同一个 Promise，短时间内重复调用直接复用结果。
 * 用于同一个页面里多个组件各自需要同一份公开数据（如访客汇总、更新日志）的场景，
 * 避免一个页面把同一接口请求多次。
 */
const inflight = new Map()
const resolved = new Map()
const DEFAULT_TTL = 15000

export function sharedGet(http, url, ttl = DEFAULT_TTL) {
  const now = Date.now()
  const hit = resolved.get(url)
  if (hit && now - hit.time < ttl) {
    return Promise.resolve(hit.res)
  }
  const pending = inflight.get(url)
  if (pending) {
    return pending
  }
  const request = http.get(url)
    .then((res) => {
      inflight.delete(url)
      resolved.set(url, {time: Date.now(), res})
      return res
    })
    .catch((error) => {
      inflight.delete(url)
      throw error
    })
  inflight.set(url, request)
  return request
}
