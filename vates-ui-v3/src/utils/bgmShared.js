import { reactive } from 'vue'

/**
 * 全站唯一的播放状态镜像 + 控制句柄。
 *
 * 真正的 <audio> 与 WebAudio 图只存在于右下角悬浮播放器（FloatingMusicPlayer）里，
 * 音乐页 /music 只读这份状态、并通过 controller 调它的方法，
 * 所以无论从哪个入口操作，都只有一个音源在响，切页也不会重建播放器。
 */
export const bgmState = reactive({
  ready: false,
  tracks: [],
  index: 0,
  track: {},
  playing: false,
  currentTime: 0,
  duration: 0,
  volume: 45,
  muted: false,
  lyricLines: [],
  lyricIndex: -1,
  // 播放模式三态：list 列表循环 / one 单曲循环 / random 随机播放
  playMode: 'list'
})

let controller = null

/** 悬浮播放器挂载时注册自己，音乐页据此拿到播放/切歌/拖动等能力 */
export function registerBgmController(instance) {
  controller = instance
  if (instance && typeof instance.syncSharedState === 'function') {
    instance.syncSharedState()
  }
}

/** 悬浮播放器卸载（例如进入后台）时解除注册，避免持有已销毁实例 */
export function unregisterBgmController(instance) {
  if (controller === instance) {
    controller = null
    bgmState.ready = false
  }
}

export function bgmController() {
  return controller
}
