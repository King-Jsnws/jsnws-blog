<template>
  <div class="music-page">
    <header class="music-hero">
      <p class="music-eyebrow">MUSIC ROOM</p>
      <h1>冬日音乐屋</h1>
      <p class="music-lead">站内收藏的曲子。与右下角悬浮播放器共用同一个音源，切页不断音。</p>
    </header>

    <!-- 大播放器卡片：布局按参考站规格（封面 256 + 歌词栏 + 底部控制条） -->
    <section class="player-card" aria-label="站内音乐播放器">
      <div class="player-stage">
        <div class="cover-case">
          <div class="cover-disc" :class="{ 'is-playing': state.playing }">
            <img v-if="cover" :src="cover" :alt="title" class="cover-img">
            <span class="cover-sheen" aria-hidden="true"></span>
            <span class="cover-ring" aria-hidden="true"></span>
            <span class="cover-hub" aria-hidden="true"></span>
          </div>
        </div>

        <div class="track-panel">
          <p class="track-tag">NOW PLAYING</p>
          <h2 class="track-title" :title="title">{{ title }}</h2>
          <p class="track-artist" :title="artist">{{ artist }}</p>

          <div ref="lyricBox" class="lyric-box" aria-live="polite">
            <p v-for="(line, i) in state.lyricLines"
               :key="i"
               class="lyric-line"
               :class="{ 'is-active': i === state.lyricIndex }">
              {{ line.text }}
            </p>
            <p v-if="!state.lyricLines.length" class="lyric-empty">
              这首歌暂无歌词，安静地听一会儿吧。
            </p>
          </div>
        </div>
      </div>

      <div class="transport">
        <input class="seek"
               type="range"
               min="0"
               max="100"
               step="0.1"
               :value="percent"
               :style="{ '--seek': percent + '%' }"
               aria-label="播放进度"
               @input="onSeek">

        <div class="transport-row">
          <span class="time">{{ currentText }}<i>/</i>{{ durationText }}</span>

          <div class="controls">
            <button type="button" class="ctrl" title="上一首" aria-label="上一首" @click="prev">
              <svg viewBox="0 0 24 24" aria-hidden="true"><path d="M7 5v14M19 5l-9 7 9 7z" fill="currentColor"/></svg>
            </button>
            <button type="button"
                    class="ctrl play"
                    :class="{ 'is-playing': state.playing }"
                    :title="state.playing ? '暂停' : '播放'"
                    :aria-label="state.playing ? '暂停' : '播放'"
                    @click="toggle">
              <svg v-if="!state.playing" viewBox="0 0 24 24" aria-hidden="true"><path d="M8 5l11 7-11 7z" fill="currentColor"/></svg>
              <svg v-else viewBox="0 0 24 24" aria-hidden="true"><path d="M7 5h4v14H7zM13 5h4v14h-4z" fill="currentColor"/></svg>
            </button>
            <button type="button" class="ctrl" title="下一首" aria-label="下一首" @click="next">
              <svg viewBox="0 0 24 24" aria-hidden="true"><path d="M17 5v14M5 5l9 7-9 7z" fill="currentColor"/></svg>
            </button>
          </div>

          <div class="volume">
            <button type="button" class="ctrl mute" :title="muted ? '取消静音' : '静音'"
                    :aria-label="muted ? '取消静音' : '静音'" @click="toggleMute">
              <svg v-if="!muted && volumeValue > 0" viewBox="0 0 24 24" aria-hidden="true">
                <path d="M4 9v6h4l5 4V5L8 9H4z" fill="currentColor"/>
                <path d="M16 8.5a5 5 0 0 1 0 7" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round"/>
              </svg>
              <svg v-else viewBox="0 0 24 24" aria-hidden="true">
                <path d="M4 9v6h4l5 4V5L8 9H4z" fill="currentColor"/>
                <path d="M16 9.5l4 5M20 9.5l-4 5" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round"/>
              </svg>
            </button>
            <input class="volume-range"
                   type="range"
                   min="0"
                   max="100"
                   step="1"
                   :value="volumeValue"
                   :style="{ '--vol': volumeValue + '%' }"
                   aria-label="音量"
                   @input="onVolume">
          </div>
        </div>
      </div>
    </section>

    <!-- 曲目列表：与悬浮播放器共用同一份 tracks 与当前索引 -->
    <section class="playlist-card" aria-label="曲目列表">
      <header class="playlist-head">
        <h3>曲目列表</h3>
        <span class="playlist-count">{{ state.tracks.length }} 首 · 站内音乐</span>
      </header>

      <ul class="playlist">
        <li v-for="(item, i) in state.tracks"
            :key="item.id || i"
            class="playlist-item"
            :class="{ 'is-active': i === state.index }"
            @click="selectTrack(i)">
          <span class="pl-index">{{ pad(i + 1) }}</span>
          <img v-if="item.cover" class="pl-cover" :src="item.cover" :alt="item.title">
          <span v-else class="pl-cover pl-cover--empty" aria-hidden="true"></span>
          <span class="pl-meta">
            <span class="pl-name" :title="item.title">{{ item.title }}</span>
            <span class="pl-artist" :title="item.artist">{{ item.artist }}</span>
          </span>
          <span class="pl-state">
            <template v-if="i === state.index && state.playing">
              <i class="pl-bar" aria-hidden="true"></i>
              播放中
            </template>
          </span>
        </li>
        <li v-if="!state.tracks.length" class="playlist-empty">
          站内还没有音乐，播放器正在使用内置合成曲。
        </li>
      </ul>
    </section>

    <p class="music-foot">播放、切歌、进度与音量都会实时同步到右下角悬浮播放器。</p>
  </div>
</template>

<script>
  import { bgmController, bgmState } from '../utils/bgmShared'

  export default {
    name: 'MusicView',

    data() {
      return {
        state: bgmState
      }
    },

    computed: {
      track() {
        return this.state.track || {}
      },

      title() {
        return this.track.title || '暂无曲目'
      },

      artist() {
        return this.track.artist || '本站音乐'
      },

      cover() {
        return this.track.cover || ''
      },

      percent() {
        const total = this.state.duration
        if (!total) {
          return 0
        }
        return Math.min(100, Math.max(0, (this.state.currentTime / total) * 100))
      },

      currentText() {
        return this.formatTime(this.state.currentTime)
      },

      durationText() {
        return this.formatTime(this.state.duration)
      },

      volumeValue() {
        return this.state.muted ? 0 : this.state.volume
      },

      muted() {
        return this.state.muted
      }
    },

    watch: {
      // 歌词高亮行变化时把当前行滚到可视区域中间
      'state.lyricIndex'() {
        this.centerActiveLyric()
      }
    },

    methods: {
      pad(value) {
        return String(value).padStart(2, '0')
      },

      formatTime(seconds) {
        const total = Math.max(0, Math.floor(Number(seconds) || 0))
        const minutes = Math.floor(total / 60)
        const rest = total % 60
        return this.pad(minutes) + ':' + this.pad(rest)
      },

      // 所有操作都转交给悬浮播放器：页面只负责展示，不持有第二个 audio
      toggle() {
        const player = bgmController()
        if (player) {
          player.togglePlay()
        }
      },

      prev() {
        const player = bgmController()
        if (player) {
          player.prev()
        }
      },

      next() {
        const player = bgmController()
        if (player) {
          player.next()
        }
      },

      selectTrack(index) {
        const player = bgmController()
        if (player && index !== this.state.index) {
          player.selectTrack(index, true)
          return
        }
        if (player && !this.state.playing) {
          player.togglePlay()
        }
      },

      toggleMute() {
        const player = bgmController()
        if (player) {
          player.toggleMute()
        }
      },

      onSeek(event) {
        const player = bgmController()
        if (player) {
          player.seekPercent(Number(event.target.value) || 0)
        }
      },

      onVolume(event) {
        const player = bgmController()
        if (player) {
          player.setVolumeValue(Number(event.target.value) || 0)
        }
      },

      centerActiveLyric() {
        const box = this.$refs.lyricBox
        if (!box) {
          return
        }
        const active = box.querySelector('.lyric-line.is-active')
        if (!active) {
          return
        }
        const top = active.offsetTop - box.clientHeight / 2 + active.clientHeight / 2
        box.scrollTo({top: Math.max(0, top), behavior: 'smooth'})
      }
    }
  }
</script>

<style scoped>
  /* 页面级大播放器：尺寸取自参考站实测（卡片 1104×654 / 封面 256 / 歌词栏 288） */
  .music-page {
    --mp-text: #0c2340;
    --mp-text-2: #35587c;
    --mp-muted: #5a7fa3;
    --mp-card-bg: rgba(255, 255, 255, 0.72);
    --mp-card-border: rgba(255, 255, 255, 0.65);
    --mp-inner-bg: rgba(244, 250, 255, 0.72);
    --mp-accent: #0ea5e9;
    --mp-accent-2: #38bdf8;
    --mp-accent-3: #f472b6;
    max-width: 1160px;
    margin: 0 auto;
    padding: 104px 16px 120px;
  }

  :global(html.dark) .music-page {
    --mp-text: #e8f4ff;
    --mp-text-2: #b7d4ec;
    --mp-muted: #8fb2cd;
    --mp-card-bg: rgba(13, 34, 54, 0.72);
    --mp-card-border: rgba(103, 232, 249, 0.22);
    --mp-inner-bg: rgba(9, 26, 42, 0.55);
  }

  .music-hero {
    margin-bottom: 28px;
    text-align: center;
  }

  .music-eyebrow {
    margin: 0 0 8px;
    font-size: 11px;
    font-weight: 600;
    letter-spacing: 0.24em;
    color: var(--mp-accent);
  }

  .music-hero h1 {
    margin: 0;
    font-size: 30px;
    font-weight: 700;
    letter-spacing: -0.5px;
    color: var(--mp-text);
  }

  .music-lead {
    margin: 10px 0 0;
    font-size: 13px;
    line-height: 1.8;
    color: var(--mp-text-2);
  }

  /* ---------- 大播放器卡片 ---------- */
  .player-card {
    width: 100%;
    max-width: 1104px;
    min-height: 654px;
    margin: 0 auto;
    padding: 34px 38px 26px;
    border: 1px solid var(--mp-card-border);
    border-radius: 35px;
    background: var(--mp-card-bg);
    box-shadow: 0 28px 85px -22px rgba(14, 165, 233, 0.42),
      inset 0 1px 0 rgba(255, 255, 255, 0.85);
    backdrop-filter: blur(14px) saturate(150%);
    -webkit-backdrop-filter: blur(14px) saturate(150%);
    display: flex;
    flex-direction: column;
    justify-content: space-between;
  }

  .player-stage {
    display: grid;
    grid-template-columns: 256px minmax(0, 1fr);
    gap: 34px;
    align-items: start;
  }

  /* 封面/CD：256 见方、圆角 26，播放时缓慢自转 */
  .cover-case {
    width: 256px;
    height: 256px;
    border-radius: 26px;
    border: 2px solid rgba(255, 255, 255, 0.85);
    background: linear-gradient(150deg, #dff3ff, #bfe4ff);
    box-shadow: 0 24px 54px -16px rgba(14, 165, 233, 0.42),
      inset 0 1px 1px rgba(255, 255, 255, 0.95);
    overflow: hidden;
  }

  .cover-disc {
    position: relative;
    width: 100%;
    height: 100%;
    animation: mp-spin 26s linear infinite;
    animation-play-state: paused;
  }

  .cover-disc.is-playing {
    animation-play-state: running;
  }

  .cover-img {
    width: 100%;
    height: 100%;
    object-fit: cover;
    display: block;
  }

  .cover-sheen,
  .cover-ring,
  .cover-hub {
    position: absolute;
    pointer-events: none;
  }

  .cover-sheen {
    inset: 0;
    background: linear-gradient(140deg, rgba(255, 255, 255, 0.55), rgba(255, 255, 255, 0) 42%);
  }

  .cover-ring {
    inset: 22%;
    border: 1px solid rgba(255, 255, 255, 0.45);
    border-radius: 999px;
  }

  .cover-hub {
    top: 50%;
    left: 50%;
    width: 26px;
    height: 26px;
    margin: -13px 0 0 -13px;
    border-radius: 999px;
    background: rgba(255, 255, 255, 0.9);
    box-shadow: 0 0 0 6px rgba(255, 255, 255, 0.25);
  }

  @keyframes mp-spin {
    to {
      transform: rotate(360deg);
    }
  }

  .track-panel {
    min-width: 0;
  }

  .track-tag {
    margin: 2px 0 8px;
    font-size: 10px;
    font-weight: 600;
    letter-spacing: 0.22em;
    color: var(--mp-accent);
  }

  .track-title {
    margin: 0;
    font-size: 26px;
    font-weight: 700;
    line-height: 1.35;
    letter-spacing: -0.3px;
    color: var(--mp-text);
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  .track-artist {
    margin: 6px 0 0;
    font-size: 13px;
    color: var(--mp-text-2);
  }

  /* 歌词栏：高 288、上下渐隐，当前行放大高亮 */
  .lyric-box {
    position: relative;
    height: 288px;
    margin-top: 18px;
    padding: 72px 4px;
    overflow-y: auto;
    scrollbar-width: none;
    -webkit-mask-image: linear-gradient(180deg, transparent, #000 18%, #000 82%, transparent);
    mask-image: linear-gradient(180deg, transparent, #000 18%, #000 82%, transparent);
  }

  .lyric-box::-webkit-scrollbar {
    display: none;
  }

  .lyric-line {
    margin: 0 0 16px;
    font-size: 13px;
    line-height: 1.7;
    font-weight: 500;
    /* 非当前行：浅色玻璃卡片上要能看清，取 #8fa3b8 中灰蓝，不再叠 opacity */
    color: #8fa3b8;
    opacity: 1;
    transition: transform 0.5s cubic-bezier(0.22, 1, 0.36, 1),
      opacity 0.5s ease, color 0.5s ease, font-size 0.5s ease;
  }

  .lyric-line.is-active {
    font-size: 17px;
    font-weight: 600;
    color: var(--mp-accent);
    opacity: 1;
    transform: scale(1.03);
    transform-origin: left center;
  }

  .lyric-empty {
    margin: 0;
    font-size: 13px;
    line-height: 1.8;
    color: var(--mp-muted);
  }

  /* ---------- 底部控制条 ---------- */
  .transport {
    margin-top: 22px;
  }

  .seek {
    -webkit-appearance: none;
    appearance: none;
    width: 100%;
    height: 6px;
    border-radius: 999px;
    background: linear-gradient(90deg,
      var(--mp-accent-2) 0,
      #67e8f9 calc(var(--seek) * 0.6),
      var(--mp-accent-3) var(--seek),
      rgba(148, 197, 226, 0.35) var(--seek));
    outline: none;
    cursor: pointer;
  }

  .seek::-webkit-slider-thumb {
    -webkit-appearance: none;
    width: 12px;
    height: 12px;
    border-radius: 999px;
    background: #fff;
    box-shadow: 0 2px 6px rgba(14, 165, 233, 0.55);
    cursor: pointer;
  }

  .seek::-moz-range-thumb {
    width: 12px;
    height: 12px;
    border: 0;
    border-radius: 999px;
    background: #fff;
    box-shadow: 0 2px 6px rgba(14, 165, 233, 0.55);
  }

  .transport-row {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 16px;
    margin-top: 14px;
  }

  .time {
    font-size: 12px;
    font-variant-numeric: tabular-nums;
    color: var(--mp-text-2);
    white-space: nowrap;
  }

  .time i {
    margin: 0 4px;
    font-style: normal;
    opacity: 0.5;
  }

  .controls {
    display: flex;
    align-items: center;
    gap: 14px;
  }

  .ctrl {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    width: 36px;
    height: 36px;
    padding: 0;
    border: 1px solid rgba(255, 255, 255, 0.7);
    border-radius: 999px;
    background: rgba(255, 255, 255, 0.6);
    color: var(--mp-text-2);
    cursor: pointer;
    transition: transform 0.18s ease, color 0.18s ease, background 0.18s ease;
  }

  .ctrl svg {
    width: 16px;
    height: 16px;
  }

  .ctrl:hover {
    color: var(--mp-accent);
    background: rgba(255, 255, 255, 0.85);
    transform: translateY(-1px);
  }

  .ctrl.play {
    width: 48px;
    height: 48px;
    border: 0;
    background: linear-gradient(135deg, #0ea5e9, #38bdf8 55%, #6366f1);
    color: #fff;
    box-shadow: 0 10px 28px -6px rgba(14, 165, 233, 0.68);
  }

  .ctrl.play svg {
    width: 20px;
    height: 20px;
  }

  .ctrl.play:hover {
    background: linear-gradient(135deg, #0ea5e9, #38bdf8 55%, #6366f1);
    color: #fff;
  }

  .volume {
    display: flex;
    align-items: center;
    gap: 8px;
  }

  .ctrl.mute {
    width: 30px;
    height: 30px;
    border-color: transparent;
    background: transparent;
  }

  .volume-range {
    -webkit-appearance: none;
    appearance: none;
    width: 128px;
    height: 6px;
    border-radius: 999px;
    background: linear-gradient(90deg,
      var(--mp-accent-2) var(--vol),
      rgba(148, 197, 226, 0.35) var(--vol));
    outline: none;
    cursor: pointer;
  }

  .volume-range::-webkit-slider-thumb {
    -webkit-appearance: none;
    width: 12px;
    height: 12px;
    border-radius: 999px;
    background: #fff;
    box-shadow: 0 2px 6px rgba(14, 165, 233, 0.5);
  }

  .volume-range::-moz-range-thumb {
    width: 12px;
    height: 12px;
    border: 0;
    border-radius: 999px;
    background: #fff;
  }

  /* ---------- 曲目列表 ---------- */
  .playlist-card {
    max-width: 1104px;
    margin: 22px auto 0;
    padding: 20px 24px 12px;
    border: 1px solid var(--mp-card-border);
    border-radius: 26px;
    background: var(--mp-inner-bg);
    backdrop-filter: blur(10px) saturate(140%);
    -webkit-backdrop-filter: blur(10px) saturate(140%);
  }

  .playlist-head {
    display: flex;
    flex-wrap: wrap;
    align-items: baseline;
    justify-content: space-between;
    gap: 8px;
    margin-bottom: 10px;
  }

  .playlist-head h3 {
    margin: 0;
    font-size: 15px;
    font-weight: 700;
    color: var(--mp-text);
  }

  .playlist-count {
    font-size: 12px;
    color: var(--mp-muted);
  }

  .playlist {
    margin: 0;
    padding: 0;
    list-style: none;
  }

  .playlist-item {
    display: grid;
    grid-template-columns: 34px 40px minmax(0, 1fr) 76px;
    align-items: center;
    gap: 12px;
    padding: 9px 10px;
    border-radius: 14px;
    cursor: pointer;
    transition: background 0.18s ease;
  }

  .playlist-item:hover {
    background: rgba(255, 255, 255, 0.55);
  }

  .playlist-item.is-active {
    background: rgba(56, 189, 248, 0.14);
  }

  .pl-index {
    font-size: 12px;
    font-variant-numeric: tabular-nums;
    color: var(--mp-muted);
  }

  .pl-cover {
    width: 40px;
    height: 40px;
    border-radius: 10px;
    object-fit: cover;
    display: block;
  }

  .pl-cover--empty {
    background: linear-gradient(150deg, #dff3ff, #bfe4ff);
  }

  .pl-meta {
    display: flex;
    flex-direction: column;
    min-width: 0;
  }

  .pl-name {
    font-size: 13.5px;
    font-weight: 600;
    color: var(--mp-text);
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  .pl-artist {
    margin-top: 2px;
    font-size: 12px;
    color: var(--mp-muted);
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  .pl-state {
    display: inline-flex;
    align-items: center;
    gap: 6px;
    justify-content: flex-end;
    font-size: 12px;
    color: var(--mp-accent);
  }

  .pl-bar {
    width: 8px;
    height: 8px;
    border-radius: 999px;
    background: var(--mp-accent-2);
    box-shadow: 0 0 10px rgba(56, 189, 248, 0.85);
  }

  .playlist-empty {
    padding: 16px 10px 22px;
    font-size: 13px;
    color: var(--mp-muted);
  }

  .music-foot {
    margin: 18px 0 0;
    font-size: 12px;
    text-align: center;
    color: var(--mp-muted);
  }

  /* ---------- 响应式 ---------- */
  @media (max-width: 1024px) {
    .player-card {
      padding: 26px 26px 22px;
      border-radius: 28px;
      min-height: 0;
    }

    .player-stage {
      grid-template-columns: 200px minmax(0, 1fr);
      gap: 24px;
    }

    .cover-case {
      width: 200px;
      height: 200px;
      border-radius: 22px;
    }

    .lyric-box {
      height: 220px;
      padding: 52px 2px;
    }
  }

  @media (max-width: 720px) {
    .music-page {
      /* 底部多留一段：375px 下右下角悬浮胶囊会压住尾部说明文字 */
      padding: 92px 12px 168px;
    }

    .music-foot {
      padding-right: 0;
      padding-bottom: 8px;
      text-align: center;
    }

    .music-hero h1 {
      font-size: 24px;
    }

    .player-card {
      padding: 20px 18px 18px;
      border-radius: 24px;
    }

    .player-stage {
      grid-template-columns: minmax(0, 1fr);
      justify-items: center;
      gap: 18px;
    }

    .cover-case {
      width: 168px;
      height: 168px;
      border-radius: 20px;
    }

    .track-panel {
      width: 100%;
      text-align: center;
    }

    .track-title {
      font-size: 20px;
    }

    .lyric-box {
      height: 180px;
      padding: 40px 2px;
      text-align: center;
    }

    .lyric-line.is-active {
      font-size: 15px;
    }

    .transport-row {
      flex-wrap: wrap;
      justify-content: center;
      gap: 10px;
    }

    .time {
      order: 2;
    }

    .volume {
      order: 3;
    }

    .volume-range {
      width: 96px;
    }

    .playlist-item {
      grid-template-columns: 26px 36px minmax(0, 1fr);
    }

    .pl-state {
      display: none;
    }
  }
</style>
