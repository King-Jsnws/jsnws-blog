/**
 * 站点信息（webInfo）的共享请求。
 * 路由守卫与 HomeLayout 都需要同一份 /webInfo/getWebInfo：
 * 并发调用复用同一个 Promise，15 秒内复用上次结果，避免首屏把同一接口请求两次。
 *
 * 维护状态会写入 localStorage（siteMaintenance），守卫下次进入路由时可以同步判断，
 * 不需要在导航前等待接口返回。
 */
import constant from './constant'

const WEB_INFO_URL = constant.baseURL + '/webInfo/getWebInfo'
const MAINTENANCE_KEY = 'siteMaintenance'
const DEFAULT_TTL = 15000

let inflight = null
let latest = null

function persistMaintenance(on) {
  try {
    localStorage.setItem(MAINTENANCE_KEY, JSON.stringify({on: !!on, at: Date.now()}))
  } catch (e) {
    // localStorage 不可用时只影响下次首帧判断，不影响本次请求
  }
}

/**
 * 拉取站点信息：并发共享 + 短时缓存。
 * 返回后端 Result.data（站点信息对象）。
 */
export function fetchWebInfo(ttl = DEFAULT_TTL) {
  if (latest && Date.now() - latest.at < ttl) {
    return Promise.resolve(latest.data)
  }
  if (inflight) {
    return inflight
  }
  inflight = fetch(WEB_INFO_URL)
    .then((res) => res.json())
    .then((json) => {
      const data = json && json.data ? json.data : null
      if (data) {
        latest = {data, at: Date.now()}
        if (typeof data.status === 'boolean') {
          persistMaintenance(data.status === false)
        }
      }
      inflight = null
      return data
    })
    .catch((error) => {
      inflight = null
      throw error
    })
  return inflight
}

/**
 * 同步读取维护状态：
 * - true  维护中
 * - false 正常
 * - null  没有任何本地依据（首次访问或清过缓存），需要等接口确认
 * 优先用守卫写入的状态，其次回退到 store 持久化的站点信息。
 */
export function readMaintenanceFlag() {
  try {
    const raw = localStorage.getItem(MAINTENANCE_KEY)
    if (raw) {
      const cached = JSON.parse(raw)
      if (cached && typeof cached.on === 'boolean') {
        return cached.on
      }
    }
  } catch (e) {
    // 缓存格式异常时继续用站点信息兜底
  }
  try {
    const info = JSON.parse(localStorage.getItem('webInfo') || 'null')
    if (info && typeof info.status === 'boolean') {
      return info.status === false
    }
  } catch (e) {
    // 忽略格式异常，按「未知」处理
  }
  return null
}
