// 首屏不需要的第三方脚本按需加载：不再放进 index.html 的 defer 队列，
// 避免这些外链（尤其境外 CDN）拖住入口 JS 执行、把白屏时间拉长。
const pending = {}

export function loadScript(src) {
  if (window.__jsnwsScripts && window.__jsnwsScripts[src]) {
    return Promise.resolve()
  }
  if (pending[src]) {
    return pending[src]
  }
  pending[src] = new Promise((resolve, reject) => {
    const el = document.createElement('script')
    el.src = src
    el.async = true
    el.onload = () => {
      window.__jsnwsScripts = window.__jsnwsScripts || {}
      window.__jsnwsScripts[src] = true
      resolve()
    }
    el.onerror = () => reject(new Error('script load failed: ' + src))
    document.head.appendChild(el)
  })
  return pending[src]
}

// 文章页代码高亮依赖三个库，且 line-numbers 必须在 highlight.js 之后执行
export function ensureHighlightLibs() {
  if (window.hljs && window.ClipboardJS) {
    return Promise.resolve()
  }
  return loadScript('https://cdn.bootcdn.net/ajax/libs/highlight.js/11.2.0/highlight.min.js')
    .then(() => loadScript('https://cdn.bootcdn.net/ajax/libs/highlightjs-line-numbers.js/2.8.0/highlightjs-line-numbers.min.js'))
    .then(() => loadScript('https://cdn.bootcdn.net/ajax/libs/clipboard.js/2.0.8/clipboard.js'))
}
