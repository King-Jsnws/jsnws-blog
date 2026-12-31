<template>
  <div class="mv-page" @click="spawnRipple">
    <!-- 背景：单层固定图层，背景图直接由 CSS background 绘制（cover / 居中 / 不重复）；
         缓慢 ken-burns 由 rAF 逐帧写入 transform（与 makicat 一致，无 CSS keyframes） -->
    <div class="mv-bg"
         :style="backgroundStyle"
         aria-hidden="true"></div>

    <!-- 内容入场：整页 150ms 透明度淡入（不逐元素 stagger、不带位移），与 makicat 一致 -->
    <div class="mv-wrap">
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
          <!-- 左栏：黑胶封面卡（鼠标进入时 JS 驱动 3D 倾斜 + 高光） -->
          <div class="mv-left">
            <div class="mv-disc"
                 :class="{ 'is-playing': playing }"
                 :style="discTiltStyle"
                 @pointermove="onDiscPointerMove"
                 @pointerleave="onDiscPointerLeave">
              <div class="mv-disc-side">
                <span class="mv-disc-no">{{ pad(index + 1) }}</span>
                <span class="mv-disc-aside">{{ track.title }} · {{ track.artist }} · SQ</span>
              </div>
              <div class="mv-disc-art">
                <!-- 黑胶盘：直径约白框的 82%，播放时 14s 匀速旋转，暂停用 animation-play-state 冻结 -->
                <span class="mv-vinyl" :class="{ 'is-paused': !playing }" aria-hidden="true">
                  <span class="mv-vinyl-label">{{ pad(index + 1) }}</span>
                </span>
                <img v-if="track.cover" :src="track.cover" :alt="track.title" class="mv-cover">
                <span v-else class="mv-disc-art--empty" aria-hidden="true"></span>
                <span class="mv-disc-sheen" aria-hidden="true"></span>
                <span class="mv-disc-glow" aria-hidden="true"></span>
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

        <!-- 底部播放条：按 makicat TRANSPORT.md 规格重排（行 1 进度，行 2 三组 space-between） -->
        <footer class="mv-transport">
          <!-- 行 1：左右时间 40 + 轨道（填充 / 圆点 / 透明 range） -->
          <div class="mv-progress">
            <span class="mv-progress__time">{{ currentText }}</span>
            <div class="mv-progress__wrap">
              <div class="mv-progress__track">
                <div class="mv-progress__fill" :style="{ width: percent + '%' }"></div>
              </div>
              <span class="mv-progress__thumb" :style="{ left: 'calc(' + percent + '% - 6px)' }"></span>
              <input class="mv-progress__range"
                     type="range"
                     min="0"
                     max="100"
                     step="0.1"
                     :value="percent"
                     aria-label="播放进度条"
                     @input="onSeek">
            </div>
            <span class="mv-progress__time mv-progress__time--right">{{ durationText }}</span>
          </div>

          <!-- 行 2：左组（封面 / 歌名歌手 / 收藏 32 / 词 32） → 控制组 → 右组（频谱 124×26 + 音量胶囊 278×34） -->
          <div class="mv-controls-row">
            <div class="mv-meta">
              <span class="mv-meta__cover">
                <img v-if="track.cover" :src="track.cover" :alt="track.title">
              </span>
              <span class="mv-meta__text">
                <span class="mv-meta__title">{{ track.title }}</span>
                <span class="mv-meta__artist">{{ track.artist }}</span>
              </span>

              <button type="button"
                      class="mv-btn mv-btn--sm"
                      :class="{ 'is-on': liked }"
                      :title="liked ? '取消收藏' : '收藏'"
                      :aria-label="liked ? '取消收藏歌曲' : '红心收藏歌曲'"
                      @click="toggleLike">
                <svg viewBox="0 0 24 24" width="16" height="16" :fill="liked ? 'currentColor' : 'none'"
                     stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                  <path d="M20.8 5.9a5.2 5.2 0 0 0-7.4 0L12 7.3l-1.4-1.4a5.2 5.2 0 1 0-7.4 7.4L12 22l8.8-8.7a5.2 5.2 0 0 0 0-7.4z"/>
                </svg>
              </button>

              <!-- 歌词显示开关：收起时右栏改为占位（参考站没有这个键，按原功能保留成同尺寸小键） -->
              <button type="button"
                      class="mv-btn mv-btn--sm mv-btn--word"
                      :class="{ 'is-on': !lyricsVisible }"
                      :title="lyricsVisible ? '收起歌词' : '展开歌词'"
                      :aria-label="lyricsVisible ? '收起歌词' : '展开歌词'"
                      @click="toggleLyrics">
                词
              </button>
            </div>

            <div class="mv-controls">
              <button type="button"
                      class="mv-btn"
                      :class="{ 'is-on': repeatOne }"
                      :title="repeatOne ? '关闭单曲循环' : '单曲循环'"
                      aria-label="切换播放模式"
                      @click="repeatOne = !repeatOne">
                <svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor"
                     stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                  <path d="M4 9V7.5A2.5 2.5 0 0 1 6.5 5H19"/>
                  <path d="M16.5 2.5 19 5l-2.5 2.5"/>
                  <path d="M20 15v1.5A2.5 2.5 0 0 1 17.5 19H5"/>
                  <path d="M7.5 21.5 5 19l2.5-2.5"/>
                </svg>
              </button>

              <button type="button" class="mv-btn" title="上一首" aria-label="上一首" @click="prev">
                <svg viewBox="0 0 24 24" width="16" height="16" fill="currentColor" aria-hidden="true">
                  <rect x="5" y="5" width="2.4" height="14" rx="1"/>
                  <path d="M19 5v14L9 12z"/>
                </svg>
              </button>

              <button type="button"
                      class="mv-play"
                      :aria-label="playing ? '暂停' : '开始播放'"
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

              <button type="button" class="mv-btn" title="下一首" aria-label="下一首" @click="next">
                <svg viewBox="0 0 24 24" width="16" height="16" fill="currentColor" aria-hidden="true">
                  <rect x="16.6" y="5" width="2.4" height="14" rx="1"/>
                  <path d="M5 5v14l10-7z"/>
                </svg>
              </button>
            </div>

            <div class="mv-row-right">
              <!-- 频谱：canvas 定宽 124×26（24 条 / 宽 4 / 间距 1 / 单色 #38bdf8），<1280 隐藏 -->
              <canvas ref="spectrumRef" class="mv-spectrum" width="140" height="28" aria-hidden="true"></canvas>

              <div class="mv-volume" title="拖动、点击 ± 或滚动滚轮精确调节音量（1% 步进）">
                <button type="button" class="mv-vol-mute" :aria-label="muted ? '取消静音' : '静音'" @click="toggleMute">
                  <svg v-if="!muted && volumeValue > 0" viewBox="0 0 24 24" width="16" height="16" fill="currentColor" aria-hidden="true">
                    <path d="M4 9.5h3L11.5 6v12L7 14.5H4z"/>
                    <path d="M14.6 9.2a4 4 0 0 1 0 5.6M17 7a7 7 0 0 1 0 10" fill="none" stroke="currentColor"
                          stroke-width="1.6" stroke-linecap="round"/>
                  </svg>
                  <svg v-else viewBox="0 0 24 24" width="16" height="16" fill="currentColor" aria-hidden="true">
                    <path d="M4 9.5h3L11.5 6v12L7 14.5H4z"/>
                    <path d="M14.5 9.5l3.5 5M18 9.5l-3.5 5" fill="none" stroke="currentColor"
                          stroke-width="1.6" stroke-linecap="round"/>
                  </svg>
                </button>
                <button type="button" class="mv-vol-btn" aria-label="音量减 1%" @click="nudgeVolume(-1)">−</button>
                <div class="mv-vol-slide">
                  <div class="mv-vol-track">
                    <div class="mv-vol-fill" :style="{ width: volumeValue + '%' }"></div>
                  </div>
                  <span class="mv-vol-thumb" :style="{ left: 'calc(' + volumeValue + '% - 6px)' }"></span>
                  <input class="mv-progress__range"
                         type="range"
                         min="0"
                         max="100"
                         step="1"
                         :value="volumeValue"
                         aria-label="拖动、点击 ± 或滚动滚轮精确调节音量（1% 步进）"
                         @input="onVolume"
                         @wheel.prevent="nudgeVolume($event.deltaY < 0 ? 1 : -1)">
                </div>
                <button type="button" class="mv-vol-btn" aria-label="音量加 1%" @click="nudgeVolume(1)">＋</button>
                <span class="mv-vol-pct">{{ volumeValue }}%</span>
              </div>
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
        backgroundFallbackUsed: false,
        // 背景 ken-burns：rAF 逐帧写 transform（scale 1.03–1.05 / 平移 ±12px）
        bgScale: 1.04,
        bgX: 0,
        bgY: 0,
        // 封面 3D 倾斜：指针位置换算成 rotateY ±6.8° / rotateX ±5.8°，并写高光位置
        tiltX: 0,
        tiltY: 0,
        sheenX: 50,
        sheenY: 50,
        sheen: 0
      }
    },

    created() {
      this.bgRaf = null
      this.spectrumRaf = null
      // 频谱柱高（24 条）在 4–18 之间平滑扰动，暂停时回落到 4
      this.spectrumLevels = new Array(24).fill(4)
      this.resolveBackground()
    },

    mounted() {
      // 标记当前在 /music：窄屏下由播放器样式隐藏右下角浮窗，避免压住传输条控件；
      // 同时挂到 html 上，让页面滚动条也切成深色版（默认亮蓝滚动条在深色背景上像一道竖线）
      document.body.classList.add('music-page-active')
      document.documentElement.classList.add('music-page-active')
      // 首次渲染后把歌词定位到垂直中心
      this.$nextTick(() => this.centerActiveLyric())
      this.startBackgroundDrift()
      this.$nextTick(() => this.syncSpectrum())
    },

    beforeUnmount() {
      document.body.classList.remove('music-page-active')
      document.documentElement.classList.remove('music-page-active')
      this.stopBackgroundDrift()
      if (this.spectrumRaf) {
        cancelAnimationFrame(this.spectrumRaf)
        this.spectrumRaf = null
      }
    },

    computed: {
      // 单层全屏背景：只由这一个 background-image 绘制，cover + center + no-repeat；
      // transform 由 rAF 缓慢推进（ken-burns），与滚动位置无关
      backgroundStyle() {
        const style = {
          transform: 'scale(' + this.bgScale.toFixed(4) + ') translate3d(' +
            this.bgX.toFixed(2) + 'px,' + this.bgY.toFixed(2) + 'px,0)'
        }
        if (this.pageBackground) {
          style.backgroundImage = 'url("' + this.pageBackground + '")'
        }
        return style
      },

      // 封面 3D 倾斜：容器 perspective(900px)，过渡由 CSS .3s cubic-bezier(0,0,.2,1) 负责
      discTiltStyle() {
        const style = {
          transform: 'perspective(900px) rotateY(' + this.tiltY.toFixed(2) + 'deg) rotateX(' +
            this.tiltX.toFixed(2) + 'deg) translate3d(0,' + (this.sheen ? -3 : 0) + 'px,0)',
          '--hx': this.sheenX + '%',
          '--hy': this.sheenY + '%',
          '--sheen': this.sheen
        }
        return style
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
      // 播放态切换：频谱随之启停（暂停时柱高回落到 4）
      playing: {
        handler() {
          this.syncSpectrum()
        }
      },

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

      // 音量 ±1%（按钮 / 滚轮），与滑块共用同一个 controller 写入
      nudgeVolume(delta) {
        const player = bgmController()
        if (player) {
          const next = Math.min(100, Math.max(0, Number(this.volumeValue) + delta))
          player.setVolumeValue(next)
        }
      },

      toggleMute() {
        const player = bgmController()
        if (player) {
          player.toggleMute()
        }
      },

      // 频谱：canvas 定宽 124×26，24 条、宽 4、间距 1、单色 #38bdf8，播放时逐帧扰动
      drawSpectrum() {
        const canvas = this.$refs.spectrumRef
        if (!canvas) {
          return
        }
        const ctx = canvas.getContext('2d')
        if (!ctx) {
          return
        }
        const BARS = 24
        const BAR_W = 4
        const GAP = 1
        const height = canvas.height
        ctx.clearRect(0, 0, canvas.width, height)
        ctx.fillStyle = 'rgba(56, 189, 248, .85)'
        for (let i = 0; i < BARS; i += 1) {
          const level = this.spectrumLevels[i] || 4
          ctx.fillRect(i * (BAR_W + GAP), height - level, BAR_W, level)
        }
      },

      tickSpectrum() {
        this.spectrumLevels = this.spectrumLevels.map((level) => {
          const target = 4 + Math.random() * 14
          return level + (target - level) * 0.3
        })
        this.drawSpectrum()
        this.spectrumRaf = requestAnimationFrame(this.tickSpectrum)
      },

      // 播放态才跑 rAF；暂停时把柱高回落到 4 并停表
      syncSpectrum() {
        if (this.spectrumRaf) {
          cancelAnimationFrame(this.spectrumRaf)
          this.spectrumRaf = null
        }
        if (this.playing) {
          this.tickSpectrum()
          return
        }
        this.spectrumLevels = this.spectrumLevels.map(() => 4)
        this.drawSpectrum()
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
        // 与 makicat 一致：原生 scrollTop 一次到位（每行固定 36px），不做平滑滚动
        box.scrollTop = Math.max(0, target)
      },

      /** 背景 ken-burns：rAF 缓慢推进，scale 在 1.03–1.05 间往返，平移 ±12px */
      startBackgroundDrift() {
        if (this.bgRaf) {
          return
        }
        const start = performance.now()
        const loop = (now) => {
          const t = (now - start) / 1000
          this.bgScale = 1.04 + 0.01 * Math.sin(t * 0.22)
          this.bgX = 12 * Math.sin(t * 0.16)
          this.bgY = 8 * Math.cos(t * 0.13)
          this.bgRaf = requestAnimationFrame(loop)
        }
        this.bgRaf = requestAnimationFrame(loop)
      },

      stopBackgroundDrift() {
        if (this.bgRaf) {
          cancelAnimationFrame(this.bgRaf)
          this.bgRaf = null
        }
      },

      /** 封面指针追踪：rotateY = (px-.5)*13.6deg，rotateX = (.5-py)*11.6deg，同时写高光位置 */
      onDiscPointerMove(event) {
        const box = event.currentTarget.getBoundingClientRect()
        if (!box.width || !box.height) {
          return
        }
        const px = Math.min(1, Math.max(0, (event.clientX - box.left) / box.width))
        const py = Math.min(1, Math.max(0, (event.clientY - box.top) / box.height))
        this.tiltY = (px - 0.5) * 13.6
        this.tiltX = (0.5 - py) * 11.6
        this.sheenX = Number((px * 100).toFixed(1))
        this.sheenY = Number((py * 100).toFixed(1))
        this.sheen = 1
      },

      onDiscPointerLeave() {
        this.tiltX = 0
        this.tiltY = 0
        this.sheen = 0
      },

      /** 点击涟漪：在点击位置插入 24×24 圆环，620ms 后移除 */
      spawnRipple(event) {
        if (event.button !== undefined && event.button !== 0) {
          return
        }
        const ring = document.createElement('span')
        ring.className = 'mv-ripple'
        ring.style.left = event.clientX + 'px'
        ring.style.top = event.clientY + 'px'
        document.body.appendChild(ring)
        window.setTimeout(() => ring.remove(), 640)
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
    /* 整页 150ms 淡入：不逐元素 stagger、不带位移（与 makicat 一致） */
    animation: mvPageIn .15s ease-out both;
  }

  @keyframes mvPageIn {
    0% {
      opacity: .01;
    }
    100% {
      opacity: 1;
    }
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
    will-change: transform;
  }

  /* ===== 夜间令牌：整页深色只在这里定义，下面各块一律引用，切换主题立即生效 =====
     配色沿用全站 html.dark 的深色阶梯（color.css）：surface-0/1/2 + border-subtle
     + 三档文字（#dde6ee / #c9c9c9 / #939393）+ 主题蓝 #63b3ff */
  :global(html.dark .mv-page) {
    /* 页面底与三层玻璃面：背景图被压暗后页面约 #212121，
       卡片与内层面板逐级提亮（#2e2e2e → #3c3c3c），沿用 surface-1/2 的明度关系 */
    --mv-page-bg: var(--surface-0);
    --mv-panel-1: rgba(46, 46, 46, 0.97);
    --mv-panel-2: rgba(60, 60, 60, 0.97);
    /* 胶囊片 / 输入框等小件 */
    --mv-chip-bg: rgba(255, 255, 255, 0.07);
    --mv-chip-border: rgba(255, 255, 255, 0.12);
    /* 描边：主面板带一点主题蓝，内层面板用低透明白描边 */
    --mv-border-main: rgba(99, 179, 255, 0.3);
    --mv-border-soft: rgba(255, 255, 255, 0.14);
    /* 文字三档 */
    --mv-ink: var(--fontColor);
    --mv-ink-2: var(--maxGreyFont);
    --mv-muted: var(--greyFont);
    /* 强调与歌词 */
    --mv-accent: var(--textBlue);
    --mv-lyric: rgba(221, 230, 238, 0.55);
    --mv-lyric-hover: rgba(221, 230, 238, 0.82);
    --mv-lyric-active: var(--textBlue);
  }

  /* 页脚卡片：跟随同一套深色令牌，不再沿用夜色玻璃（深色下比主面板亮一档会“跳出来”）。
     自定义属性写在 .mv-footer 自身，才能压过下面那层亮色声明 */
  :global(html.dark .mv-footer) {
    background: none;
    text-shadow: none;
    --footerSurface: transparent;
    --footerCard: rgba(46, 46, 46, 0.97);
    --footerBorder: rgba(255, 255, 255, 0.14);
    --footerRule: rgba(255, 255, 255, 0.12);
    --favoriteBg: var(--surface-0);
    --cardBg: var(--surface-1);
    --fontColor: #dde6ee;
    --maxGreyFont: #c9c9c9;
    --textBlue: #63b3ff;
    --borderColor: rgba(255, 255, 255, 0.1);
    --borderHoverColor: rgba(255, 255, 255, 0.16);
    --themeBackground: #63b3ff;
  }

  :global(html.dark .mv-bg) {
    background-color: var(--mv-page-bg);
  }

  /* 夜间：随机背景图之上压一层 surface-0 蒙版，页面底真正变暗；
     用伪元素而不是 filter，避免追加合成层影响移动端滚动 */
  :global(html.dark .mv-bg::after) {
    content: "";
    position: absolute;
    inset: 0;
    background: rgba(20, 20, 20, 0.9);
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

  :global(html.dark .mv-card) {
    border-color: var(--mv-border-main);
    background: var(--mv-panel-1);
    color: var(--mv-ink);
    box-shadow: 0 30px 80px -34px rgba(0, 0, 0, 0.75),
      inset 0 1px 0 rgba(255, 255, 255, 0.06);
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

  :global(html.dark .mv-badge) {
    background: var(--mv-chip-bg);
    color: var(--mv-accent);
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
    /* 3D 倾斜由 JS 写 inline transform，过渡曲线与 makicat 一致 */
    transition: transform .3s cubic-bezier(0, 0, .2, 1), box-shadow .4s ease;
    transform-style: preserve-3d;
    will-change: transform;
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
    /* 14s 匀速无限旋转；暂停由 .is-paused 冻结在当前角度 */
    animation: mv-spin 14s linear infinite;
  }

  /* 黑胶：暂停冻结（animation-play-state，而不是卸载动画，避免角度回弹） */
  .mv-vinyl.is-paused {
    animation-play-state: paused;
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

  /* 封面 hover 高光：跟随指针位置（--hx / --hy），opacity 由 --sheen 控制 */
  .mv-disc-glow {
    position: absolute;
    inset: 0;
    pointer-events: none;
    opacity: var(--sheen, 0);
    background: radial-gradient(220px circle at var(--hx, 50%) var(--hy, 50%),
        rgba(255, 255, 255, 0.62), rgba(255, 255, 255, 0) 62%);
    mix-blend-mode: screen;
    transition: opacity .3s ease;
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

  :global(html.dark .mv-track-meta) {
    color: var(--mv-ink-2);
  }

  :global(html.dark .mv-track-album) {
    color: var(--mv-muted);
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

  /* 首尾留白：让第一行与最后一行也能滚到垂直中心（(360-36)/2 = 162） */
  .mv-lyrics:not(.mv-lyrics--hidden)::before,
  .mv-lyrics:not(.mv-lyrics--hidden)::after {
    content: "";
    display: block;
    height: 162px;
  }

  .mv-lyric {
    margin: 0;
    /* 每行固定 36px：切行时 scrollTop 恰好前进 36，与 makicat 的跳行步长一致 */
    font-size: 14px;
    line-height: 36px;
    font-weight: 500;
    /* 非当前行：比原先加深，浅色随机背景下也能读清 */
    color: rgba(30, 41, 59, 0.72);
    cursor: pointer;
    /* 500ms 高亮插值：字号 14→18 由过渡补间，不是瞬间跳变 */
    transition: color .5s cubic-bezier(.22, 1, .36, 1),
      font-size .5s cubic-bezier(.22, 1, .36, 1),
      opacity .5s cubic-bezier(.22, 1, .36, 1);
  }

  .mv-lyric:hover {
    color: rgba(15, 23, 42, 0.92);
  }

  .mv-lyric.is-active {
    font-size: 18px;
    font-weight: 600;
    /* 比天空蓝 #0ea5e9 再深一档：白卡上对比度从 2.4 提到 3.6，大字也够看 */
    color: #0284c7;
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

  :global(html.dark .mv-lyrics--hidden),
  :global(html.dark .mv-lyrics--hidden small) {
    color: var(--mv-muted);
  }

  :global(html.dark .mv-lyric) {
    color: var(--mv-lyric);
  }

  :global(html.dark .mv-lyric:hover) {
    color: var(--mv-lyric-hover);
  }

  :global(html.dark .mv-lyric.is-active) {
    color: var(--mv-lyric-active);
  }

  /* ===== 传输条 ===== */
  /* 播放条容器：贴面板内边、只留上描边，底部圆角由自身裁出（规格：padding 16/36/20） */
  .mv-transport {
    margin: 26px -32px -32px;
    padding: 16px 36px 20px;
    border: 0;
    border-top: 1px solid rgba(125, 211, 252, 0.25);
    border-radius: 0 0 35px 35px;
    background: rgba(255, 255, 255, 0.58);
    backdrop-filter: blur(24px);
    -webkit-backdrop-filter: blur(24px);
    overflow: hidden;
  }

  :global(html.dark .mv-transport) {
    border-top-color: var(--mv-border-soft);
    background: var(--mv-panel-2);
  }

  /* —— 行 1：左右时间 40×17 + 轨道 6 / 填充三段渐变 / 圆点 12 / 透明 range —— */
  .mv-progress {
    display: flex;
    align-items: center;
    gap: 12px;
    margin-bottom: 16px;
  }

  .mv-progress__time {
    flex: 0 0 40px;
    width: 40px;
    font-family: ui-monospace, SFMono-Regular, Menlo, Consolas, monospace;
    font-size: 11px;
    font-weight: 600;
    line-height: 17px;
    color: #5a7fa3;
    font-variant-numeric: tabular-nums;
  }

  .mv-progress__time--right {
    text-align: right;
  }

  .mv-progress__wrap {
    position: relative;
    display: flex;
    align-items: center;
    flex: 1 1 auto;
    height: 16px;
    min-width: 0;
  }

  .mv-progress__track {
    height: 6px;
    width: 100%;
    border-radius: 999px;
    background: rgba(12, 74, 110, 0.10);
    overflow: hidden;
  }

  .mv-progress__fill {
    height: 100%;
    border-radius: 999px;
    background: linear-gradient(to right, #38bdf8 0%, #67e8f9 50%, #f472b6 100%);
  }

  .mv-progress__thumb {
    position: absolute;
    width: 12px;
    height: 12px;
    border: 2px solid #fff;
    border-radius: 999px;
    background: #38bdf8;
    box-shadow: 0 4px 6px -1px rgba(56, 189, 248, 0.5);
    pointer-events: none;
    transition: transform 0.15s cubic-bezier(0.4, 0, 0.2, 1);
  }

  .mv-progress__wrap:hover .mv-progress__thumb {
    transform: scale(1.25);
  }

  /* 透明交互层：拖动命中整条 16 高，不画原生轨道与滑块 */
  .mv-progress__range {
    position: absolute;
    inset: 0;
    width: 100%;
    height: 100%;
    margin: 0;
    opacity: 0;
    cursor: pointer;
    -webkit-appearance: none;
    appearance: none;
  }

  /* —— 行 2：三组 space-between（左组 → 控制组 → 右组），中间留白由 justify-between 吸收 —— */
  .mv-controls-row {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 16px;
  }

  .mv-meta {
    display: flex;
    align-items: center;
    gap: 12px;
    min-width: 0;
  }

  .mv-meta__cover {
    width: 40px;
    height: 40px;
    flex: 0 0 40px;
    border: 1px solid rgba(255, 255, 255, 0.8);
    border-radius: 12px;
    overflow: hidden;
    background: linear-gradient(150deg, #e0f2fe, #bae6fd);
  }

  .mv-meta__cover img {
    width: 100%;
    height: 100%;
    object-fit: cover;
    display: block;
  }

  .mv-meta__text {
    display: flex;
    flex-direction: column;
    min-width: 0;
    max-width: 175px;
  }

  .mv-meta__title {
    font-size: 12px;
    font-weight: 800;
    line-height: 18px;
    color: #0c2340;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  .mv-meta__artist {
    font-size: 10px;
    font-weight: 400;
    line-height: 14px;
    color: #5a7fa3;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  :global(html.dark .mv-meta__cover) {
    background: var(--surface-2);
  }

  :global(html.dark .mv-meta__title) {
    color: var(--mv-ink);
  }

  :global(html.dark .mv-meta__artist) {
    color: var(--mv-muted);
  }

  /* 圆钮：默认 36×36、小号 32×32（收藏 / 词），图标 16；hover 只加浅底高亮 */
  .mv-btn {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    width: 36px;
    height: 36px;
    flex: 0 0 auto;
    padding: 0;
    border: 0;
    border-radius: 999px;
    background: transparent;
    color: #5a7fa3;
    font-size: 12px;
    font-weight: 600;
    cursor: pointer;
    transition: background 0.15s cubic-bezier(0.4, 0, 0.2, 1),
      color 0.15s cubic-bezier(0.4, 0, 0.2, 1),
      transform 0.15s cubic-bezier(0.4, 0, 0.2, 1);
  }

  .mv-btn:hover {
    background: rgba(14, 165, 233, 0.15);
    color: #0284c7;
  }

  .mv-btn:active {
    transform: scale(0.95);
  }

  .mv-btn.is-on {
    color: #ec4899;
  }

  .mv-btn--sm {
    width: 32px;
    height: 32px;
  }

  .mv-btn--word {
    font-size: 12px;
  }

  :global(html.dark .mv-btn) {
    color: var(--mv-muted);
  }

  :global(html.dark .mv-btn:hover) {
    background: var(--mv-chip-bg);
    color: var(--mv-accent);
  }

  :global(html.dark .mv-btn.is-on) {
    color: #f472b6;
  }

  .mv-controls {
    display: flex;
    align-items: center;
    gap: 14px;
  }

  .mv-play {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    width: 48px;
    height: 48px;
    flex: 0 0 auto;
    padding: 0;
    border: 0;
    border-radius: 999px;
    background: linear-gradient(to bottom right, #38bdf8 0%, #22d3ee 50%, #f472b6 100%);
    color: #fff;
    cursor: pointer;
    box-shadow: 0 10px 28px -6px rgba(14, 165, 233, 0.68);
    transition: transform 0.15s cubic-bezier(0.4, 0, 0.2, 1), box-shadow 0.15s;
  }

  .mv-play:hover {
    transform: scale(1.04);
  }

  .mv-play:active {
    transform: scale(0.96);
  }

  /* 右组：频谱 canvas 定宽 124×26（<1280 隐藏）+ 音量胶囊 */
  .mv-row-right {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    justify-content: center;
    gap: 12px;
  }

  .mv-spectrum {
    display: none;
    width: 124px;
    height: 26px;
  }

  @media (min-width: 1280px) {
    .mv-spectrum {
      display: block;
    }
  }

  /* 音量胶囊：278×34（390 → 262），喇叭 16 / ±20 / 滑块 128 / 百分比 mono 11-700 */
  .mv-volume {
    display: flex;
    align-items: center;
    gap: 8px;
    height: 34px;
    padding: 6px 12px;
    border: 1px solid rgba(125, 211, 252, 0.4);
    border-radius: 999px;
    background: rgba(255, 255, 255, 0.6);
  }

  :global(html.dark .mv-volume) {
    border-color: var(--mv-chip-border);
    background: var(--mv-chip-bg);
  }

  .mv-vol-mute {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    width: 16px;
    height: 16px;
    flex: 0 0 16px;
    padding: 0;
    border: 0;
    background: none;
    color: #0284c7;
    cursor: pointer;
  }

  .mv-vol-btn {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    width: 20px;
    height: 20px;
    flex: 0 0 20px;
    padding: 0;
    border: 0;
    border-radius: 999px;
    background: none;
    color: #5a7fa3;
    font-size: 13px;
    line-height: 1;
    cursor: pointer;
    transition: background 0.15s, color 0.15s;
  }

  .mv-vol-btn:hover {
    background: rgba(14, 165, 233, 0.15);
    color: #0284c7;
  }

  .mv-vol-slide {
    position: relative;
    display: flex;
    align-items: center;
    width: 128px;
    height: 16px;
    flex: 0 0 auto;
  }

  .mv-vol-track {
    height: 6px;
    width: 100%;
    border-radius: 999px;
    background: rgba(12, 74, 110, 0.12);
    overflow: hidden;
  }

  .mv-vol-fill {
    height: 100%;
    border-radius: 999px;
    background: linear-gradient(to right, #38bdf8 0%, #22d3ee 50%, #f472b6 100%);
  }

  .mv-vol-thumb {
    position: absolute;
    width: 12px;
    height: 12px;
    border: 2px solid #fff;
    border-radius: 999px;
    background: #0ea5e9;
    pointer-events: none;
    transition: transform 0.15s cubic-bezier(0.4, 0, 0.2, 1);
  }

  .mv-vol-slide:hover .mv-vol-thumb {
    transform: scale(1.25);
  }

  .mv-vol-pct {
    min-width: 36px;
    font-family: ui-monospace, SFMono-Regular, Menlo, Consolas, monospace;
    font-size: 11px;
    font-weight: 700;
    color: #0284c7;
    text-align: right;
    font-variant-numeric: tabular-nums;
  }

  :global(html.dark .mv-vol-mute) {
    color: var(--mv-accent);
  }

  :global(html.dark .mv-vol-btn) {
    color: var(--mv-muted);
  }

  :global(html.dark .mv-vol-btn:hover) {
    background: var(--mv-chip-bg);
    color: var(--mv-accent);
  }

  :global(html.dark .mv-vol-track) {
    background: rgba(255, 255, 255, 0.12);
  }

  :global(html.dark .mv-vol-pct) {
    color: var(--mv-accent);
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

  :global(html.dark .mv-panel) {
    border-color: var(--mv-border-soft);
    background: var(--mv-panel-1);
    box-shadow: 0 18px 44px -30px rgba(0, 0, 0, 0.7);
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

  :global(html.dark .mv-panel-title) {
    color: var(--mv-ink);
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

  :global(html.dark .mv-search) {
    border-color: var(--mv-chip-border);
    background: var(--mv-chip-bg);
    color: var(--mv-muted);
  }

  :global(html.dark .mv-search input) {
    color: var(--mv-ink);
  }

  :global(html.dark .mv-search input::placeholder) {
    color: var(--mv-muted);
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
    border: 1px solid transparent;
    border-radius: 14px;
    cursor: pointer;
    transition: background .15s cubic-bezier(.22, 1, .36, 1),
      border-color .15s cubic-bezier(.22, 1, .36, 1);
  }

  .mv-row:hover {
    background: rgba(255, 255, 255, 0.62);
    border-color: rgba(125, 211, 252, 0.45);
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

  :global(html.dark .mv-row-name) {
    color: var(--mv-ink);
  }

  :global(html.dark .mv-row-artist),
  :global(html.dark .mv-row-time),
  :global(html.dark .mv-row-idx) {
    color: var(--mv-muted);
  }

  :global(html.dark .mv-row:hover) {
    background: var(--mv-chip-bg);
    border-color: var(--mv-border-soft);
  }

  :global(html.dark .mv-row.is-active) {
    background: linear-gradient(90deg, rgba(99, 179, 255, 0.18), rgba(99, 179, 255, 0.06));
    box-shadow: inset 0 0 0 1px var(--mv-border-main);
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
    transition: transform .2s ease, box-shadow .2s ease, background .2s ease, border-color .2s ease;
  }

  .mv-shelf-card:hover {
    transform: translateY(-1px);
    background: rgba(255, 255, 255, 0.82);
    border-color: rgba(56, 189, 248, 0.6);
    box-shadow: 0 14px 30px -20px rgba(14, 116, 144, 0.5);
  }

  :global(html.dark .mv-shelf-card) {
    border-color: var(--mv-border-soft);
    background: var(--mv-panel-2);
  }

  :global(html.dark .mv-shelf-card:hover) {
    border-color: var(--mv-border-main);
    background: rgba(72, 72, 72, 0.96);
    box-shadow: 0 14px 30px -22px rgba(0, 0, 0, 0.8);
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
    transition: transform .5s cubic-bezier(.22, 1, .36, 1);
  }

  /* 卡片 hover：封面放大 1.05（与 makicat 的 group-hover:scale-105 一致） */
  .mv-shelf-card:hover .mv-shelf-cover img {
    transform: scale(1.05);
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

  :global(html.dark .mv-shelf-name) {
    color: var(--mv-ink);
  }

  :global(html.dark .mv-shelf-desc) {
    color: var(--mv-muted);
  }

  :global(html.dark .mv-shelf-star) {
    background: rgba(251, 191, 36, 0.14);
    color: #fbbf24;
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

  :global(html.dark .mv-shelf-tags i) {
    background: var(--mv-chip-bg);
    color: var(--mv-accent);
  }

  /* 顶部胶囊片、面板页签：白底在深色卡片上会跳出来，统一降为胶囊小件 */
  :global(html.dark .mv-pill) {
    border-color: var(--mv-chip-border);
    background: var(--mv-chip-bg);
    color: var(--mv-accent);
  }

  :global(html.dark .mv-pill--pink) {
    border-color: rgba(244, 114, 182, 0.26);
    background: rgba(244, 114, 182, 0.14);
    color: #f472b6;
  }

  :global(html.dark .mv-pill--cyan) {
    border-color: rgba(103, 232, 249, 0.24);
    background: rgba(103, 232, 249, 0.12);
    color: #7dd3fc;
  }

  :global(html.dark .mv-tab) {
    border-color: var(--mv-chip-border);
    background: var(--mv-chip-bg);
    color: var(--mv-ink-2);
  }

  :global(html.dark .mv-tab i) {
    color: var(--mv-accent);
  }

  :global(html.dark .mv-tab.is-on) {
    border-color: var(--mv-border-main);
    background: linear-gradient(135deg, rgba(99, 179, 255, 0.22), rgba(99, 179, 255, 0.08));
    color: var(--mv-ink);
  }

  /* 黑胶白框与浅底在深色下反差过大，降到 surface-2 */
  :global(html.dark .mv-disc) {
    background: var(--surface-2);
    box-shadow: 0 22px 46px -22px rgba(0, 0, 0, 0.75),
      inset 0 1px 0 rgba(255, 255, 255, 0.06);
  }

  :global(html.dark .mv-disc-no),
  :global(html.dark .mv-disc-aside) {
    color: var(--mv-muted);
  }

  :global(html.dark .mv-disc-art) {
    background: linear-gradient(160deg, #1b1b1b, #111111);
  }

  :global(html.dark .mv-progress__time) {
    color: var(--mv-ink-2);
  }

  :global(html.dark .mv-progress__track) {
    background: rgba(255, 255, 255, 0.12);
  }

  :global(html.dark .mv-row-cover),
  :global(html.dark .mv-shelf-cover) {
    background: var(--surface-2);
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
    padding: 14px 0 8px;
    border-radius: 22px;
    background: linear-gradient(180deg, rgba(6, 18, 38, 0.26), rgba(6, 18, 38, 0.44));
    text-shadow: 0 1px 2px rgba(0, 0, 0, 0.38);
    max-width: 100%;
    box-sizing: border-box;
    overflow-x: hidden;
    /* 页脚卡片在深色唱片室背景上给一层淡淡冷色底，保证签名与统计在任意底图上都能读 */
    --footerSurface: rgba(6, 18, 38, 0.30);
    /* 页脚卡片在深色唱片室背景上仍要像一张卡：给一层深色玻璃底 */
    --footerCard: rgba(6, 18, 38, 0.55);
    --footerBorder: rgba(226, 240, 255, 0.18);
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

  /* .mv-wrap 已提供 min(92vw,1792px) + 16px 内边距，页脚舞台不再二次缩进，
     卡片左右边缘与 .mv-card 严格对齐 */
  .mv-footer :deep(.sf-stage) {
    max-width: none;
    padding: 0;
  }

  .mv-footer :deep(.site-footer) {
    color: rgba(226, 240, 255, 0.9);
    border-color: rgba(226, 240, 255, 0.18);
    max-width: 100%;
    box-sizing: border-box;
    --footerRule: rgba(226, 240, 255, 0.16);
    --sf-star: #4a7fb4;
  }

  /* 页脚内的浅色分隔线、统计文字在深色底上不可见，改成冷白细线 */
  .mv-footer :deep(.sf-divider),
  .mv-footer :deep(.sf-legal),
  .mv-footer :deep(.sf-desc) {
    color: rgba(226, 240, 255, 0.82);
  }

  /* 深色唱片室背景上，签名与图标导航用冷白系，避免低对比 */
  .mv-footer :deep(.sf-sign-name) {
    background: linear-gradient(160deg, #cfe4ff 20%, #b8b2ff 90%);
    -webkit-background-clip: text;
    background-clip: text;
    color: transparent;
  }

  .mv-footer :deep(.sf-nav),
  .mv-footer :deep(.sf-stack),
  .mv-footer :deep(.sf-records) {
    color: rgba(226, 240, 255, 0.72);
  }

  .mv-footer :deep(.sf-badge span) {
    color: rgba(226, 240, 255, 0.72);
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

    .mv-meta__text {
      max-width: 140px;
    }

    /* 播放条跟随卡片内边距（24）与圆角（28）贴边裁切 */
    .mv-transport {
      margin: 20px -24px -24px;
      border-radius: 0 0 28px 28px;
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

    /* 390 下页脚贴满 322（358 减去左右各 18），与既有内边距一致 */
    .mv-footer {
      padding: 14px 18px 8px;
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

    /* 播放条：<768 三组竖排（左组 → 控制组 → 音量组），控件一个不隐藏；频谱 <1280 已隐藏 */
    .mv-transport {
      margin: 18px -16px -16px;
      padding: 16px 20px 20px;
      border-radius: 0 0 24px 24px;
    }

    .mv-controls-row {
      flex-direction: column;
      align-items: center;
      gap: 16px;
    }

    .mv-meta {
      width: 100%;
      justify-content: center;
    }

    .mv-controls {
      gap: 10px;
    }

    .mv-row-right {
      width: 100%;
    }

    .mv-volume {
      width: 262px;
      justify-content: center;
    }

    .mv-vol-slide {
      width: 112px;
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

  /* 点击涟漪：点击处 24×24 圆环放大淡出（620ms），挂在 body 上所以放在非 scoped 块 */
  .mv-ripple {
    position: fixed;
    z-index: 60;
    width: 24px;
    height: 24px;
    margin: -12px 0 0 -12px;
    border-radius: 9999px;
    border: 2px solid rgba(125, 211, 252, 0.9);
    box-shadow: 0 0 12px rgba(56, 189, 248, 0.55), inset 0 0 8px rgba(56, 189, 248, 0.35);
    pointer-events: none;
    animation: mvRippleOut .62s cubic-bezier(.22, 1, .36, 1) forwards;
  }

  @keyframes mvRippleOut {
    0% {
      opacity: .9;
      transform: scale(.4);
    }
    100% {
      opacity: 0;
      transform: scale(2.35);
    }
  }

  @media (prefers-reduced-motion: reduce) {
    .mv-ripple {
      display: none;
    }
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
