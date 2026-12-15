<template>
  <div class="myFooter-wrap" v-show="showFooter">
    <div class="pets-bar">
      <img class="pets-img" src="/images/pets-line.webp" alt="动物" width="660" height="80">
    </div>
    <div class="myFooter">
      <div class="footer-body">
        <div class="footer-desc">{{$store.state.webInfo.footer}}</div>
      </div>

      <!-- 徽章：建站运行时长，起点取站点信息里的 createTime，按秒实时更新；取不到时整块隐藏 -->
      <div class="footer-extra">
        <div class="footer-badge" v-if="hasSiteStart">
          <!-- 页脚地球：canvas 渲染自转 + 月球环绕，显示尺寸 64×64 -->
          <FooterOrbit></FooterOrbit>
          <span class="badge-text">本站已运行 {{ uptime.days }} 天 {{ uptime.hours }} 小时 {{ uptime.minutes }} 分 {{ uptime.seconds }} 秒</span>
          <svg class="badge-sparkle" viewBox="0 0 24 24" aria-hidden="true">
            <path d="M12 2l2.2 7.8L22 12l-7.8 2.2L12 22l-2.2-7.8L2 12l7.8-2.2z" fill="currentColor"/>
          </svg>
        </div>

        <!-- 访问统计：今日访问 / 本站访问 后端暂未提供接口，取不到时显示占位符 -->
        <div class="footer-stats">
          <span class="stat-item stat-online" title="点击查看在线列表" @click="openOnline">
            <span class="online-dot"></span>
            <span class="stat-label">在线</span>
            <span class="stat-value">{{ onlineCount }}</span>
            <span class="stat-unit">人</span>
          </span>
          <span class="stat-sep"></span>
          <span class="stat-item">
            <span class="stat-label">今日访客</span>
            <span class="stat-value">{{ displayStat(historyInfo.ip_count_today) }}</span>
          </span>
          <span class="stat-sep"></span>
          <span class="stat-item">
            <span class="stat-label">今日访问</span>
            <span class="stat-value">{{ displayStat(historyInfo.page_view_today) }}</span>
          </span>
          <span class="stat-sep"></span>
          <span class="stat-item">
            <span class="stat-label">本站访客</span>
            <span class="stat-value">{{ displayStat(historyInfo.ip_history_count) }}</span>
          </span>
          <span class="stat-sep"></span>
          <span class="stat-item">
            <span class="stat-label">本站访问</span>
            <span class="stat-value">{{ displayStat(historyInfo.page_view_total) }}</span>
          </span>
        </div>

        <!-- 装饰分隔线 -->
        <div class="footer-divider">
          <span class="divider-dot"></span>
        </div>

        <!-- 版权 / RSS / Sitemap -->
        <div class="footer-meta">
          <span>© {{ currentYear }} {{ siteOwner }}. All Rights Reserved.</span>
          <span class="meta-sep">｜</span>
          <a class="meta-link" :href="rssUrl" target="_blank" rel="noopener" title="订阅本站 RSS">
            <svg class="meta-icon" viewBox="0 0 24 24" aria-hidden="true">
              <circle cx="5" cy="19" r="2.6" fill="currentColor"/>
              <path d="M3 10.4a10.6 10.6 0 0 1 10.6 10.6" fill="none" stroke="currentColor"
                    stroke-width="2.8" stroke-linecap="round"/>
              <path d="M3 4.6a16.4 16.4 0 0 1 16.4 16.4" fill="none" stroke="currentColor"
                    stroke-width="2.8" stroke-linecap="round"/>
            </svg>
            <span>RSS</span>
          </a>
          <span class="meta-sep meta-sep--bar" aria-hidden="true"></span>
          <a class="meta-link" href="/atom.xml" target="_blank" rel="noopener" title="订阅本站 Atom">
            <svg class="meta-icon" viewBox="0 0 24 24" aria-hidden="true">
              <circle cx="12" cy="12" r="2.2" fill="currentColor"/>
              <ellipse cx="12" cy="12" rx="9.5" ry="4" fill="none" stroke="currentColor"
                       stroke-width="1.6" transform="rotate(45 12 12)"/>
              <ellipse cx="12" cy="12" rx="9.5" ry="4" fill="none" stroke="currentColor"
                       stroke-width="1.6" transform="rotate(-45 12 12)"/>
            </svg>
            <span>Atom</span>
          </a>
          <span class="meta-sep meta-sep--bar" aria-hidden="true"></span>
          <a class="meta-link" :href="sitemapUrl" target="_blank" rel="noopener" title="查看本站 Sitemap">
            <svg class="meta-icon" viewBox="0 0 24 24" aria-hidden="true">
              <rect x="9" y="2" width="6" height="5.6" rx="1" fill="currentColor"/>
              <rect x="11.25" y="7.6" width="1.5" height="3.9" fill="currentColor"/>
              <rect x="3.2" y="11.3" width="17.6" height="1.5" fill="currentColor"/>
              <rect x="3.25" y="11.3" width="1.5" height="3.2" fill="currentColor"/>
              <rect x="19.25" y="11.3" width="1.5" height="3.2" fill="currentColor"/>
              <rect x="1.2" y="14.4" width="6.5" height="5.6" rx="1" fill="currentColor"/>
              <rect x="16.3" y="14.4" width="6.5" height="5.6" rx="1" fill="currentColor"/>
            </svg>
            <span>Sitemap</span>
          </a>
        </div>
        <div class="footer-powered">Powered by Vue 3 &amp; Spring Boot</div>
      </div>
      <div class="icp" v-if="$store.state.sysConfig.beian">
        <a :href="$store.state.sysConfig.beianUrl || 'http://beian.miit.gov.cn/'" target="_blank" rel="noopener">
          <img class="beian-icon" src="/images/beian-icp.png" width="16" height="16" alt="">
          <span>{{$store.state.sysConfig.beian}}</span>
        </a>
      </div>
      <div class="icp" v-if="$store.state.sysConfig.policeBeian">
        <svg class="beian-icon" viewBox="0 0 24 24" width="14" height="14" aria-hidden="true">
          <path d="M12 2l8 3v6c0 5-3.4 8.6-8 11-4.6-2.4-8-6-8-11V5z" fill="#1f5fa8"/>
          <path d="M12 7l1.3 2.7 3 .4-2.2 2.1.5 3-2.6-1.4-2.6 1.4.5-3-2.2-2.1 3-.4z" fill="#fff"/>
        </svg>
        <a :href="$store.state.sysConfig.policeBeianUrl || 'https://beian.mps.gov.cn/'" target="_blank">{{$store.state.sysConfig.policeBeian}}</a>
      </div>
    </div>

    <!-- 在线列表弹窗：昵称 / 角色 / 省份 / 在线时长 -->
    <el-dialog title="当前在线"
               v-model="onlineVisible"
               width="420px"
               class="online-dialog"
               :append-to-body="true"
               center>
      <div class="online-panel">
        <div class="online-summary">
          <span class="online-dot"></span>
          当前共 {{ onlineCount }} 人在线
        </div>
        <ul v-if="onlineList.length" class="online-list">
          <li v-for="(person, index) in onlineList" :key="index" class="online-item">
            <el-avatar class="online-avatar" :size="34" :src="person.avatar"
                       :src-set="$avatar.srcSet(person.avatar, 34)">
              {{ (person.name || '游').charAt(0) }}
            </el-avatar>
            <div class="online-info">
              <span class="online-name">{{ person.name }}</span>
              <span class="online-sub">
                <span v-if="person.isBoss" class="online-role online-role-boss">主理人</span>
                <span v-else-if="person.roleLabel" class="online-role">{{ person.roleLabel }}</span>
                <span v-if="person.location">{{ person.location }}</span>
                <span>在线 {{ person.onlineMinutes }} 分钟</span>
              </span>
            </div>
          </li>
        </ul>
        <div v-else class="online-empty">暂时只有你一个人哦～</div>
      </div>
    </el-dialog>
  </div>
</template>

<script>
  import FooterOrbit from "./FooterOrbit.vue";
  import { sharedGet } from "../../utils/sharedGet";
  import { afterFirstPaint } from "../../utils/afterPaint";

  export default {
    components: {
      FooterOrbit
    },
    props: {
      showFooter: {
        type: Boolean,
        default: true
      }
    },
    data() {
      return {
        // 运行时长（秒），每秒刷新一次
        uptimeSeconds: 0,
        uptimeTimer: null,
        // 访问统计：改走公开摘要接口，只包含聚合计数
        historyInfo: {
          ip_count_today: null,
          ip_history_count: null
        },
        // 在线人数：页脚展示，点击打开在线列表
        onlineCount: 0,
        onlineList: [],
        onlineVisible: false,
        onlineTimer: null
      }
    },
    computed: {
      // 版权主体：优先站点名称，缺失时用站长名称
      siteOwner() {
        const webInfo = this.$store.state.webInfo || {}
        if (!this.$common.isEmpty(webInfo.webName)) {
          return webInfo.webName
        }
        const boss = this.$store.state.bossInfo || {}
        if (!this.$common.isEmpty(boss.username)) {
          return boss.username
        }
        return '本站'
      },
      currentYear() {
        return new Date().getFullYear()
      },
      // 站点 RSS 订阅地址：使用正式域名的绝对地址，与 feed 内文章链接保持一致
      rssUrl() {
        return 'https://jsnws.com/rss.xml'
      },
      // 站点 Sitemap 地址：同样使用正式域名
      sitemapUrl() {
        return 'https://jsnws.com/sitemap.xml'
      },
      // 站点起始时间：取 /webInfo/getWebInfo 返回的 web_info.create_time
      // （单行站点记录，不受文章分页/排序影响，每次进页面结果一致）
      siteStart() {
        const webInfo = this.$store.state.webInfo || {}
        return webInfo.createTime || ''
      },
      hasSiteStart() {
        return !this.$common.isEmpty(this.siteStart)
      },
      uptime() {
        const total = this.uptimeSeconds
        return {
          days: Math.floor(total / 86400),
          hours: Math.floor(total % 86400 / 3600),
          minutes: Math.floor(total % 3600 / 60),
          seconds: total % 60
        }
      }
    },
    created() {
      this.refreshUptime()
      this.uptimeTimer = setInterval(this.refreshUptime, 1000)
      // 页脚的访客汇总不在首屏：首帧后再取，与站点信息卡共用同一份请求
      afterFirstPaint(() => {
        this.getHistoryInfo()
      })
      // 在线心跳：首次立即登记，之后每分钟一次；服务端 3 分钟未心跳自动过期
      this.heartbeat()
      this.onlineTimer = setInterval(this.heartbeat, 60000)
    },
    beforeUnmount() {
      clearInterval(this.uptimeTimer)
      clearInterval(this.onlineTimer)
    },
    methods: {
      // 按站点起始时间实时计算已运行秒数（起始时间缺失时保持 0，徽章不展示）
      refreshUptime() {
        const raw = this.siteStart
        if (this.$common.isEmpty(raw)) {
          this.uptimeSeconds = 0
          return
        }
        const start = new Date(typeof raw === 'number' ? raw : String(raw).replace(/-/g, '/')).getTime()
        if (isNaN(start)) {
          this.uptimeSeconds = 0
          return
        }
        this.uptimeSeconds = Math.max(0, Math.floor((Date.now() - start) / 1000))
      },
      // 统计接口公开可读；失败时保持空位，不显示假数据
      getHistoryInfo() {
        sharedGet(this.$http, this.$constant.baseURL + '/webInfo/getVisitSummary').then((res) => {
          if (!this.$common.isEmpty(res.data)) {
            this.historyInfo = res.data
          }
        }).catch(() => {
        })
      },
      displayStat(value) {
        return this.$common.isEmpty(value) ? '—' : Number(value).toLocaleString('en-US')
      },
      // 在线心跳：只更新人数，失败静默（不打扰访客）
      heartbeat() {
        this.$http.get(this.$constant.baseURL + '/online/heartbeat')
          .then((res) => {
            if (res && res.data) {
              this.onlineCount = Number(res.data.count) || 0
            }
          })
          .catch(() => {
          })
      },
      // 打开在线列表：同时刷新人数与明细
      openOnline() {
        this.onlineVisible = true
        this.$http.get(this.$constant.baseURL + '/online/list')
          .then((res) => {
            if (res && res.data) {
              this.onlineCount = Number(res.data.count) || 0
              this.onlineList = res.data.records || []
            }
          })
          .catch(() => {
          })
      }
    }
  }
</script>

<style scoped>
  .myFooter-wrap {
    /* 相册详情页有 fixed 的模糊背景层，抬高整段页脚避免被它盖住 */
    position: relative;
    z-index: 1;
    user-select: none;
    animation: hideToShow 2s;
    /* 页脚表面色：默认与内容区同色；页面背景与本主题不同（如留言墙）时可覆盖为 transparent */
    background: var(--footerSurface, var(--favoriteBg));
  }

  .myFooter {
    position: relative;
    z-index: 2;
    /* 与页脚外层共用 footerSurface：留言墙等页面设为 transparent 时，
       动物条与页脚正文都不再铺一块与页面背景不同的底色 */
    background: var(--footerSurface, var(--cardBg));
    color: var(--fontColor);
    padding-bottom: 18px;
  }

  /* 桌面端：贯通整宽的分隔线，动物下沿与线重合，线在动物图层下方 */
  @media (min-width: 769px) {
    .myFooter::before {
      content: "";
      position: absolute;
      left: 0;
      right: 0;
      top: 0;
      height: 1px;
      background: rgba(0, 0, 0, 0.07);
      pointer-events: none;
    }

    html.dark .myFooter::before {
      background: rgba(255, 255, 255, 0.10);
    }
  }

  /* 容器尺寸与动物条一致（660×80），只负责定位，不铺任何背景色：
     背景交给页面本身，避免动物两侧/上方多出一块比动物条更宽的色块 */
  .pets-bar {
    position: relative;
    z-index: 3;
    display: flex;
    justify-content: center;
    align-items: flex-end;
    width: 660px;
    max-width: 100%;
    height: 80px;
    margin: 0 auto;
    overflow: visible;
    background: transparent;
  }

  /* 整组下移 25px：鳄鱼脚补到线上，主体爪尖越线 8–13.5px，阴影落在线下 */
  .pets-img {
    position: relative;
    top: 25px;
    z-index: 2;
    flex: none;
    width: 660px;
    height: auto;
    max-width: 100%;
    display: block;
  }

  .footer-body {
    display: flex;
    flex-direction: row;
    justify-content: center;
    align-items: center;
    max-width: 900px;
    /* 图片已贴住页脚顶边，这里不再额外留出等同图片高度的空白，仅保留内边距 */
    margin: 0 auto;
    padding: 16px 20px;
  }

  .footer-desc {
    width: 100%;
    font-size: var(--text-sm);
    line-height: var(--leading-sm);
    color: var(--maxGreyFont);
    text-align: center;
    white-space: pre-line;
    display: -webkit-box;
    -webkit-box-orient: vertical;
    -webkit-line-clamp: 4;
    overflow: hidden;
  }

  /* ===== 页脚上半部分：徽章 / 统计 / 分隔线 / 版权 ===== */
  .footer-extra {
    display: flex;
    flex-direction: column;
    align-items: center;
    max-width: 900px;
    margin: 18px auto 0;
    padding: 0 20px;
    text-align: center;
  }

  .footer-badge {
    position: relative;
    display: inline-flex;
    flex-wrap: wrap;
    align-items: center;
    justify-content: center;
    max-width: 100%;
    /* 轨道环画在 64×64 的地球画布内，胶囊至少要和画布同高才能把环完整包住 */
    box-sizing: border-box;
    min-height: 68px;
    padding: 6px 18px 6px 94px;
    border: 1px solid var(--borderColor);
    border-radius: var(--radius-pill);
    background: var(--cardBg);
    font-size: var(--text-sm);
    line-height: var(--leading-sm);
    color: var(--maxGreyFont);
  }

  .badge-text {
    word-break: break-word;
  }

  .badge-sparkle {
    flex-shrink: 0;
    width: 11px;
    height: 11px;
    margin-left: 6px;
    color: var(--textBlue);
  }

  .footer-stats {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    justify-content: center;
    width: 100%;
    margin-top: 14px;
    font-size: var(--text-sm);
    line-height: var(--leading-sm);
    color: var(--maxGreyFont);
  }

  .stat-item {
    display: inline-flex;
    align-items: center;
    padding: 2px 14px;
    white-space: nowrap;
  }

  .stat-label {
    margin-right: 6px;
  }

  .stat-value {
    color: var(--fontColor);
    font-weight: 600;
    font-variant-numeric: tabular-nums;
  }

  .stat-sep {
    width: 1px;
    height: 12px;
    /* 直接用当前主题的边框色，不再叠加透明度，深色下也能看见 */
    background: var(--borderHoverColor);
  }

  /* 在线人数：绿点 + 可点击，点击打开在线列表 */
  .stat-online {
    position: relative;
    border-radius: var(--radius-pill);
    cursor: pointer;
    user-select: none;
    transition: background-color 0.18s ease;
  }

  .stat-online:hover {
    background: rgba(34, 197, 94, 0.09);
  }

  .stat-online:active {
    scale: 0.97;
  }

  .online-dot {
    display: inline-block;
    flex: none;
    width: 7px;
    height: 7px;
    margin-right: 6px;
    border-radius: 50%;
    background: #22c55e;
    box-shadow: 0 0 0 3px rgba(34, 197, 94, 0.18);
    animation: online-pulse 2s ease-in-out infinite;
  }

  @keyframes online-pulse {
    0%, 100% {
      box-shadow: 0 0 0 3px rgba(34, 197, 94, 0.18);
    }
    50% {
      box-shadow: 0 0 0 5px rgba(34, 197, 94, 0.08);
    }
  }

  .stat-unit {
    margin-left: 2px;
  }

  /* 在线列表弹窗内容（弹窗本体 teleport 到 body，内容仍带 scoped 标记） */
  .online-panel {
    text-align: left;
  }

  .online-summary {
    display: flex;
    align-items: center;
    padding: 8px 10px;
    border-radius: var(--radius-sm);
    background: rgba(34, 197, 94, 0.08);
    color: var(--fontColor);
    font-size: var(--text-sm);
  }

  .online-list {
    margin: 10px 0 0;
    padding: 0;
    list-style: none;
    max-height: 46vh;
    overflow-y: auto;
    display: flex;
    flex-direction: column;
    gap: 4px;
    scrollbar-width: thin;
  }

  .online-item {
    display: flex;
    align-items: center;
    gap: 10px;
    padding: 7px 8px;
    border-radius: var(--radius-sm);
    transition: background-color 0.18s ease;
  }

  .online-item:hover {
    background: rgba(120, 120, 120, 0.06);
  }

  .online-avatar {
    flex: none;
    background: linear-gradient(135deg, #34d399, #0ea5e9);
    color: #fff;
  }

  .online-info {
    min-width: 0;
    display: flex;
    flex-direction: column;
    gap: 2px;
  }

  .online-name {
    overflow: hidden;
    color: var(--fontColor);
    font-size: var(--text-sm);
    font-weight: 600;
    white-space: nowrap;
    text-overflow: ellipsis;
  }

  .online-sub {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: 6px;
    color: var(--maxGreyFont);
    font-size: var(--text-xs);
  }

  .online-role {
    padding: 0 6px;
    border-radius: var(--radius-pill);
    background: rgba(120, 120, 120, 0.12);
    font-size: 11px;
    line-height: 17px;
  }

  .online-role-boss {
    background: rgba(230, 0, 18, 0.12);
    color: rgb(230, 0, 18);
  }

  .online-empty {
    padding: 22px 0;
    color: var(--maxGreyFont);
    font-size: var(--text-sm);
    text-align: center;
  }

  @media (prefers-reduced-motion: reduce) {
    .online-dot {
      animation: none;
    }
  }

  .footer-divider {
    display: flex;
    align-items: center;
    justify-content: center;
    width: 100%;
    max-width: 520px;
    margin: 20px 0 16px;
  }

  .footer-divider::before,
  .footer-divider::after {
    content: "";
    flex: 1;
    height: 1px;
  }

  .footer-divider::before {
    background: linear-gradient(to right, transparent, var(--borderColor));
  }

  .footer-divider::after {
    background: linear-gradient(to left, transparent, var(--borderColor));
  }

  .divider-dot {
    width: 5px;
    height: 5px;
    margin: 0 10px;
    border-radius: 1px;
    background: var(--themeBackground);
    transform: rotate(45deg);
    opacity: 0.8;
  }

  .footer-meta {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    justify-content: center;
    width: 100%;
    font-size: var(--text-xs);
    line-height: var(--leading-xs);
    text-align: center;
    color: var(--maxGreyFont);
  }

  .meta-sep {
    margin: 0 10px;
    opacity: 0.45;
  }

  /* RSS 与 Sitemap 之间的竖线分隔符：1px 浅蓝细线，替代原来的全角竖线 */
  .meta-sep--bar {
    flex-shrink: 0;
    align-self: center;
    width: 1px;
    height: 18px;
    margin: 0 16px;
    background: #b4d9ed;
    opacity: 1;
  }

  .meta-link {
    display: inline-flex;
    align-items: center;
    gap: 6px;
    font-size: var(--text-sm);
    font-weight: 500;
    line-height: var(--leading-sm);
    cursor: default;
  }

  .meta-icon {
    flex-shrink: 0;
    width: 15px;
    height: 15px;
  }

  /* RSS / Sitemap 为真实链接：主题蓝文字 + 前置图标（与全站主色同一令牌） */
  a.meta-link {
    color: var(--textBlue);
    text-decoration: none;
    cursor: pointer;
    transition: color 0.3s;
  }

  a.meta-link:hover {
    color: var(--themeBackgroundDeep);
  }

  html.dark .meta-sep--bar {
    background: rgba(255, 255, 255, 0.18);
  }

  .footer-powered {
    margin-top: 4px;
    font-size: var(--text-xs);
    line-height: var(--leading-xs);
    letter-spacing: 0.4px;
    color: var(--maxGreyFont);
    opacity: 0.75;
  }

  .icp {
    display: flex;
    flex-direction: row;
    align-items: center;
    justify-content: center;
    margin-top: 22px;
    font-size: var(--text-xs);
    line-height: var(--leading-xs);
  }

  .icp + .icp {
    margin-top: 8px;
  }

  .icp a {
    display: inline-flex;
    align-items: center;
    gap: 5px;
    white-space: nowrap;
    color: var(--maxGreyFont);
    font-size: var(--text-xs);
    line-height: var(--leading-xs);
    text-decoration: none;
    transition: all 0.3s;
  }

  img.beian-icon {
    width: 16px;
    height: 16px;
    display: block;
    flex: none;
  }

  svg.beian-icon {
    margin-right: 5px;
  }

  html.dark .beian-icon {
    filter: brightness(1.08);
  }

  .icp a:hover {
    color: var(--textBlue);
  }

  @media (max-width: 768px) {
    .pets-bar {
      display: none;
    }

    /* 窄屏贴图隐藏后，外边距会与页脚塌陷出页面背景空白带，改用内边距留出同样的 16px */
    .footer-body {
      margin: 0 auto;
      padding: 16px 14px;
    }

    .footer-desc {
      width: 100%;
    }

    .footer-extra {
      margin-top: 18px;
      padding: 0 14px;
    }

    .footer-badge {
      /* 窄屏同样按 64px 画布撑高，避免轨道环探出上下描边 */
      box-sizing: border-box;
      min-height: 68px;
      padding: 5px 12px 5px 94px;
      font-size: var(--text-xs);
      line-height: var(--leading-xs);
    }

    .footer-stats {
      font-size: var(--text-xs);
      line-height: var(--leading-xs);
      line-height: var(--leading-xs);
    }

    .stat-item {
      padding: 2px 8px;
    }

    .footer-divider {
      margin: 16px 0 12px;
    }

    /* 窄屏：版权独占一行，RSS / Sitemap 另起一行居中，避免被右下角悬浮按钮压住 */
    .footer-meta {
      gap: 2px 14px;
    }

    .footer-meta > span:first-child {
      flex-basis: 100%;
    }

    .meta-sep {
      display: none;
    }
  }
</style>

<!-- 在线列表弹窗传送到 body，窄屏宽度兜底放在非 scoped 样式中 -->
<style>
  .online-dialog.el-dialog {
    max-width: calc(100vw - 24px);
  }
</style>
