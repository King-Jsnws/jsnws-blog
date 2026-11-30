/**
 * 把非首屏必需的工作排到首帧之后执行。
 * 以 PerformanceObserver 观测 first-contentful-paint，确保浏览器已经画出首屏内容后才发请求；
 * 不支持 paint 观测或长时间无内容时，最多等 300ms 兜底，避免任务一直不执行。
 */
let firstPaintPromise = null

function waitFirstContentfulPaint() {
  if (firstPaintPromise) {
    return firstPaintPromise
  }
  firstPaintPromise = new Promise((resolve) => {
    let done = false
    const finish = () => {
      if (done) {
        return
      }
      done = true
      resolve()
    }
    try {
      const paints = performance.getEntriesByType('paint')
      if (paints.some((entry) => entry.name === 'first-contentful-paint')) {
        finish()
        return
      }
      const observer = new PerformanceObserver((list) => {
        if (list.getEntries().some((entry) => entry.name === 'first-contentful-paint')) {
          observer.disconnect()
          finish()
        }
      })
      observer.observe({type: 'paint', buffered: true})
    } catch (e) {
      // 老浏览器不支持 paint 观测时直接走兜底
    }
    setTimeout(finish, 300)
  })
  return firstPaintPromise
}

export function afterFirstPaint(fn) {
  if (typeof fn !== 'function') {
    return
  }
  if (typeof document !== 'undefined' && document.visibilityState === 'hidden') {
    setTimeout(fn, 300)
    return
  }
  waitFirstContentfulPaint().then(() => {
    // 让出当前任务，确保首帧已经提交
    setTimeout(fn, 0)
  })
}
