<template>
  <div class="bgm-dock"
       data-testid="bgm-floating-dock">
    <!-- 全站唯一的音频节点：只创建一次，三态切换只替换它后面的兄弟节点 -->
    <audio ref="audio"
           crossorigin="anonymous"
           preload="metadata"
           @loadedmetadata="onLoadedMetadata"
           @ended="onEnded"
           @error="onAudioError"></audio>

    <!-- 音频加载失败提示：4.2s 自动消失 -->
    <div v-if="toast" class="bgm-toast" role="status">{{ toast }}</div>

    <!-- 展开面板：以右下角为原点向上生长 -->
    <div v-if="mode === 'deck'"
         class="bgm-deck"
         data-testid="bgm-expanded-deck">
      <span class="bgm-dock__gloss bgm-deck__gloss" aria-hidden="true"></span>

      <!-- ① 头部 -->
      <div class="bgm-deck__head">
        <div class="bgm-deck__head-left">
          <span class="bgm-deck__dot" :class="{ 'is-live': playing }" aria-hidden="true"></span>
          <span class="bgm-deck__cd">CD · {{ pad(index + 1) }}/{{ pad(tracks.length) }}</span>
          <button type="button"
                  class="bgm-chip"
                  title="展开本地歌单"
                  @click="togglePlaylist">
            <span>音乐屋</span>
            <svg viewBox="0 0 24 24" width="10" height="10" fill="none" stroke="currentColor"
                 stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
              <path d="M7 17 17 7"></path>
              <path d="M8 7h9v9"></path>
            </svg>
          </button>
        </div>
        <div class="bgm-deck__tools">
          <button type="button"
                  class="bgm-tool bgm-tool--pl"
                  :class="{ 'is-loading': playlistLoading }"
                  :title="'切换歌单（当前：' + playlistLabel + '）'"
                  aria-label="切换歌单"
                  @click="switchPlaylist">
            <svg viewBox="0 0 24 24" width="11" height="11" fill="none" stroke="currentColor"
                 stroke-width="2" aria-hidden="true">
              <circle cx="12" cy="12" r="9"></circle>
              <circle cx="12" cy="12" r="2.6"></circle>
            </svg>
            <span>{{ playlistLabel }}</span>
          </button>
          <button type="button"
                  class="bgm-tool bgm-tool--word"
                  :class="{ 'is-active': lyricsOn }"
                  title="显示 / 收起页面歌词条"
                  aria-label="显示或收起页面歌词条"
                  @click="toggleLyrics">词</button>
          <button type="button"
                  class="bgm-tool bgm-tool--icon"
                  :class="{ 'is-active': playlistOpen }"
                  title="歌单列表"
                  aria-label="展开歌单列表"
                  @click="togglePlaylist">
            <svg viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="currentColor"
                 stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
              <path d="M21 15V6"></path>
              <circle cx="18.5" cy="15.5" r="2.5"></circle>
              <path d="M12 12H3M16 6H3M12 18H3"></path>
            </svg>
          </button>
          <button type="button"
                  class="bgm-tool bgm-tool--icon"
                  title="收起播放器"
                  aria-label="收起播放器"
                  @click="collapse">
            <svg viewBox="0 0 24 24" width="15" height="15" fill="none" stroke="currentColor"
                 stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
              <path d="m6 9 6 6 6-6"></path>
            </svg>
          </button>
        </div>
      </div>

      <!-- ② 封面 + 标题 + 16 段迷你频谱 -->
      <div class="bgm-deck__now">
        <div class="bgm-deck__cover">
          <div class="bgm-deck__disc" :class="{ 'is-playing': playing }">
            <img :src="track.cover" :alt="track.title">
            <span class="bgm-deck__sheen" aria-hidden="true"></span>
            <span class="bgm-deck__ring" aria-hidden="true"></span>
            <span class="bgm-deck__hub" aria-hidden="true"></span>
          </div>
          <span class="bgm-deck__needle" aria-hidden="true"></span>
        </div>
        <div class="bgm-deck__meta">
          <p class="bgm-deck__title" :title="track.title">{{ track.title }}</p>
          <p class="bgm-deck__artist" :title="track.artist">{{ track.artist }}</p>
          <div class="bgm-deck__spectrum" aria-hidden="true">
            <i v-for="(level, i) in levels"
               :key="i"
               :style="{ transform: 'scaleY(' + level + ')' }"></i>
          </div>
        </div>
      </div>

      <!-- ③ 原生 range 进度 -->
      <div class="bgm-deck__progress">
        <input class="bgm-deck__range"
               type="range"
               min="0"
               max="100"
               step="0.5"
               aria-label="播放进度"
               :value="progressPercent"
               @input="onSeek">
        <div class="bgm-deck__times">
          <span>{{ currentText }}</span>
          <span>{{ durationText }}</span>
        </div>
      </div>

      <!-- ④ 上一首 / 播放 / 下一首 + 音量 -->
      <div class="bgm-deck__controls">
        <div class="bgm-deck__transport">
          <button type="button" class="bgm-tbtn" aria-label="上一首" title="上一首" @click="prev">
            <svg viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="currentColor"
                 stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
              <polygon points="19 20 9 12 19 4 19 20"></polygon>
              <line x1="5" x2="5" y1="19" y2="5"></line>
            </svg>
          </button>
          <button type="button"
                  class="bgm-play"
                  :aria-label="loading ? '正在加载音频' : (playing ? '暂停' : '播放')"
                  :title="loading ? '正在加载音频…' : (playing ? '暂停（Alt+P）' : '播放（Alt+P）')"
                  :aria-busy="loading ? 'true' : undefined"
                  @click="togglePlay">
            <svg v-if="loading" class="bgm-spin" viewBox="0 0 24 24" width="16" height="16" fill="none"
                 stroke="currentColor" stroke-width="2.6" stroke-linecap="round">
              <path d="M12 3.2a8.8 8.8 0 1 0 8.8 8.8"></path>
            </svg>
            <svg v-else-if="playing" viewBox="0 0 24 24" width="16" height="16" fill="currentColor" aria-hidden="true">
              <rect x="6" y="4" width="4" height="16" rx="1"></rect>
              <rect x="14" y="4" width="4" height="16" rx="1"></rect>
            </svg>
            <svg v-else viewBox="0 0 24 24" width="16" height="16" fill="currentColor" aria-hidden="true">
              <polygon points="6 3 20 12 6 21 6 3"></polygon>
            </svg>
          </button>
          <button type="button" class="bgm-tbtn" aria-label="下一首" title="下一首" @click="next">
            <svg viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="currentColor"
                 stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
              <polygon points="5 4 15 12 5 20 5 4"></polygon>
              <line x1="19" x2="19" y1="5" y2="19"></line>
            </svg>
          </button>
        </div>
        <div class="bgm-deck__volume">
          <button type="button"
                  class="bgm-vol-btn"
                  :aria-label="muted || volume === 0 ? '取消静音' : '静音'"
                  :title="muted || volume === 0 ? '取消静音' : '静音'"
                  @click="toggleMute">
            <svg v-if="muted || volume === 0" viewBox="0 0 24 24" width="14" height="14" fill="none"
                 stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
              <path d="M11 4.7a.7.7 0 0 0-1.2-.5L6.4 7.6A1.4 1.4 0 0 1 5.4 8H3a1 1 0 0 0-1 1v6a1 1 0 0 0 1 1h2.4a1.4 1.4 0 0 1 1 .4l3.4 3.4a.7.7 0 0 0 1.2-.5z"></path>
              <path d="m16 9 5 6M21 9l-5 6"></path>
            </svg>
            <svg v-else viewBox="0 0 24 24" width="14" height="14" fill="none"
                 stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
              <path d="M11 4.7a.7.7 0 0 0-1.2-.5L6.4 7.6A1.4 1.4 0 0 1 5.4 8H3a1 1 0 0 0-1 1v6a1 1 0 0 0 1 1h2.4a1.4 1.4 0 0 1 1 .4l3.4 3.4a.7.7 0 0 0 1.2-.5z"></path>
              <path d="M16 9a5 5 0 0 1 0 6M19.4 18.4a9 9 0 0 0 0-12.8"></path>
            </svg>
          </button>
          <input type="range"
                 min="0"
                 max="100"
                 step="1"
                 aria-label="音量"
                 :value="volume"
                 @input="onVolume">
          <span>{{ volume }}%</span>
        </div>
      </div>

      <!-- ⑤ 歌单列表 + 定制滚动条 -->
      <div v-show="playlistOpen" class="bgm-deck__listbox">
        <div ref="list" class="bgm-deck__list" @scroll="updateScrollbar">
          <button v-for="(item, i) in tracks"
                  :key="item.id"
                  type="button"
                  class="bgm-deck__row"
                  :class="{ 'is-active': i === index }"
                  @click="selectTrack(i, true)">
            <span class="bgm-deck__row-main">
              <span class="bgm-deck__idx">{{ pad(i + 1) }}</span>
              <span class="bgm-deck__name">{{ item.title }}</span>
            </span>
            <span class="bgm-deck__dur">{{ item.duration }}</span>
          </button>
        </div>
        <div v-if="scrollable" class="bgm-deck__scroll" aria-hidden="true">
          <span class="bgm-deck__scroll-arrow is-up"></span>
          <div class="bgm-deck__scroll-track" @click="onTrackClick">
            <span class="bgm-deck__scroll-thumb"
                  :style="{ height: thumbHeight + 'px', transform: 'translateY(' + thumbTop + 'px)' }"
                  @pointerdown.prevent="startThumbDrag"></span>
          </div>
          <span class="bgm-deck__scroll-arrow is-down"></span>
        </div>
      </div>
    </div>

    <!-- 胶囊 / 纯唱片：同一节点改类，避免重建 -->
    <div v-show="mode !== 'deck'"
         class="bgm-capsule"
         :class="{ 'is-playing': playing, 'is-puck': mode === 'puck' }"
         data-testid="bgm-capsule-dock"
         :aria-busy="loading ? 'true' : undefined">
      <span class="bgm-dock__gloss" aria-hidden="true"></span>
      <div class="bgm-capsule__row">
        <!-- 迷你态：左侧还原箭头（20×28），点箭头回胶囊，点封面仍是播放 / 暂停 -->
        <button v-if="mode === 'puck'"
                type="button"
                class="bgm-capsule__back"
                title="展开为胶囊"
                aria-label="展开为胶囊"
                @click.stop="expandCapsule">
          <svg viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="currentColor"
               stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
            <path d="m15 18-6-6 6-6"></path>
          </svg>
        </button>

        <button type="button"
                class="bgm-disc"
                :aria-label="mode === 'puck' ? '展开为胶囊' : (loading ? '正在加载音频' : (playing ? '暂停' : '播放'))"
                :title="mode === 'puck' ? '展开为胶囊' : (loading ? '正在加载音频…' : (playing ? '暂停（Alt+P）' : '播放（Alt+P）'))"
                @click="onDiscClick">
          <span v-if="playing" class="bgm-disc__glow" aria-hidden="true"></span>
          <span class="bgm-disc__art">
            <img :src="track.cover" :alt="track.title" :class="{ 'is-playing': playing }">
            <span class="bgm-disc__sheen" aria-hidden="true"></span>
            <span class="bgm-disc__ring" aria-hidden="true"></span>
          </span>
          <span class="bgm-disc__toggle" aria-hidden="true">
            <span :class="{ 'is-loading': loading }">
              <!-- 大文件（首播约 5.7s 才出声）先给加载态：立即转圈，出声后换成暂停图标 -->
              <svg v-if="loading" class="bgm-spin" viewBox="0 0 24 24" width="10" height="10" fill="none"
                   stroke="currentColor" stroke-width="3" stroke-linecap="round">
                <path d="M12 3.2a8.8 8.8 0 1 0 8.8 8.8"></path>
              </svg>
              <svg v-else-if="playing" viewBox="0 0 24 24" width="10" height="10" fill="currentColor">
                <rect x="6" y="4" width="4" height="16" rx="1"></rect>
                <rect x="14" y="4" width="4" height="16" rx="1"></rect>
              </svg>
              <svg v-else viewBox="0 0 24 24" width="10" height="10" fill="currentColor" style="margin-left:1px">
                <polygon points="6 3 20 12 6 21 6 3"></polygon>
              </svg>
            </span>
          </span>
        </button>

        <button v-if="mode !== 'puck'"
                type="button"
                class="bgm-capsule__meta"
                title="展开播放器面板"
                @click="openDeck">
          <span class="bgm-capsule__title">{{ track.title }}</span>
          <span class="bgm-capsule__sub">
            <!-- 副行固定「EQ + 文案」：暂停时 EQ 静止 0.25；播放时副行让位给「当前/总时长」 -->
            <span class="bgm-eq" aria-hidden="true">
              <i v-for="(level, i) in eqLevels"
                 :key="i"
                 :style="{ transform: 'scaleY(' + level + ')' }"></i>
            </span>
            <span class="bgm-capsule__tag">{{ capsuleSubText }}</span>
            <!-- 时间只在播放态出现，贴在副行右端、分隔竖线之前；暂停态完全不渲染 -->
            <span v-if="playing" class="bgm-capsule__time">{{ capsuleTimeText }}</span>
          </span>
        </button>

        <div v-if="mode !== 'puck'" class="bgm-capsule__actions">
          <button type="button"
                  class="bgm-capsule__icon-btn bgm-capsule__expand"
                  title="展开歌单与声谱面板"
                  aria-label="展开播放器面板"
                  @click="openDeck">
            <svg viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="currentColor"
                 stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
              <path d="m18 15-6-6-6 6"></path>
            </svg>
          </button>
          <button type="button"
                  class="bgm-capsule__icon-btn bgm-capsule__collapse"
                  title="缩短隐藏文字，仅保留小唱片"
                  aria-label="缩短为迷你唱片"
                  @click.stop="collapseToPuck">
            <svg viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="currentColor"
                 stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
              <path d="m9 18 6-6-6-6"></path>
            </svg>
          </button>
        </div>
      </div>

      <div v-if="playing" class="bgm-capsule__progress" aria-hidden="true">
        <span :style="{ width: progressPercent + '%' }"></span>
      </div>
    </div>

    <!-- 页面级歌词条：点面板「词」浮出，520×38、距底 16，当前行高亮并随进度跳行 -->
    <transition name="bgm-lyric-pop">
      <div v-if="lyricsOn" class="bgm-lyric-bar" role="status" aria-live="polite" aria-label="当前歌词">
        <span class="bgm-lyric-bar__note" aria-hidden="true">♪</span>
        <span class="bgm-lyric-bar__viewport">
          <transition name="bgm-lyric-slide" mode="out-in">
            <span :key="lyricIndex" class="bgm-lyric-bar__line">{{ lyricBarText }}</span>
          </transition>
        </span>
        <span class="bgm-lyric-bar__time">{{ currentText }}/{{ durationText }}</span>
        <span class="bgm-lyric-bar__progress" aria-hidden="true">
          <i :style="{ width: progressPercent + '%' }"></i>
        </span>
      </div>
    </transition>
  </div>
</template>

<script>
  import { BGM_TRACKS, durationToSeconds } from '../../assets/data/bgmTracks'
  import { createBgmSynth } from '../../utils/bgmSynth'
  import { bgmState, registerBgmController, unregisterBgmController } from '../../utils/bgmShared'

  // 收起态持久化：刷新后保持用户上次的胶囊 / 迷你唱片形态
  const MODE_KEY = 'vates-bgm-mode'

  // 播放模式循环顺序：列表循环 → 单曲循环 → 随机播放
  const PLAY_MODE_ORDER = ['list', 'one', 'random']

  // 声场预设：单条链路上的三个 BiquadFilter 同步切换
  const EQ_PRESETS = {
    crystal: {
      label: '冰晶',
      peak: { f: 1000, g: 3.5, q: 1 },
      shelf: { f: 3200, g: 5.5 },
      low: { f: 16000, q: 0.7 }
    },
    hall: {
      label: '雪厅',
      peak: { f: 800, g: 1.2, q: 0.9 },
      shelf: { f: 3000, g: 1.5 },
      low: { f: 9000, q: 0.8 }
    },
    lofi: {
      label: '暖音',
      peak: { f: 900, g: -2.5, q: 1.1 },
      shelf: { f: 2500, g: -4 },
      low: { f: 2400, q: 1.1 }
    }
  }

  // 站内曲目没填封面时沿用兜底歌单的抽象封面，避免 CD 盘面出现破图
  const DEFAULT_COVER = (BGM_TRACKS[0] && BGM_TRACKS[0].cover) || ''

  /**
   * 解析 LRC：支持 [mm:ss]、[mm:ss.x]、[mm:ss.xx]、[mm:ss.xxx]
   * @param {string} text
   * @returns {Array<{time:number,text:string}>}
   */
  function parseLrc(text) {
    if (!text) {
      return []
    }
    const timeRe = /\[(\d{1,3}):(\d{2})(?:[.:](\d{1,3}))?\]/g
    const lines = []
    String(text).split(/\r?\n/).forEach((raw) => {
      const times = []
      let match
      timeRe.lastIndex = 0
      while ((match = timeRe.exec(raw)) !== null) {
        const fraction = match[3] ? Number('0.' + match[3]) : 0
        times.push(Number(match[1]) * 60 + Number(match[2]) + fraction)
      }
      const content = raw.replace(timeRe, '').trim()
      if (!content || !times.length) {
        return
      }
      times.forEach((time) => lines.push({ time, text: content }))
    })
    return lines.sort((a, b) => a.time - b.time)
  }

  export default {
    name: 'FloatingMusicPlayer',

    data() {
      return {
        // 初始为本地合成曲兜底；挂载后优先换成站内音乐列表（/webInfo/listMusic）
        tracks: BGM_TRACKS,
        index: 0,
        // 站内歌单（/webInfo/listPlaylists）；为空时退回全量曲目
        playlists: [],
        playlistIndex: -1,
        playlistLoading: false,
        // capsule | puck | deck
        mode: 'capsule',
        playlistOpen: false,
        playing: false,
        // 点播放到真正出声之间的等待态（43MB WAV 首播约 5.7s），用于立刻给出加载反馈
        loading: false,
        // 播放器固定贴视口右下角（桌面 24/76，≤639 12/86），不再按右侧栏避让
        currentTime: 0,
        duration: 0,
        volume: 45,
        muted: false,
        eq: 'crystal',
        lyricsOn: false,
        // 播放模式：list 列表循环 / one 单曲循环 / random 随机播放
        playMode: 'list',
        // /music 窄屏强制迷你态时记住原形态，离开后还原
        forcedPuck: false,
        modeBeforeForce: '',
        levels: new Array(16).fill(0.16),
        capsuleLevels: new Array(8).fill(0.25),
        lyricLines: [],
        lyricIndex: -1,
        scrollable: false,
        thumbHeight: 0,
        thumbTop: 0,
        toast: '',
        toastTimer: null
      }
    },

    computed: {
      track() {
        return this.tracks[this.index] || this.tracks[0] || {}
      },

      trackSeconds() {
        return durationToSeconds(this.track.duration)
      },

      // 真实音频以 audio.duration 为准，合成曲用配置里的时长
      durationSeconds() {
        return this.duration > 0 ? this.duration : this.trackSeconds
      },

      progressPercent() {
        if (!this.durationSeconds) {
          return 0
        }
        return Math.min(100, Math.max(0, (this.currentTime / this.durationSeconds) * 100))
      },

      currentText() {
        return this.formatTime(this.currentTime)
      },

      // 标题恒为歌名、副行恒为歌手（暂停/播放同一条规则，两行永不重复）；
      // artist 缺失时用「未知歌手」兜底，绝不退回歌名
      capsuleSubText() {
        const track = this.track || {}
        return track.artist || '未知歌手'
      },

      durationText() {
        return this.formatTime(this.durationSeconds)
      },

      // 音柱：播放态 8 条，暂停态保持原来的 4 条
      eqLevels() {
        return this.playing ? this.capsuleLevels : this.capsuleLevels.slice(0, 4)
      },

      // 胶囊播放态时长：当前/总时长（01:23/04:04），随 timeupdate 实时刷新
      capsuleTimeText() {
        return this.currentText + '/' + this.durationText
      },

      // 当前歌单（没有歌单时为空，胶囊显示「全部曲目」）
      currentPlaylist() {
        return this.playlists[this.playlistIndex] || null
      },

      playlistLabel() {
        return (this.currentPlaylist && this.currentPlaylist.name) || '全部曲目'
      },

      currentLyric() {
        const line = this.lyricLines[this.lyricIndex]
        return line ? line.text : ''
      },

      // 歌词条文案：有歌词就一定显示歌词行（前奏未到第一句时显示第一句），
      // 只有整首歌确实没有 LRC 时才显示「纯音乐 · 暂无歌词」
      lyricBarText() {
        if (this.currentLyric) {
          return this.currentLyric
        }
        if (this.lyricLines.length > 0) {
          return this.lyricLines[0].text
        }
        return '纯音乐 · 暂无歌词'
      }
    },

    created() {
      // 以下实例属性不参与响应式，避免音频对象被 Vue 代理
      this.ctx = null
      this.graph = null
      this.analyser = null
      this.spectrumData = null
      this.synth = null
      this.mediaSource = null
      this.mediaSourceBound = false
      this.progressTimer = null
      this.meterRaf = null
      this.lastSynthSeek = 0
      this.stopSharedWatch = null
      this.onKeydown = this.onKeydown.bind(this)
      this.onResize = this.updateScrollbar.bind(this)
      this.onViewportResize = () => {
        this.syncMusicMobileMode()
        this.updateScrollbar()
      }
      // 上次收起到迷你唱片 / 保持胶囊：刷新后沿用，避免每次都弹回完整胶囊
      this.restoreMode()
      this.loadTrack(0)
      // 先用合成曲保证开箱可播，再异步换成站内音乐（失败或为空时保持合成曲）
      this.bootTracks()
    },

    mounted() {
      window.addEventListener('keydown', this.onKeydown)
      window.addEventListener('resize', this.onResize)
      window.addEventListener('resize', this.onViewportResize)
      // 进 /music 窄屏时切成迷你胶囊，离开或拉宽后还原
      this.syncMusicMobileMode()
      // 注册为全站唯一的播放控制器：音乐页 /music 通过它驱动同一个 audio
      registerBgmController(this)
      this.stopSharedWatch = this.$watch(
        () => [this.tracks, this.index, this.playing, this.currentTime, this.duration,
          this.volume, this.muted, this.lyricLines, this.lyricIndex],
        () => this.syncSharedState(),
        { deep: true }
      )
      this.syncSharedState()
      // 首屏即把 <audio> 音量对齐到 UI（默认 45%），避免未点播放前元素音量为 1
      this.$nextTick(() => this.applyVolume())
    },

    beforeUnmount() {
      window.removeEventListener('keydown', this.onKeydown)
      window.removeEventListener('resize', this.onResize)
      window.removeEventListener('resize', this.onViewportResize)
      if (this.stopSharedWatch) {
        this.stopSharedWatch()
        this.stopSharedWatch = null
      }
      unregisterBgmController(this)
      this.pause()
      clearTimeout(this.toastTimer)
      if (this.synth) {
        this.synth.stop()
      }
      if (this.ctx) {
        this.ctx.close().catch(() => {})
        this.ctx = null
        this.graph = null
      }
    },

    watch: {
      // 路由切换（进出 /music）后重新判定窄屏迷你态
      '$route.path'() {
        this.syncMusicMobileMode()
      }
    },

    methods: {
      pad(value) {
        return String(value).padStart(2, '0')
      },

      /** 读取上次的形态：只接受 capsule / puck，deck 属于临时展开态，刷新后从胶囊开始 */
      restoreMode() {
        let saved = ''
        try {
          saved = window.localStorage.getItem(MODE_KEY) || ''
        } catch (e) {
          saved = ''
        }
        this.mode = saved === 'puck' ? 'puck' : 'capsule'
      },

      /** 收起 / 展开后写入 localStorage，刷新仍保持 */
      persistMode() {
        try {
          window.localStorage.setItem(MODE_KEY, this.mode === 'puck' ? 'puck' : 'capsule')
        } catch (e) {
          // 隐私模式下 localStorage 不可写，忽略即可
        }
      },

      /** 把内部播放状态同步到全局镜像，供 /music 页只读渲染 */
      syncSharedState() {
        bgmState.ready = true
        bgmState.tracks = this.tracks
        bgmState.index = this.index
        bgmState.track = this.track
        bgmState.playing = this.playing
        bgmState.currentTime = this.currentTime
        bgmState.duration = this.durationSeconds
        bgmState.volume = this.volume
        bgmState.muted = this.muted
        bgmState.lyricLines = this.lyricLines
        bgmState.lyricIndex = this.lyricIndex
        bgmState.playMode = this.playMode
      },

      /**
       * /music 页窄屏（≤639）：右下角保留常驻迷你胶囊（82×50，图标态），
       * 与桌面胶囊同一份播放状态；离开该页或拉宽视口后还原之前的形态。
       */
      syncMusicMobileMode() {
        if (typeof window === 'undefined') {
          return
        }
        const onMusicPage = Boolean(this.$route && this.$route.path.indexOf('/music') === 0)
        const narrow = window.innerWidth <= 639
        if (onMusicPage && narrow) {
          if (!this.forcedPuck) {
            this.forcedPuck = true
            this.modeBeforeForce = this.mode === 'deck' ? 'capsule' : this.mode
          }
          if (this.mode !== 'puck') {
            this.mode = 'puck'
          }
          return
        }
        if (this.forcedPuck) {
          this.forcedPuck = false
          this.mode = this.modeBeforeForce || 'capsule'
          this.modeBeforeForce = ''
        }
      },

      /** 侧栏音乐卡片「打开播放器」：直接展开悬浮面板，不另起音源 */
      openPanel() {
        this.mode = 'deck'
        this.$nextTick(() => this.updateScrollbar())
      },

      /** 音乐页进度条：按百分比跳转，内部复用同一个 seek 逻辑 */
      seekPercent(percent) {        this.onSeek({ target: { value: percent } })
      },

      /** 音乐页音量条：设置音量后沿用同一个 applyVolume */
      setVolumeValue(value) {
        const next = Number(value)
        if (!Number.isFinite(next)) {
          return
        }
        this.volume = Math.min(100, Math.max(0, next))
        this.applyVolume()
      },

      formatTime(seconds) {
        const total = Math.max(0, Math.floor(Number(seconds) || 0))
        const minutes = Math.floor(total / 60)
        const rest = total % 60
        return this.pad(minutes) + ':' + this.pad(rest)
      },

      loadTrack(nextIndex) {
        this.index = nextIndex
        this.currentTime = 0
        this.duration = durationToSeconds(this.tracks[nextIndex] && this.tracks[nextIndex].duration)
        this.lyricLines = parseLrc(this.tracks[nextIndex] && this.tracks[nextIndex].lyrics)
        this.lyricIndex = -1
        this.levels = new Array(16).fill(0.16)
        this.capsuleLevels = new Array(8).fill(0.25)
      },

      /**
       * 站内音乐优先：/webInfo/listMusic 是公开接口（后端白名单，无需 token）。
       * 带 playlistId 时只取该歌单曲目，不带则取全部曲目。
       * 无歌单、接口失败或该歌单为空时保持当前队列（初始为合成曲），播放器不会变成空壳。
       */
      loadSiteTracks(playlistId) {
        const params = {}
        if (playlistId !== undefined && playlistId !== null) {
          params.playlistId = playlistId
        }
        this.$http.get('/webInfo/listMusic', params)
          .then((res) => {
            const list = this.mapSiteTracks(res && res.data)
            if (!list.length) {
              return
            }
            this.applyQueue(list)
          })
          .catch(() => {
            // 接口异常（离线 / 维护模式）继续用本地合成曲
          })
      },

      /** 启动：先取歌单列表，再取第一个歌单的曲目；没有歌单时退回全量曲目 */
      bootTracks() {
        this.$http.get('/webInfo/listPlaylists')
          .then((res) => {
            const list = this.mapPlaylists(res && res.data)
            if (!list.length) {
              this.loadSiteTracks()
              return
            }
            this.playlists = list
            this.playlistIndex = 0
            this.loadSiteTracks(list[0].id)
          })
          .catch(() => {
            this.loadSiteTracks()
          })
      },

      /** 歌单字段归一：id / name / sort / count，按 sort、id 升序 */
      mapPlaylists(rows) {
        if (!Array.isArray(rows)) {
          return []
        }
        return rows
          .filter(row => row && row.id !== null && row.id !== undefined)
          .map(row => ({
            id: row.id,
            name: String(row.name || '').trim() || '未命名歌单',
            sort: Number(row.sort) || 0,
            count: Number(row.count) || 0
          }))
          .sort((a, b) => a.sort - b.sort || Number(a.id) - Number(b.id))
      },

      /** 胶囊点击：切到下一个歌单（末尾回到第一个），并把该歌单曲目换成当前队列 */
      switchPlaylist() {
        if (this.playlistLoading || this.playlists.length < 2) {
          return
        }
        const next = (this.playlistIndex + 1) % this.playlists.length
        const target = this.playlists[next]
        this.playlistLoading = true
        this.$http.get('/webInfo/listMusic', { playlistId: target.id })
          .then((res) => {
            const list = this.mapSiteTracks(res && res.data)
            this.playlistLoading = false
            if (!list.length) {
              this.showToast('《' + target.name + '》暂无曲目，已保持当前歌单')
              return
            }
            this.playlistIndex = next
            this.applyQueue(list)
          })
          .catch(() => {
            this.playlistLoading = false
            this.showToast('歌单切换失败，请稍后重试')
          })
      },

      /** 换队列：复用同一个 <audio>，播放中则从新歌单第一首接着播 */
      applyQueue(list) {
        const wasPlaying = this.playing
        this.tracks = list
        this.selectTrack(0, wasPlaying)
      },

      /**
       * 接口字段 → 播放器字段：
       * name→title、artist、cover、url→audioUrl、duration（接口暂无该列，留空后按音频元数据取）、lyrics。
       * 只保留有播放地址的曲目，避免出现点了没声音的空条目。
       */
      mapSiteTracks(rows) {
        if (!Array.isArray(rows)) {
          return []
        }
        return rows
          .map((row, i) => ({
            id: row.id !== null && row.id !== undefined ? 'site-' + row.id : 'site-' + i,
            title: String(row.name || row.title || '').trim() || '未命名曲目',
            artist: String(row.artist || '').trim() || '本站音乐',
            cover: this.resolveMediaUrl(row.cover) || DEFAULT_COVER,
            audioUrl: this.resolveMediaUrl(row.url || row.audioUrl),
            duration: row.duration !== null && row.duration !== undefined ? row.duration : '',
            lyrics: row.lyrics || ''
          }))
          .filter(track => track.audioUrl)
      },

      /**
       * 媒体地址补全：外链、data/blob 原样返回；
       * 站内绝对路径（如 /media/music/xxx.flac）补成当前站点地址；
       * 相对路径按当前页面解析，兼容部署在子目录的情况。
       */
      resolveMediaUrl(value) {
        const raw = String(value || '').trim()
        if (!raw) {
          return ''
        }
        if (/^(https?:)?\/\//i.test(raw) || raw.startsWith('data:') || raw.startsWith('blob:')) {
          return raw
        }
        if (raw.startsWith('/')) {
          return window.location.origin + raw
        }
        try {
          return new URL(raw, window.location.href).href
        } catch (e) {
          return raw
        }
      },

      // WebAudio 图只建一次：media / synth → master → 声场 → analyser → destination
      ensureGraph() {
        if (this.graph) {
          return this.graph
        }
        const AudioCtx = window.AudioContext || window.webkitAudioContext
        if (!AudioCtx) {
          return null
        }
        const ctx = new AudioCtx()
        const master = ctx.createGain()
        // 固定预留增益：音量统一交给 audio.volume，保证 UI 与元素音量始终一致
        master.gain.value = 0.75
        const peak = ctx.createBiquadFilter()
        peak.type = 'peaking'
        peak.frequency.value = 1000
        peak.Q.value = 1
        peak.gain.value = 3.5
        const shelf = ctx.createBiquadFilter()
        shelf.type = 'highshelf'
        shelf.frequency.value = 3200
        shelf.gain.value = 5.5
        const low = ctx.createBiquadFilter()
        low.type = 'lowpass'
        low.frequency.value = 16000
        low.Q.value = 0.7
        const analyser = ctx.createAnalyser()
        analyser.fftSize = 128
        analyser.smoothingTimeConstant = 0.8
        master.connect(peak)
        peak.connect(shelf)
        shelf.connect(low)
        low.connect(analyser)
        analyser.connect(ctx.destination)

        this.ctx = ctx
        this.analyser = analyser
        this.spectrumData = new Uint8Array(analyser.frequencyBinCount)
        this.graph = { ctx, master, peak, shelf, low, analyser }
        this.synth = createBgmSynth(ctx, master)
        this.applyEq()
        return this.graph
      },

      // createMediaElementSource 对同一 audio 只能调用一次
      bindMediaSource() {
        if (this.mediaSourceBound || !this.graph) {
          return
        }
        const audio = this.$refs.audio
        if (!audio) {
          return
        }
        try {
          this.mediaSource = this.graph.ctx.createMediaElementSource(audio)
          this.mediaSource.connect(this.graph.master)
          this.mediaSourceBound = true
          // 绑定后不要把元素音量改成 1：保持与滑块一致（修复首播满音量）
          this.applyVolume()
        } catch (e) {
          // 已被绑定过则直接复用现有链路
        }
      },

      async play() {
        const track = this.track
        if (!track || !track.id) {
          return
        }
        if (this.currentTime >= this.durationSeconds - 0.05) {
          this.currentTime = 0
        }
        const graph = this.ensureGraph()
        if (graph) {
          try {
            await graph.ctx.resume()
          } catch (e) {
            // 浏览器仍拦截时由下方 play() 的 catch 回滚状态
          }
          this.bindMediaSource()
        }

        if (track.audioUrl) {
          const audio = this.$refs.audio
          if (!audio) {
            return
          }
          if (this.synth && this.synth.playing) {
            this.synth.pause()
          }
          if (audio.getAttribute('src') !== track.audioUrl) {
            audio.src = track.audioUrl
          }
          // 每次播放前按 UI 状态同步元素音量，首播也不会满音量
          this.applyVolume()
          // 大文件（43MB WAV）play() 要等缓冲完成才 resolve，先亮 loading 态，
          // 否则点下去到出声之间最长约 5.7s 完全没有反馈
          this.loading = true
          // 等待期间用户点了暂停 / 换歌：用令牌丢弃这次迟到的 play 结果
          const token = (this.playToken = (this.playToken || 0) + 1)
          try {
            await audio.play()
            if (this.playToken !== token) {
              audio.pause()
              return
            }
            this.playing = true
          } catch (e) {
            if (this.playToken !== token) {
              return
            }
            this.playing = false
            this.showToast('浏览器拦截了播放，请再点一次播放键')
            return
          } finally {
            if (this.playToken === token) {
              this.loading = false
            }
          }
        } else if (this.synth) {
          const audio = this.$refs.audio
          if (audio && !audio.paused) {
            audio.pause()
          }
          this.synth.start(track.synth, this.currentTime, this.durationSeconds)
          this.playing = true
        } else {
          this.showToast('当前浏览器不支持 WebAudio，无法播放合成曲目')
          return
        }

        this.startTicker()
        this.startMeter()
      },

      pause() {
        // 作废正在等待的 play()，避免迟到的 resolve 把状态又切回播放
        this.playToken = (this.playToken || 0) + 1
        this.loading = false
        if (this.playing && this.synth && this.synth.playing) {
          this.synth.pause()
          this.currentTime = this.synth.getCurrentTime()
        }
        this.playing = false
        const audio = this.$refs.audio
        if (audio && !audio.paused) {
          audio.pause()
        }
        this.stopTicker()
        this.stopMeter()
      },

      togglePlay() {
        if (this.playing) {
          this.pause()
        } else {
          this.play()
        }
      },

      selectTrack(nextIndex, autoPlay) {
        if (nextIndex < 0 || nextIndex >= this.tracks.length) {
          return
        }
        this.pause()
        this.loadTrack(nextIndex)
        if (autoPlay !== false) {
          this.play()
        } else {
          // 暂停态切歌：立即换源并只预载元数据，时长和进度条马上有值，但不自动播放
          this.primeAudio()
        }
        this.$nextTick(() => {
          this.scrollActiveRow()
          this.updateScrollbar()
        })
      },

      /**
       * 暂停状态下的换源：只把 <audio> 切到新曲目并预载 metadata，
       * 不调用 play()，保持暂停；元数据到达后由 onLoadedMetadata 更新时长。
       */
      primeAudio() {
        const audio = this.$refs.audio
        const track = this.track
        if (!audio) {
          return
        }
        if (this.synth && this.synth.playing) {
          this.synth.pause()
        }
        if (!track || !track.audioUrl) {
          // 合成曲没有 audio 源，清掉旧 src，避免继续显示上一首的时长
          if (audio.getAttribute('src')) {
            audio.removeAttribute('src')
            audio.load()
          }
          return
        }
        if (audio.getAttribute('src') !== track.audioUrl) {
          audio.preload = 'metadata'
          audio.src = track.audioUrl
          audio.load()
        }
      },

      prev() {
        this.selectTrack((this.index - 1 + this.tracks.length) % this.tracks.length, this.playing)
      },

      /** 播放模式：列表循环 → 单曲循环 → 随机播放 → 列表循环 */
      cyclePlayMode() {
        this.playMode = PLAY_MODE_ORDER[(PLAY_MODE_ORDER.indexOf(this.playMode) + 1) % PLAY_MODE_ORDER.length]
        // 立即回写共享镜像，音乐页的模式按钮/图标不必等下一次状态同步
        bgmState.playMode = this.playMode
      },

      /** 随机取一首，只有 1 首时才允许与当前相同 */
      randomIndex() {
        const total = this.tracks.length
        if (total <= 1) {
          return this.index
        }
        let picked = this.index
        while (picked === this.index) {
          picked = Math.floor(Math.random() * total)
        }
        return picked
      },

      next() {
        if (this.playMode === 'random') {
          this.selectTrack(this.randomIndex(), this.playing)
          return
        }
        this.selectTrack((this.index + 1) % this.tracks.length, this.playing)
      },

      onEnded() {
        // 单曲循环：回到开头重播同一首；随机：随机取下一首（不重复当前）
        if (this.playMode === 'one') {
          this.seekPercent(0)
          this.play()
          return
        }
        if (this.playMode === 'random') {
          this.selectTrack(this.randomIndex(), true)
          return
        }
        this.selectTrack((this.index + 1) % this.tracks.length, true)
      },

      onAudioError() {
        if (!this.track || !this.track.audioUrl) {
          return
        }
        this.playing = false
        this.stopTicker()
        this.stopMeter()
        this.showToast('《' + this.track.title + '》音频加载失败，请检查链接')
      },

      onLoadedMetadata() {
        const audio = this.$refs.audio
        if (!audio || !this.track.audioUrl) {
          return
        }
        if (isFinite(audio.duration) && audio.duration > 0) {
          this.duration = audio.duration
        }
      },

      onSeek(event) {
        const percent = Number(event.target.value) || 0
        const target = (this.durationSeconds * percent) / 100
        if (this.track.audioUrl) {
          const audio = this.$refs.audio
          if (audio) {
            try {
              audio.currentTime = target
            } catch (e) {
              // 元数据未就绪时忽略
            }
          }
          this.currentTime = target
        } else if (this.synth) {
          // 合成曲重排代价较高，拖动时 120ms 节流，只实时更新时间码
          const now = performance.now()
          if (!this.playing || now - this.lastSynthSeek > 120) {
            this.lastSynthSeek = now
            this.synth.seek(target)
          }
          this.currentTime = target
        }
        this.updateLyric()
      },

      onVolume(event) {
        const value = Number(event.target.value) || 0
        this.volume = value
        this.muted = value === 0
        this.applyVolume()
      },

      toggleMute() {
        this.muted = !this.muted
        if (!this.muted && this.volume === 0) {
          this.volume = 45
        }
        this.applyVolume()
      },

      applyVolume() {
        const ratio = this.volume / 100
        const silent = this.muted || this.volume === 0
        // 立即写元素音量，不走 requestAnimationFrame / 定时器；UI 与 audio.volume 始终一致
        const audio = this.$refs.audio
        if (audio) {
          audio.volume = ratio
          audio.muted = silent
        }
        // 图形链上 master 只保留固定预留增益，避免与元素音量叠加成两套音量
        if (this.graph) {
          try {
            this.graph.master.gain.value = 0.75
          } catch (e) {
            // 上下文已关闭时忽略
          }
        }
      },

      applyEq() {
        if (!this.graph) {
          return
        }
        const preset = EQ_PRESETS[this.eq] || EQ_PRESETS.crystal
        const now = this.graph.ctx.currentTime
        const smooth = (param, value) => {
          try {
            param.setTargetAtTime(value, now, 0.08)
          } catch (e) {
            param.value = value
          }
        }
        smooth(this.graph.peak.frequency, preset.peak.f)
        smooth(this.graph.peak.gain, preset.peak.g)
        smooth(this.graph.peak.Q, preset.peak.q)
        smooth(this.graph.shelf.frequency, preset.shelf.f)
        smooth(this.graph.shelf.gain, preset.shelf.g)
        smooth(this.graph.low.frequency, preset.low.f)
        smooth(this.graph.low.Q, preset.low.q)
      },

      toggleLyrics() {
        this.lyricsOn = !this.lyricsOn
        if (this.lyricsOn) {
          this.updateLyric()
        }
      },

      openDeck() {
        this.playlistOpen = false
        this.mode = 'deck'
      },

      // 收起态下点唱片即展开为胶囊，其余状态点唱片仍是播放 / 暂停
      onDiscClick() {
        if (this.mode === 'puck') {
          this.expandCapsule()
          return
        }
        this.togglePlay()
      },

      collapse() {
        this.playlistOpen = false
        this.mode = 'capsule'
        this.persistMode()
      },

      collapseToPuck() {
        this.playlistOpen = false
        this.mode = 'puck'
        this.persistMode()
      },

      expandCapsule() {
        this.mode = 'capsule'
        this.persistMode()
      },

      togglePlaylist() {
        this.playlistOpen = !this.playlistOpen
        if (this.playlistOpen) {
          this.$nextTick(() => {
            this.updateScrollbar()
            this.scrollActiveRow()
          })
        }
      },

      // 自定义滚动条：滑块高度/位置跟随列表滚动，原生滚动条隐藏
      updateScrollbar() {
        if (!this.playlistOpen) {
          this.scrollable = false
          return
        }
        const list = this.$refs.list
        if (!list) {
          return
        }
        const view = list.clientHeight
        const content = list.scrollHeight
        this.scrollable = content > view + 1
        const trackH = Math.max(0, view - 16)
        if (!this.scrollable || trackH <= 0) {
          this.thumbHeight = 0
          this.thumbTop = 0
          return
        }
        const height = Math.max(26, Math.min(trackH, (view / content) * trackH))
        const maxScroll = content - view
        const maxTop = trackH - height
        this.thumbHeight = height
        this.thumbTop = maxScroll > 0 ? (list.scrollTop / maxScroll) * maxTop : 0
      },

      onTrackClick(event) {
        if (event.target !== event.currentTarget) {
          return
        }
        const list = this.$refs.list
        if (!list) {
          return
        }
        const rect = event.currentTarget.getBoundingClientRect()
        const ratio = Math.min(1, Math.max(0, (event.clientY - rect.top) / rect.height))
        list.scrollTo({
          top: ratio * (list.scrollHeight - list.clientHeight),
          behavior: 'smooth'
        })
      },

      startThumbDrag(event) {
        const list = this.$refs.list
        if (!list) {
          return
        }
        const trackH = list.clientHeight - 16
        const maxTop = trackH - this.thumbHeight
        const maxScroll = list.scrollHeight - list.clientHeight
        if (maxTop <= 0 || maxScroll <= 0) {
          return
        }
        const startY = event.clientY
        const startTop = this.thumbTop
        const move = (moveEvent) => {
          const top = Math.min(maxTop, Math.max(0, startTop + moveEvent.clientY - startY))
          this.thumbTop = top
          list.scrollTop = (top / maxTop) * maxScroll
        }
        const up = () => {
          window.removeEventListener('pointermove', move)
          window.removeEventListener('pointerup', up)
        }
        window.addEventListener('pointermove', move)
        window.addEventListener('pointerup', up)
      },

      scrollActiveRow() {
        const list = this.$refs.list
        if (!list) {
          return
        }
        const row = list.querySelector('.bgm-deck__row.is-active')
        if (!row) {
          return
        }
        const top = row.offsetTop - list.clientHeight / 2 + row.clientHeight / 2
        list.scrollTo({ top: Math.max(0, top), behavior: 'smooth' })
      },

      startTicker() {
        this.stopTicker()
        this.progressTimer = setInterval(this.syncProgress, 250)
      },

      stopTicker() {
        if (this.progressTimer) {
          clearInterval(this.progressTimer)
          this.progressTimer = null
        }
      },

      syncProgress() {
        if (!this.playing) {
          return
        }
        if (this.track.audioUrl) {
          const audio = this.$refs.audio
          if (audio) {
            this.currentTime = audio.currentTime || 0
            if (isFinite(audio.duration) && audio.duration > 0) {
              this.duration = audio.duration
            }
          }
        } else if (this.synth) {
          this.currentTime = this.synth.getCurrentTime()
          if (this.currentTime >= this.durationSeconds - 0.12) {
            this.onEnded()
            return
          }
        }
        this.updateLyric()
      },

      startMeter() {
        this.stopMeter()
        const loop = () => {
          this.meterRaf = requestAnimationFrame(loop)
          this.sampleMeter()
        }
        loop()
      },

      stopMeter() {
        if (this.meterRaf) {
          cancelAnimationFrame(this.meterRaf)
          this.meterRaf = null
        }
        this.levels = new Array(16).fill(0.16)
        this.capsuleLevels = new Array(8).fill(0.25)
      },

      sampleMeter() {
        if (!this.playing) {
          return
        }
        const analyser = this.analyser
        if (!analyser || !this.spectrumData) {
          this.fakeMeter()
          return
        }
        analyser.getByteFrequencyData(this.spectrumData)
        const data = this.spectrumData
        let signal = 0
        for (let i = 0; i < 16; i += 1) {
          signal += data[Math.floor((i / 16) * 20) + 1] || 0
        }
        if (signal === 0) {
          this.fakeMeter()
          return
        }
        const levels = new Array(16)
        for (let i = 0; i < 16; i += 1) {
          const value = data[Math.floor((i / 16) * 20) + 1] || 0
          levels[i] = Math.min(1, Math.max(0.16, 1.18 * Math.pow(value / 255, 0.72) + 0.12))
        }
        // 胶囊音柱 8 条：在 20 段频谱上等距取样
        const capsule = new Array(8)
        for (let i = 0; i < 8; i += 1) {
          const value = data[2 + 2 * i] || 0
          capsule[i] = Math.min(1, Math.max(0.22, 1.15 * Math.pow(value / 255, 0.7) + 0.18))
        }
        this.levels = levels
        this.capsuleLevels = capsule
      },

      // 无信号时用正弦假波形，避免暂停/静音时 16 段完全不动
      fakeMeter() {
        const time = performance.now() / 1000
        const levels = new Array(16)
        for (let i = 0; i < 16; i += 1) {
          const value = 0.42 + 0.34 * Math.sin(time * 1.6 + i * 0.55) + 0.16 * Math.cos(time * 2.6 - i * 0.3)
          levels[i] = Math.min(1, Math.max(0.16, value))
        }
        const capsule = new Array(8)
        for (let i = 0; i < 8; i += 1) {
          const value = 0.4 + 0.32 * Math.sin(time * 2.2 + i * 0.8) + 0.18 * Math.cos(time * 3.1 - i * 0.4)
          capsule[i] = Math.min(1, Math.max(0.22, value))
        }
        this.levels = levels
        this.capsuleLevels = capsule
      },

      updateLyric() {
        if (!this.lyricLines.length) {
          this.lyricIndex = -1
          return
        }
        let active = -1
        for (let i = 0; i < this.lyricLines.length; i += 1) {
          if (this.lyricLines[i].time <= this.currentTime + 0.15) {
            active = i
          } else {
            break
          }
        }
        this.lyricIndex = active
      },

      showToast(message) {
        this.toast = message
        clearTimeout(this.toastTimer)
        this.toastTimer = setTimeout(() => {
          this.toast = ''
        }, 4200)
      },

      onKeydown(event) {
        if (!event.altKey) {
          return
        }
        const target = event.target
        const tag = target && target.tagName ? target.tagName.toLowerCase() : ''
        if (tag === 'input' || tag === 'textarea' || tag === 'select' || (target && target.isContentEditable)) {
          return
        }
        if (event.key === 'p' || event.key === 'P') {
          event.preventDefault()
          this.togglePlay()
        } else if (event.key === 'ArrowLeft') {
          event.preventDefault()
          this.prev()
        } else if (event.key === 'ArrowRight') {
          event.preventDefault()
          this.next()
        }
      }
    }
  }
</script>

<style scoped>
  .bgm-dock {
    --bgm-fg: #0c2340;
    --bgm-fg-2: #35587c;
    --bgm-muted: #5a7fa3;
    --bgm-sub: rgba(3, 105, 161, .9);
    --bgm-glass: rgba(255, 255, 255, .86);
    --bgm-border: rgba(255, 255, 255, .70);
    --bgm-deck-border: rgba(255, 255, 255, .75);
    --bgm-shadow: 0 12px 28px -14px rgba(15, 23, 42, .22);
    --bgm-shadow-play: 0 14px 34px -12px rgba(14, 165, 233, .42);
    --bgm-deck-shadow: 0 24px 54px -18px rgba(14, 165, 233, .42);
    --bgm-card-bg: rgba(255, 255, 255, .38);
    --bgm-card-border: rgba(255, 255, 255, .55);
    --bgm-ctrl-bg: rgba(255, 255, 255, .4);
    --bgm-ctrl-border: rgba(255, 255, 255, .5);
    --bgm-row-hover: rgba(255, 255, 255, .55);
    --bgm-row-active-bg: rgba(14, 165, 233, .18);
    --bgm-row-active-fg: #075985;
    --bgm-chip-bg: rgba(14, 165, 233, .10);
    --bgm-chip-border: rgba(56, 189, 248, .30);
    --bgm-chip-fg: #0369a1;
    --bgm-cd-fg: rgba(7, 89, 133, .9);
    --bgm-divider: rgba(12, 74, 110, .10);
    --bgm-cover-bg: linear-gradient(135deg, rgba(224, 242, 254, .7), rgba(255, 255, 255, .55), rgba(224, 231, 255, .55));
    --bgm-mono: ui-monospace, SFMono-Regular, "SF Mono", Menlo, Consolas, monospace;
    position: fixed;
    right: 12px;
    bottom: 86px;
    z-index: 40;
    font-family: var(--font-sans);
    color: var(--bgm-fg);
    line-height: 1.4;
  }

  @media (min-width: 640px) {
    .bgm-dock {
      right: 24px;
    }
  }

  @media (min-width: 1024px) {
    .bgm-dock {
      bottom: 76px;
    }
  }

  /* 窄屏：胶囊高于底部 Dock（12 + 60），不遮挡导航；/music 窄屏由末尾全局样式隐藏浮窗 */
  @media (max-width: 639px) {
    .bgm-dock {
      right: 12px;
      bottom: 86px;
    }
  }

  :global(html.dark .bgm-dock) {
    --bgm-fg: #ecf7ff;
    --bgm-fg-2: #b6d6f2;
    --bgm-muted: #7da3c8;
    --bgm-sub: rgba(103, 232, 249, .85);
    --bgm-glass: rgba(10, 22, 46, .84);
    --bgm-border: rgba(147, 215, 255, .20);
    --bgm-deck-border: rgba(103, 232, 249, .22);
    --bgm-shadow: 0 12px 28px -14px rgba(2, 8, 23, .7);
    --bgm-shadow-play: 0 14px 36px -12px rgba(56, 189, 248, .38);
    --bgm-deck-shadow: 0 24px 60px -16px rgba(2, 8, 23, .85);
    --bgm-card-bg: rgba(15, 23, 42, .42);
    --bgm-card-border: rgba(125, 211, 252, .12);
    --bgm-ctrl-bg: rgba(15, 23, 42, .45);
    --bgm-ctrl-border: rgba(125, 211, 252, .12);
    --bgm-row-hover: rgba(147, 215, 255, .08);
    --bgm-row-active-bg: rgba(34, 211, 238, .18);
    --bgm-row-active-fg: #a5f3fc;
    --bgm-chip-bg: rgba(34, 211, 238, .12);
    --bgm-chip-border: rgba(103, 232, 249, .25);
    --bgm-chip-fg: #a5f3fc;
    --bgm-cd-fg: rgba(165, 243, 252, .9);
    --bgm-divider: rgba(125, 211, 252, .14);
    --bgm-cover-bg: linear-gradient(135deg, rgba(30, 41, 59, .8), rgba(15, 23, 42, .8), rgba(49, 46, 129, .7));
  }

  /* —— 胶囊 / 纯唱片 —— */
  .bgm-capsule {
    position: relative;
    /* 尺寸定死（makicat）：暂停 193×54、播放 283×54（向左加宽 90，右边缘不动）；
       puck 收起态 78×54，≤639 固定 82×50 */
    width: 193px;
    min-width: 193px;
    max-width: min(320px, calc(100vw - 48px));
    height: 54px;
    overflow: hidden;
    border-radius: 16px;
    border: 1px solid var(--bgm-border);
    /* 与 makicat 一致：纯色 86% 白，不做背景模糊（模糊会把底图糊开、白色发灰） */
    background: var(--bgm-glass);
    /* 顶部高光交给 .bgm-dock__gloss 一条 1px 渐变，这里不再叠 inset 高光，避免双白边 */
    box-shadow: var(--bgm-shadow);
    transition: all .3s cubic-bezier(.22, 1, .36, 1);
  }

  .bgm-capsule:hover {
    border-color: rgba(56, 189, 248, .55);
  }

  .bgm-capsule.is-playing {
    width: 283px;
    min-width: 283px;
    border-color: rgba(56, 189, 248, .55);
    box-shadow: var(--bgm-shadow-play);
  }

  :global(html.dark .bgm-capsule.is-playing) {
    border-color: rgba(103, 232, 249, .35);
  }

  .bgm-capsule.is-puck {
    width: 78px;
    height: 54px;
    min-width: 78px;
    padding: 0;
    border-radius: 9999px;
  }

  /* 避让右侧栏时贴到视口最右，右栏卡片文字不再被盖住 */
  .bgm-capsule.is-puck {
    transform-origin: 100% 100%;
  }

  .bgm-capsule__row {
    display: flex;
    align-items: center;
    gap: 8px;
    height: 100%;
    padding: 6px;
  }

  .bgm-capsule.is-puck .bgm-capsule__row {
    gap: 4px;
    padding: 6px;
    justify-content: center;
  }

  .bgm-capsule.is-puck .bgm-disc {
    width: 40px;
    height: 40px;
  }

  /* 迷你态左侧还原箭头：20×28，图标 14 */
  .bgm-capsule__back {
    display: flex;
    align-items: center;
    justify-content: center;
    flex: 0 0 auto;
    width: 20px;
    height: 28px;
    padding: 0;
    border: 0;
    border-radius: 8px;
    background: none;
    color: var(--bgm-muted);
    cursor: pointer;
    transition: background-color .15s, color .15s;
  }

  .bgm-capsule__back:hover {
    background: rgba(14, 165, 233, .15);
    color: var(--bgm-chip-fg);
  }

  .bgm-dock__gloss {
    pointer-events: none;
    position: absolute;
    left: 12px;
    right: 12px;
    top: 0;
    height: 1px;
    background: linear-gradient(to right, transparent, rgba(255, 255, 255, .9), transparent);
    z-index: 2;
  }

  .bgm-disc {
    position: relative;
    display: flex;
    align-items: center;
    justify-content: center;
    flex: 0 0 auto;
    width: 40px;
    height: 40px;
    padding: 0;
    border: 0;
    border-radius: 9999px;
    background: none;
    cursor: pointer;
  }

  @media (min-width: 640px) {
    .bgm-disc {
      width: 40px;
      height: 40px;
    }
  }

  .bgm-disc__glow {
    position: absolute;
    inset: -4px;
    border-radius: 9999px;
    background: linear-gradient(to top right, rgba(56, 189, 248, .35), rgba(103, 232, 249, .25), rgba(129, 140, 248, .35));
    filter: blur(5px);
  }

  .bgm-disc__art {
    position: relative;
    display: block;
    width: 100%;
    height: 100%;
    overflow: hidden;
    border-radius: 9999px;
    border: 1px solid rgba(255, 255, 255, .80);
    background: #0f172a;
    box-shadow: 0 4px 12px -3px rgba(14, 165, 233, .45);
    outline: 1px solid rgba(56, 189, 248, .35);
  }

  .bgm-disc__art img {
    display: block;
    width: 100%;
    height: 100%;
    object-fit: cover;
  }

  .bgm-disc__art img.is-playing {
    animation: bgmSpin 14s linear infinite;
  }

  .bgm-disc__sheen {
    position: absolute;
    inset: 0;
    mix-blend-mode: screen;
    pointer-events: none;
    background: conic-gradient(from 35deg,
      rgba(255, 255, 255, .34), transparent 22%,
      rgba(125, 211, 252, .32) 48%, transparent 72%,
      rgba(244, 114, 182, .22) 90%, rgba(255, 255, 255, .34));
  }

  .bgm-disc__ring {
    position: absolute;
    inset: 4px;
    border-radius: 9999px;
    border: 1px solid rgba(255, 255, 255, .30);
  }

  .bgm-disc__toggle {
    position: absolute;
    inset: 0;
    display: flex;
    align-items: center;
    justify-content: center;
    pointer-events: none;
  }

  .bgm-disc__toggle > span {
    display: flex;
    align-items: center;
    justify-content: center;
    width: 16px;
    height: 16px;
    border-radius: 9999px;
    border: 1px solid rgba(255, 255, 255, .85);
    background: rgba(255, 255, 255, .85);
    color: #0284c7;
    box-shadow: 0 1px 2px rgba(0, 0, 0, .05);
    transition: transform .2s;
  }

  .bgm-disc:hover .bgm-disc__toggle > span {
    transform: scale(1.25);
  }

  :global(html.dark .bgm-disc__toggle > span) {
    border-color: rgba(103, 232, 249, .5);
    background: rgba(15, 23, 42, .85);
    color: #67e8f9;
  }

  .bgm-capsule__meta {
    display: flex;
    flex-direction: column;
    align-items: flex-start;
    /* 宽度定死后文字列参与收缩，超长用省略号而不是撑开胶囊 */
    flex: 1 1 auto;
    min-width: 0;
    padding: 0;
    border: 0;
    background: none;
    text-align: left;
    cursor: pointer;
  }

  .bgm-capsule__title {
    width: 100%;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
    font-size: 12px;
    font-weight: 700;
    line-height: 1.25;
    letter-spacing: -.01em;
    color: var(--bgm-fg);
  }

  .bgm-capsule__sub {
    display: flex;
    align-items: center;
    /* 0 gap：间距交给 EQ / 时间各自的 margin，时间才能吃满右端剩余空间 */
    gap: 0;
    margin-top: 4px;
    /* 铺满文字列：时间才能贴在副行右端、紧邻分隔竖线之前 */
    width: 100%;
    max-width: 100%;
    font-size: 10px;
    font-weight: 500;
    line-height: 1;
    color: var(--bgm-sub);
  }

  .bgm-eq {
    display: inline-flex;
    align-items: flex-end;
    gap: 2px;
    height: 10px;
    flex: 0 0 auto;
    margin-right: 5px;
  }

  .bgm-eq i {
    display: block;
    width: 2px;
    height: 100%;
    border-radius: 9999px;
    background: rgba(56, 189, 248, .55);
    transform-origin: bottom;
    will-change: transform;
    transition: transform .06s linear;
  }

  .bgm-capsule.is-playing .bgm-eq i {
    background: linear-gradient(to top, #0ea5e9, #22d3ee, #818cf8);
  }

  /* 副行文案（歌名 / 歌手）：胶囊宽度定死后按可用宽度省略 */
  .bgm-capsule__tag {
    flex: 0 1 auto;
    min-width: 0;
    max-width: 100%;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
    font-size: 10px;
    font-variant-numeric: tabular-nums;
  }

  /* 播放态时长：贴右端、分隔竖线之前，字号与副行一致，不换行不撑宽 */
  .bgm-capsule__time {
    flex: 0 0 auto;
    margin-left: auto;
    padding-left: 4px;
    font-size: 10px;
    line-height: 1;
    font-variant-numeric: tabular-nums;
    white-space: nowrap;
    color: var(--bgm-sub);
    opacity: .82;
  }

  /* 播放态：音柱保留在歌手名之前（音柱 → 歌手 → 时间），整行只做微调，保证 283 内放得下 */
  .bgm-capsule.is-playing .bgm-capsule__sub .bgm-eq {
    display: inline-flex;
    gap: .5px;
    margin: 0 2px 0 0;
  }

  .bgm-capsule.is-playing .bgm-capsule__sub .bgm-eq i {
    width: 1.5px;
  }

  .bgm-capsule.is-playing .bgm-capsule__time {
    padding-left: 0;
    letter-spacing: -.2px;
  }

  .bgm-capsule.is-playing .bgm-capsule__actions {
    padding-left: 2px;
  }

  .bgm-capsule__actions {
    /* 手机与桌面同构：展开面板 / 收起两枚按钮始终保留 */
    display: flex;
    align-items: center;
    gap: 2px;
    flex: 0 0 auto;
    padding-left: 4px;
    border-left: 1px solid var(--bgm-divider);
  }

  .bgm-capsule__icon-btn {
    display: flex;
    align-items: center;
    justify-content: center;
    width: 28px;
    height: 28px;
    padding: 0;
    border: 0;
    border-radius: 12px;
    background: none;
    color: var(--bgm-muted);
    cursor: pointer;
    transition: background-color .15s, color .15s, transform .15s;
  }

  .bgm-capsule__icon-btn:hover {
    background: rgba(14, 165, 233, .15);
    color: var(--bgm-chip-fg);
  }

  .bgm-capsule__icon-btn:active {
    transform: scale(.95);
  }

  .bgm-capsule__progress {
    pointer-events: none;
    position: absolute;
    left: 0;
    right: 0;
    bottom: 0;
    height: 2px;
    background: rgba(12, 74, 110, .08);
  }

  .bgm-capsule__progress > span {
    display: block;
    height: 100%;
    background: linear-gradient(to right, #38bdf8, #22d3ee, #818cf8);
    transition: width .3s;
  }

  /* —— 页面级歌词条：520×38、距底 16，居中浮在页面层 —— */
  .bgm-lyric-bar {
    pointer-events: none;
    position: fixed;
    left: 50%;
    bottom: 16px;
    z-index: 95;
    display: flex;
    align-items: center;
    gap: 8px;
    box-sizing: border-box;
    width: min(520px, calc(100vw - 24px));
    height: 38px;
    padding: 0 14px;
    overflow: hidden;
    border-radius: 12px;
    border: 1px solid var(--bgm-border);
    background: var(--bgm-glass);
    box-shadow: 0 10px 24px -14px rgba(15, 23, 42, .34);
    backdrop-filter: blur(10px) saturate(1.2);
    transform: translateX(-50%);
    color: var(--bgm-fg-2);
  }

  .bgm-lyric-bar__note {
    flex: none;
    font-size: 12px;
    color: #0ea5e9;
  }

  .bgm-lyric-bar__viewport {
    position: relative;
    display: flex;
    align-items: center;
    flex: 1 1 auto;
    min-width: 0;
    height: 20px;
    overflow: hidden;
  }

  .bgm-lyric-bar__line {
    display: block;
    width: 100%;
    overflow: hidden;
    white-space: nowrap;
    text-overflow: ellipsis;
    font-size: 13px;
    font-weight: 600;
    letter-spacing: .01em;
    /* 当前行高亮：统一用主题蓝，深浅两套各自取色 */
    color: #0284c7;
  }

  :global(html.dark .bgm-lyric-bar__line) {
    color: #7dd3fc;
  }

  .bgm-lyric-bar__time {
    flex: none;
    font-size: 11px;
    font-variant-numeric: tabular-nums;
    color: var(--bgm-sub);
  }

  .bgm-lyric-bar__progress {
    position: absolute;
    left: 0;
    right: 0;
    bottom: 0;
    height: 2px;
    background: rgba(56, 189, 248, .14);
  }

  .bgm-lyric-bar__progress i {
    display: block;
    height: 100%;
    background: linear-gradient(to right, #38bdf8, #22d3ee, #818cf8);
    transition: width .25s linear;
  }

  .bgm-lyric-pop-enter-active,
  .bgm-lyric-pop-leave-active {
    transition: opacity .2s ease, transform .22s cubic-bezier(.22, 1, .36, 1);
  }

  .bgm-lyric-pop-enter-from,
  .bgm-lyric-pop-leave-to {
    opacity: 0;
    transform: translate(-50%, 10px);
  }

  .bgm-lyric-slide-enter-active,
  .bgm-lyric-slide-leave-active {
    transition: transform .28s cubic-bezier(.22, 1, .36, 1), opacity .22s ease;
  }

  .bgm-lyric-slide-enter-from {
    opacity: 0;
    transform: translateY(10px);
  }

  .bgm-lyric-slide-leave-to {
    opacity: 0;
    transform: translateY(-10px);
  }

  /* ≤639 与桌面同构：封面、标题、副行、播放态时间、展开/收起全部保留，
     只有锚点改成 right 12 / bottom 86（见上方媒体查询），尺寸随桌面 193/223/78 × 54 */

  /* —— 展开面板 —— */
  .bgm-deck {
    position: relative;
    width: 320px;
    min-height: 254px;
    overflow: hidden;
    padding: 16px;
    border-radius: 28px;
    border: 1px solid var(--bgm-deck-border);
    background: var(--bgm-glass);
    -webkit-backdrop-filter: blur(12px) saturate(150%);
    backdrop-filter: blur(12px) saturate(150%);
    box-shadow: var(--bgm-deck-shadow), inset 0 1px 0 rgba(255, 255, 255, .94);
    animation: bgmDeckEnter .28s cubic-bezier(.22, 1, .36, 1) both;
    transform-origin: 100% 100%;
    will-change: transform, opacity;
  }

  @media (min-width: 640px) {
    .bgm-deck {
      width: 356px;
    }
  }

  .bgm-deck__gloss {
    left: 24px;
    right: 24px;
  }

  .bgm-deck__head {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 8px;
    /* 头部最高件 24px（收起按钮），间距 11 → 整段仍为 35，面板总高保持 254 */
    margin-bottom: 11px;
  }

  .bgm-deck__head-left {
    display: flex;
    align-items: center;
    gap: 6px;
    min-width: 0;
  }

  .bgm-deck__dot {
    position: relative;
    flex: 0 0 auto;
    width: 8px;
    height: 8px;
    border-radius: 9999px;
    background: rgba(100, 116, 139, .45);
  }

  .bgm-deck__dot.is-live {
    background: #0ea5e9;
  }

  .bgm-deck__dot.is-live::after {
    content: '';
    position: absolute;
    inset: 0;
    border-radius: 9999px;
    background: rgba(14, 165, 233, .55);
    animation: bgmPing 1.4s cubic-bezier(0, 0, .2, 1) infinite;
  }

  .bgm-deck__cd {
    flex: 0 0 auto;
    white-space: nowrap;
    font-family: var(--bgm-mono);
    font-size: 10px;
    font-weight: 700;
    letter-spacing: .14em;
    color: var(--bgm-cd-fg);
  }

  .bgm-chip {
    display: inline-flex;
    align-items: center;
    gap: 2px;
    flex: 0 0 auto;
    white-space: nowrap;
    padding: 2px 8px;
    border-radius: 9999px;
    border: 1px solid var(--bgm-chip-border);
    background: var(--bgm-chip-bg);
    color: var(--bgm-chip-fg);
    font-size: 10px;
    font-weight: 600;
    cursor: pointer;
    transition: background-color .15s;
  }

  .bgm-chip:hover {
    background: rgba(14, 165, 233, .2);
  }

  .bgm-deck__tools {
    display: flex;
    align-items: center;
    gap: 4px;
    flex: 0 0 auto;
  }

  .bgm-tool {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    gap: 4px;
    height: 21px;
    padding: 0 6px;
    border: 0;
    border-radius: 8px;
    background: none;
    color: var(--bgm-muted);
    font-size: 10px;
    font-weight: 700;
    white-space: nowrap;
    cursor: pointer;
    transition: background-color .15s, color .15s;
  }

  .bgm-tool:hover,
  .bgm-tool.is-active {
    background: rgba(14, 165, 233, .15);
    color: var(--bgm-chip-fg);
  }

  /* 播放模式/歌单名按钮：宽度按内容自适应，完整显示（不再出现「全…」）；其余按钮宽度不变，
     工具区右对齐，所以本按钮变宽只向左扩展，不挪动右侧图标按钮 */
  .bgm-tool--pl {
    flex: 0 0 auto;
    border: 1px solid var(--bgm-card-border);
    background: var(--bgm-chip-bg);
    color: var(--bgm-fg-2);
    width: auto;
    min-width: 48px;
    height: 21px;
    padding: 0 6px 0 5px;
    gap: 3px;
    white-space: nowrap;
  }

  .bgm-tool--pl svg {
    color: #0ea5e9;
    flex: 0 0 auto;
    width: 9px;
    height: 9px;
  }

  .bgm-tool--pl span {
    white-space: nowrap;
  }

  .bgm-tool--pl.is-loading {
    opacity: .55;
    pointer-events: none;
  }

  .bgm-tool--word {
    width: 23px;
    padding: 0;
    font-size: 11px;
  }

  .bgm-tool--icon {
    width: 22px;
    height: 22px;
    padding: 0;
  }

  /* 面板「收起」按钮 24×24 */
  .bgm-deck__tools .bgm-tool--icon:last-child {
    width: 24px;
    height: 24px;
  }

  .bgm-deck__now {
    display: flex;
    align-items: center;
    gap: 14px;
    padding: 12px;
    border-radius: 16px;
    border: 1px solid var(--bgm-card-border);
    background: var(--bgm-card-bg);
  }

  .bgm-deck__cover {
    position: relative;
    flex: 0 0 auto;
    width: 64px;
    height: 64px;
    padding: 4px;
    border-radius: 16px;
    border: 1px solid var(--bgm-deck-border);
    background: var(--bgm-cover-bg);
    box-shadow: inset 0 1px 2px rgba(15, 23, 42, .06);
  }

  .bgm-deck__disc {
    position: relative;
    width: 100%;
    height: 100%;
    overflow: hidden;
    border-radius: 9999px;
    border: 1px solid rgba(255, 255, 255, .8);
    box-shadow: 0 6px 14px -6px rgba(14, 165, 233, .5);
  }

  .bgm-deck__disc img {
    display: block;
    width: 100%;
    height: 100%;
    object-fit: cover;
  }

  .bgm-deck__disc.is-playing img {
    animation: bgmSpin 14s linear infinite;
  }

  .bgm-deck__sheen {
    position: absolute;
    inset: 0;
    pointer-events: none;
    mix-blend-mode: screen;
    background: conic-gradient(from 40deg,
      rgba(255, 255, 255, .34), transparent 24%,
      rgba(125, 211, 252, .32) 50%, transparent 74%,
      rgba(244, 114, 182, .22) 92%, rgba(255, 255, 255, .34));
  }

  .bgm-deck__ring {
    position: absolute;
    inset: 5px;
    border-radius: 9999px;
    border: 1px solid rgba(255, 255, 255, .35);
  }

  .bgm-deck__hub {
    position: absolute;
    left: 50%;
    top: 50%;
    width: 14px;
    height: 14px;
    margin: -7px 0 0 -7px;
    border-radius: 9999px;
    border: 2px solid rgba(255, 255, 255, .95);
    background: rgba(56, 189, 248, .9);
    box-shadow: 0 1px 2px rgba(0, 0, 0, .1);
  }

  .bgm-deck__needle {
    position: absolute;
    right: -2px;
    top: 4px;
    width: 2px;
    height: 28px;
    border-radius: 9999px;
    background: linear-gradient(to bottom, rgba(71, 85, 105, .8), rgba(14, 165, 233, .8), #67e8f9);
    transform-origin: top center;
    transform: rotate(-4deg);
    transition: transform .5s cubic-bezier(.22, 1, .36, 1);
  }

  .bgm-deck__disc.is-playing ~ .bgm-deck__needle {
    transform: rotate(3deg) translateX(1px);
  }

  .bgm-deck__meta {
    min-width: 0;
    flex: 1 1 auto;
  }

  .bgm-deck__title {
    margin: 0;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
    font-size: 14px;
    font-weight: 800;
    letter-spacing: -.01em;
    color: var(--bgm-fg);
  }

  .bgm-deck__artist {
    margin: 2px 0 0;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
    font-size: 11px;
    font-weight: 500;
    color: var(--bgm-fg-2);
  }

  .bgm-deck__spectrum {
    display: flex;
    align-items: flex-end;
    gap: 3px;
    height: 20px;
    margin-top: 10px;
  }

  .bgm-deck__spectrum i {
    display: block;
    flex: 1;
    height: 100%;
    border-radius: 9999px;
    /* 与 makicat 一致：三段竖向渐变 + 满不透明（单色半透明会显得像「未激活」） */
    background: linear-gradient(to top, #0ea5e9, #22d3ee, #6366f1);
    transform-origin: bottom;
    will-change: transform;
    transition: transform .06s linear;
  }

  .bgm-deck__progress {
    margin-top: 14px;
  }

  .bgm-deck__range {
    display: block;
    width: 100%;
    height: 6px;
    margin: 0;
    accent-color: #0ea5e9;
    cursor: pointer;
  }

  .bgm-deck__times {
    display: flex;
    justify-content: space-between;
    margin-top: 4px;
    font-family: var(--bgm-mono);
    font-size: 10px;
    font-variant-numeric: tabular-nums;
    color: var(--bgm-muted);
  }

  .bgm-deck__controls {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 8px;
    margin-top: 16px;
  }

  .bgm-deck__transport {
    display: flex;
    align-items: center;
    gap: 6px;
  }

  .bgm-tbtn {
    display: flex;
    align-items: center;
    justify-content: center;
    width: 32px;
    height: 32px;
    padding: 0;
    border-radius: 12px;
    border: 1px solid var(--bgm-ctrl-border);
    background: var(--bgm-ctrl-bg);
    color: var(--bgm-fg-2);
    cursor: pointer;
    transition: border-color .15s, background-color .15s, color .15s, transform .15s;
  }

  .bgm-tbtn:hover {
    border-color: rgba(56, 189, 248, .6);
    background: rgba(255, 255, 255, .75);
    color: var(--bgm-chip-fg);
  }

  :global(html.dark .bgm-tbtn:hover) {
    background: rgba(30, 41, 59, .75);
  }

  .bgm-tbtn:active {
    transform: scale(.95);
  }

  .bgm-play {
    display: flex;
    align-items: center;
    justify-content: center;
    width: 36px;
    height: 36px;
    padding: 0;
    border: 0;
    border-radius: 9999px;
    background: linear-gradient(135deg, #0ea5e9, #38bdf8 55%, #6366f1);
    color: #fff;
    box-shadow: 0 8px 20px -6px rgba(14, 165, 233, .65), inset 0 1px 0 rgba(255, 255, 255, .45);
    cursor: pointer;
    transition: filter .2s, transform .15s;
  }

  .bgm-play:hover {
    filter: brightness(1.06);
  }

  .bgm-play:active {
    transform: scale(.96);
  }

  .bgm-deck__volume {
    display: flex;
    align-items: center;
    gap: 6px;
    padding: 4px 8px;
    border-radius: 12px;
    border: 1px solid var(--bgm-card-border);
    background: var(--bgm-card-bg);
  }

  .bgm-vol-btn {
    display: flex;
    padding: 0;
    border: 0;
    background: none;
    color: var(--bgm-fg-2);
    cursor: pointer;
  }

  .bgm-vol-btn:hover {
    color: var(--bgm-chip-fg);
  }

  .bgm-deck__volume input {
    width: 64px;
    height: 4px;
    margin: 0;
    accent-color: #0ea5e9;
    cursor: pointer;
  }

  .bgm-deck__volume span {
    width: 28px;
    text-align: right;
    font-family: var(--bgm-mono);
    font-size: 10px;
    font-weight: 700;
    font-variant-numeric: tabular-nums;
    color: var(--bgm-muted);
  }

  /* —— 歌单 + 定制滚动条 —— */
  .bgm-deck__listbox {
    position: relative;
    /* 面板 254 → 面板+歌单 426：margin 13 + 1px 分隔线 + 列表 160 = 174 */
    margin-top: 13px;
    padding-top: 0;
    border-top: 1px solid var(--bgm-divider);
  }

  .bgm-deck__list {
    display: flex;
    flex-direction: column;
    gap: 4px;
    max-height: 160px;
    padding-right: 12px;
    overflow-y: auto;
    overscroll-behavior: contain;
    scrollbar-width: none;
  }

  /* 隐藏原生滚动条，改用下方自绘的轨道 + 滑块 */
  .bgm-deck__list::-webkit-scrollbar {
    display: none;
    width: 0;
    height: 0;
  }

  .bgm-deck__scroll {
    position: absolute;
    right: 0;
    top: 11px;
    bottom: 0;
    z-index: 2;
    width: 10px;
  }

  .bgm-deck__scroll-arrow {
    position: absolute;
    left: 50%;
    width: 0;
    height: 0;
    margin-left: -3px;
    border-left: 3px solid transparent;
    border-right: 3px solid transparent;
  }

  .bgm-deck__scroll-arrow.is-up {
    top: 1px;
    border-bottom: 4px solid rgba(56, 189, 248, .55);
  }

  .bgm-deck__scroll-arrow.is-down {
    bottom: 1px;
    border-top: 4px solid rgba(56, 189, 248, .55);
  }

  .bgm-deck__scroll-track {
    position: absolute;
    left: 3px;
    top: 8px;
    bottom: 8px;
    width: 4px;
    border-radius: 9999px;
    background: rgba(56, 189, 248, .12);
    cursor: pointer;
  }

  .bgm-deck__scroll-thumb {
    display: block;
    width: 100%;
    border-radius: 9999px;
    background: linear-gradient(180deg, #38bdf8cc, #6366f1a6);
    box-shadow: 0 1px 4px rgba(14, 165, 233, .25);
    cursor: grab;
  }

  .bgm-deck__scroll-thumb:active {
    cursor: grabbing;
    background: linear-gradient(180deg, #0ea5e9e6, #6366f1c7);
  }

  :global(html.dark .bgm-deck__scroll-track) {
    background: rgba(103, 232, 249, .14);
  }

  .bgm-deck__row {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 8px;
    width: 100%;
    /* 行高 28 + gap 4 = 每行 32，与 makicat 一致；8 首只露 5 首，内部滚动 */
    min-height: 28px;
    padding: 0 10px;
    border: 0;
    border-radius: 12px;
    background: none;
    color: var(--bgm-fg-2);
    font-size: 12px;
    text-align: left;
    cursor: pointer;
    transition: background-color .15s, color .15s;
  }

  .bgm-deck__row:hover {
    background: var(--bgm-row-hover);
  }

  .bgm-deck__row.is-active {
    background: var(--bgm-row-active-bg);
    color: var(--bgm-row-active-fg);
    font-weight: 700;
  }

  .bgm-deck__row-main {
    display: flex;
    align-items: center;
    gap: 8px;
    min-width: 0;
  }

  .bgm-deck__idx {
    flex: 0 0 auto;
    font-family: var(--bgm-mono);
    font-size: 10px;
    opacity: .6;
  }

  .bgm-deck__name {
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  .bgm-deck__dur {
    flex: 0 0 auto;
    font-family: var(--bgm-mono);
    font-size: 10px;
    opacity: .7;
  }

  /* —— 错误提示 —— */
  .bgm-toast {
    position: absolute;
    right: 0;
    bottom: calc(100% + 76px);
    width: max-content;
    max-width: 260px;
    padding: 8px 12px;
    border-radius: 12px;
    border: 1px solid rgba(250, 204, 21, .5);
    background: rgba(254, 249, 195, .96);
    color: #854d0e;
    font-size: 12px;
    line-height: 1.5;
    box-shadow: 0 12px 24px -12px rgba(15, 23, 42, .25);
    animation: bgmToastIn .2s ease-out both;
  }

  @keyframes bgmSpin {
    from {
      transform: rotate(0);
    }
    to {
      transform: rotate(1turn);
    }
  }

  /* 加载态转圈：点播放立刻可见的反馈（大 WAV 首播约 5.7s 才出声） */
  .bgm-spin {
    transform-origin: 50% 50%;
    animation: bgmSpinArc .9s linear infinite;
  }

  @keyframes bgmSpinArc {
    from {
      transform: rotate(0);
    }
    to {
      transform: rotate(1turn);
    }
  }

  @keyframes bgmDeckEnter {
    0% {
      opacity: 0;
      transform: translateY(12px) scale(.95);
    }
    100% {
      opacity: 1;
      transform: translate(0) scale(1);
    }
  }

  @keyframes bgmPing {
    0% {
      transform: scale(1);
      opacity: .6;
    }
    75%, 100% {
      transform: scale(2.2);
      opacity: 0;
    }
  }

  @keyframes bgmToastIn {
    from {
      opacity: 0;
      transform: translateY(4px);
    }
    to {
      opacity: 1;
      transform: translateY(0);
    }
  }

  @media (prefers-reduced-motion: reduce) {
    .bgm-deck,
    .bgm-disc__art img.is-playing,
    .bgm-deck__disc.is-playing img,
    .bgm-deck__dot.is-live::after,
    .bgm-spin,
    .bgm-toast {
      animation: none;
    }

    .bgm-capsule,
    .bgm-deck__needle {
      transition: none;
    }
  }
</style>

<style>
  /* 非 scoped：仅作用于 /music 页（body 上由 MusicView 挂 music-page-active）。
     640–720 仍隐藏浮窗避免压住传输条；≤639 改为常驻迷你胶囊（82×50，图标态） */
  @media (min-width: 640px) and (max-width: 720px) {
    body.music-page-active .bgm-dock {
      display: none !important;
    }
  }

  /* ≤639 兜底：把窄屏尺寸写死，避免任何 auto/百分比覆盖把固定层压成 0×0 */
  @media (max-width: 639px) {
    .bgm-dock {
      right: 12px;
      bottom: 86px;
    }

    .bgm-capsule,
    .bgm-capsule.is-paused {
      display: flex;
      width: 193px;
      min-width: 193px;
      max-width: calc(100vw - 24px);
      height: 54px;
    }

    .bgm-capsule.is-playing {
      width: 283px;
      min-width: 283px;
    }

    /* 82×50 图标态：scoped 的 78×54 带属性选择器，这里用更具体的选择器压过去 */
    body .bgm-dock .bgm-capsule.is-puck {
      width: 82px;
      min-width: 82px;
      height: 50px;
    }

    /* 上下各 5px，40×40 唱片正好不被裁切 */
    body .bgm-dock .bgm-capsule.is-puck .bgm-capsule__row {
      padding: 5px;
    }

    /* /music：卡片内播放条比普通页面更靠下，胶囊再抬高 24px，
       既不压住播放条 / 进度条，也与底部 Dock 保持 20px 以上间距 */
    body.music-page-active .bgm-dock,
    body.music-page-active.sn-dock-on .bgm-dock {
      bottom: calc(110px + env(safe-area-inset-bottom, 0px));
    }

    /* 返回顶部跟着上移，始终在胶囊上方 12px */
    body.music-page-active .bgm-top,
    body.music-page-active.sn-dock-on .bgm-top {
      bottom: calc(172px + env(safe-area-inset-bottom, 0px));
    }
  }
</style>
