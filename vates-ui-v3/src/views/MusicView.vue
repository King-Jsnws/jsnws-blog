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
                    <stop offset="1" stop-color="#0b74b8"/>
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
                      @click="toggleLike()">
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
                      :class="{ 'is-on': playMode !== 'list' }"
                      :title="playModeLabel"
                      :aria-label="'切换播放模式（当前：' + playModeLabel + '）'"
                      @click="cyclePlayMode">
                <!-- 列表循环 -->
                <svg v-if="playMode === 'list'" viewBox="0 0 24 24" width="16" height="16" fill="none"
                     stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"
                     aria-hidden="true">
                  <path d="M4 9V7.5A2.5 2.5 0 0 1 6.5 5H19"/>
                  <path d="M16.5 2.5 19 5l-2.5 2.5"/>
                  <path d="M20 15v1.5A2.5 2.5 0 0 1 17.5 19H5"/>
                  <path d="M7.5 21.5 5 19l2.5-2.5"/>
                </svg>
                <!-- 单曲循环：同一对循环箭头 + 数字 1 -->
                <svg v-else-if="playMode === 'one'" viewBox="0 0 24 24" width="16" height="16" fill="none"
                     stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"
                     aria-hidden="true">
                  <path d="M4 9V7.5A2.5 2.5 0 0 1 6.5 5H19"/>
                  <path d="M16.5 2.5 19 5l-2.5 2.5"/>
                  <path d="M20 15v1.5A2.5 2.5 0 0 1 17.5 19H5"/>
                  <path d="M7.5 21.5 5 19l2.5-2.5"/>
                  <text x="12" y="14.4" text-anchor="middle" font-size="7.6" font-weight="700"
                        fill="currentColor" stroke="none">1</text>
                </svg>
                <!-- 随机播放：交叉箭头 -->
                <svg v-else viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor"
                     stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                  <path d="M3 7h3.4c1.2 0 2.3.55 3 1.5L15 17c.7.95 1.8 1.5 3 1.5h3"/>
                  <path d="M3 17h3.4c1.2 0 2.3-.55 3-1.5l1.6-2.2"/>
                  <path d="M12.4 9.2 13 8.5c.7-.95 1.8-1.5 3-1.5h2"/>
                  <path d="M18 4l3 3-3 3"/>
                  <path d="M18 14l3 3-3 3"/>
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
              <!-- 行内红心：hover 浮出，与播放器红心、vates-music-likes 同一份状态 -->
              <button type="button"
                      class="mv-row-like"
                      :class="{ 'is-on': isLiked(item.id) }"
                      :title="isLiked(item.id) ? '取消收藏' : '红心收藏'"
                      :aria-label="(isLiked(item.id) ? '取消收藏《' : '红心收藏《') + item.title + '》'"
                      :aria-pressed="isLiked(item.id)"
                      @click.stop="toggleLike(item.id)">
                <svg viewBox="0 0 24 24" width="15" height="15" :fill="isLiked(item.id) ? 'currentColor' : 'none'"
                     stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"
                     aria-hidden="true">
                  <path d="M20.8 5.9a5.2 5.2 0 0 0-7.4 0L12 7.3l-1.4-1.4a5.2 5.2 0 1 0-7.4 7.4L12 22l8.8-8.7a5.2 5.2 0 0 0 0-7.4z"/>
                </svg>
              </button>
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

    <!-- 快捷指令面板：⌘K / Ctrl+K 唤出，纯浮层，不参与页面布局 -->
    <transition name="mv-cmd-fade">
      <div v-if="cmdOpen" class="mv-cmd-mask" @click.self="closeCmd">
        <div class="mv-cmd" role="dialog" aria-modal="true" aria-label="快捷指令">
          <div class="mv-cmd-head">
            <span class="mv-cmd-title">快捷指令</span>
            <span class="mv-cmd-esc">Esc</span>
          </div>
          <ul class="mv-cmd-list" role="listbox" aria-label="可用指令">
            <li v-for="(cmd, i) in commands"
                :key="cmd.key"
                class="mv-cmd-item"
                :class="{ 'is-active': i === cmdIndex }"
                role="option"
                :aria-selected="i === cmdIndex"
                @click="runCommand(i)"
                @mouseenter="cmdIndex = i">
              <span class="mv-cmd-label">{{ cmd.label }}</span>
              <span class="mv-cmd-hint">{{ cmd.hint }}</span>
            </li>
          </ul>
          <p class="mv-cmd-foot">↑↓ 选择 · Enter 执行 · Esc 关闭</p>
        </div>
      </div>
    </transition>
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
        lyricsVisible: true,
        // 快捷指令面板（⌘K / Ctrl+K）：浮层，开合不影响页面布局
        cmdOpen: false,
        cmdIndex: 0,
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
      window.addEventListener('keydown', this.onCmdKeydown)
      // 首次渲染后把歌词定位到垂直中心
      this.$nextTick(() => this.centerActiveLyric())
      this.startBackgroundDrift()
      this.$nextTick(() => this.syncSpectrum())
    },

    beforeUnmount() {
      document.body.classList.remove('music-page-active')
      document.documentElement.classList.remove('music-page-active')
      window.removeEventListener('keydown', this.onCmdKeydown)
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

      // 播放模式三态：与悬浮播放器共用一份状态（bgmState.playMode）
      playMode() {
        return this.state.playMode || 'list'
      },

      playModeLabel() {
        if (this.playMode === 'one') {
          return '单曲循环'
        }
        return this.playMode === 'random' ? '随机播放' : '列表循环'
      },

      // 快捷指令：先落三条播放控制
      commands() {
        return [
          {key: 'toggle', label: '播放 / 暂停', hint: this.playing ? '暂停中' : '待播放'},
          {key: 'prev', label: '上一首', hint: this.track.title || ''},
          {key: 'next', label: '下一首', hint: ''}
        ]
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

      isLiked(id) {
        return Boolean(id) && this.likes.indexOf(id) >= 0
      },

      /** 收藏 / 取消收藏：行内红心与播放器红心共用这一份列表（vates-music-likes） */
      toggleLike(id) {
        const target = id || this.track.id
        if (!target) {
          return
        }
        const at = this.likes.indexOf(target)
        if (at >= 0) {
          this.likes.splice(at, 1)
        } else {
          this.likes.push(target)
        }
        this.saveLikes()
      },

      /** 播放模式按钮：列表循环 → 单曲循环 → 随机播放，状态写进共享播放器 */
      cyclePlayMode() {
        const player = bgmController()
        if (player && typeof player.cyclePlayMode === 'function') {
          player.cyclePlayMode()
        }
      },

      openCmd() {
        this.cmdOpen = true
        this.cmdIndex = 0
      },

      closeCmd() {
        this.cmdOpen = false
      },

      runCommand(index) {
        const cmd = this.commands[index || 0]
        if (!cmd) {
          return
        }
        if (cmd.key === 'toggle') {
          this.toggle()
        } else if (cmd.key === 'prev') {
          this.prev()
        } else if (cmd.key === 'next') {
          this.next()
        }
        this.closeCmd()
      },

      /** ⌘K / Ctrl+K 开合；打开后 ↑↓ 选择、Enter 执行、Esc 关闭 */
      onCmdKeydown(event) {
        const key = event.key || ''
        if ((event.metaKey || event.ctrlKey) && key.toLowerCase() === 'k') {
          event.preventDefault()
          this.cmdOpen ? this.closeCmd() : this.openCmd()
          return
        }
        if (!this.cmdOpen) {
          return
        }
        if (key === 'Escape') {
          event.preventDefault()
          this.closeCmd()
          return
        }
        if (key === 'ArrowDown' || key === 'ArrowUp') {
          event.preventDefault()
          const total = this.commands.length
          const step = key === 'ArrowDown' ? 1 : -1
          this.cmdIndex = (this.cmdIndex + step + total) % total
          return
        }
        if (key === 'Enter') {
          event.preventDefault()
          this.runCommand(this.cmdIndex)
        }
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
       画布渐变由 .mv-bg::after 盖在上面（亮色 #f6f9ff → #eef5ff / 暗色 #0d1523 → #0a1120），
       背景图只留一点纹理，可读性交给卡片自身的玻璃底 */
    background-color: #f6f9ff;
    /* CSS 层兜底：即使随机背景接口还没回来，也用站点默认背景图铺满，手机端不再露出纯灰底 */
    background-image: url("/images/home-default-bg.webp");
    background-position: center center;
    background-size: cover;
    background-repeat: no-repeat;
    will-change: transform;
  }

  /* ===== 茶室同款令牌：亮色为默认，html.dark 只做反相 =====
     下面各块一律引用这些变量，切主题立即生效，不再出现深色水晶风的硬编码色 */
  .mv-page {
    /* 画布：径向渐变 #f6f9ff → #eef5ff（半透明地压在随机背景图上，保留一点纹理） */
    --mv-canvas: radial-gradient(1400px 720px at 50% -10%, rgba(246, 249, 255, 0.52), rgba(238, 245, 255, 0.70));
    /* 手机端画布（≤767）：压得更淡，保证背景照片清晰透出 */
    --mv-canvas-soft: radial-gradient(1400px 720px at 50% -10%, rgba(246, 249, 255, 0.24), rgba(238, 245, 255, 0.38));
    /* 玻璃卡 / 内层小块 */
    --mv-panel-1: rgba(255, 255, 255, 0.86);
    --mv-panel-2: rgba(255, 255, 255, 0.45);
    --mv-panel-2-hover: rgba(56, 189, 248, 0.1);
    --mv-glass-border: rgba(255, 255, 255, 0.8);
    --mv-inner-border: rgba(186, 230, 253, 0.75);
    --mv-shadow: 0 12px 36px -12px rgba(14, 116, 198, 0.14),
      inset 0 1px 0 rgba(255, 255, 255, 0.94),
      inset 0 -1px 0 rgba(186, 230, 253, 0.28);
    --mv-blur: blur(14px) saturate(150%);
    /* 文字：正文 / 次级 / 弱化 / 强调 / 强调底 / 分割线 */
    --mv-ink: #0c2340;
    --mv-ink-2: #5a7fa3;
    --mv-muted: #7b93a7;
    --mv-accent: #0b74b8;
    --mv-accent-soft: #e0f2fe;
    --mv-divider: #bae6fd;
    /* 进度 / 音量 / 播放键 */
    --mv-track-bg: rgba(12, 74, 110, 0.1);
    --mv-bar: linear-gradient(to right, #38bdf8, #0b74b8);
    --mv-play-bg: linear-gradient(160deg, #38bdf8, #0b74b8);
    --mv-play-shadow: 0 8px 22px -10px rgba(11, 116, 184, 0.5);
    --mv-like: #db2777;
    /* 歌词三档 */
    --mv-lyric: rgba(12, 35, 64, 0.55);
    --mv-lyric-hover: rgba(12, 35, 64, 0.82);
    --mv-lyric-active: #0b74b8;
    /* 半径：外层卡 19.2 / 内层块 16 / 胶囊 999 */
    --mv-r-card: 19.2px;
    --mv-r-block: 16px;
    --mv-r-pill: 999px;
    /* 卡内边距：transport 用同一组值做负边距贴边，尺寸基线不受影响 */
    --mv-pad-t: 20px;
    --mv-pad-x: 20px;
    --mv-pad-b: 20px;
  }

  /* 暗色：同一套令牌反相（画布 #0d1523 → #0a1120，玻璃卡 rgba(31,31,31,.9)） */
  :global(html.dark .mv-page) {
    --mv-canvas: radial-gradient(1400px 720px at 50% -10%, rgba(13, 21, 35, 0.50), rgba(10, 17, 32, 0.68));
    --mv-canvas-soft: radial-gradient(1400px 720px at 50% -10%, rgba(13, 21, 35, 0.38), rgba(10, 17, 32, 0.54));
    --mv-panel-1: rgba(31, 31, 31, 0.9);
    --mv-panel-2: rgba(255, 255, 255, 0.05);
    --mv-panel-2-hover: rgba(56, 189, 248, 0.16);
    --mv-glass-border: rgba(255, 255, 255, 0.1);
    --mv-inner-border: rgba(255, 255, 255, 0.08);
    --mv-shadow: 0 16px 44px -14px rgba(0, 0, 0, 0.62),
      inset 0 1px 0 rgba(255, 255, 255, 0.08),
      inset 0 -1px 0 rgba(255, 255, 255, 0.03);
    --mv-ink: #e6f1fa;
    --mv-ink-2: #a9c4d8;
    --mv-muted: rgba(169, 196, 216, 0.72);
    --mv-accent: #7dd3fc;
    --mv-accent-soft: rgba(56, 189, 248, 0.16);
    --mv-divider: rgba(125, 211, 252, 0.18);
    --mv-track-bg: rgba(255, 255, 255, 0.12);
    --mv-bar: linear-gradient(to right, #7dd3fc, #38bdf8);
    --mv-play-bg: linear-gradient(160deg, #7dd3fc, #0b74b8);
    --mv-play-shadow: 0 10px 24px -10px rgba(0, 0, 0, 0.6);
    --mv-like: #f472b6;
    --mv-lyric: rgba(230, 241, 250, 0.55);
    --mv-lyric-hover: rgba(230, 241, 250, 0.82);
    --mv-lyric-active: #7dd3fc;
  }

  :global(html.dark) .mv-bg {
    background-color: #0d1523;
  }

  /* 画布：随机背景图之上盖一层画布渐变（伪元素而不是 filter，避免追加合成层影响移动端滚动） */
  .mv-bg::after {
    content: "";
    position: absolute;
    inset: 0;
    /* 亮色：薄纱（≤0.15 白）让照片主体清晰；暗色沿用原画布渐变，观感不变 */
    background: rgba(246, 249, 255, 0.14);
  }

  :global(html.dark) .mv-bg::after {
    background: var(--mv-canvas);
  }

  /* ≤767：手机端改用更淡的画布，背景照片必须能看见（亮暗同一规则，靠变量自动反相） */
  @media (max-width: 767px) {
    .mv-bg::after {
      background: var(--mv-canvas-soft);
    }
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

  /* ===== 主卡：茶室同款白色玻璃卡（19.2 圆角 + 单层浅阴影） ===== */
  .mv-card {
    padding: var(--mv-pad-t) var(--mv-pad-x) var(--mv-pad-b);
    border: 1px solid var(--mv-glass-border);
    border-radius: var(--mv-r-card);
    background: var(--mv-panel-1);
    box-shadow: var(--mv-shadow);
    backdrop-filter: var(--mv-blur);
    -webkit-backdrop-filter: var(--mv-blur);
    color: var(--mv-ink);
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
    filter: drop-shadow(0 4px 10px rgba(14, 116, 198, 0.18));
  }

  .mv-title {
    margin: 0;
    font-size: 19px;
    font-weight: 700;
    letter-spacing: -0.3px;
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
  }

  .mv-badge {
    flex-shrink: 0;
    padding: 3px 8px;
    border: 1px solid var(--mv-divider);
    border-radius: var(--mv-r-pill);
    background: var(--mv-accent-soft);
    color: var(--mv-accent);
    font-size: 10px;
    font-weight: 700;
    letter-spacing: 0.14em;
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
    border: 1px solid var(--mv-inner-border);
    border-radius: var(--mv-r-pill);
    background: var(--mv-panel-2);
    color: var(--mv-accent);
    font-size: 11px;
    font-weight: 600;
    white-space: nowrap;
  }

  /* 茶室只有一套蓝色强调：原粉色 / 青色胶囊统一收进强调色系（信息层级不变） */
  .mv-pill--pink,
  .mv-pill--cyan {
    border-color: var(--mv-divider);
    background: var(--mv-accent-soft);
    color: var(--mv-accent);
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
    gap: 20px;
    margin-top: 20px;
    align-items: stretch;
  }

  .mv-left {
    text-align: center;
  }

  /* 黑胶封面卡：白框 12px、圆角与主卡同档，封面微倾 + 右侧露出黑胶盘 */
  .mv-disc {
    position: relative;
    display: flex;
    gap: 6px;
    width: 256px;
    height: 256px;
    margin: 0 auto;
    padding: 12px;
    border: 1px solid var(--mv-glass-border);
    border-radius: var(--mv-r-card);
    background: #fff;
    box-shadow: var(--mv-shadow);
    /* 3D 倾斜由 JS 写 inline transform，过渡曲线与 makicat 一致 */
    transition: transform .3s cubic-bezier(0, 0, .2, 1), box-shadow .4s ease;
    transform-style: preserve-3d;
    will-change: transform;
  }

  /* 播放中只把描边换成强调线，不再有原本的青色外发光 */
  .mv-disc.is-playing {
    border-color: var(--mv-divider);
    box-shadow: var(--mv-shadow);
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
    color: var(--mv-muted);
    letter-spacing: 0.08em;
  }

  .mv-disc-aside {
    writing-mode: vertical-rl;
    text-orientation: mixed;
    font-size: 8px;
    letter-spacing: 0.16em;
    color: var(--mv-muted);
    max-height: 190px;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  .mv-disc-art {
    position: relative;
    flex: 1;
    border-radius: var(--mv-r-block);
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
    background: radial-gradient(circle at 38% 32%, #e0f2fe, #38bdf8 55%, #0b74b8);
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
    box-shadow: 0 10px 24px -14px rgba(14, 116, 198, 0.34),
      0 0 0 1px rgba(255, 255, 255, 0.6);
  }

  .mv-disc-art--empty {
    display: block;
    width: 84%;
    height: 94%;
    border-radius: 14px;
    background: var(--mv-accent-soft);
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
    border-radius: var(--mv-r-pill);
    background: rgba(12, 35, 64, 0.62);
    color: #fff;
    font-size: 9px;
    font-weight: 700;
    letter-spacing: 0.1em;
    backdrop-filter: blur(6px);
  }

  .mv-track-name {
    margin: 16px 0 0;
    font-size: 19px;
    font-weight: 700;
    letter-spacing: -0.3px;
    color: var(--mv-ink);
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
    color: var(--mv-ink-2);
  }

  .mv-track-album {
    margin: 6px 0 0;
    font-size: 11.5px;
    color: var(--mv-muted);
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
    color: var(--mv-lyric);
    cursor: pointer;
    /* 500ms 高亮插值：字号 14→18 由过渡补间，不是瞬间跳变 */
    transition: color .5s cubic-bezier(.22, 1, .36, 1),
      font-size .5s cubic-bezier(.22, 1, .36, 1),
      opacity .5s cubic-bezier(.22, 1, .36, 1);
  }

  .mv-lyric:hover {
    color: var(--mv-lyric-hover);
  }

  .mv-lyric.is-active {
    font-size: 18px;
    font-weight: 600;
    color: var(--mv-lyric-active);
  }

  .mv-lyric--empty {
    cursor: default;
    color: var(--mv-lyric);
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
    color: var(--mv-ink-2);
    -webkit-mask-image: none;
    mask-image: none;
  }

  .mv-lyrics--hidden span {
    font-size: 15px;
    font-weight: 600;
  }

  .mv-lyrics--hidden small {
    font-size: 11.5px;
    color: var(--mv-muted);
  }

  /* ===== 传输条 ===== */
  /* 播放条容器：贴面板内边、只留上描边，底部圆角由自身裁出（规格：padding 16/36/20，尺寸基线不动） */
  .mv-transport {
    margin: 20px calc(-1 * var(--mv-pad-x)) calc(-1 * var(--mv-pad-b));
    padding: 16px 36px 20px;
    border: 0;
    border-top: 1px solid var(--mv-divider);
    border-radius: 0 0 var(--mv-r-card) var(--mv-r-card);
    background: var(--mv-panel-2);
    backdrop-filter: var(--mv-blur);
    -webkit-backdrop-filter: var(--mv-blur);
    overflow: hidden;
  }

  /* —— 行 1：左右时间 40×17 + 轨道 6 / 填充强调渐变 / 圆点 12 / 透明 range —— */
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
    color: var(--mv-ink-2);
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
    border-radius: var(--mv-r-pill);
    background: var(--mv-track-bg);
    overflow: hidden;
  }

  .mv-progress__fill {
    height: 100%;
    border-radius: var(--mv-r-pill);
    background: var(--mv-bar);
  }

  .mv-progress__thumb {
    position: absolute;
    width: 12px;
    height: 12px;
    border: 2px solid #fff;
    border-radius: var(--mv-r-pill);
    background: var(--mv-accent);
    box-shadow: 0 4px 10px -2px rgba(11, 116, 184, 0.42);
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
    border: 1px solid var(--mv-glass-border);
    border-radius: 12px;
    overflow: hidden;
    background: var(--mv-accent-soft);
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
    font-size: 13px;
    font-weight: 650;
    line-height: 18px;
    color: var(--mv-ink);
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  .mv-meta__artist {
    font-size: 11.5px;
    font-weight: 400;
    line-height: 14px;
    color: var(--mv-ink-2);
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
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
    border-radius: var(--mv-r-pill);
    background: transparent;
    color: var(--mv-ink-2);
    font-size: 12px;
    font-weight: 600;
    cursor: pointer;
    transition: background 0.15s cubic-bezier(0.4, 0, 0.2, 1),
      color 0.15s cubic-bezier(0.4, 0, 0.2, 1),
      transform 0.15s cubic-bezier(0.4, 0, 0.2, 1);
  }

  .mv-btn:hover {
    background: var(--mv-panel-2-hover);
    color: var(--mv-accent);
  }

  .mv-btn:active {
    transform: scale(0.95);
  }

  .mv-btn.is-on {
    color: var(--mv-like);
  }

  .mv-btn--sm {
    width: 32px;
    height: 32px;
  }

  .mv-btn--word {
    font-size: 12px;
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
    border-radius: var(--mv-r-pill);
    background: var(--mv-play-bg);
    color: #fff;
    cursor: pointer;
    box-shadow: var(--mv-play-shadow);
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

  /* 音量胶囊：278×34（390 → 262），喇叭 16 / ±20 / 滑块 128 / 百分比 mono 11-700 —— 尺寸不动 */
  .mv-volume {
    display: flex;
    align-items: center;
    gap: 8px;
    height: 34px;
    padding: 6px 12px;
    border: 1px solid var(--mv-inner-border);
    border-radius: var(--mv-r-pill);
    background: var(--mv-panel-2);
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
    color: var(--mv-accent);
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
    border-radius: var(--mv-r-pill);
    background: none;
    color: var(--mv-ink-2);
    font-size: 13px;
    line-height: 1;
    cursor: pointer;
    transition: background 0.15s, color 0.15s;
  }

  .mv-vol-btn:hover {
    background: var(--mv-panel-2-hover);
    color: var(--mv-accent);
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
    border-radius: var(--mv-r-pill);
    background: var(--mv-track-bg);
    overflow: hidden;
  }

  .mv-vol-fill {
    height: 100%;
    border-radius: var(--mv-r-pill);
    background: var(--mv-bar);
  }

  .mv-vol-thumb {
    position: absolute;
    width: 12px;
    height: 12px;
    border: 2px solid #fff;
    border-radius: var(--mv-r-pill);
    background: var(--mv-accent);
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
    color: var(--mv-accent);
    text-align: right;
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
    padding: 16px;
    border: 1px solid var(--mv-glass-border);
    border-radius: var(--mv-r-card);
    background: var(--mv-panel-1);
    box-shadow: var(--mv-shadow);
    backdrop-filter: var(--mv-blur);
    -webkit-backdrop-filter: var(--mv-blur);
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
    font-weight: 650;
    color: var(--mv-ink);
  }

  .mv-tabs {
    display: flex;
    align-items: center;
    gap: 6px;
  }

  .mv-tab {
    padding: 4px 9px;
    border: 1px solid var(--mv-inner-border);
    border-radius: var(--mv-r-pill);
    background: var(--mv-panel-2);
    color: var(--mv-ink-2);
    font-size: 11px;
    cursor: pointer;
    transition: all 0.18s ease;
  }

  .mv-tab i {
    font-style: normal;
    margin-left: 3px;
    color: var(--mv-accent);
    font-weight: 700;
  }

  .mv-tab.is-on {
    border-color: var(--mv-divider);
    background: var(--mv-accent-soft);
    color: var(--mv-accent);
    font-weight: 600;
  }

  .mv-search {
    display: inline-flex;
    align-items: center;
    gap: 5px;
    margin-left: auto;
    padding: 4px 10px;
    border: 1px solid var(--mv-inner-border);
    border-radius: var(--mv-r-pill);
    background: var(--mv-panel-2);
    color: var(--mv-muted);
  }

  .mv-search input {
    width: 96px;
    border: 0;
    background: transparent;
    outline: none;
    font-size: 11px;
    color: var(--mv-ink);
  }

  .mv-search input::placeholder {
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
    border-radius: var(--mv-r-block);
    cursor: pointer;
    transition: background .15s cubic-bezier(.22, 1, .36, 1),
      border-color .15s cubic-bezier(.22, 1, .36, 1);
  }

  .mv-row:hover {
    background: var(--mv-panel-2-hover);
    border-color: var(--mv-divider);
  }

  .mv-row.is-active {
    background: var(--mv-accent-soft);
    box-shadow: inset 0 0 0 1px var(--mv-divider);
  }

  .mv-row-idx {
    font-size: 11px;
    font-variant-numeric: tabular-nums;
    color: var(--mv-muted);
  }

  .mv-row-cover {
    width: 36px;
    height: 36px;
    border-radius: 9px;
    overflow: hidden;
    background: var(--mv-accent-soft);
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
    font-size: 13px;
    font-weight: 600;
    color: var(--mv-ink);
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  .mv-row-artist {
    font-size: 11.5px;
    color: var(--mv-ink-2);
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  .mv-row-time {
    font-size: 11px;
    font-variant-numeric: tabular-nums;
    text-align: right;
    color: var(--mv-muted);
  }

  .mv-row--empty {
    display: block;
    padding: 16px 10px 20px;
    font-size: 12px;
    color: var(--mv-muted);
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
    border: 1px solid var(--mv-inner-border);
    border-radius: var(--mv-r-block);
    background: var(--mv-panel-2);
    cursor: pointer;
    transition: transform .2s ease, box-shadow .2s ease, background .2s ease, border-color .2s ease;
  }

  .mv-shelf-card:hover {
    transform: translateY(-1px);
    background: var(--mv-panel-2-hover);
    border-color: var(--mv-divider);
    box-shadow: 0 10px 26px -18px rgba(14, 116, 198, 0.32);
  }

  .mv-shelf-cover {
    width: 64px;
    height: 64px;
    flex-shrink: 0;
    border-radius: 12px;
    overflow: hidden;
    background: var(--mv-accent-soft);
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
    font-size: 13px;
    font-weight: 650;
    color: var(--mv-ink);
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  .mv-shelf-desc {
    margin-top: 3px;
    font-size: 11.5px;
    line-height: 1.6;
    color: var(--mv-muted);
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
    background: var(--mv-accent-soft);
    color: var(--mv-accent);
    font-size: 10px;
    font-style: normal;
  }

  /* 黑胶白框：深色下用内层小块，避免白框在暗底上过曝 */
  :global(html.dark .mv-disc) {
    background: var(--mv-panel-2);
    box-shadow: var(--mv-shadow);
  }

  :global(html.dark .mv-disc-art) {
    background: var(--mv-panel-2);
  }

  .mv-shelf-star {
    position: absolute;
    top: 10px;
    right: 10px;
    display: inline-flex;
    align-items: center;
    gap: 3px;
    padding: 2px 7px;
    border-radius: var(--mv-r-pill);
    background: var(--mv-accent-soft);
    color: var(--mv-accent);
    font-size: 10px;
    font-weight: 700;
  }

  .mv-shelf-card--empty {
    font-size: 12px;
    color: var(--mv-muted);
    cursor: default;
  }

  .mv-foot {
    /* 一行说明文字：浅玻璃胶囊，与卡片同一套材质 */
    width: fit-content;
    margin: 16px auto 0;
    padding: 7px 16px;
    border: 1px solid var(--mv-inner-border);
    border-radius: var(--mv-r-pill);
    font-size: 11.5px;
    text-align: center;
    color: var(--mv-ink-2);
    background: var(--mv-panel-2);
    text-shadow: none;
  }

  /* 站点页脚：复用 MyFooter，只在本页把它的主题变量指向茶室玻璃令牌（自定义属性可穿透 scoped） */
  .mv-footer {
    margin: 20px 0 0;
    padding: 14px 0 8px;
    border-radius: var(--mv-r-card);
    background: none;
    text-shadow: none;
    max-width: 100%;
    box-sizing: border-box;
    overflow-x: hidden;
    --footerSurface: transparent;
    --footerCard: var(--mv-panel-2);
    --footerBorder: var(--mv-glass-border);
    --footerRule: var(--mv-divider);
    --favoriteBg: transparent;
    --cardBg: var(--mv-panel-2);
    --fontColor: var(--mv-ink);
    --maxGreyFont: var(--mv-ink-2);
    --textBlue: var(--mv-accent);
    --borderColor: var(--mv-inner-border);
    --borderHoverColor: var(--mv-divider);
    --themeBackground: var(--mv-accent);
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
    color: var(--mv-ink-2);
    border-color: var(--mv-inner-border);
    max-width: 100%;
    box-sizing: border-box;
    --footerRule: var(--mv-divider);
    --sf-star: var(--mv-divider);
  }

  /* 页脚内的分隔线与统计文字统一走次级 / 弱化两档 */
  .mv-footer :deep(.sf-divider),
  .mv-footer :deep(.sf-legal),
  .mv-footer :deep(.sf-desc) {
    color: var(--mv-muted);
  }

  /* 签名渐变：亮色用深蓝→天蓝，暗色在下面单独提亮 */
  .mv-footer :deep(.sf-sign-name) {
    background: linear-gradient(160deg, #0b74b8 20%, #38bdf8 90%);
    -webkit-background-clip: text;
    background-clip: text;
    color: transparent;
  }

  :global(html.dark .mv-footer .sf-sign-name) {
    background: linear-gradient(160deg, #cfe4ff 20%, #b8b2ff 90%);
    -webkit-background-clip: text;
    background-clip: text;
    color: transparent;
  }

  .mv-footer :deep(.sf-nav),
  .mv-footer :deep(.sf-stack),
  .mv-footer :deep(.sf-records) {
    color: var(--mv-ink-2);
  }

  .mv-footer :deep(.sf-badge span) {
    color: var(--mv-muted);
  }

  /* ===== 响应式 ===== */
  @media (max-width: 1024px) {
    /* 只收内边距：transport 的负边距与圆角由 var 自动跟随，尺寸基线不变 */
    .mv-card {
      --mv-pad-t: 18px;
      --mv-pad-x: 18px;
      --mv-pad-b: 18px;
    }

    .mv-stage {
      grid-template-columns: 300px minmax(0, 1fr);
      gap: 16px;
    }

    .mv-lyrics {
      max-height: 300px;
    }

    .mv-meta__text {
      max-width: 140px;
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
      --mv-pad-t: 16px;
      --mv-pad-x: 16px;
      --mv-pad-b: 16px;
    }

    .mv-head {
      gap: 8px;
    }

    .mv-title {
      font-size: 16px;
    }

    .mv-badge {
      display: none;
    }

    .mv-stage {
      grid-template-columns: minmax(0, 1fr);
      gap: 16px;
      margin-top: 16px;
    }

    .mv-disc {
      width: 200px;
      height: 200px;
    }

    /* 窄屏小卡：胶囊收小一点，保证「PAUSED」整词落在白框内不被裁 */
    .mv-disc-state {
      right: 14px;
      bottom: 14px;
      padding: 3px 8px;
      font-size: 8.5px;
      letter-spacing: 0.08em;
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

    /* 播放条：<768 三组竖排（左组 → 控制组 → 音量组），控件一个不隐藏；频谱 <1280 已隐藏。
       左右负边距与底部圆角由 --mv-pad-* / --mv-r-card 自动跟随，只收窄内边距 */
    .mv-transport {
      margin-top: 16px;
      padding: 16px 20px 20px;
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

  /* ≤639：容器与顶部导航、底部 Dock 共用同一个 8px gutter，
     去掉 92vw 收窄，内容卡左右边缘与它们严格对齐 */
  @media (max-width: 639px) {
    .mv-wrap {
      max-width: 100%;
      padding: 0 var(--ui-page-gutter);
    }
  }
</style>

<style>
  /* /music 的画布已在 .mv-page / .mv-bg 里按主题给值，这里只保证滚动到卡片之外时
     body 也是同一块画布底色（亮色 #f6f9ff / 暗色 #0d1523），不出现色带断层 */
  body.music-page-active {
    background: #f6f9ff;
  }

  html.dark body.music-page-active {
    background: #0d1523;
  }

  /* 页面滚动条：亮色用浅蓝细条，暗色切冷蓝细条（只改 webkit 伪元素，
     不设置 scrollbar-color——后者会让浏览器改用 15px 的原生粗滚动条） */
  html.music-page-active::-webkit-scrollbar-track {
    background-color: rgba(186, 230, 253, 0.3);
  }

  html.music-page-active::-webkit-scrollbar-thumb {
    background-color: rgba(11, 116, 184, 0.42);
    background-image: none;
  }

  html.dark.music-page-active::-webkit-scrollbar-track {
    background-color: rgba(148, 197, 233, 0.12);
  }

  html.dark.music-page-active::-webkit-scrollbar-thumb {
    background-color: rgba(125, 211, 252, 0.5);
  }

  /* 点击涟漪：点击处 24×24 圆环放大淡出（620ms），挂在 body 上所以放在非 scoped 块 */
  .mv-ripple {
    position: fixed;
    z-index: 60;
    width: 24px;
    height: 24px;
    margin: -12px 0 0 -12px;
    border-radius: 9999px;
    border: 2px solid rgba(11, 116, 184, 0.72);
    box-shadow: 0 0 12px rgba(56, 189, 248, 0.28), inset 0 0 8px rgba(56, 189, 248, 0.18);
    pointer-events: none;
    animation: mvRippleOut .62s cubic-bezier(.22, 1, .36, 1) forwards;
  }

  html.dark .mv-ripple {
    border-color: rgba(125, 211, 252, 0.9);
    box-shadow: 0 0 12px rgba(56, 189, 248, 0.55), inset 0 0 8px rgba(56, 189, 248, 0.35);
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

  /* 顶栏静止时是透明的：亮色画布下沿用导航本身的深色字，只有暗色画布才切成冷白 + 投影，
     否则深色字压在深色背景上几乎读不出来。只在桌面宽度生效——窄屏顶栏自带玻璃底。 */
  @media screen and (min-width: 768px) {
    html.dark body.music-page-active .toolbar-content {
      color: #eaf6ff;
    }

    html.dark body.music-page-active .toolbar-content .toolbar-title,
    html.dark body.music-page-active .toolbar-content .toolbar-title h2,
    html.dark body.music-page-active .toolbar-content .nav-pill,
    html.dark body.music-page-active .toolbar-content .nav-dropdown-trigger {
      color: #eaf6ff;
      text-shadow: 0 1px 3px rgba(0, 0, 0, 0.55);
    }

    html.dark body.music-page-active .toolbar-content .nav-pill:hover,
    html.dark body.music-page-active .toolbar-content .nav-dropdown-trigger:hover,
    html.dark body.music-page-active .toolbar-content .nav-dropdown-trigger.is-open {
      background: rgba(255, 255, 255, 0.14);
    }

    html.dark body.music-page-active .toolbar-content .nav-pill.is-active,
    html.dark body.music-page-active .toolbar-content .nav-dropdown-trigger.is-active {
      color: #ffffff;
      background: rgba(255, 255, 255, 0.22);
    }
  }

  /* ---------- 歌单行内红心：绝对定位浮出，不改行高 / 列宽 / 间距 ---------- */
  .mv-row {
    position: relative;
  }

  .mv-row-time {
    transition: opacity 0.15s cubic-bezier(0.22, 1, 0.36, 1);
  }

  .mv-row-like {
    position: absolute;
    right: 10px;
    top: 50%;
    transform: translateY(-50%);
    display: flex;
    align-items: center;
    justify-content: center;
    width: 24px;
    height: 24px;
    padding: 0;
    border: 0;
    border-radius: 9999px;
    background: none;
    color: var(--mv-muted);
    cursor: pointer;
    opacity: 0;
    transition: opacity 0.15s cubic-bezier(0.22, 1, 0.36, 1), color 0.15s;
  }

  .mv-row:hover .mv-row-like,
  .mv-row-like:focus-visible,
  .mv-row-like.is-on {
    opacity: 1;
  }

  .mv-row-like:hover,
  .mv-row-like.is-on {
    color: var(--mv-like);
  }

  /* 红心浮出时让出右侧时长，避免两个字叠在一起 */
  .mv-row:hover .mv-row-time,
  .mv-row-like.is-on ~ .mv-row-time {
    opacity: 0;
  }

  /* 触屏设备没有 hover：红心常显，否则手机上无法收藏 */
  @media (hover: none) and (pointer: coarse) {
    .mv-row-like {
      opacity: 1;
    }

    .mv-row .mv-row-time {
      opacity: 0;
    }
  }

  /* ---------- 快捷指令面板（纯浮层，不占页面布局） ---------- */
  .mv-cmd-mask {
    position: fixed;
    inset: 0;
    z-index: 1200;
    display: flex;
    align-items: flex-start;
    justify-content: center;
    padding-top: 16vh;
    background: rgba(8, 15, 30, 0.34);
    -webkit-backdrop-filter: blur(3px);
    backdrop-filter: blur(3px);
  }

  .mv-cmd {
    width: min(420px, calc(100vw - 32px));
    padding: 10px;
    border: 1px solid var(--mv-inner-border);
    border-radius: var(--mv-r-card);
    background: var(--mv-panel-1);
    -webkit-backdrop-filter: var(--mv-blur);
    backdrop-filter: var(--mv-blur);
    box-shadow: 0 24px 60px -20px rgba(2, 8, 23, 0.45);
    color: var(--mv-ink);
  }

  .mv-cmd-head {
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding: 4px 8px 8px;
    font-size: 12px;
    color: var(--mv-ink-2);
  }

  .mv-cmd-title {
    font-weight: 700;
    color: var(--mv-ink);
  }

  .mv-cmd-esc {
    padding: 1px 6px;
    border: 1px solid var(--mv-divider);
    border-radius: 6px;
    font-size: 10px;
  }

  .mv-cmd-list {
    margin: 0;
    padding: 0;
    list-style: none;
  }

  .mv-cmd-item {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 10px;
    padding: 9px 10px;
    border-radius: 10px;
    font-size: 13px;
    cursor: pointer;
  }

  .mv-cmd-item.is-active {
    background: var(--mv-accent-soft);
    color: var(--mv-accent);
  }

  .mv-cmd-hint {
    font-size: 11px;
    color: var(--mv-muted);
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
    max-width: 50%;
  }

  .mv-cmd-foot {
    margin: 6px 0 2px;
    padding: 0 8px;
    font-size: 11px;
    color: var(--mv-muted);
  }

  .mv-cmd-fade-enter-active,
  .mv-cmd-fade-leave-active {
    transition: opacity 0.16s ease-out;
  }

  .mv-cmd-fade-enter-from,
  .mv-cmd-fade-leave-to {
    opacity: 0;
  }

  @media (max-width: 639px) {
    .mv-cmd-mask {
      padding-top: 12vh;
    }
  }
</style>
