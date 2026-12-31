<template>
  <div class="mv-page">
    <!-- 背景：单层固定图层，背景图直接由 CSS background 绘制（cover / 居中 / 不重复），
         避免 <img> 与容器各有图层时出现接缝或双层叠加；入场沿用全站 hero-fade -->
    <div class="mv-bg my-animation-hero-fade"
         :style="backgroundStyle"
         aria-hidden="true"></div>

    <!-- 内容入场沿用全站 slide-bottom（1s / ease-out / translateY 20%→0 + 渐显），与其它前台页同一套 -->
    <div class="mv-wrap my-animation-slide-bottom">
      <!-- ===== 主卡：冰蓝玻璃 ===== -->
      <section class="mv-card" aria-label="冰晶唱片室">
        <header class="mv-head">
          <div class="mv-brand">
            <span class="mv-logo" aria-hidden="true">
              <svg viewBox="0 0 24 24" width="37" height="37" fill="none">
                <circle cx="12" cy="12" r="11" fill="url(#mvLogoGrad)"/>
                <g stroke="#fff" stroke-width="1.6" fill="none" opacity=".92">
                  <circle cx="12" cy="12" r="6.4" opacity=".55"/>
                  <circle cx="12" cy="12" r="1.5" fill="#fff" stroke="none"/>
                </g>
                <path d="M13.6 6.2v7.1a2.6 2.6 0 1 1-1.4-2.3V7.4l3.6-.9v2.1z" fill="#fff"/>
                <defs>
                  <linearGradient id="mvLogoGrad" x1="0" y1="0" x2="24" y2="24">
                    <stop offset="0" stop-color="#38bdf8"/>
                    <stop offset="1" stop-color="#6366f1"/>
                  </linearGradient>
                </defs>
              </svg>
            </span>
            <h1 class="mv-title">冬日音乐屋 · 冰晶唱片室</h1>
            <span class="mv-badge">CRYSTAL LOUNGE</span>
          </div>

          <div class="mv-head-pills">
            <span class="mv-pill">
              <svg viewBox="0 0 24 24" width="12" height="12" fill="none" stroke="currentColor"
                   stroke-width="2" stroke-linecap="round" aria-hidden="true">
                <path d="M3 12h2l2-5 3 10 3-7 2 4h6"/>
              </svg>
              48.0kHz · 74 BPM
            </span>
            <span class="mv-pill mv-pill--pink">
              <svg viewBox="0 0 24 24" width="12" height="12" fill="currentColor" aria-hidden="true">
                <path d="M12 2.6l1.9 5.6 5.9.2-4.7 3.5 1.7 5.7L12 14.2l-4.8 3.4 1.7-5.7L4.2 8.4l5.9-.2z"/>
              </svg>
              共 {{ tracks.length }} 首私藏
            </span>
          </div>
        </header>

        <div class="mv-stage">
          <!-- 左栏：黑胶封面卡 -->
          <div class="mv-left">
            <div class="mv-disc" :class="{ 'is-playing': playing }">
              <div class="mv-disc-side">
                <span class="mv-disc-no">{{ pad(index + 1) }}</span>
                <span class="mv-disc-aside">{{ track.title }} · {{ track.artist }} · SQ</span>
              </div>
              <div class="mv-disc-art">
                <!-- 黑胶盘：直径约白框的 82%，播放时缓慢旋转 -->
                <span class="mv-vinyl" :class="{ 'is-spinning': playing }" aria-hidden="true">
                  <span class="mv-vinyl-label">{{ pad(index + 1) }}</span>
                </span>
                <img v-if="track.cover" :src="track.cover" :alt="track.title" class="mv-cover">
                <span v-else class="mv-disc-art--empty" aria-hidden="true"></span>
                <span class="mv-disc-sheen" aria-hidden="true"></span>
              </div>
              <span class="mv-disc-state">
                <svg v-if="playing" viewBox="0 0 24 24" width="9" height="9" fill="currentColor" aria-hidden="true">
                  <rect x="6" y="4" width="4" height="16" rx="1"></rect>
                  <rect x="14" y="4" width="4" height="16" rx="1"></rect>
                </svg>
                <svg v-else viewBox="0 0 24 24" width="9" height="9" fill="currentColor" style="margin-left:1px" aria-hidden="true">
                  <polygon points="6 3 20 12 6 21 6 3"></polygon>
                </svg>
                {{ playing ? 'PLAYING' : 'PAUSED' }}
              </span>
            </div>

            <h2 class="mv-track-name" :title="track.title">{{ track.title }}</h2>
            <p class="mv-track-meta">
              <span class="mv-pill mv-pill--pink mv-pill--sq">SQ 无损音质</span>
              <span class="mv-track-artist">歌手：{{ track.artist }}</span>
            </p>
            <p class="mv-track-album">专辑 · 站内收藏</p>
          </div>

          <!-- 右栏：大字歌词（「词」按钮可收起，收起后显示占位） -->
          <div class="mv-right">
            <div v-if="lyricsVisible" ref="lyricBox" class="mv-lyrics">
              <p v-for="(line, i) in lyrics"
                 :key="i"
                 class="mv-lyric"
                 :class="{ 'is-active': i === activeLyric, 'is-near': Math.abs(i - activeLyric) === 1 }"
                 @click="seekToLyric(line)">
                {{ line.text }}
              </p>
              <p v-if="!lyrics.length" class="mv-lyric mv-lyric--empty">
                这首歌暂无歌词，安静地听一会儿吧。
              </p>
            </div>
            <div v-else class="mv-lyrics mv-lyrics--hidden">
              <span>歌词已隐藏</span>
              <small>点传输条上的「词」重新展开</small>
            </div>
          </div>
        </div>

        <!-- 底部传输条 -->
        <footer class="mv-transport">
          <div class="mv-seek-row">
            <span class="mv-time">{{ currentText }}</span>
            <input class="mv-seek"
                   type="range"
                   min="0"
                   max="100"
                   step="0.1"
                   :value="percent"
                   :style="{ '--seek': percent + '%' }"
                   aria-label="播放进度"
                   @input="onSeek">
            <span class="mv-time">{{ durationText }}</span>
          </div>

          <div class="mv-ctrl-row">
            <div class="mv-now">
              <span class="mv-now-cover">
                <img v-if="track.cover" :src="track.cover" :alt="track.title">
              </span>
              <span class="mv-now-meta">
                <span class="mv-now-name">{{ track.title }}</span>
                <span class="mv-now-artist">{{ track.artist }}</span>
              </span>
            </div>

            <button type="button"
                    class="mv-ghost"
                    :class="{ 'is-on': liked }"
                    :title="liked ? '取消收藏' : '收藏'"
                    :aria-label="liked ? '取消收藏' : '收藏'"
                    @click="toggleLike">
              <svg viewBox="0 0 24 24" width="17" height="17" :fill="liked ? 'currentColor' : 'none'"
                   stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                <path d="M20.8 5.9a5.2 5.2 0 0 0-7.4 0L12 7.3l-1.4-1.4a5.2 5.2 0 1 0-7.4 7.4L12 22l8.8-8.7a5.2 5.2 0 0 0 0-7.4z"/>
              </svg>
            </button>

            <!-- 歌词显示开关：收起时右栏改为占位 -->
            <button type="button"
                    class="mv-ghost mv-ghost--word"
                    :class="{ 'is-on': !lyricsVisible }"
                    :title="lyricsVisible ? '收起歌词' : '展开歌词'"
                    :aria-label="lyricsVisible ? '收起歌词' : '展开歌词'"
                    @click="toggleLyrics">
              词
            </button>

            <button type="button"
                    class="mv-ghost"
                    :class="{ 'is-on': repeatOne }"
                    :title="repeatOne ? '关闭单曲循环' : '单曲循环'"
                    aria-label="单曲循环"
                    @click="repeatOne = !repeatOne">
              <svg viewBox="0 0 24 24" width="17" height="17" fill="none" stroke="currentColor"
                   stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                <path d="M4 9V7.5A2.5 2.5 0 0 1 6.5 5H19"/>
                <path d="M16.5 2.5 19 5l-2.5 2.5"/>
                <path d="M20 15v1.5A2.5 2.5 0 0 1 17.5 19H5"/>
                <path d="M7.5 21.5 5 19l2.5-2.5"/>
              </svg>
            </button>

            <button type="button" class="mv-ghost" title="上一首" aria-label="上一首" @click="prev">
              <svg viewBox="0 0 24 24" width="17" height="17" fill="currentColor" aria-hidden="true">
                <rect x="5" y="5" width="2.4" height="14" rx="1"/>
                <path d="M19 5v14L9 12z"/>
              </svg>
            </button>

            <button type="button"
                    class="mv-play"
                    :aria-label="playing ? '暂停' : '播放'"
                    :title="playing ? '暂停' : '播放'"
                    @click="toggle">
              <svg v-if="playing" viewBox="0 0 24 24" width="20" height="20" fill="currentColor" aria-hidden="true">
                <rect x="7" y="5" width="4" height="14" rx="1.2"/>
                <rect x="13" y="5" width="4" height="14" rx="1.2"/>
              </svg>
              <svg v-else viewBox="0 0 24 24" width="20" height="20" fill="currentColor" aria-hidden="true">
                <polygon points="7 4 20 12 7 20 7 4"/>
              </svg>
            </button>

            <button type="button" class="mv-ghost" title="下一首" aria-label="下一首" @click="next">
              <svg viewBox="0 0 24 24" width="17" height="17" fill="currentColor" aria-hidden="true">
                <rect x="16.6" y="5" width="2.4" height="14" rx="1"/>
                <path d="M5 5v14l10-7z"/>
              </svg>
            </button>

            <div class="mv-eq" :class="{ 'is-playing': playing }" aria-hidden="true">
              <i v-for="n in 16" :key="n" :style="{ '--i': n }"></i>
            </div>

            <div class="mv-volume">
              <span class="mv-vol-icon" aria-hidden="true">
                <svg v-if="!muted && volumeValue > 0" viewBox="0 0 24 24" width="14" height="14" fill="currentColor">
                  <path d="M4 9.5h3L11.5 6v12L7 14.5H4z"/>
                  <path d="M14.6 9.2a4 4 0 0 1 0 5.6M17 7a7 7 0 0 1 0 10" fill="none" stroke="currentColor"
                        stroke-width="1.6" stroke-linecap="round"/>
                </svg>
                <svg v-else viewBox="0 0 24 24" width="14" height="14" fill="currentColor">
                  <path d="M4 9.5h3L11.5 6v12L7 14.5H4z"/>
                  <path d="M14.5 9.5l3.5 5M18 9.5l-3.5 5" fill="none" stroke="currentColor"
                        stroke-width="1.6" stroke-linecap="round"/>
                </svg>
              </span>
              <input class="mv-vol-range"
                     type="range"
                     min="0"
                     max="100"
                     step="1"
                     :value="volumeValue"
                     :style="{ '--vol': volumeValue + '%' }"
                     aria-label="音量"
                     @input="onVolume">
              <span class="mv-vol-num">{{ volumeValue }}%</span>
            </div>
          </div>
        </footer>
      </section>

      <!-- ===== 下方两列 ===== -->
      <div class="mv-columns">
        <!-- 精选歌单 -->
        <section class="mv-panel" aria-label="精选歌单">
          <header class="mv-panel-head">
            <span class="mv-panel-title">
              <svg viewBox="0 0 24 24" width="15" height="15" fill="none" stroke="currentColor"
                   stroke-width="1.9" stroke-linecap="round" aria-hidden="true">
                <path d="M4 7h9M4 12h9M4 17h5"/>
                <circle cx="16.5" cy="16.5" r="2.4"/>
                <path d="M18.9 16.5V8.6l-2.2.7"/>
              </svg>
              精选歌单
            </span>
            <div class="mv-tabs">
              <button v-for="tab in tabs"
                      :key="tab.key"
                      type="button"
                      class="mv-tab"
                      :class="{ 'is-on': activeTab === tab.key }"
                      @click="activeTab = tab.key">
                {{ tab.label }} <i>{{ tab.count }}</i>
              </button>
            </div>
            <label class="mv-search">
              <svg viewBox="0 0 24 24" width="13" height="13" fill="none" stroke="currentColor"
                   stroke-width="2" stroke-linecap="round" aria-hidden="true">
                <circle cx="11" cy="11" r="6.5"/>
                <path d="m16 16 4 4"/>
              </svg>
              <input v-model="keyword" type="search" placeholder="搜歌名…" aria-label="搜索歌曲">
            </label>
          </header>

          <ul class="mv-list">
            <li v-for="item in filteredTracks"
                :key="item.id"
                class="mv-row"
                :class="{ 'is-active': item.index === index }"
                @click="play(item.index)">
              <span class="mv-row-idx">{{ pad(item.index + 1) }}</span>
              <span class="mv-row-cover">
                <img v-if="item.cover" :src="item.cover" :alt="item.title">
              </span>
              <span class="mv-row-meta">
                <span class="mv-row-name" :title="item.title">{{ item.title }}</span>
                <span class="mv-row-artist" :title="item.artist">{{ item.artist }}</span>
              </span>
              <span class="mv-pill mv-pill--cyan mv-pill--sq">SQ 无损</span>
              <span class="mv-row-time">{{ displayDuration(item) }}</span>
            </li>
            <li v-if="!filteredTracks.length" class="mv-row mv-row--empty">
              {{ keyword ? '没有匹配的曲目，换个关键词试试。' : '这一栏还没有曲目。' }}
            </li>
          </ul>
        </section>

        <!-- 私藏原声碟架 -->
        <section class="mv-panel" aria-label="私藏原声碟架">
          <header class="mv-panel-head">
            <span class="mv-panel-title">
              <svg viewBox="0 0 24 24" width="15" height="15" fill="none" stroke="currentColor"
                   stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                <circle cx="12" cy="12" r="8.4"/>
                <circle cx="12" cy="12" r="2"/>
              </svg>
              私藏原声碟架
            </span>
            <span class="mv-pill mv-pill--cyan">{{ shelf.length }} 张推荐</span>
          </header>

          <ul class="mv-shelf">
            <li v-for="item in shelf" :key="'shelf-' + item.id" class="mv-shelf-card" @click="play(item.index)">
              <span class="mv-shelf-cover">
                <img v-if="item.cover" :src="item.cover" :alt="item.title">
              </span>
              <span class="mv-shelf-body">
                <span class="mv-shelf-name" :title="item.title">{{ item.title }}</span>
                <span class="mv-shelf-desc">
                  收录于站内音乐库，配合右下角冰蓝播放器开启沉浸模式。
                </span>
                <span class="mv-shelf-tags">
                  <i>{{ item.artist }}</i>
                  <i>站内私藏</i>
                  <i>无损</i>
                </span>
              </span>
              <span class="mv-shelf-star">
                <svg viewBox="0 0 24 24" width="10" height="10" fill="currentColor" aria-hidden="true">
                  <path d="M12 2.6l1.9 5.6 5.9.2-4.7 3.5 1.7 5.7L12 14.2l-4.8 3.4 1.7-5.7L4.2 8.4l5.9-.2z"/>
                </svg>
                私藏
              </span>
            </li>
            <li v-if="!shelf.length" class="mv-shelf-card mv-shelf-card--empty">
              站内还没有音乐，播放器正在使用内置合成曲。
            </li>
          </ul>
        </section>
      </div>

      <p class="mv-foot">播放、切歌、进度与音量都会实时同步到右下角悬浮播放器。</p>

      <!-- 站点页脚：复用前台统一的 MyFooter，仅局部改成本页夜色玻璃配色 -->
      <div class="mv-footer">
        <MyFooter></MyFooter>
      </div>
    </div>
  </div>
</template>

<script>
  import { bgmController, bgmState } from '../utils/bgmShared'
  import { DEFAULT_BACKGROUND, pickSiteBackground } from '../utils/siteBackground'
  import MyFooter from '../components/common/MyFooter.vue'

  const LIKE_KEY = 'vates-music-likes'

  export default {
    name: 'MusicView',

    components: {
      MyFooter
    },

    data() {
      return {
        state: bgmState,
        keyword: '',
        activeTab: 'all',
        repeatOne: false,
        lyricsVisible: true,
        // 已用主 audio 预载过元数据的曲目 id，避免重复 load()
        preloadedId: '',
        // 播放过才知道真实时长（接口无 duration 字段），按曲目 id 缓存
        durationCache: {},
        likes: this.readLikes(),
        // 随机背景：规则与全站一致（后台指定图 > 资源管理「随机背景」> 本地默认图）
        pageBackground: '',
        backgroundFallbackUsed: false
      }
    },

    created() {
      this.resolveBackground()
    },

    mounted() {
      // 标记当前在 /music：窄屏下由播放器样式隐藏右下角浮窗，避免压住传输条控件；
      // 同时挂到 html 上，让页面滚动条也切成深色版（默认亮蓝滚动条在深色背景上像一道竖线）
      document.body.classList.add('music-page-active')
      document.documentElement.classList.add('music-page-active')
      // 首次渲染后把歌词定位到垂直中心
      this.$nextTick(() => this.centerActiveLyric())
    },

    beforeUnmount() {
      document.body.classList.remove('music-page-active')
      document.documentElement.classList.remove('music-page-active')
    },

    computed: {
      // 单层全屏背景：只由这一个 background-image 绘制，cover + center + no-repeat
      backgroundStyle() {
        return this.pageBackground
          ? {backgroundImage: 'url("' + this.pageBackground + '")'}
          : {}
      },

      // 随机背景池（后台「资源管理 → 随机背景」）：站点信息异步落地后据此再选一次
      backgroundPool() {
        const info = this.$store.state.webInfo || {}
        return info.randomBackground
      },

      tracks() {
        return this.state.tracks || []
      },

      index() {
        return this.state.index || 0
      },

      track() {
        return this.state.track || {}
      },

      playing() {
        return this.state.playing
      },

      muted() {
        return this.state.muted
      },

      volumeValue() {
        return this.state.muted ? 0 : this.state.volume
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

      // 歌词：来自悬浮播放器解析好的 LRC（共用同一份播放状态）
      lyrics() {
        return this.state.lyricLines || []
      },

      activeLyric() {
        return this.state.lyricIndex
      },

      liked() {
        const id = this.track.id
        return Boolean(id) && this.likes.indexOf(id) >= 0
      },

      tabs() {
        const all = this.tracks.length
        return [
          {key: 'all', label: '全部', count: all},
          {key: 'like', label: '红心', count: this.likeCount},
          {key: 'cloud', label: '云端音源', count: all}
        ]
      },

      likeCount() {
        return this.tracks.filter(item => this.likes.indexOf(item.id) >= 0).length
      },

      filteredTracks() {
        const rows = this.tracks.map((item, i) => ({...item, index: i}))
        const byTab = this.activeTab === 'like'
          ? rows.filter(item => this.likes.indexOf(item.id) >= 0)
          : rows
        const keyword = this.keyword.trim().toLowerCase()
        if (!keyword) {
          return byTab
        }
        return byTab.filter(item =>
          String(item.title || '').toLowerCase().indexOf(keyword) >= 0 ||
          String(item.artist || '').toLowerCase().indexOf(keyword) >= 0
        )
      },

      // 碟架：真实曲目数据，最多 3 张
      shelf() {
        return this.tracks.slice(0, 3).map((item, i) => ({...item, index: i}))
      }
    },

    watch: {
      // 站点信息在 HomeLayout 里异步写入 store，比本页 created 晚：
      // 首次访问时 created 只拿到缓存（可能为空），等随机背景池落地后再选一次
      backgroundPool: {
        deep: true,
        handler() {
          this.resolveBackground()
        }
      },

      // 曲目就绪或切歌后，用主 audio 预载一次元数据，让总时长立刻有值（不播放）
      'state.track': {
        immediate: true,
        deep: true,
        handler() {
          this.preloadCurrent()
        }
      },

      'state.lyricIndex'() {
        // 等高亮 class 落到 DOM 之后再量位置，否则滚动的还是上一行
        this.$nextTick(() => this.centerActiveLyric())
      },

      // 歌词数据到齐 / 切歌后重新定位（此时可能还没有高亮行）
      lyrics() {
        this.$nextTick(() => this.centerActiveLyric())
      },

      // 记录真实时长，列表里回填
      'state.duration'(value) {
        if (value > 0) {
          this.durationCache[this.track.id] = value
        }
      },

      // 单曲循环：播放结束（暂停且接近结尾）时回到开头重播
      'state.playing'(value) {
        if (value || !this.repeatOne) {
          return
        }
        const total = this.state.duration
        if (total > 0 && this.state.currentTime >= total - 1) {
          const player = bgmController()
          if (player) {
            player.seekPercent(0)
            player.togglePlay()
          }
        }
      }
    },

    methods: {
      /** 随机背景：先预加载再上屏（加载失败回落站点默认图，只兜底一次） */
      resolveBackground() {
        const picked = pickSiteBackground(this.$store.state.webInfo || {}, DEFAULT_BACKGROUND)
        if (!picked) {
          return
        }
        const probe = new Image()
        probe.onload = () => {
          this.pageBackground = picked
        }
        probe.onerror = () => {
          if (this.backgroundFallbackUsed || picked === DEFAULT_BACKGROUND) {
            return
          }
          this.backgroundFallbackUsed = true
          this.pageBackground = DEFAULT_BACKGROUND
        }
        probe.src = picked
      },

      pad(value) {
        return String(value).padStart(2, '0')
      },

      formatTime(seconds) {
        const total = Math.max(0, Math.floor(Number(seconds) || 0))
        return this.pad(Math.floor(total / 60)) + ':' + this.pad(total % 60)
      },

      displayDuration(item) {
        const known = item.duration || this.durationCache[item.id]
        if (!known) {
          return item.index === this.index && this.state.duration ? this.formatTime(this.state.duration) : '--:--'
        }
        if (typeof known === 'string' && known.indexOf(':') >= 0) {
          return known
        }
        return this.formatTime(known)
      },

      readLikes() {
        try {
          const raw = localStorage.getItem(LIKE_KEY)
          const list = raw ? JSON.parse(raw) : []
          return Array.isArray(list) ? list : []
        } catch (e) {
          return []
        }
      },

      saveLikes() {
        try {
          localStorage.setItem(LIKE_KEY, JSON.stringify(this.likes))
        } catch (e) {
          // 隐私模式下写入失败不影响播放
        }
      },

      toggleLike() {
        const id = this.track.id
        if (!id) {
          return
        }
        const at = this.likes.indexOf(id)
        if (at >= 0) {
          this.likes.splice(at, 1)
        } else {
          this.likes.push(id)
        }
        this.saveLikes()
      },

      // 所有播放操作都转交给悬浮播放器，页面本身不持有 audio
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

      play(index) {
        const player = bgmController()
        if (!player) {
          return
        }
        if (index === this.index) {
          if (!this.playing) {
            player.togglePlay()
          }
          return
        }
        player.selectTrack(index, true)
      },

      toggleLyrics() {
        this.lyricsVisible = !this.lyricsVisible
        if (this.lyricsVisible) {
          this.$nextTick(() => this.centerActiveLyric())
        }
      },

      /**
       * 暂停态也要显示总时长：借悬浮播放器的主 audio 预载当前曲目元数据
       * （preload=metadata + load()，不播放），切歌后由 watcher 再次调用。
       */
      preloadCurrent() {
        const player = bgmController()
        const track = this.track
        if (!player || typeof player.primeAudio !== 'function') {
          return
        }
        if (this.state.playing || !track || !track.audioUrl) {
          return
        }
        if (this.preloadedId === track.id) {
          return
        }
        this.preloadedId = track.id
        player.primeAudio()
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

      seekToLyric(line) {
        const player = bgmController()
        if (!player) {
          return
        }
        const total = this.state.duration
        if (!total || !line || !line.time) {
          return
        }
        player.seekPercent(Math.min(100, (line.time / total) * 100))
      },

      centerActiveLyric() {
        const box = this.$refs.lyricBox
        if (!box) {
          return
        }
        // 没有高亮行时（未到第一句 / 切歌后）以第一句为基准，避免顶部留白顶到看不见歌词
        const active = box.querySelector('.mv-lyric.is-active') || box.querySelector('.mv-lyric')
        if (!active) {
          return
        }
        // 用相对容器的位置计算：当前行内容顶部 = 行顶部 - 容器顶部 + 已滚动距离
        const top =
          active.getBoundingClientRect().top -
          box.getBoundingClientRect().top +
          box.scrollTop
        // 目标滚动量：让行中心落在歌词区垂直中心
        const target = top - (box.clientHeight - active.clientHeight) / 2
        box.scrollTo({top: Math.max(0, target), behavior: 'smooth'})
      }
    }
  }
</script>

<style scoped>
  /* ===== 页面：模糊风景底图 + 冰蓝渐变（只作用于本页） ===== */
  .mv-page {
    position: relative;
    min-height: 100vh;
    /* 顶部间距与茶室一致：导航 fixed 顶部 12 + 条体 60 = 72，再留 18 → 首屏内容顶边约 90px */
    padding: 90px 0 150px;
  }

  .mv-bg {
    position: fixed;
    inset: 0;
    z-index: 0;
    pointer-events: none;
    overflow: hidden;
    /* 单层全屏随机背景：底色 + cover 居中 + 不重复，任何比例的图都不会留缝；
       不再盖整页深色渐变 / 暗角，背景图原样显示，可读性交给卡片自身底色与局部文字阴影 */
    background-color: #071226;
    background-position: center center;
    background-size: cover;
    background-repeat: no-repeat;
  }

  :global(html.dark) .mv-bg {
    background-color: #061224;
  }

  .mv-wrap {
    position: relative;
    z-index: 1;
    /* 与顶部导航胶囊同一容器公式：min(92vw,1792px) 居中 + 16px 内边距，左右边缘对齐 */
    width: 100%;
    max-width: var(--ui-page-width);
    margin: 0 auto;
    padding: 0 var(--ui-page-gutter);
  }

  /* ===== 主卡 ===== */
  .mv-card {
    padding: 32px;
    border: 1px solid rgba(56, 189, 248, 0.45);
    border-radius: 35px;
    /* 冰玻璃：不透明度提高，背景再亮也不会从卡片里透出来（此前 .72 底部会发灰） */
    background: linear-gradient(180deg, rgba(255, 255, 255, 0.94), rgba(235, 246, 255, 0.89));
    box-shadow: 0 34px 90px -32px rgba(34, 211, 238, 0.62),
      0 12px 36px -22px rgba(14, 165, 233, 0.4),
      inset 0 1px 0 rgba(255, 255, 255, 0.9);
    backdrop-filter: blur(18px) saturate(160%);
    -webkit-backdrop-filter: blur(18px) saturate(160%);
    color: #0f172a;
  }

  :global(html.dark) .mv-card {
    border-color: rgba(103, 232, 249, 0.28);
    background: rgba(15, 35, 55, 0.62);
    color: #e6f3ff;
  }

  .mv-head {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    justify-content: space-between;
    gap: 12px;
  }

  .mv-brand {
    display: flex;
    align-items: center;
    gap: 10px;
    min-width: 0;
  }

  .mv-logo {
    display: inline-flex;
    flex-shrink: 0;
    filter: drop-shadow(0 6px 14px rgba(56, 189, 248, 0.45));
  }

  .mv-title {
    margin: 0;
    font-size: 16px;
    font-weight: 700;
    letter-spacing: -0.2px;
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
  }

  .mv-badge {
    flex-shrink: 0;
    padding: 3px 8px;
    border-radius: 7px;
    background: rgba(186, 230, 253, 0.72);
    color: #0369a1;
    font-size: 9.5px;
    font-weight: 700;
    letter-spacing: 0.14em;
  }

  :global(html.dark) .mv-badge {
    background: rgba(56, 189, 248, 0.22);
    color: #7dd3fc;
  }

  .mv-head-pills {
    display: flex;
    align-items: center;
    gap: 8px;
  }

  .mv-pill {
    display: inline-flex;
    align-items: center;
    gap: 4px;
    padding: 4px 9px;
    border: 1px solid rgba(255, 255, 255, 0.85);
    border-radius: 999px;
    background: rgba(255, 255, 255, 0.7);
    color: #0369a1;
    font-size: 11px;
    font-weight: 600;
    white-space: nowrap;
  }

  .mv-pill--pink {
    border-color: rgba(251, 207, 232, 0.9);
    background: rgba(252, 231, 243, 0.8);
    color: #db2777;
  }

  .mv-pill--cyan {
    border-color: rgba(165, 243, 252, 0.95);
    background: rgba(224, 247, 250, 0.9);
    color: #0e7490;
  }

  .mv-pill--sq {
    font-size: 10px;
    padding: 2px 7px;
    letter-spacing: 0.02em;
  }

  /* ===== 卡身两栏 ===== */
  .mv-stage {
    display: grid;
    grid-template-columns: 340px minmax(0, 1fr);
    gap: 36px;
    margin-top: 26px;
    align-items: stretch;
  }

  .mv-left {
    text-align: center;
  }

  /* 黑胶封面卡：白框 12px、圆角 26，封面微倾 + 右侧露出黑胶盘 */
  .mv-disc {
    position: relative;
    display: flex;
    gap: 6px;
    width: 256px;
    height: 256px;
    margin: 0 auto;
    padding: 12px;
    border-radius: 26px;
    background: #fff;
    box-shadow: 0 22px 46px -20px rgba(14, 116, 144, 0.42),
      inset 0 1px 0 rgba(255, 255, 255, 0.9);
    transition: box-shadow 0.4s ease;
  }

  .mv-disc.is-playing {
    box-shadow: 0 26px 60px -20px rgba(34, 211, 238, 0.68),
      0 0 0 1px rgba(56, 189, 248, 0.35),
      inset 0 1px 0 rgba(255, 255, 255, 0.9);
  }

  .mv-disc-side {
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: space-between;
    width: 22px;
    padding: 2px 0 4px;
    overflow: hidden;
  }

  .mv-disc-no {
    font-size: 9px;
    font-weight: 700;
    color: #64748b;
    letter-spacing: 0.08em;
  }

  .mv-disc-aside {
    writing-mode: vertical-rl;
    text-orientation: mixed;
    font-size: 8px;
    letter-spacing: 0.16em;
    color: #64748b;
    max-height: 190px;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  .mv-disc-art {
    position: relative;
    flex: 1;
    border-radius: 18px;
    overflow: hidden;
    /* 浅底衬托黑胶盘，避免黑胶与深色底糊成一片 */
    background: linear-gradient(160deg, #eef6fb, #dbeafe);
  }

  /* 黑胶盘：直径约卡片 86%，右缘与内层右缘相切，只从封面右侧探出约 50px */
  .mv-vinyl {
    position: absolute;
    right: 0;
    top: 50%;
    width: 86%;
    aspect-ratio: 1;
    border-radius: 50%;
    transform: translateY(-50%);
    background:
      repeating-radial-gradient(circle at 50% 50%, rgba(255, 255, 255, 0.055) 0 1px, rgba(0, 0, 0, 0) 1px 3px),
      radial-gradient(circle at 50% 50%, #26262b 0 18%, #14141a 42%, #0a0a0d 72%, #040406 100%);
    box-shadow: inset 0 0 0 1px rgba(255, 255, 255, 0.07),
      0 8px 18px -8px rgba(0, 0, 0, 0.7);
  }

  .mv-vinyl.is-spinning {
    animation: mv-spin 18s linear infinite;
  }

  @keyframes mv-spin {
    from {
      transform: translateY(-50%) rotate(0deg);
    }
    to {
      transform: translateY(-50%) rotate(360deg);
    }
  }

  .mv-vinyl-label {
    position: absolute;
    left: 50%;
    top: 50%;
    display: flex;
    align-items: center;
    justify-content: center;
    width: 30%;
    height: 30%;
    transform: translate(-50%, -50%);
    border-radius: 50%;
    background: radial-gradient(circle at 38% 32%, #bae6fd, #38bdf8 55%, #6366f1);
    color: #062b45;
    font-size: 9px;
    font-weight: 700;
    letter-spacing: 0.04em;
    box-shadow: inset 0 0 0 1px rgba(255, 255, 255, 0.45);
  }

  /* 封面：在白框内轻微 -3° 倾斜，左侧压住黑胶盘，右侧露出约 50px 盘面 */
  .mv-cover {
    position: absolute;
    left: 2%;
    top: 4%;
    z-index: 2;
    width: 72%;
    height: 92%;
    object-fit: cover;
    border-radius: 14px;
    transform: rotate(-3deg);
    box-shadow: 0 12px 26px -12px rgba(0, 0, 0, 0.65),
      0 0 0 1px rgba(255, 255, 255, 0.35);
  }

  .mv-disc-art--empty {
    display: block;
    width: 84%;
    height: 94%;
    border-radius: 14px;
    background: linear-gradient(150deg, #e0f2fe, #bae6fd);
  }

  .mv-disc-sheen {
    position: absolute;
    inset: 0;
    background: linear-gradient(140deg, rgba(255, 255, 255, 0.5), rgba(255, 255, 255, 0) 44%);
    pointer-events: none;
  }

  .mv-disc-state {
    position: absolute;
    /* 压在封面与黑胶之上，固定在白框内右下角 */
    z-index: 3;
    right: 18px;
    bottom: 18px;
    display: inline-flex;
    align-items: center;
    gap: 4px;
    padding: 4px 9px;
    border-radius: 999px;
    background: rgba(15, 23, 42, 0.62);
    color: #fff;
    font-size: 9px;
    font-weight: 700;
    letter-spacing: 0.1em;
    backdrop-filter: blur(6px);
  }

  .mv-track-name {
    margin: 18px 0 0;
    font-size: 20px;
    font-weight: 700;
    letter-spacing: -0.3px;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  .mv-track-meta {
    display: flex;
    align-items: center;
    justify-content: center;
    gap: 8px;
    margin: 8px 0 0;
    font-size: 12px;
    color: #475569;
  }

  :global(html.dark) .mv-track-meta,
  :global(html.dark) .mv-track-album {
    color: #a9c6dd;
  }

  .mv-track-album {
    margin: 6px 0 0;
    font-size: 11.5px;
    color: #64748b;
  }

  /* 歌词：行高 38、17px，非当前行 rgba(51,65,85,.55) */
  .mv-right {
    display: flex;
    align-items: center;
    min-height: 256px;
  }

  .mv-lyrics {
    width: 100%;
    max-height: 360px;
    padding: 60px 8px;
    overflow-y: auto;
    text-align: center;
    scrollbar-width: none;
    -webkit-mask-image: linear-gradient(180deg, transparent, #000 16%, #000 84%, transparent);
    mask-image: linear-gradient(180deg, transparent, #000 16%, #000 84%, transparent);
  }

  .mv-lyrics::-webkit-scrollbar {
    display: none;
  }

  /* 首尾留白：让第一行与最后一行也能滚到垂直中心（(360-38)/2 = 161） */
  .mv-lyrics:not(.mv-lyrics--hidden)::before,
  .mv-lyrics:not(.mv-lyrics--hidden)::after {
    content: "";
    display: block;
    height: 161px;
  }

  .mv-lyric {
    margin: 0 0 14px;
    font-size: 17px;
    line-height: 38px;
    font-weight: 500;
    /* 非当前行：比原先加深，浅色随机背景下也能读清 */
    color: rgba(30, 41, 59, 0.72);
    cursor: pointer;
    transition: color 0.35s ease, font-size 0.35s ease, transform 0.35s ease;
  }

  .mv-lyric:hover {
    color: rgba(15, 23, 42, 0.92);
  }

  .mv-lyric.is-active {
    font-size: 20px;
    font-weight: 700;
    /* 比天空蓝 #0ea5e9 再深一档：白卡上对比度从 2.4 提到 3.6，大字也够看 */
    color: #0284c7;
    transform: scale(1.02);
  }

  .mv-lyric--empty {
    cursor: default;
    color: rgba(30, 41, 59, 0.6);
  }

  /* 歌词收起后的占位 */
  .mv-lyrics--hidden {
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    gap: 6px;
    max-height: none;
    padding: 0;
    color: rgba(30, 41, 59, 0.62);
    -webkit-mask-image: none;
    mask-image: none;
  }

  .mv-lyrics--hidden span {
    font-size: 15px;
    font-weight: 600;
  }

  .mv-lyrics--hidden small {
    font-size: 11px;
    color: rgba(30, 41, 59, 0.5);
  }

  :global(html.dark) .mv-lyrics--hidden,
  :global(html.dark) .mv-lyrics--hidden small {
    color: rgba(203, 224, 240, 0.5);
  }

  :global(html.dark) .mv-lyric {
    color: rgba(203, 224, 240, 0.55);
  }

  :global(html.dark) .mv-lyric.is-active {
    color: #38bdf8;
  }

  /* ===== 传输条 ===== */
  .mv-transport {
    margin-top: 26px;
    padding: 14px 18px 16px;
    border: 1px solid rgba(255, 255, 255, 0.9);
    border-radius: 22px;
    background: rgba(255, 255, 255, 0.58);
    box-shadow: inset 0 1px 0 rgba(255, 255, 255, 0.9);
  }

  :global(html.dark) .mv-transport {
    border-color: rgba(103, 232, 249, 0.2);
    background: rgba(12, 32, 50, 0.55);
  }

  .mv-seek-row {
    display: flex;
    align-items: center;
    gap: 12px;
  }

  .mv-time {
    font-size: 11px;
    font-variant-numeric: tabular-nums;
    color: #0369a1;
    white-space: nowrap;
  }

  .mv-seek {
    -webkit-appearance: none;
    appearance: none;
    flex: 1;
    height: 6px;
    border-radius: 999px;
    background: linear-gradient(90deg,
      #22d3ee 0%,
      #67e8f9 calc(var(--seek) * 0.55),
      #f472b6 var(--seek),
      rgba(148, 197, 226, 0.35) var(--seek));
    outline: none;
    cursor: pointer;
  }

  .mv-seek::-webkit-slider-thumb {
    -webkit-appearance: none;
    width: 12px;
    height: 12px;
    border-radius: 999px;
    background: #fff;
    box-shadow: 0 2px 7px rgba(34, 211, 238, 0.7);
  }

  .mv-seek::-moz-range-thumb {
    width: 12px;
    height: 12px;
    border: 0;
    border-radius: 999px;
    background: #fff;
  }

  .mv-ctrl-row {
    display: flex;
    align-items: center;
    gap: 10px;
    margin-top: 10px;
  }

  .mv-now {
    display: flex;
    align-items: center;
    gap: 8px;
    min-width: 0;
    width: 168px;
  }

  .mv-now-cover {
    width: 40px;
    height: 40px;
    flex-shrink: 0;
    border-radius: 10px;
    overflow: hidden;
    background: linear-gradient(150deg, #e0f2fe, #bae6fd);
  }

  .mv-now-cover img {
    width: 100%;
    height: 100%;
    object-fit: cover;
    display: block;
  }

  .mv-now-meta {
    display: flex;
    flex-direction: column;
    min-width: 0;
  }

  .mv-now-name {
    font-size: 12.5px;
    font-weight: 600;
    color: #0f172a;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  .mv-now-artist {
    font-size: 11px;
    color: #64748b;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  :global(html.dark) .mv-now-name {
    color: #e6f3ff;
  }

  .mv-ghost {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    width: 32px;
    height: 32px;
    padding: 0;
    border: 0;
    border-radius: 999px;
    background: transparent;
    color: #64748b;
    cursor: pointer;
    transition: color 0.18s ease, background 0.18s ease, transform 0.18s ease;
  }

  .mv-ghost:hover {
    background: rgba(255, 255, 255, 0.8);
    color: #0ea5e9;
    transform: translateY(-1px);
  }

  .mv-ghost.is-on {
    color: #ec4899;
  }

  /* 「词」切换按钮：字号略小于图标，激活表示歌词已收起 */
  .mv-ghost--word {
    width: 30px;
    height: 30px;
    font-size: 12px;
    font-weight: 600;
    color: #64748b;
  }

  .mv-ghost--word.is-on {
    color: #0ea5e9;
    background: rgba(224, 242, 254, 0.9);
  }

  .mv-play {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    width: 48px;
    height: 48px;
    flex-shrink: 0;
    padding: 0;
    border: 0;
    border-radius: 999px;
    background: linear-gradient(135deg, #22d3ee, #38bdf8 48%, #f472b6);
    color: #fff;
    cursor: pointer;
    box-shadow: 0 12px 26px -8px rgba(34, 211, 238, 0.75);
    transition: transform 0.18s ease;
  }

  .mv-play:hover {
    transform: translateY(-1px) scale(1.03);
  }

  /* 16 段竖线均衡器 */
  .mv-eq {
    display: flex;
    align-items: center;
    gap: 3px;
    height: 26px;
    margin-left: 4px;
  }

  .mv-eq i {
    width: 3px;
    height: 100%;
    border-radius: 2px;
    background: linear-gradient(180deg, #22d3ee, #f472b6);
    transform-origin: center;
    transform: scaleY(0.28);
    opacity: 0.75;
  }

  .mv-eq.is-playing i {
    animation: mv-eq 1.1s ease-in-out infinite alternate;
    animation-delay: calc(var(--i) * 0.06s);
  }

  @keyframes mv-eq {
    from {
      transform: scaleY(0.22);
    }
    to {
      transform: scaleY(0.95);
    }
  }

  .mv-volume {
    display: flex;
    align-items: center;
    gap: 6px;
    margin-left: auto;
    padding: 3px 10px 3px 6px;
    border: 1px solid rgba(255, 255, 255, 0.9);
    border-radius: 999px;
    background: rgba(255, 255, 255, 0.72);
  }

  :global(html.dark) .mv-volume {
    border-color: rgba(103, 232, 249, 0.22);
    background: rgba(10, 30, 46, 0.6);
  }

  .mv-vol-icon {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    width: 20px;
    height: 20px;
    color: #64748b;
  }

  .mv-vol-range {
    -webkit-appearance: none;
    appearance: none;
    width: 92px;
    height: 4px;
    border-radius: 999px;
    background: linear-gradient(90deg, #22d3ee var(--vol), rgba(148, 197, 226, 0.35) var(--vol));
    outline: none;
    cursor: pointer;
  }

  .mv-vol-range::-webkit-slider-thumb {
    -webkit-appearance: none;
    width: 10px;
    height: 10px;
    border-radius: 999px;
    background: #fff;
    box-shadow: 0 2px 6px rgba(34, 211, 238, 0.65);
  }

  .mv-vol-range::-moz-range-thumb {
    width: 10px;
    height: 10px;
    border: 0;
    border-radius: 999px;
    background: #fff;
  }

  .mv-vol-num {
    width: 32px;
    font-size: 11px;
    text-align: right;
    color: #0369a1;
    font-variant-numeric: tabular-nums;
  }

  /* ===== 下方两列 ===== */
  .mv-columns {
    display: grid;
    grid-template-columns: minmax(0, 1.45fr) minmax(0, 1fr);
    gap: 20px;
    margin-top: 20px;
  }

  .mv-panel {
    padding: 18px;
    border: 1px solid rgba(56, 189, 248, 0.28);
    border-radius: 26px;
    background: rgba(255, 255, 255, 0.92);
    box-shadow: 0 18px 44px -28px rgba(14, 116, 144, 0.42);
    backdrop-filter: blur(14px) saturate(140%);
    -webkit-backdrop-filter: blur(14px) saturate(140%);
  }

  :global(html.dark) .mv-panel {
    border-color: rgba(103, 232, 249, 0.2);
    background: rgba(12, 32, 50, 0.55);
  }

  .mv-panel-head {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: 10px;
    margin-bottom: 12px;
  }

  .mv-panel-title {
    display: inline-flex;
    align-items: center;
    gap: 6px;
    font-size: 14px;
    font-weight: 700;
    color: #0f172a;
  }

  :global(html.dark) .mv-panel-title {
    color: #e6f3ff;
  }

  .mv-tabs {
    display: flex;
    align-items: center;
    gap: 6px;
  }

  .mv-tab {
    padding: 4px 9px;
    border: 1px solid rgba(255, 255, 255, 0.9);
    border-radius: 999px;
    background: rgba(255, 255, 255, 0.62);
    color: #475569;
    font-size: 11px;
    cursor: pointer;
    transition: all 0.18s ease;
  }

  .mv-tab i {
    font-style: normal;
    margin-left: 3px;
    color: #0ea5e9;
    font-weight: 700;
  }

  .mv-tab.is-on {
    border-color: rgba(34, 211, 238, 0.7);
    background: linear-gradient(135deg, rgba(34, 211, 238, 0.22), rgba(244, 114, 182, 0.16));
    color: #0e7490;
    font-weight: 600;
  }

  .mv-search {
    display: inline-flex;
    align-items: center;
    gap: 5px;
    margin-left: auto;
    padding: 4px 10px;
    border: 1px solid rgba(255, 255, 255, 0.9);
    border-radius: 999px;
    background: rgba(255, 255, 255, 0.72);
    color: #64748b;
  }

  .mv-search input {
    width: 96px;
    border: 0;
    background: transparent;
    outline: none;
    font-size: 11px;
    color: #0f172a;
  }

  :global(html.dark) .mv-search input {
    color: #e6f3ff;
  }

  .mv-list {
    margin: 0;
    padding: 0;
    list-style: none;
  }

  .mv-row {
    display: grid;
    grid-template-columns: 26px 36px minmax(0, 1fr) auto 48px;
    align-items: center;
    gap: 10px;
    padding: 7px 10px;
    border-radius: 14px;
    cursor: pointer;
    transition: background 0.18s ease;
  }

  .mv-row:hover {
    background: rgba(255, 255, 255, 0.62);
  }

  .mv-row.is-active {
    background: linear-gradient(90deg, rgba(34, 211, 238, 0.24), rgba(244, 114, 182, 0.14));
    box-shadow: inset 0 0 0 1px rgba(56, 189, 248, 0.45);
  }

  .mv-row-idx {
    font-size: 11px;
    font-variant-numeric: tabular-nums;
    color: #64748b;
  }

  .mv-row-cover {
    width: 36px;
    height: 36px;
    border-radius: 9px;
    overflow: hidden;
    background: linear-gradient(150deg, #e0f2fe, #bae6fd);
  }

  .mv-row-cover img {
    width: 100%;
    height: 100%;
    object-fit: cover;
    display: block;
  }

  .mv-row-meta {
    display: flex;
    flex-direction: column;
    min-width: 0;
  }

  .mv-row-name {
    font-size: 12.5px;
    font-weight: 600;
    color: #0f172a;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  .mv-row-artist {
    font-size: 11px;
    color: #64748b;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  :global(html.dark) .mv-row-name {
    color: #e6f3ff;
  }

  .mv-row-time {
    font-size: 11px;
    font-variant-numeric: tabular-nums;
    text-align: right;
    color: #64748b;
  }

  .mv-row--empty {
    display: block;
    padding: 16px 10px 20px;
    font-size: 12px;
    color: #64748b;
    cursor: default;
  }

  /* 碟架 */
  .mv-shelf {
    margin: 0;
    padding: 0;
    list-style: none;
    display: flex;
    flex-direction: column;
    gap: 10px;
  }

  .mv-shelf-card {
    position: relative;
    display: flex;
    gap: 10px;
    padding: 10px;
    border: 1px solid rgba(255, 255, 255, 0.92);
    border-radius: 18px;
    background: rgba(255, 255, 255, 0.66);
    cursor: pointer;
    transition: transform 0.2s ease, box-shadow 0.2s ease;
  }

  .mv-shelf-card:hover {
    transform: translateY(-1px);
    box-shadow: 0 14px 30px -20px rgba(14, 116, 144, 0.5);
  }

  :global(html.dark) .mv-shelf-card {
    border-color: rgba(103, 232, 249, 0.18);
    background: rgba(12, 32, 50, 0.5);
  }

  .mv-shelf-cover {
    width: 64px;
    height: 64px;
    flex-shrink: 0;
    border-radius: 12px;
    overflow: hidden;
    background: linear-gradient(150deg, #e0f2fe, #bae6fd);
  }

  .mv-shelf-cover img {
    width: 100%;
    height: 100%;
    object-fit: cover;
    display: block;
  }

  .mv-shelf-body {
    display: flex;
    flex-direction: column;
    min-width: 0;
    padding-right: 44px;
  }

  .mv-shelf-name {
    font-size: 12.5px;
    font-weight: 700;
    color: #0f172a;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  :global(html.dark) .mv-shelf-name {
    color: #e6f3ff;
  }

  .mv-shelf-desc {
    margin-top: 3px;
    font-size: 11px;
    line-height: 1.6;
    color: #64748b;
    display: -webkit-box;
    -webkit-line-clamp: 2;
    -webkit-box-orient: vertical;
    overflow: hidden;
  }

  .mv-shelf-tags {
    display: flex;
    flex-wrap: wrap;
    gap: 5px;
    margin-top: 6px;
  }

  .mv-shelf-tags i {
    padding: 1px 6px;
    border-radius: 6px;
    background: rgba(224, 242, 254, 0.9);
    color: #0e7490;
    font-size: 9.5px;
    font-style: normal;
  }

  :global(html.dark) .mv-shelf-tags i {
    background: rgba(56, 189, 248, 0.18);
    color: #7dd3fc;
  }

  .mv-shelf-star {
    position: absolute;
    top: 10px;
    right: 10px;
    display: inline-flex;
    align-items: center;
    gap: 3px;
    padding: 2px 7px;
    border-radius: 999px;
    background: rgba(254, 243, 199, 0.9);
    color: #b45309;
    font-size: 9.5px;
    font-weight: 700;
  }

  .mv-shelf-card--empty {
    font-size: 12px;
    color: #64748b;
    cursor: default;
  }

  .mv-foot {
    /* 只给这一行文字自己一条极淡的局部底衬：整页不再压暗，靠局部对比保证可读 */
    width: fit-content;
    margin: 16px auto 0;
    padding: 7px 16px;
    border-radius: 999px;
    font-size: 11.5px;
    text-align: center;
    color: rgba(240, 249, 255, 0.94);
    background: linear-gradient(180deg, rgba(6, 18, 38, 0.34), rgba(6, 18, 38, 0.44));
    text-shadow: 0 1px 2px rgba(0, 0, 0, 0.45);
  }

  /* 站点页脚：复用 MyFooter，但把它的主题变量在本页改成夜色玻璃配色（自定义属性可穿透 scoped） */
  .mv-footer {
    margin: 26px 0 0;
    /* 页脚文字是浅色：只在页脚自身铺一条很淡的局部渐变，不再依赖整页压暗 */
    padding: 14px 18px 8px;
    border-radius: 22px;
    background: linear-gradient(180deg, rgba(6, 18, 38, 0.26), rgba(6, 18, 38, 0.44));
    text-shadow: 0 1px 2px rgba(0, 0, 0, 0.38);
    max-width: 100%;
    box-sizing: border-box;
    overflow-x: hidden;
    --footerSurface: transparent;
    --favoriteBg: transparent;
    --cardBg: rgba(255, 255, 255, 0.10);
    --fontColor: #e6f3ff;
    --maxGreyFont: rgba(226, 240, 255, 0.78);
    --textBlue: #7dd3fc;
    --borderColor: rgba(226, 240, 255, 0.22);
    --borderHoverColor: rgba(226, 240, 255, 0.32);
    --themeBackground: rgba(255, 255, 255, 0.10);
  }

  .mv-footer :deep(.myFooter-wrap) {
    background: transparent;
    max-width: 100%;
    box-sizing: border-box;
  }

  .mv-footer :deep(.myFooter) {
    background: transparent;
    color: rgba(226, 240, 255, 0.9);
    max-width: 100%;
    box-sizing: border-box;
  }

  /* 页脚内的浅色分隔线、阴影在深色底上不可见，改成冷白细线 */
  .mv-footer :deep(.footer-divider),
  .mv-footer :deep(.footer-meta) {
    color: rgba(226, 240, 255, 0.82);
  }

  /* ===== 响应式 ===== */
  @media (max-width: 1024px) {
    .mv-card {
      padding: 24px;
      border-radius: 28px;
    }

    .mv-stage {
      grid-template-columns: 300px minmax(0, 1fr);
      gap: 22px;
    }

    .mv-lyrics {
      max-height: 300px;
    }

    .mv-now {
      width: 140px;
    }

    .mv-vol-range {
      width: 70px;
    }
  }

  @media (max-width: 720px) {
    .mv-page {
      /* 移动端导航同为 12 + 60，保持与桌面一致的 18px 安全距离 */
      padding: 90px 0 180px;
    }

    .mv-wrap {
      /* 窄屏导航胶囊左右各 16px，这里与它对齐（容器变量在窄屏为 8px，会错开 8px） */
      padding: 0 16px;
    }

    .mv-card {
      padding: 18px 16px 16px;
      border-radius: 24px;
    }

    .mv-head {
      gap: 8px;
    }

    .mv-title {
      font-size: 14px;
    }

    .mv-badge {
      display: none;
    }

    .mv-stage {
      grid-template-columns: minmax(0, 1fr);
      gap: 16px;
      margin-top: 18px;
    }

    .mv-disc {
      width: 200px;
      height: 200px;
      border-radius: 22px;
    }

    /* 窄屏小卡：胶囊收小一点，保证「PAUSED」整词落在白框内不被裁 */
    .mv-disc-state {
      right: 14px;
      bottom: 14px;
      padding: 3px 8px;
      font-size: 8.5px;
      letter-spacing: 0.08em;
    }

    .mv-disc-art {
      border-radius: 15px;
    }

    .mv-right {
      min-height: 0;
    }

    .mv-lyrics {
      max-height: 220px;
      padding: 34px 2px;
    }

    .mv-lyric {
      font-size: 15px;
      line-height: 32px;
    }

    .mv-lyric.is-active {
      font-size: 17px;
    }

    .mv-ctrl-row {
      flex-wrap: wrap;
      justify-content: center;
      gap: 8px;
    }

    .mv-now {
      width: 100%;
      justify-content: center;
    }

    .mv-eq {
      order: 5;
      height: 20px;
    }

    .mv-volume {
      order: 6;
      margin-left: 0;
      width: 100%;
      justify-content: center;
    }

    .mv-vol-range {
      width: 120px;
    }

    .mv-columns {
      grid-template-columns: minmax(0, 1fr);
    }

    .mv-row {
      grid-template-columns: 24px 34px minmax(0, 1fr) 44px;
    }

    .mv-row .mv-pill--sq {
      display: none;
    }

    .mv-search {
      margin-left: 0;
      width: 100%;
    }

    .mv-search input {
      width: 100%;
    }
  }
</style>

<style>
  /* /music 整页压在深色随机背景上，而顶栏静止时是透明的：
     导航文字必须切成冷白 + 投影，否则深色字压在深色背景上几乎读不出来。
     与首页「导航压在头图」的处理保持同一套变量，且只在桌面宽度生效——
     窄屏顶栏的站名 / 菜单按钮自带玻璃底，仍用深色字。 */
  body.music-page-active {
    background: #061224;
  }

  /* 页面滚动条：默认的亮蓝滚动条压在深色背景上像一道竖向亮线，本页改成暗色细条。
     只改 webkit 伪元素，不设置 scrollbar-color——后者会让浏览器改用 15px 的原生粗滚动条。 */
  html.music-page-active::-webkit-scrollbar-track {
    background-color: rgba(148, 197, 233, 0.12);
  }

  html.music-page-active::-webkit-scrollbar-thumb {
    background-color: rgba(125, 211, 252, 0.5);
    background-image: none;
  }

  @media screen and (min-width: 768px) {
    body.music-page-active .toolbar-content {
      color: #eaf6ff;
    }

    body.music-page-active .toolbar-content .toolbar-title,
    body.music-page-active .toolbar-content .toolbar-title h2,
    body.music-page-active .toolbar-content .nav-pill,
    body.music-page-active .toolbar-content .nav-dropdown-trigger {
      color: #eaf6ff;
      text-shadow: 0 1px 3px rgba(0, 0, 0, 0.55);
    }

    body.music-page-active .toolbar-content .nav-pill:hover,
    body.music-page-active .toolbar-content .nav-dropdown-trigger:hover,
    body.music-page-active .toolbar-content .nav-dropdown-trigger.is-open {
      background: rgba(255, 255, 255, 0.14);
    }

    body.music-page-active .toolbar-content .nav-pill.is-active,
    body.music-page-active .toolbar-content .nav-dropdown-trigger.is-active {
      color: #ffffff;
      background: rgba(255, 255, 255, 0.22);
    }
  }
</style>
