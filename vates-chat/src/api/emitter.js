/**
 * 极简事件总线：适配层内部使用。
 * on() 返回取消订阅函数，便于组件/Store 卸载时清理。
 */
export function createEmitter() {
  const handlers = new Map()

  function on(type, handler) {
    if (!handlers.has(type)) handlers.set(type, new Set())
    handlers.get(type).add(handler)
    return () => off(type, handler)
  }

  function off(type, handler) {
    const set = handlers.get(type)
    if (!set) return
    set.delete(handler)
    if (!set.size) handlers.delete(type)
  }

  function emit(type, payload) {
    const set = handlers.get(type)
    if (set) {
      for (const handler of [...set]) {
        try {
          handler(payload)
        } catch (error) {
          console.error(`[chat] handler error for "${type}"`, error)
        }
      }
    }
  }

  function clear() {
    handlers.clear()
  }

  return { on, off, emit, clear }
}
