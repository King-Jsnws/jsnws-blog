<template>
  <div class="myAside-root">
    <div class="myAside-container">
      <!-- 网站信息（统一复用站点信息卡组件）：手机端同样显示，补齐侧栏个人信息卡 -->
      <SiteInfoCard></SiteInfoCard>

      <!-- 搜索 -->
      <div class="side-card search-card wow">
        <div class="side-card-head">
          <span class="side-card-head__title">
            <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="1.6"
                 stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
              <circle cx="11" cy="11" r="7"></circle>
              <path d="M20.5 20.5 16 16"></path>
            </svg>
            <span>搜索</span>
          </span>
        </div>
        <div class="side-card-body">
          <div class="search-pill">
            <input class="ais-SearchBox-input" type="text"
                   v-model="articleSearch"
                   placeholder="搜索文章" maxlength="32">
            <button class="ais-SearchBox-submit" type="button" aria-label="搜索" @click="selectArticle()">
              <svg viewBox="0 0 24 24" width="20" height="20" fill="none" stroke="currentColor"
                   stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                <circle cx="11" cy="11" r="7"></circle>
                <path d="M20.5 20.5 16 16"></path>
              </svg>
            </button>
          </div>
        </div>
      </div>

      <!-- 天气 -->
      <div v-if="weather" class="side-card weather-card wow">
        <div class="side-card-head weather-head">
          <span class="side-card-head__title">
            <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="1.6"
                 stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
              <path d="M7 18a4 4 0 0 1-.6-7.96 5.5 5.5 0 0 1 10.68-1.3A3.75 3.75 0 0 1 17.5 18z"/>
            </svg>
            <span>天气预报</span>
          </span>
        </div>
        <div class="side-card-body">
          <!-- 温度与插画同处一行，插画占固定宽高的独立槽位，后续文字排在下方正常流 -->
          <div class="weather-main-row">
            <div class="weather-temp">{{weather.temp}}°</div>
            <div class="weather-art-pos">
              <WeatherArt :desc="weather.desc"/>
            </div>
          </div>
          <div class="weather-foot">
            <span>{{weather.city}}{{weather.desc ? '，' + weather.desc : ''}}</span>
            <span v-if="weather.aqi !== null">AQI: {{weather.aqi}}（{{weather.aqiLevel}}）</span>
          </div>
        </div>
      </div>

      <!-- 音乐与日历等同处一个吸顶块：音乐紧跟天气、作为块首随视口固定，
           后续卡片在同一条文档流内排布，不会滑入吸顶区域造成叠字 -->
      <div class="aside-sticky">
      <!-- 音乐 -->
      <div v-if="!$common.isEmpty(musicList)" class="side-card music-card wow">
        <div class="side-card-head">
          <span class="side-card-head__title">
            <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="1.6"
                 stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
              <path d="M9 18V5.5l10-2V16"></path>
              <circle cx="6.4" cy="18" r="2.6"></circle>
              <circle cx="16.4" cy="16" r="2.6"></circle>
            </svg>
            <span>音乐</span>
          </span>
          <button v-if="!$common.isEmpty(lyrics)"
                  type="button"
                  class="music-lyrics-toggle"
                  :class="{active: lyricsVisible}"
                  @click="toggleLyrics"
                  :title="lyricsVisible ? '收起歌词' : '查看歌词'"
                  :aria-label="lyricsVisible ? '收起歌词' : '查看歌词'">
            <svg v-if="!lyricsVisible" viewBox="0 0 24 24" width="16" height="16" fill="currentColor" aria-hidden="true"
                 data-icon="material-symbols:subtitles-off-outline-rounded">
              <path d="M4 20q-.825 0-1.412-.587T2 18V6q0-.825.588-1.412T4 4l2 2H4v12h11.15l-2-2H7q-.425 0-.712-.288T6 15t.288-.712T7 14h4.15l-9.8-9.85q-.275-.275-.288-.687t.288-.713q.275-.275.7-.275t.7.275l18.5 18.5q.275.275.288.688t-.288.712q-.275.275-.7.275t-.7-.275L17.15 20zM22 6v10.75q0 .5-.312.75t-.688.25q-.425 0-.712-.3T20 16.725V6H9.275q-.5 0-.75-.312T8.275 5q0-.425.288-.712T9.275 4H20q.825 0 1.413.588T22 6m-5 6h-1.725q-.5 0-.75-.312t-.25-.688t.25-.687t.75-.313H17q.425 0 .713.288T18 11t-.288.713T17 12m-10.712-.288Q6 11.426 6 11t.288-.712T7 10t.713.288T8 11t-.288.713T7 12t-.712-.288"/>
            </svg>
            <svg v-else viewBox="0 0 24 24" width="16" height="16" fill="currentColor" aria-hidden="true"
                 data-icon="material-symbols:subtitles-outline-rounded">
              <path d="M4 20q-.825 0-1.412-.587T2 18V6q0-.825.588-1.412T4 4h16q.825 0 1.413.588T22 6v12q0 .825-.587 1.413T20 20zm0-2h16V6H4zm0 0V6zm3-2h6q.425 0 .713-.288T14 15t-.288-.712T13 14H7q-.425 0-.712.288T6 15t.288.713T7 16m4-4h6q.425 0 .713-.288T18 11t-.288-.712T17 10h-6q-.425 0-.712.288T10 11t.288.713T11 12m-3.287-.288Q8 11.426 8 11t-.288-.712T7 10t-.712.288T6 11t.288.713T7 12t.713-.288m10 4Q18 15.426 18 15t-.288-.712T17 14t-.712.288T16 15t.288.713T17 16t.713-.288"/>
            </svg>
          </button>
        </div>
        <div class="music-main">
          <div class="music-cover"
               :class="{playing: isPlaying}"
               role="link"
               tabindex="0"
               title="打开音乐页"
               @click="goMusicPage"
               @keydown.enter="goMusicPage">
            <img :src="currentMusic.cover" :alt="currentMusic.title">
          </div>
          <div class="music-info">
            <div class="music-name">{{currentMusic.title}}</div>
            <div class="music-artist">{{currentMusic.artist}}</div>
            <div class="music-time-row">
              <span class="music-time">{{formatTime(currentTime)}} / {{formatTime(duration)}}</span>
              <div class="music-volume-icon" @click="toggleMute" :title="muted || volume === 0 ? '取消静音' : '静音'">
                <svg v-if="!muted && volume > 0" viewBox="0 0 24 24" width="15" height="15" aria-hidden="true">
                  <path d="M4 9.5h3L11.5 6v12L7 14.5H4z" fill="currentColor"/>
                  <path d="M14.6 9.2a4 4 0 0 1 0 5.6M17 7a7 7 0 0 1 0 10" fill="none" stroke="currentColor"
                        stroke-width="1.6" stroke-linecap="round"/>
                </svg>
                <svg v-else viewBox="0 0 24 24" width="15" height="15" aria-hidden="true">
                  <path d="M4 9.5h3L11.5 6v12L7 14.5H4z" fill="currentColor"/>
                  <path d="M14.5 9.5l3.5 5M18 9.5l-3.5 5" fill="none" stroke="currentColor"
                        stroke-width="1.6" stroke-linecap="round"/>
                </svg>
              </div>
              <div ref="volumeBar"
                   class="music-volume"
                   :class="{dragging: volumeDragging}"
                   @pointerdown="startVolumeDrag"
                   @pointermove="onVolumeMove"
                   @pointerup="endVolumeDrag"
                   @pointercancel="endVolumeDrag">
                <div class="music-volume-fill" :style="{width: volumePercent + '%'}"></div>
                <div class="music-volume-dot" :style="{left: volumePercent + '%'}"></div>
              </div>
            </div>
          </div>
        </div>
        <div ref="progressBar"
             class="music-progress"
             :class="{dragging: progressDragging}"
             @pointerdown="startProgressDrag"
             @pointermove="onProgressMove"
             @pointerup="endProgressDrag"
             @pointercancel="endProgressDrag">
          <div class="music-progress-fill" :style="{width: progressPercent + '%'}"></div>
          <div class="music-progress-dot" :style="{left: progressPercent + '%'}"></div>
        </div>
        <div class="music-controls">
          <!-- 打开悬浮播放器面板：与页面播放器、卡片共用同一个音源 -->
          <div class="music-btn music-mode" @click="openPlayer"
               title="打开播放器" aria-label="打开播放器">
            <svg viewBox="0 0 24 24" width="21" height="21" fill="none" stroke="currentColor"
                 stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
              <path d="M9 18V6l10-2v12"/>
              <circle cx="6.5" cy="18" r="2.6" fill="currentColor" stroke="none"/>
              <circle cx="16.5" cy="16" r="2.6" fill="currentColor" stroke="none"/>
            </svg>
          </div>
          <div class="music-btn" @click="prevMusic" title="上一首" aria-label="上一首">
            <svg viewBox="0 0 24 24" width="21" height="21" fill="currentColor" aria-hidden="true">
              <rect x="5.5" y="5.5" width="2.4" height="13" rx="1"/>
              <path d="M19 5.5v13L9 12z"/>
            </svg>
          </div>
          <div class="music-play" @click="togglePlay" :title="isPlaying ? '暂停' : '播放'"
               :aria-label="isPlaying ? '暂停' : '播放'">
            <svg v-if="!isPlaying" viewBox="0 0 24 24" width="21" height="21" fill="currentColor" aria-hidden="true">
              <path d="M9 6.2v11.6L19 12z"/>
            </svg>
            <svg v-else viewBox="0 0 24 24" width="21" height="21" fill="currentColor" aria-hidden="true">
              <rect x="7.4" y="6" width="3.2" height="12" rx="1.2"/>
              <rect x="13.4" y="6" width="3.2" height="12" rx="1.2"/>
            </svg>
          </div>
          <div class="music-btn" @click="nextMusic()" title="下一首" aria-label="下一首">
            <svg viewBox="0 0 24 24" width="21" height="21" fill="currentColor" aria-hidden="true">
              <rect x="16.1" y="5.5" width="2.4" height="13" rx="1"/>
              <path d="M5 5.5v13L15 12z"/>
            </svg>
          </div>
          <div class="music-list-btn" :class="{active: playlistVisible}" @click="playlistVisible = !playlistVisible"
               title="播放列表" aria-label="播放列表">
            <svg viewBox="0 0 24 24" width="21" height="21" fill="none" stroke="currentColor" stroke-width="1.8"
                 stroke-linecap="round" aria-hidden="true">
              <path d="M4 7h10M4 12h10M4 17h6"/>
              <circle cx="17.5" cy="16.5" r="2.3"/>
              <path d="M19.8 16.5V9l-2 .6"/>
            </svg>
          </div>
        </div>
        <div v-if="lyricsVisible" ref="lyrics" class="music-lyrics">
          <div v-for="(lyric, index) in lyrics"
               :key="index"
               class="music-lyric"
               :class="{active: index === activeLyricIndex,
                        near: index !== activeLyricIndex && (index === activeLyricIndex - 1 || index === activeLyricIndex + 1)}">
            {{lyric.text}}
          </div>
        </div>
        <div v-if="playlistVisible" class="music-playlist">
          <div v-for="(music, index) in musicList"
               :key="index"
               class="music-playlist-item"
               :class="{active: index === bgm.index}"
               @click="selectMusic(index)">
            <span class="music-playlist-name">{{music.title}}</span>
            <span class="music-playlist-artist">{{music.artist}}</span>
          </div>
        </div>
      </div>

      <!-- 日历：归档页右栏已有独立日历时，通过 hideCalendar 关闭本卡，避免同页出现两个日历 -->
      <div v-if="!hideCalendar" class="side-card calendar-card wow">
        <div class="side-card-head calendar-head">
          <div class="calendar-nav" @click="changeMonth(-1)">
            <svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2"
                 stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
              <path d="M15 5l-7 7 7 7"/>
            </svg>
          </div>
          <div class="calendar-title">{{calendarYear}}年{{calendarMonth}}月</div>
          <div class="calendar-nav" @click="changeMonth(1)">
            <svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2"
                 stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
              <path d="M9 5l7 7-7 7"/>
            </svg>
          </div>
        </div>
        <div class="side-card-body">
          <div class="calendar-week">
            <span v-for="(week, index) in weekNames" :key="index">{{week}}</span>
          </div>
          <div class="calendar-grid">
            <div v-for="(day, index) in calendarDays"
                 :key="index"
                 class="calendar-day"
                 :class="{ 'is-empty': !day.date, 'is-today': day.isToday }">
              <span class="calendar-day-num">{{day.date}}</span>
              <span v-if="day.label"
                    class="calendar-day-label"
                    :class="day.labelType === 'festival' ? 'is-festival' : 'is-term'">{{day.label}}</span>
            </div>
          </div>
        </div>
      </div>

      <!-- 分类 / 标签索引：各页面侧栏共用同一套卡片；与日历同处吸顶块，视觉顺序不变 -->
      <SidebarIndexCards></SidebarIndexCards>

      <!-- 关于本站：正文 + 两个站内链，正文取站点配置 -->
      <div class="side-card about-side-card wow">
        <div class="side-card-head">
          <span class="side-card-head__title">
            <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="1.6"
                 stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
              <circle cx="12" cy="12" r="9"/>
              <path d="M12 11v5.6M12 7.6v.2"/>
            </svg>
            <span>关于本站</span>
          </span>
        </div>
        <div class="side-card-body">
          <p v-if="aboutText" class="side-text">{{ aboutText }}</p>
          <div class="side-links">
            <router-link class="side-link" to="/about">关于我</router-link>
            <router-link class="side-link" to="/sponsor">打赏支持</router-link>
          </div>
        </div>
      </div>

      <!-- 站点统计：文章 / 分类 / 访问聚合，数据分别取 store 与 /webInfo/getVisitSummary -->
      <div class="side-card stat-side-card wow">
        <div class="side-card-head">
          <span class="side-card-head__title">
            <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="1.6"
                 stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
              <path d="M4 20V9M10 20V4M16 20v-7M22 20H2"/>
            </svg>
            <span>站点统计</span>
          </span>
        </div>
        <dl class="side-dl">
          <div class="side-dl-row">
            <dt>文章</dt>
            <dd>{{ articleCount }}</dd>
          </div>
          <div class="side-dl-row">
            <dt>分类</dt>
            <dd>{{ sortCount }}</dd>
          </div>
          <div class="side-dl-row">
            <dt>今日访客</dt>
            <dd>{{ statText(visit.ip_count_today) }}</dd>
          </div>
          <div class="side-dl-row">
            <dt>今日访问</dt>
            <dd>{{ statText(visit.page_view_today) }}</dd>
          </div>
          <div class="side-dl-row">
            <dt>累计访客</dt>
            <dd>{{ statText(visit.ip_history_count) }}</dd>
          </div>
          <div class="side-dl-row">
            <dt>累计访问</dt>
            <dd>{{ statText(visit.page_view_total) }}</dd>
          </div>
        </dl>
      </div>

      <!-- 站点信息：全部取站点配置字段，没有的字段整行不渲染 -->
      <div class="side-card info-side-card wow">
        <div class="side-card-head">
          <span class="side-card-head__title">
            <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="1.6"
                 stroke-linecap="round" aria-hidden="true">
              <circle cx="12" cy="12" r="8.6"/>
              <path d="M3.4 12h17.2M12 3.4c2.4 2.4 3.6 5.4 3.6 8.6s-1.2 6.2-3.6 8.6c-2.4-2.4-3.6-5.4-3.6-8.6S9.6 5.8 12 3.4z"/>
            </svg>
            <span>站点信息</span>
          </span>
        </div>
        <ul class="side-info-list">
          <li v-if="webInfo.webName">
            <span>站点名称</span><span>{{ webInfo.webName }}</span>
          </li>
          <li v-if="webInfo.createTime">
            <span>建站时间</span><span>{{ String(webInfo.createTime).slice(0, 10) }}</span>
          </li>
          <li v-if="runDays !== null">
            <span>已运行</span><span>{{ runDays }} 天</span>
          </li>
          <li v-if="webInfo.qq">
            <span>联系方式</span><span>{{ webInfo.qq }}</span>
          </li>
          <li v-if="beian">
            <span>备案</span><span>{{ beian }}</span>
          </li>
        </ul>
      </div>

      <!-- 速览 -->
      <div v-if="!$common.mobile()" class="selectSort">
        <div v-for="(sort, index) in sortInfo"
             @click="selectSort(sort)"
             :key="index"
             :style="{background: $constant.sortColor[index % $constant.sortColor.length]}"
             class="side-card quick-card wow">
          <div>速览</div>
          <div class="sort-name">
            {{sort.sortName}}
          </div>
          <div style="font-weight: bold;margin-top: 15px;white-space: nowrap;text-overflow: ellipsis;overflow: hidden">
            {{sort.sortDescription}}
          </div>
        </div>
      </div>

      <!-- 赞赏 -->
      <div class="shadow-box-mini background-opacity wow admire-box"
           v-if="!$common.isEmpty(admires) && false">
        <div style="font-weight: bold;margin-bottom: 20px">🧨赞赏名单</div>
        <div>
          <Vue3SeamlessScroll :data="admires" style="height: 200px;overflow: hidden">
            <div v-for="(item, i) in admires"
                 style="display: flex;justify-content: space-between"
                 :key="i">
              <div style="display: flex">
                <el-avatar style="margin-bottom: 10px" :size="36" :src="item.avatar"
                           :src-set="$avatar.srcSet(item.avatar, 36)"></el-avatar>
                <div style="margin-left: 10px;height: 36px;line-height: 36px;overflow: hidden;max-width: 80px">
                  {{ item.name }}
                </div>
              </div>
              <div style="height: 36px;line-height: 36px">
                {{ item.amount }}元
              </div>
            </div>
          </Vue3SeamlessScroll>
        </div>
        <div class="admire-btn" @click="showAdmire()">
          赞赏
        </div>
      </div>
      </div>
    </div>

    <!-- 微信 -->
    <el-dialog title="赞赏"
               v-model="showAdmireDialog"
               width="25%"
               :append-to-body="true"
               destroy-on-close
               center>
      <div>
        <div class="admire-image"></div>
        <div>
          <div class="admire-content">1. 感谢老铁送来的666</div>
          <div class="admire-content">2. 申请通过后会加博客交流群，不需要加群或者退群后会定期清理好友（强迫症福利）</div>
        </div>
      </div>
    </el-dialog>
  </div>
</template>

<script>
  import { Vue3SeamlessScroll } from "vue3-seamless-scroll";
  import { afterFirstPaint } from "../../utils/afterPaint";
  import SiteInfoCard from "./SiteInfoCard.vue";
  import SidebarIndexCards from "./SidebarIndexCards.vue";
  import WeatherArt from "./WeatherArt.vue";
  import { bgmController, bgmState } from "../../utils/bgmShared";
  import { sharedGet } from "../../utils/sharedGet";

  export default {
    components: {
      Vue3SeamlessScroll,
      SiteInfoCard,
      SidebarIndexCards,
      WeatherArt
    },
    props: {
      // 默认 false：六个复用页面的侧栏保持原样（含日历）；
      // 归档类页面右栏已有日历，传 true 关闭左栏日历，避免同页重复。
      hideCalendar: {
        type: Boolean,
        default: false
      }
    },
    data() {
      return {
        admires: [],
        showAdmireDialog: false,
        articleSearch: "",
        weather: null,
        weekNames: ["日", "一", "二", "三", "四", "五", "六"],
        calendarYear: new Date().getFullYear(),
        calendarMonth: new Date().getMonth() + 1,
        // 音乐卡片只展示与操作全站唯一播放器（右下角悬浮播放器）的状态，
        // 本组件不再持有 <audio>、不预加载音频、也不重复请求 /webInfo/listMusic
        bgm: bgmState,
        progressDragging: false,
        volumeDragging: false,
        playlistVisible: false,
        lyricsVisible: false,
        // 访问聚合：与页脚同一接口，只在首屏之后拉一次
        visit: {}
      }
    },
    computed: {
      musicList() {
        return this.bgm.tracks || [];
      },
      currentMusic() {
        return this.bgm.track || {};
      },
      isPlaying() {
        return this.bgm.playing;
      },
      currentTime() {
        return this.bgm.currentTime || 0;
      },
      duration() {
        return this.bgm.duration || 0;
      },
      // 悬浮播放器的音量是 0-100，这里换算成 0-1 以复用原有样式与拖拽比例
      volume() {
        return (this.bgm.volume || 0) / 100;
      },
      muted() {
        return this.bgm.muted;
      },
      lyrics() {
        return this.bgm.lyricLines || [];
      },
      activeLyricIndex() {
        return this.bgm.lyricIndex;
      },
      progressPercent() {
        if (!this.duration || !isFinite(this.duration)) {
          return 0;
        }
        return Math.min(100, (this.currentTime / this.duration) * 100);
      },
      volumePercent() {
        if (this.muted) {
          return 0;
        }
        return Math.min(100, Math.max(0, this.volume * 100));
      },
      calendarDays() {
        const year = this.calendarYear;
        const month = this.calendarMonth;
        const firstWeekDay = new Date(year, month - 1, 1).getDay();
        const daysInMonth = new Date(year, month, 0).getDate();
        const now = new Date();
        const isCurrentMonth = now.getFullYear() === year && now.getMonth() + 1 === month;
        // 当月「节气 / 节日」标注，按日号索引
        const labels = this.calendarLabels(year, month);
        const days = [];
        for (let i = 0; i < firstWeekDay; i++) {
          days.push({ date: null, isToday: false });
        }
        for (let d = 1; d <= daysInMonth; d++) {
          const label = labels[d];
          days.push({
            date: d,
            isToday: isCurrentMonth && now.getDate() === d,
            label: label ? label.text : "",
            labelType: label ? label.type : ""
          });
        }
        while (days.length % 7 !== 0) {
          days.push({ date: null, isToday: false });
        }
        return days;
      },
      sortInfo() {
        return this.$store.getters.navigationBar;
      },
      // 站点配置：关于本站正文 / 站点信息卡的字段来源
      webInfo() {
        return this.$store.state.webInfo || {};
      },
      aboutText() {
        const info = this.webInfo;
        const text = info.description || info.footer || "";
        return this.$common.isEmpty(text) ? "" : String(text).trim();
      },
      beian() {
        return (this.$store.state.sysConfig || {}).beian || "";
      },
      // 文章总数：取 store 聚合值；未就绪时不显示 NaN
      articleCount() {
        const total = Number(this.$store.getters.articleTotal);
        return Number.isFinite(total) && total > 0 ? total : "—";
      },
      // 分类数：优先全站分类列表，其次导航栏里的分类项
      sortCount() {
        const list = this.$store.state.sortInfo || [];
        const count = list.length || (this.sortInfo || []).length;
        return count > 0 ? count : "—";
      },
      // 已运行天数：按站点配置的建站时间计算，取不到就整行不显示
      runDays() {
        const start = Date.parse(String(this.webInfo.createTime || "").replace(/-/g, "/"));
        if (!start || Number.isNaN(start)) {
          return null;
        }
        return Math.max(0, Math.floor((Date.now() - start) / 86400000));
      }
    },
    watch: {
      "bgm.lyricIndex"() {
        this.scrollLyrics();
      }
    },
    created() {
      // 侧栏在首屏以下：打赏与天气都等首帧渲染后再拉，避免抢占首屏带宽
      // 音乐数据由悬浮播放器统一加载，这里不再重复请求
      afterFirstPaint(() => {
        this.getAdmire();
        this.getWeather();
        this.loadVisitSummary();
      });
    },
    methods: {
      /** 访问聚合：接口未返回前显示「—」，不编造数字 */
      statText(value) {
        return value === null || value === undefined || value === "" ? "—" : value;
      },

      loadVisitSummary() {
        sharedGet(this.$http, "/webInfo/getVisitSummary")
          .then((res) => {
            if (res && res.data) {
              this.visit = res.data;
            }
          })
          .catch(() => {});
      },
      /** 打开悬浮播放器面板：与卡片共用同一个 audio，不新建播放实例 */
      openPlayer() {
        const player = bgmController();
        if (player) {
          player.openPanel();
        }
      },

      /** 卡片 / 封面点击：进入音乐页看完整播放器与歌词 */
      goMusicPage() {
        if (this.$route.path !== "/music") {
          this.$router.push({path: "/music"});
        }
      },

      toggleLyrics() {
        this.lyricsVisible = !this.lyricsVisible;
        if (this.lyricsVisible) {
          this.scrollLyrics();
        }
      },
      scrollLyrics() {
        this.$nextTick(() => {
          const panel = this.$refs.lyrics;
          if (!panel) {
            return;
          }
          const active = panel.querySelector(".music-lyric.active");
          if (!active) {
            return;
          }
          panel.scrollTop = active.offsetTop - panel.clientHeight / 2 + active.clientHeight / 2;
        });
      },
      togglePlay() {
        const player = bgmController();
        if (player) {
          player.togglePlay();
        }
      },
      startProgressDrag(event) {
        if (!this.duration) {
          return;
        }
        this.progressDragging = true;
        this.updateProgress(event);
        if (event.currentTarget.setPointerCapture) {
          event.currentTarget.setPointerCapture(event.pointerId);
        }
      },
      onProgressMove(event) {
        if (this.progressDragging) {
          this.updateProgress(event);
        }
      },
      endProgressDrag(event) {
        this.progressDragging = false;
        if (event.currentTarget.releasePointerCapture && event.currentTarget.hasPointerCapture(event.pointerId)) {
          event.currentTarget.releasePointerCapture(event.pointerId);
        }
      },
      updateProgress(event) {
        const player = bgmController();
        const bar = this.$refs.progressBar;
        if (!player || !bar || !this.duration) {
          return;
        }
        const rect = bar.getBoundingClientRect();
        const ratio = Math.min(1, Math.max(0, (event.clientX - rect.left) / rect.width));
        player.seekPercent(ratio * 100);
      },
      startVolumeDrag(event) {
        this.volumeDragging = true;
        this.updateVolume(event);
        if (event.currentTarget.setPointerCapture) {
          event.currentTarget.setPointerCapture(event.pointerId);
        }
      },
      onVolumeMove(event) {
        if (this.volumeDragging) {
          this.updateVolume(event);
        }
      },
      endVolumeDrag(event) {
        this.volumeDragging = false;
        if (event.currentTarget.releasePointerCapture && event.currentTarget.hasPointerCapture(event.pointerId)) {
          event.currentTarget.releasePointerCapture(event.pointerId);
        }
      },
      updateVolume(event) {
        const player = bgmController();
        const bar = this.$refs.volumeBar;
        if (!player || !bar) {
          return;
        }
        const rect = bar.getBoundingClientRect();
        const ratio = Math.min(1, Math.max(0, (event.clientX - rect.left) / rect.width));
        player.setVolumeValue(ratio * 100);
      },
      toggleMute() {
        const player = bgmController();
        if (player) {
          player.toggleMute();
        }
      },
      // 切歌也交给悬浮播放器，卡片不维护自己的索引与播放状态
      nextMusic() {
        const player = bgmController();
        if (player) {
          player.next();
        }
      },
      prevMusic() {
        const player = bgmController();
        if (player) {
          player.prev();
        }
      },
      selectMusic(index) {
        const player = bgmController();
        if (player) {
          player.selectTrack(index, true);
        }
      },
      formatTime(seconds) {
        if (!seconds || !isFinite(seconds)) {
          return "0:00";
        }
        const m = Math.floor(seconds / 60);
        const s = Math.floor(seconds % 60);
        return m + ":" + (s < 10 ? "0" + s : s);
      },
      changeMonth(step) {
        let year = this.calendarYear;
        let month = this.calendarMonth + step;
        if (month < 1) {
          month = 12;
          year = year - 1;
        } else if (month > 12) {
          month = 1;
          year = year + 1;
        }
        this.calendarYear = year;
        this.calendarMonth = month;
      },
      // 农历换算：交给浏览器内置的中国历（ICU），不联网；闰月或解析失败时返回 null，对应日期不标注
      lunarDate(date) {
        try {
          const parts = new Intl.DateTimeFormat("zh-CN-u-ca-chinese", {
            month: "numeric",
            day: "numeric"
          }).formatToParts(date);
          const monthPart = parts.find(p => p.type === "month");
          const dayPart = parts.find(p => p.type === "day");
          // 闰月的 month 值不是纯数字（如 2bis），此处直接放弃该日期的标注，避免误标节日
          if (!monthPart || !dayPart || !/^\d+$/.test(monthPart.value)) {
            return null;
          }
          return {
            month: parseInt(monthPart.value, 10),
            day: parseInt(dayPart.value, 10)
          };
        } catch (e) {
          return null;
        }
      },
      // 生成某年某月的标注表：日号 -> { text, type }
      calendarLabels(year, month) {
        const labels = {};
        // 公历固定节日（清明由节气表返回，标明为节日）
        const solarFestivals = {"1-1": "元旦", "5-1": "劳动", "10-1": "国庆"};
        const solar = solarFestivals[month + "-1"];
        if (solar) {
          labels[1] = {text: solar, type: "festival"};
        }
        // 二十四节气：1900 年小寒起的分钟偏移推算，覆盖 1900-2100，超出范围不显示
        if (year >= 1900 && year <= 2100) {
          const termMinutes = [0, 21208, 42467, 63836, 85337, 107014, 128867, 150921, 173149, 195551, 218072, 240693,
            263343, 285989, 308563, 331033, 353350, 375494, 397447, 419210, 440795, 462224, 483532, 504758];
          const termNames = ["小寒", "大寒", "立春", "雨水", "惊蛰", "春分", "清明", "谷雨", "立夏", "小满", "芒种", "夏至",
            "小暑", "大暑", "立秋", "处暑", "白露", "秋分", "寒露", "霜降", "立冬", "小雪", "大雪", "冬至"];
          const baseUtc = Date.UTC(1900, 0, 6, 2, 5);
          [(month - 1) * 2, (month - 1) * 2 + 1].forEach((n) => {
            const time = new Date(baseUtc + 31556925974.7 * (year - 1900) + termMinutes[n] * 60000);
            if (time.getUTCMonth() + 1 !== month) {
              return;
            }
            const day = time.getUTCDate();
            // 清明既是节气也是法定节假日，按节日样式显示；同日已有公历节日则不覆盖
            labels[day] = {text: termNames[n], type: termNames[n] === "清明" ? "festival" : "term"};
          });
        }
        // 农历节日 + 除夕（除夕通过「次日为正月初一」判定，跨年月份同样有效）
        const lunarFestivals = {
          "1-1": "春节",
          "1-15": "元宵",
          "5-5": "端午",
          "7-7": "七夕",
          "8-15": "中秋",
          "9-9": "重阳"
        };
        const daysInMonth = new Date(year, month, 0).getDate();
        for (let d = 1; d <= daysInMonth; d++) {
          const lunar = this.lunarDate(new Date(year, month - 1, d));
          if (!lunar) {
            continue;
          }
          const festival = lunarFestivals[lunar.month + "-" + lunar.day];
          if (festival) {
            labels[d] = {text: festival, type: "festival"};
          }
          const nextLunar = this.lunarDate(new Date(year, month - 1, d + 1));
          if (nextLunar && nextLunar.month === 1 && nextLunar.day === 1) {
            labels[d] = {text: "除夕", type: "festival"};
          }
        }
        return labels;
      },
      selectSort(sort) {
        this.$emit("selectSort", sort);
      },
      selectArticle() {
        this.$emit("selectArticle", this.articleSearch);
      },
      showAdmire() {
        if (this.$common.isEmpty(this.$store.state.currentUser)) {
          this.$message({
            message: "请先登录！",
            type: "error"
          });
          return;
        }

        this.showAdmireDialog = true;
      },
      getAdmire() {
        this.$http.get("/webInfo/getAdmire")
          .then((res) => {
            if (!this.$common.isEmpty(res.data)) {
              this.admires = res.data;
            }
          })
          .catch((error) => {
            this.$message({
              message: error.message,
              type: "error"
            });
          });
      },
      getWeather() {
        const city = this.$constant.weatherCity;
        const cityQuery = this.$constant.weatherCityEn || city;
        // Open-Meteo 的 api.open-meteo.com 在部分网络下不可达（实测连接超时），
        // 先用 wttr.in 取温度/天气现象，失败后再回退到 Open-Meteo 原有链路
        this.fetchJson("https://wttr.in/" + encodeURIComponent(cityQuery) + "?format=j1", 6000)
          .then((json) => {
            const current = json && json.current_condition && json.current_condition[0];
            const temp = current ? Number(current.temp_C) : NaN;
            if (!Number.isFinite(temp)) {
              throw new Error("weather unavailable");
            }
            const area = json.nearest_area && json.nearest_area[0];
            this.weather = {
              city: city,
              temp: Math.round(temp),
              desc: this.wwoText(Number(current.weatherCode)),
              aqi: null,
              aqiLevel: ""
            };
            if (area) {
              this.getAirQuality(Number(area.latitude), Number(area.longitude));
            }
          })
          .catch(() => {
            this.getWeatherFromOpenMeteo(city);
          });
      },
      // AQI 单独补：不阻塞天气卡片先显示，拿到后更新
      getAirQuality(lat, lon) {
        if (!Number.isFinite(lat) || !Number.isFinite(lon)) {
          return;
        }
        this.fetchJson("https://air-quality-api.open-meteo.com/v1/air-quality?latitude=" + lat + "&longitude=" + lon + "&current=us_aqi", 8000)
          .then((air) => {
            const aqi = air && air.current ? air.current.us_aqi : null;
            if (aqi === null || aqi === undefined || !this.weather) {
              return;
            }
            this.weather = {
              ...this.weather,
              aqi: Math.round(aqi),
              aqiLevel: this.aqiLevel(aqi)
            };
          })
          .catch(() => {
          });
      },
      // 备用链路：网络能访问 Open-Meteo 时沿用原数据源
      getWeatherFromOpenMeteo(city) {
        this.fetchJson("https://geocoding-api.open-meteo.com/v1/search?name=" + encodeURIComponent(city) + "&count=1&language=zh&format=json", 8000)
          .then((geo) => {
            const place = geo.results && geo.results[0];
            if (!place) {
              return;
            }
            const location = "latitude=" + place.latitude + "&longitude=" + place.longitude;
            return Promise.all([
              this.fetchJson("https://api.open-meteo.com/v1/forecast?" + location + "&current=temperature_2m,weather_code&timezone=auto", 8000),
              this.fetchJson("https://air-quality-api.open-meteo.com/v1/air-quality?" + location + "&current=us_aqi", 8000).catch(() => null)
            ]).then(([forecast, air]) => {
              if (!forecast) {
                return;
              }
              const current = forecast.current || {};
              const aqi = air && air.current ? air.current.us_aqi : null;
              this.weather = {
                city: place.name || city,
                temp: Math.round(current.temperature_2m),
                desc: this.weatherText(current.weather_code),
                aqi: aqi === null || aqi === undefined ? null : Math.round(aqi),
                aqiLevel: this.aqiLevel(aqi)
              };
            });
          })
          .catch(() => {
          });
      },
      // 带超时的 JSON 请求：第三方接口不可达时尽快失败并走备用链路
      fetchJson(url, timeout) {
        const controller = typeof AbortController === "function" ? new AbortController() : null;
        const timer = controller ? setTimeout(() => controller.abort(), timeout) : null;
        return fetch(url, controller ? {signal: controller.signal} : undefined)
          .then((res) => {
            if (!res.ok) {
              throw new Error("http " + res.status);
            }
            return res.json();
          })
          .finally(() => {
            if (timer) {
              clearTimeout(timer);
            }
          });
      },
      // wttr.in 使用的 WWO 天气代码
      wwoText(code) {
        const text = {
          113: "晴", 116: "晴间多云", 119: "多云", 122: "阴",
          143: "薄雾", 248: "雾", 260: "冻雾",
          176: "局部有雨", 179: "局部有雪", 182: "局部雨夹雪", 185: "局部冻毛毛雨",
          200: "可能雷阵雨", 227: "风吹雪", 230: "暴风雪",
          263: "局部毛毛雨", 266: "毛毛雨", 281: "冻毛毛雨", 284: "强冻毛毛雨",
          293: "局部小雨", 296: "小雨", 299: "间歇中雨", 302: "中雨", 305: "间歇大雨", 308: "大雨",
          311: "小冻雨", 314: "中到大冻雨", 317: "小雨夹雪", 320: "中到大雨夹雪",
          323: "局部小雪", 326: "小雪", 329: "局部中雪", 332: "中雪", 335: "局部大雪", 338: "大雪",
          350: "冰粒", 353: "小阵雨", 356: "中到大阵雨", 359: "暴雨",
          362: "小阵雨夹雪", 365: "中到大阵雨夹雪", 368: "小阵雪", 371: "中到大阵雪",
          374: "小冰粒阵", 377: "中到大冰粒阵",
          386: "局部雷阵雨", 389: "中到大雷阵雨", 392: "局部雷阵雪", 395: "中到大雷阵雪"
        };
        return text[code] || "";
      },
      weatherText(code) {
        const text = {
          0: "晴", 1: "晴间多云", 2: "多云", 3: "阴",
          45: "雾", 48: "雾",
          51: "毛毛雨", 53: "毛毛雨", 55: "毛毛雨",
          56: "冻毛毛雨", 57: "冻毛毛雨",
          61: "小雨", 63: "中雨", 65: "大雨",
          66: "冻雨", 67: "冻雨",
          71: "小雪", 73: "中雪", 75: "大雪", 77: "米雪",
          80: "小阵雨", 81: "阵雨", 82: "强阵雨",
          85: "小阵雪", 86: "强阵雪",
          95: "雷阵雨", 96: "雷阵雨伴冰雹", 99: "雷阵雨伴冰雹"
        };
        return text[code] || "";
      },
      aqiLevel(aqi) {
        if (aqi === null || aqi === undefined) {
          return "";
        }
        if (aqi <= 50) return "优";
        if (aqi <= 100) return "良";
        if (aqi <= 150) return "轻度污染";
        if (aqi <= 200) return "中度污染";
        if (aqi <= 300) return "重度污染";
        return "严重污染";
      }
    }
  }
</script>

<style scoped>

  .myAside-root {
    height: 100%;
  }

  .myAside-container {
    min-height: 100%;
  }

  .myAside-container > div:not(:last-child) {
    margin-bottom: var(--space-4);
  }

  /* 音乐及以下的卡片：滑到音乐卡片后固定在视口，右侧继续滚动 */
  .aside-sticky {
    position: sticky;
    top: 70px;
  }

  .aside-sticky > div:not(:last-child) {
    margin-bottom: var(--space-4);
  }

  .selectSort > div:not(:last-child) {
    margin-bottom: var(--space-4);
  }

  /* ===== 侧栏卡片统一外壳：与分类 / 标签卡共用同一套 =====
     卡片底色 + 1px 描边 + 16px 圆角 + 1px 阴影 + 上 0 / 左右 0 / 下 16px 内边距，
     卡头统一 18px / 700 + 左侧 4×16 主题色竖条，内容区左右 16px */
  .side-card {
    box-sizing: border-box;
    padding: 0 0 16px;
    border: var(--ui-card-border);
    border-radius: var(--ui-card-radius);
    background: var(--ui-card-bg);
    box-shadow: var(--ui-card-shadow);
  }

  .side-card-head {
    position: relative;
    display: flex;
    align-items: center;
    justify-content: space-between;
    margin: 16px 16px 8px;
    font-size: var(--text-lg);
    font-weight: 700;
    line-height: var(--leading-lg);
    color: var(--fontColor);
  }

  /* 卡头「图标 + 标题」：线性图标 18×18，颜色与卡内其它图标一致（#8bb9e6） */
  .side-card-head__title {
    display: inline-flex;
    align-items: center;
    gap: 6px;
    min-width: 0;
  }

  .side-card-head__title svg {
    flex: 0 0 auto;
    color: #8bb9e6;
  }

  .side-card-body {
    padding: 0 16px;
  }

  .weather-card {
    position: relative;
    overflow: hidden;
    animation: hideToShow 1s ease-in-out;
  }

  /* 搜索卡：外壳由 .side-card 统一提供，这里只保留入场动画 */
  .search-card {
    animation: hideToShow 1s ease-in-out;
  }

  /* 温度与插画一行：插画占固定槽位，文字不再与插画重叠 */
  .weather-main-row {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 12px;
    margin-top: 10px;
  }

  .weather-art-pos {
    position: static;
    flex: 0 0 64px;
    width: 64px;
    height: 64px;
    display: flex;
    align-items: center;
    justify-content: center;
  }

  .weather-art-pos :deep(.weather-art),
  .weather-art-pos :deep(svg) {
    width: 100%;
    height: 100%;
  }

  @media (max-width: 768px) {
    .weather-art-pos {
      flex-basis: 56px;
      width: 56px;
      height: 56px;
    }
  }

  /* 天气卡头里的「图标 + 天气预报」：字号 / 颜色 / 间距由 .side-card-head__title 统一 */
  .weather-temp {
    font-size: 44px;
    font-weight: 300;
    line-height: 1.1;
    letter-spacing: 1px;
    color: var(--fontColor);
  }

  .weather-foot {
    display: flex;
    align-items: center;
    justify-content: space-between;
    margin-top: 6px;
    font-size: var(--text-xs);
    line-height: var(--leading-xs);
    color: var(--maxGreyFont);
  }

  .music-card {
    animation: hideToShow 1s ease-in-out;
  }

  /* 音乐卡内容与卡头对齐：左右各 16px（外壳由 .side-card 统一提供） */
  .music-main,
  .music-progress,
  .music-controls,
  .music-lyrics,
  .music-playlist {
    margin-left: 16px;
    margin-right: 16px;
  }

  .music-main {
    display: flex;
    flex-direction: row;
    align-items: center;
    min-width: 0;
  }

  .music-cover {
    width: 60px;
    height: 60px;
    border-radius: 50%;
    overflow: hidden;
    flex-shrink: 0;
    background: var(--blueSoftBg);
    box-shadow: 0 3px 12px color-mix(in srgb, var(--ui-accent) 25%, transparent);
    animation: musicSpin 12s linear infinite;
    animation-play-state: paused;
  }

  .music-cover.playing {
    animation-play-state: running;
  }

  @keyframes musicSpin {
    from {
      transform: rotate(0deg);
    }
    to {
      transform: rotate(360deg);
    }
  }

  .music-cover img {
    display: block;
    width: 100%;
    height: 100%;
    object-fit: cover;
  }

  .music-info {
    flex: 1;
    min-width: 0;
    margin-left: 12px;
  }

  /* 卡头右侧歌词开关：默认灰，展开后用主题色实底 */
  .music-lyrics-toggle {
    flex-shrink: 0;
    width: 24px;
    height: 24px;
    padding: 0;
    border: 0;
    border-radius: var(--radius-sm);
    background: transparent;
    display: flex;
    align-items: center;
    justify-content: center;
    color: var(--greyFont);
    cursor: pointer;
    transition: color 0.2s, background 0.2s;
  }

  .music-lyrics-toggle:hover {
    color: var(--ui-accent);
    background: var(--blueSoftBg);
  }

  .music-lyrics-toggle.active {
    color: var(--ui-accent-contrast);
    background: var(--ui-accent);
  }

  .music-name {
    font-size: var(--text-md);
    line-height: var(--leading-md);
    font-weight: 700;
    color: var(--fontColor);
    overflow: hidden;
    white-space: nowrap;
    text-overflow: ellipsis;
  }

  .music-lyrics {
    position: relative;
    height: 186px;
    margin-top: 16px;
    padding: 14px 4px 16px;
    border-top: 1px solid var(--cardBorder);
    overflow-y: auto;
    text-align: center;
    scroll-behavior: smooth;
    animation: hideToShow 0.4s ease-in-out;
  }

  .music-lyrics::-webkit-scrollbar {
    width: 4px;
  }

  .music-lyrics::-webkit-scrollbar-track {
    background: transparent;
  }

  .music-lyrics::-webkit-scrollbar-thumb {
    background: var(--lightGray);
    border-radius: 2px;
  }

  .music-lyric {
    padding: 7px 2px;
    font-size: var(--text-sm);
    line-height: var(--leading-sm);
    color: var(--lyricColor);
    word-break: break-word;
    transition: color 0.3s;
  }

  .music-lyric.near {
    color: var(--lyricNearColor);
  }

  .music-lyric.active {
    color: var(--fontColor);
    font-weight: 600;
  }

  .music-artist {
    margin-top: 2px;
    font-size: var(--text-xs);
    line-height: var(--leading-xs);
    color: var(--maxGreyFont);
    overflow: hidden;
    white-space: nowrap;
    text-overflow: ellipsis;
  }

  .music-time-row {
    display: flex;
    flex-direction: row;
    align-items: center;
    min-width: 0;
    margin-top: 6px;
  }

  .music-time {
    flex-shrink: 0;
    font-size: var(--text-xs);
    line-height: var(--leading-xs);
    color: var(--maxGreyFont);
  }

  .music-volume-icon {
    display: flex;
    align-items: center;
    margin-left: 10px;
    flex-shrink: 0;
    color: var(--greyFont);
    cursor: pointer;
    transition: color 0.3s;
  }

  .music-volume-icon:hover {
    color: var(--ui-accent);
  }

  /* 音量条：细轨道，圆点仅在悬浮 / 拖动时出现 */
  .music-volume {
    position: relative;
    flex: 1;
    min-width: 32px;
    height: 14px;
    margin-left: 8px;
    cursor: pointer;
    touch-action: none;
  }

  .music-volume::before {
    content: "";
    position: absolute;
    top: 50%;
    left: 0;
    right: 0;
    height: 3px;
    border-radius: 2px;
    background: var(--trackBg);
    transform: translateY(-50%);
  }

  .music-volume-fill {
    position: absolute;
    top: 50%;
    left: 0;
    height: 3px;
    border-radius: 2px;
    background: var(--ui-accent);
    transform: translateY(-50%);
  }

  .music-volume-dot {
    position: absolute;
    top: 50%;
    width: 8px;
    height: 8px;
    margin-left: -4px;
    border-radius: 50%;
    background: var(--ui-accent);
    box-shadow: 0 0 0 2px var(--ui-card-bg);
    transform: translateY(-50%);
    opacity: 0;
    pointer-events: none;
    transition: opacity 0.2s;
  }

  .music-volume:hover .music-volume-dot,
  .music-volume.dragging .music-volume-dot {
    opacity: 1;
  }

  /* 进度条：细轨道 + 悬浮 / 拖动时显示圆点 */
  .music-progress {
    position: relative;
    height: 14px;
    margin-top: 14px;
    cursor: pointer;
    touch-action: none;
  }

  .music-progress::before {
    content: "";
    position: absolute;
    top: 50%;
    left: 0;
    right: 0;
    height: 3px;
    border-radius: 2px;
    background: var(--trackBg);
    transform: translateY(-50%);
  }

  .music-progress-fill {
    position: absolute;
    top: 50%;
    left: 0;
    height: 3px;
    border-radius: 2px;
    background: var(--ui-accent);
    transform: translateY(-50%);
  }

  .music-progress-dot {
    position: absolute;
    top: 50%;
    width: 8px;
    height: 8px;
    margin-left: -4px;
    border-radius: 50%;
    background: var(--ui-accent);
    box-shadow: 0 0 0 2px var(--ui-card-bg);
    transform: translateY(-50%);
    opacity: 0;
    pointer-events: none;
    transition: opacity 0.2s;
  }

  .music-progress:hover .music-progress-dot,
  .music-progress.dragging .music-progress-dot {
    opacity: 1;
  }

  .music-controls {
    display: flex;
    flex-direction: row;
    align-items: center;
    justify-content: space-between;
    margin-top: 8px;
  }

  .music-btn {
    width: 38px;
    height: 38px;
    flex: 0 0 auto;
    display: flex;
    align-items: center;
    justify-content: center;
    color: var(--greyFont);
    cursor: pointer;
    transition: color 0.3s;
  }

  .music-btn:hover,
  .music-btn.active {
    color: var(--ui-accent);
  }

  .music-play {
    width: 47px;
    height: 47px;
    flex: 0 0 auto;
    border-radius: 50%;
    border: 1.5px solid var(--blueSoftBorder);
    background: var(--blueSoftBg);
    color: var(--ui-accent);
    display: flex;
    align-items: center;
    justify-content: center;
    cursor: pointer;
    transition: all 0.3s;
  }

  .music-play:hover {
    background: var(--blueSoftHoverBg);
    transform: scale(1.06);
  }

  .music-list-btn {
    position: relative;
    width: 38px;
    height: 38px;
    flex: 0 0 auto;
    border-radius: var(--radius-sm);
    background: transparent;
    display: flex;
    align-items: center;
    justify-content: center;
    color: var(--greyFont);
    cursor: pointer;
    transition: color 0.2s, background 0.2s;
  }

  .music-list-btn:hover {
    color: var(--ui-accent);
  }

  .music-list-btn.active {
    color: var(--ui-accent);
    background: var(--blueSoftBg);
  }

  .music-playlist {
    margin-top: 14px;
    padding-top: 8px;
    border-top: 1px solid var(--cardBorder);
    max-height: 132px;
    overflow-y: auto;
  }

  .music-playlist-item {
    display: flex;
    flex-direction: column;
    padding: 6px 8px;
    border-radius: var(--radius-sm);
    cursor: pointer;
    transition: background 0.3s;
  }

  .music-playlist-item:hover {
    background: var(--hoverBg);
  }

  .music-playlist-name {
    font-size: var(--text-sm);
    line-height: var(--leading-sm);
    color: var(--fontColor);
  }

  .music-playlist-item.active .music-playlist-name {
    color: var(--ui-accent);
    font-weight: 700;
  }

  .music-playlist-artist {
    margin-top: 2px;
    font-size: var(--text-xs);
    line-height: var(--leading-xs);
    color: var(--maxGreyFont);
  }

  .calendar-card {
    animation: hideToShow 1s ease-in-out;
  }

  /* 日历卡头即「月份切换行」：字号 / 字重 / 竖条 / 间距由 .side-card-head 统一 */
  .calendar-title {
    letter-spacing: 0.5px;
  }

  .calendar-nav {
    width: 24px;
    height: 24px;
    display: flex;
    align-items: center;
    justify-content: center;
    cursor: pointer;
    color: var(--maxGreyFont);
    transition: color 0.3s;
  }

  .calendar-nav:hover {
    color: var(--fontColor);
  }

  .calendar-week {
    display: grid;
    grid-template-columns: repeat(7, minmax(0, 1fr));
    text-align: center;
    font-size: var(--text-xs);
    line-height: var(--leading-xs);
    color: var(--maxGreyFont);
    margin-bottom: 8px;
  }

  .calendar-grid {
    display: grid;
    grid-template-columns: repeat(7, minmax(0, 1fr));
    row-gap: 6px;
  }

  .calendar-day {
    /* 高度容纳「日号 + 小字标注」，用 border-box 保证今日描边不改变格子尺寸 */
    box-sizing: border-box;
    height: 38px;
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    gap: 1px;
    font-size: var(--text-sm);
    line-height: var(--leading-sm);
    color: var(--fontColor);
    border-radius: var(--radius-sm);
    user-select: none;
  }

  .calendar-day-num {
    line-height: 17px;
  }

  .calendar-day-label {
    max-width: 100%;
    font-size: 9px;
    line-height: 10px;
    letter-spacing: -0.2px;
    white-space: nowrap;
    overflow: hidden;
    text-overflow: clip;
  }

  /* 节气用次要文字色，节日用暖红强调，深浅模式各自适配 */
  .calendar-day-label.is-term {
    color: var(--maxGreyFont);
  }

  .calendar-day-label.is-festival {
    color: #d4553a;
  }

  html.dark .calendar-day-label.is-festival {
    color: #f08a68;
  }

  @media (max-width: 768px) {
    /* 手机端不渲染「关于本站」卡（桌面端保持原样）；display:none 不占位，其余卡自然衔接 */
    .about-side-card {
      display: none;
    }

    .calendar-day-label {
      font-size: 8px;
    }
  }

  .calendar-day.is-empty {
    visibility: hidden;
  }

  .calendar-day.is-today {
    border: 2px solid var(--fontColor);
    font-weight: 700;
  }

  .collection-btn {
    position: relative;
    margin-top: 12px;
    background: var(--ui-accent-strong);
    cursor: pointer;
    width: 65%;
    min-height: 34px;
    padding: 6px 12px;
    border: 1px solid transparent;
    border-radius: var(--ui-btn-radius);
    box-shadow: var(--ui-btn-shadow);
    text-align: center;
    line-height: 20px;
    color: var(--ui-accent-contrast);
    font-size: var(--text-sm);
    line-height: var(--leading-sm);
    font-weight: 500;
    overflow: hidden;
    z-index: 1;
    margin-bottom: 25px;
    transition: var(--ui-btn-transition);
  }

  .collection-btn::before {
    background: var(--ui-accent-strong-hover);
    position: absolute;
    top: 0;
    right: 0;
    bottom: 0;
    left: 0;
    content: "";
    transform: scaleX(0);
    transform-origin: 0;
    transition: transform 0.5s ease-out;
    transition-timing-function: cubic-bezier(0.45, 1.64, 0.47, 0.66);
    border-radius: var(--ui-btn-radius);
    z-index: -1;
  }

  .collection-btn:hover::before {
    transform: scaleX(1);
  }

  /* 按压瞬时缩放反馈 */
  .collection-btn:active {
    border-color: var(--ui-accent-contrast-border);
    border-style: dashed;
    box-shadow: var(--ui-btn-shadow-hover);
    scale: 0.95;
  }

  .card-content2-icon {
    color: var(--red);
    margin-right: 5px;
    animation: scale 1s ease-in-out infinite;
  }

  /* 速览：底色仍按分类色（内容自带），只统一外壳的圆角 / 描边 / 阴影 / 内边距 */
  .quick-card {
    position: relative;
    padding: 16px;
    cursor: pointer;
    color: var(--white);
    animation: hideToShow 1s ease-in-out;
  }

  .sort-name {
    font-weight: bold;
    font-size: 25px;
    margin-top: 15px;
    white-space: nowrap;
    text-overflow: ellipsis;
    overflow: hidden;
  }

  .sort-name:after {
    top: 80px;
    width: 22px;
    left: 17px;
    height: 2px;
    background: var(--white);
    content: "";
    border-radius: 1px;
    position: absolute;
  }

  .admire-box {
    background: var(--springBg) center center / cover no-repeat;
    padding: 25px;
    border-radius: var(--radius-md);
    animation: hideToShow 1s ease-in-out;
  }

  .admire-btn {
    padding: 8px 14px;
    min-height: 36px;
    background: var(--maxLightRed);
    border: 1px solid transparent;
    border-radius: var(--ui-btn-radius);
    box-shadow: var(--ui-btn-shadow);
    color: var(--white);
    width: 100px;
    font-size: var(--text-sm);
    line-height: var(--leading-sm);
    font-weight: 500;
    line-height: 20px;
    user-select: none;
    cursor: pointer;
    text-align: center;
    margin: 20px auto 0;
    transition: var(--ui-btn-transition);
  }

  .admire-btn:hover {
    border-style: dashed;
    border-color: rgba(255, 255, 255, 0.55);
    box-shadow: var(--ui-btn-shadow-hover);
  }

  /* 按压瞬时缩放反馈 */
  .admire-btn:active {
    border-style: dashed;
    border-color: rgba(255, 255, 255, 0.55);
    box-shadow: var(--ui-btn-shadow-hover);
    scale: 0.95;
  }

  .admire-image {
    margin: 0 auto 10px;
    border-radius: var(--radius-md);
    height: 150px;
    width: 150px;
    background: var(--admireImage) center center / cover no-repeat;
  }

  .admire-content {
    font-size: var(--text-xs);
    color: var(--maxGreyFont);
    line-height: var(--leading-xs);
    margin: 5px;
  }

  /* 搜索条：胶囊形单行输入——浅蓝 1px 描边 + 近白底 + 右侧细线放大镜，
     尺寸沿用改造前的原值（30px 高、左右 14px 内边距、20px 图标、默认正文字号），
     放大镜与输入区同处一个胶囊内，输入框只负责剩余宽度 */
  .search-pill {
    display: flex;
    align-items: center;
    gap: 10px;
    height: 30px;
    padding: 0 14px;
    border: 1px solid #e1eefc;
    border-radius: var(--radius-pill);
    background: #fefeff;
  }

  /* 聚焦只换描边与底色，不加动效 */
  .search-pill:focus-within {
    border-color: #bcd9f8;
    background: #ffffff;
  }

  .ais-SearchBox-submit {
    flex: none;
    display: flex;
    align-items: center;
    justify-content: center;
    width: 20px;
    height: 20px;
    padding: 0;
    border: 0;
    background: transparent;
    color: #b2b2b3;
    cursor: pointer;
  }

  .ais-SearchBox-submit:hover {
    color: #8a8f94;
  }

  .ais-SearchBox-input {
    flex: 1;
    min-width: 0;
    height: 100%;
    padding: 0;
    border: 0;
    outline: 0;
    background: transparent;
    color: #2f343a;
  }

  .ais-SearchBox-input::placeholder {
    color: #6b7280;
  }

  html.dark .search-pill {
    border-color: rgba(255, 255, 255, 0.16);
    background: rgba(255, 255, 255, 0.04);
  }

  html.dark .search-pill:focus-within {
    border-color: rgba(99, 179, 255, 0.55);
    background: rgba(255, 255, 255, 0.06);
  }

  html.dark .ais-SearchBox-submit {
    color: rgba(255, 255, 255, 0.55);
  }

  html.dark .ais-SearchBox-submit:hover {
    color: rgba(255, 255, 255, 0.8);
  }

  html.dark .ais-SearchBox-input {
    color: #e6e6e6;
  }

  html.dark .ais-SearchBox-input::placeholder {
    color: #9aa4af;
  }

  /* ===== 关于本站 / 站点统计 / 站点信息：内容样式沿用现有玻璃卡，外壳走 .side-card ===== */
  .about-side-card .side-card-body {
    padding-top: 2px;
  }

  .side-text {
    margin: 0;
    font-size: var(--text-sm);
    line-height: 1.7;
    color: var(--fontColor);
    opacity: .82;
  }

  .side-links {
    display: flex;
    flex-wrap: wrap;
    gap: 8px;
    margin-top: 10px;
  }

  .side-link {
    display: inline-flex;
    align-items: center;
    height: 28px;
    padding: 0 12px;
    border: 1px solid var(--favoriteBorder, rgba(125, 175, 220, .35));
    border-radius: 999px;
    background: rgba(125, 175, 220, .10);
    font-size: var(--text-xs, 12px);
    color: var(--fontColor);
    text-decoration: none;
    transition: background-color .16s ease, border-color .16s ease;
  }

  .side-link:hover {
    border-color: var(--themeColor, #3d6c9c);
    background: rgba(61, 108, 156, .16);
  }

  .side-dl {
    margin: 0;
    padding: 0 16px;
  }

  .side-dl-row {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 12px;
    min-height: 30px;
    font-size: var(--text-sm);
    color: var(--fontColor);
  }

  .side-dl-row + .side-dl-row {
    border-top: 1px dashed rgba(125, 175, 220, .22);
  }

  .side-dl-row dt {
    opacity: .72;
  }

  .side-dl-row dd {
    margin: 0;
    font-weight: 700;
    font-variant-numeric: tabular-nums;
  }

  .side-info-list {
    margin: 0;
    padding: 0 16px;
    list-style: none;
  }

  .side-info-list li {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 12px;
    min-height: 30px;
    font-size: var(--text-sm);
    color: var(--fontColor);
  }

  .side-info-list li + li {
    border-top: 1px dashed rgba(125, 175, 220, .22);
  }

  .side-info-list li span:first-child {
    opacity: .72;
  }

  .side-info-list li span:last-child {
    min-width: 0;
    overflow: hidden;
    white-space: nowrap;
    text-overflow: ellipsis;
  }

</style>
