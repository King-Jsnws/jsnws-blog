<template>
  <div class="myFooter-wrap" v-show="showFooter" :class="{ 'is-dock-safe': dockSafe }">
    <div class="sf-stage">
      <!-- 吉祥物条：原版动物图（单张 /images/pets-line.webp，660×80），底部越线压到卡片上沿；
           <768px 按原版隐藏 -->
      <div class="pets-bar" aria-hidden="true">
        <img class="pets-img" src="/images/pets-line.webp" alt="动物" width="660" height="80">
      </div>

      <!-- 页脚卡片：18px 圆角 + 1px 描边 + 两道极淡径向渐变 -->
      <footer class="site-footer">
        <!-- intro：≤900 单列堆叠；≥901 三栏（左 签名/诗句/导航/社交 - 中 最近更新 - 右 统计/运行时长） -->
        <div class="sf-intro">
          <!-- ① 左栏：签名 + 诗句 + 5 个图标导航 + 社交图标 -->
          <div class="sf-identity">
            <router-link class="sf-sign" to="/" :aria-label="siteOwner">
              <span class="sf-sign-name">{{ siteOwner }}</span>
              <svg class="sf-sign-orn" viewBox="0 0 160 52" fill="none" aria-hidden="true">
                <g stroke="currentColor" stroke-width="1.3" stroke-linecap="round" opacity=".5">
                  <path d="M30 4.5 27.5 12"/>
                  <path d="M40 1.5 37.5 9"/>
                  <path d="M21 10.5 19 16"/>
                </g>
                <path d="M14 43c16 5 42 6 62 2 12-2.4 24-6 30-10" stroke="currentColor"
                      stroke-width="1.8" stroke-linecap="round" opacity=".7"/>
                <path d="M100 40c8-1.2 14-3.2 18-6" stroke="currentColor" stroke-width="1"
                      stroke-linecap="round" opacity=".32"/>
                <circle cx="120" cy="30" r="1.7" fill="currentColor" opacity=".6"/>
                <path d="M140 8q1 6 6 7-5 1-6 7-1-6-6-7 5-1 6-7Z" fill="currentColor" opacity=".45"/>
              </svg>
            </router-link>

            <!-- 诗句：站点配置里的「页脚」那句话，未配置时整行不渲染（不留空行） -->
            <p v-if="footerLine" class="sf-poem">{{ footerLine }}</p>

            <nav class="sf-nav" aria-label="页脚导航">
              <router-link class="sf-link" to="/" title="返回博客首页">
                <svg viewBox="0 0 24 24" aria-hidden="true">
                  <path d="M3 9.6 12 3l9 6.6V20a1 1 0 0 1-1 1h-5v-6H9v6H4a1 1 0 0 1-1-1z"
                        fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round"
                        stroke-linejoin="round"/>
                </svg>
                <span>博客</span>
              </router-link>
              <a class="sf-link" :href="rssUrl" target="_blank" rel="noopener" title="订阅本站 RSS">
                <svg viewBox="0 0 24 24" aria-hidden="true">
                  <circle cx="5" cy="19" r="2.6" fill="currentColor"/>
                  <path d="M3 10.4a10.6 10.6 0 0 1 10.6 10.6" fill="none" stroke="currentColor"
                        stroke-width="2.8" stroke-linecap="round"/>
                  <path d="M3 4.6a16.4 16.4 0 0 1 16.4 16.4" fill="none" stroke="currentColor"
                        stroke-width="2.8" stroke-linecap="round"/>
                </svg>
                <span>RSS</span>
              </a>
              <a class="sf-link" href="/atom.xml" target="_blank" rel="noopener" title="订阅本站 Atom">
                <svg viewBox="0 0 24 24" aria-hidden="true">
                  <circle cx="12" cy="12" r="2.2" fill="currentColor"/>
                  <ellipse cx="12" cy="12" rx="9.5" ry="4" fill="none" stroke="currentColor"
                           stroke-width="1.6" transform="rotate(45 12 12)"/>
                  <ellipse cx="12" cy="12" rx="9.5" ry="4" fill="none" stroke="currentColor"
                           stroke-width="1.6" transform="rotate(-45 12 12)"/>
                </svg>
                <span>Atom</span>
              </a>
              <a class="sf-link" :href="sitemapUrl" target="_blank" rel="noopener" title="查看本站 Sitemap">
                <svg viewBox="0 0 24 24" aria-hidden="true">
                  <rect x="9" y="2" width="6" height="5.6" rx="1" fill="currentColor"/>
                  <rect x="11.25" y="7.6" width="1.5" height="3.9" fill="currentColor"/>
                  <rect x="3.2" y="11.3" width="17.6" height="1.5" fill="currentColor"/>
                  <rect x="3.25" y="11.3" width="1.5" height="3.2" fill="currentColor"/>
                  <rect x="19.25" y="11.3" width="1.5" height="3.2" fill="currentColor"/>
                  <rect x="1.2" y="14.4" width="6.5" height="5.6" rx="1" fill="currentColor"/>
                  <rect x="16.3" y="14.4" width="6.5" height="5.6" rx="1" fill="currentColor"/>
                </svg>
                <span>站点地图</span>
              </a>
              <router-link class="sf-link" to="/about" title="关于本站">
                <svg viewBox="0 0 24 24" aria-hidden="true">
                  <circle cx="12" cy="12" r="9" fill="none" stroke="currentColor" stroke-width="1.8"/>
                  <path d="M12 11v5.4M12 7.8v.2" fill="none" stroke="currentColor" stroke-width="1.8"
                        stroke-linecap="round"/>
                </svg>
                <span>关于</span>
              </router-link>
            </nav>

            <!-- 社交图标：取站点配置里已填写的 GitHub / Bilibili / 邮箱，逐个渲染 -->
            <div v-if="socialLinks.length" class="sf-social">
              <a v-for="item in socialLinks"
                 :key="item.key"
                 class="sf-social-link"
                 :href="item.href"
                 :title="item.label"
                 :aria-label="item.label"
                 target="_blank"
                 rel="noopener noreferrer"
                 v-html="item.icon"></a>
            </div>
          </div>

          <!-- ② 中栏：最近更新 4 条（文章列表接口，点击进详情） -->
          <div class="sf-recent">
            <h3 class="sf-col-title">最近更新</h3>
            <ul v-if="recentArticles.length" class="sf-recent-list">
              <li v-for="item in recentArticles" :key="item.id || item.slug" class="sf-recent-li">
                <router-link class="sf-recent-item"
                             :to="'/article/' + encodeURIComponent(item.slug || item.id)"
                             :title="item.articleTitle">
                  <span class="sf-recent-title">{{ item.articleTitle }}</span>
                  <time v-if="articleDate(item)" class="sf-recent-date">{{ articleDate(item) }}</time>
                </router-link>
              </li>
            </ul>
            <p v-else class="sf-recent-empty">暂无更新</p>
          </div>

          <!-- ③ 右栏：四格统计 + 运行时长 -->
          <div class="sf-activity">
            <!-- 访问统计：在线 / 今日访客 / 今日访问 / 累计访问（数据仍为 ip_history_count） -->
            <dl class="sf-traffic">
              <div class="sf-traffic-cell">
                <dt class="sf-cell-label stat-online" title="点击查看在线列表" @click="openOnline">
                  <span class="online-dot"></span>在线
                </dt>
                <dd class="sf-cell-value">{{ onlineCount }}<i class="sf-cell-unit">人</i></dd>
              </div>
              <div class="sf-traffic-cell">
                <dt class="sf-cell-label">今日访客</dt>
                <dd class="sf-cell-value">{{ displayStat(historyInfo.ip_count_today) }}</dd>
              </div>
              <div class="sf-traffic-cell">
                <dt class="sf-cell-label">今日访问</dt>
                <dd class="sf-cell-value">{{ displayStat(historyInfo.page_view_today) }}</dd>
              </div>
              <div class="sf-traffic-cell">
                <dt class="sf-cell-label">累计访问</dt>
                <dd class="sf-cell-value">{{ displayStat(historyInfo.ip_history_count) }}</dd>
              </div>
            </dl>

            <!-- 运行时长 + 行星：起点取站点信息里的 createTime，按秒实时更新 -->
            <div v-if="hasSiteStart" class="sf-runtime">
              <span class="sf-planet">
                <FooterOrbit></FooterOrbit>
              </span>
              <time>本站已运行
                <strong>{{ uptime.days }}</strong> 天
                <strong>{{ uptime.hours }}</strong> 小时
                <strong>{{ uptime.minutes }}</strong> 分
                <strong>{{ uptime.seconds }}</strong> 秒
              </time>
            </div>
          </div>
        </div>

        <!-- ④ 星光分隔线：两段渐变细线 + 中心星光 SVG -->
        <div class="sf-divider" aria-hidden="true">
          <svg width="24" height="16" viewBox="0 0 24 16" fill="currentColor">
            <path d="M12 0Q13 7 20 8Q13 9 12 16Q11 9 4 8Q11 7 12 0Z"/>
            <circle cx="1" cy="8" r="1"/>
            <circle cx="23" cy="8" r="1"/>
          </svg>
        </div>

        <!-- ⑤ 技术栈徽章 + 署名 -->
        <div class="sf-stack">
          <span class="sf-badge" style="--brand:#42b883">
            <svg viewBox="0 0 24 24" aria-hidden="true"><path d="M2 4h4l6 10 6-10h4L12 22z" fill="currentColor"/></svg>
            <span>Vue 3</span>
          </span>
          <span class="sf-badge" style="--brand:#409eff">
            <svg viewBox="0 0 24 24" aria-hidden="true">
              <circle cx="12" cy="12" r="9" fill="none" stroke="currentColor" stroke-width="2"/>
              <circle cx="12" cy="12" r="2.6" fill="currentColor"/>
            </svg>
            <span>Element Plus</span>
          </span>
          <span class="sf-badge" style="--brand:#6db33f">
            <svg viewBox="0 0 24 24" aria-hidden="true">
              <path d="M20 7a9 9 0 1 0 1 8" fill="none" stroke="currentColor" stroke-width="2.2"
                    stroke-linecap="round"/>
            </svg>
            <span>Spring Boot</span>
          </span>
          <span class="sf-badge" style="--brand:#00758f">
            <svg viewBox="0 0 24 24" aria-hidden="true">
              <ellipse cx="12" cy="6" rx="8" ry="3" fill="none" stroke="currentColor" stroke-width="1.8"/>
              <path d="M4 6v12c0 1.7 3.6 3 8 3s8-1.3 8-3V6" fill="none" stroke="currentColor"
                    stroke-width="1.8"/>
            </svg>
            <span>MySQL</span>
          </span>
          <span class="sf-powered">Powered by Vue 3 &amp; Spring Boot</span>
        </div>

        <!-- ⑥ 版权 + 备案 -->
        <div class="sf-legal">
          <span class="sf-copy">© {{ currentYear }} {{ siteOwner }} · All Rights Reserved.</span>
          <div v-if="hasRecord" class="sf-records">
            <a v-if="$store.state.sysConfig.beian"
               :href="$store.state.sysConfig.beianUrl || 'http://beian.miit.gov.cn/'"
               target="_blank" rel="noopener">
              <img class="beian-icon" src="/images/beian-icp.png" width="16" height="16" alt="">
              <span>{{ $store.state.sysConfig.beian }}</span>
            </a>
            <a v-if="$store.state.sysConfig.policeBeian"
               :href="$store.state.sysConfig.policeBeianUrl || 'https://beian.mps.gov.cn/'"
               target="_blank" rel="noopener">
              <svg class="beian-icon beian-icon--police" viewBox="0 0 24 24" aria-hidden="true">
                <path d="M12 2l8 3v6c0 5-3.4 8.6-8 11-4.6-2.4-8-6-8-11V5z" fill="#1f5fa8"/>
                <path d="M12 7l1.3 2.7 3 .4-2.2 2.1.5 3-2.6-1.4-2.6 1.4.5-3-2.2-2.1 3-.4z" fill="#fff"/>
              </svg>
              <span>{{ $store.state.sysConfig.policeBeian }}</span>
            </a>
          </div>
        </div>
      </footer>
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

  // 社交图标：内联 SVG（16px 视窗，跟随 currentColor）
  const ICON_GITHUB = '<svg viewBox="0 0 24 24" fill="currentColor" aria-hidden="true"><path d="M12 .5C5.7.5.5 5.7.5 12c0 5.1 3.3 9.4 7.9 10.9.6.1.8-.3.8-.6v-2c-3.2.7-3.9-1.6-3.9-1.6-.5-1.3-1.3-1.7-1.3-1.7-1-.7.1-.7.1-.7 1.2.1 1.8 1.2 1.8 1.2 1 1.8 2.7 1.3 3.4 1 .1-.8.4-1.3.7-1.6-2.6-.3-5.3-1.3-5.3-5.8 0-1.3.5-2.3 1.2-3.1-.1-.3-.5-1.5.1-3.1 0 0 1-.3 3.3 1.2a11 11 0 0 1 6 0C17.3 4.7 18.3 5 18.3 5c.6 1.6.2 2.8.1 3.1.8.8 1.2 1.8 1.2 3.1 0 4.5-2.7 5.5-5.3 5.8.4.4.8 1.1.8 2.2v3.3c0 .3.2.7.8.6 4.6-1.5 7.9-5.8 7.9-10.9C23.5 5.7 18.3.5 12 .5z"/></svg>'
  const ICON_BILIBILI = '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><rect x="3" y="7" width="18" height="13" rx="3.4"/><path d="M7.5 3.5 10 7M16.5 3.5 14 7"/><path d="M8.6 12v2.2M15.4 12v2.2"/></svg>'
  const ICON_MAIL = '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><rect x="2.6" y="5" width="18.8" height="14" rx="2.6"/><path d="m3.4 7.2 8.6 6 8.6-6"/></svg>'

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
        onlineTimer: null,
        // 最近更新：文章列表接口取最新 4 条（只取轻量字段，不带正文）
        recentArticles: []
      }
    },
    computed: {
      // 诗句：站点配置里的「页脚」那句话；未配置时返回空串，模板整行不渲染（不留空行）
      footerLine() {
        const webInfo = this.$store.state.webInfo || {}
        return this.$common.isEmpty(webInfo.footer) ? '' : String(webInfo.footer).trim()
      },
      // 社交图标：只渲染站点配置里已填写、且是合法地址的项
      socialLinks() {
        const info = this.$store.state.webInfo || {}
        const list = []
        const github = this.absoluteUrl(info.github)
        if (github) {
          list.push({ key: 'github', label: 'GitHub', href: github, icon: ICON_GITHUB })
        }
        const bilibili = this.absoluteUrl(info.bilibili)
        if (bilibili) {
          list.push({ key: 'bilibili', label: '哔哩哔哩', href: bilibili, icon: ICON_BILIBILI })
        }
        if (!this.$common.isEmpty(info.email)) {
          list.push({ key: 'email', label: '邮箱', href: 'mailto:' + String(info.email).trim(), icon: ICON_MAIL })
        }
        return list
      },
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
      // 窄屏底部 Dock 是固定浮层，会给页脚补 76px 下留白；/music 自己已有 150px，避免叠加
      dockSafe() {
        const path = this.$route ? this.$route.path : ''
        return path !== '/music'
      },
      // 角色条已移除（全宽页脚不再压图），站点信息只用于版权主体
      // 是否配置了任一备案号：都没有时不渲染备案行
      hasRecord() {
        const cfg = this.$store.state.sysConfig || {}
        return !this.$common.isEmpty(cfg.beian) || !this.$common.isEmpty(cfg.policeBeian)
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
        this.getRecentArticles()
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
        sharedGet(this.$http, '/webInfo/getVisitSummary').then((res) => {
          if (!this.$common.isEmpty(res.data)) {
            this.historyInfo = res.data
          }
        }).catch(() => {
        })
      },
      displayStat(value) {
        return this.$common.isEmpty(value) ? '—' : Number(value).toLocaleString('en-US')
      },
      // 只接受 http(s) 绝对地址，避免把用户名当链接渲染出来
      absoluteUrl(value) {
        if (this.$common.isEmpty(value)) {
          return ''
        }
        const url = String(value).trim()
        return /^https?:\/\//i.test(url) ? url : ''
      },
      // 最近更新的日期：接口返回 "2026-12-20 10:00:00"，只取日期部分
      articleDate(item) {
        const raw = item && (item.createTime || item.updateTime)
        if (this.$common.isEmpty(raw)) {
          return ''
        }
        return String(raw).slice(0, 10)
      },
      // 最近更新：与文章页同一个公开列表接口（brief 版不返回正文），只要前 4 条
      getRecentArticles() {
        this.$http.post('/article/listArticleBrief', {
          current: 1,
          size: 4,
          total: 0,
          searchKey: '',
          sortId: null,
          labelId: null
        }).then((res) => {
          const data = res && res.data
          const records = data && Array.isArray(data.records) ? data.records : []
          this.recentArticles = records.slice(0, 4)
        }).catch(() => {
        })
      },
      // 在线心跳：只更新人数，失败静默（不打扰访客）
      heartbeat() {
        this.$http.get('/online/heartbeat')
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
        this.$http.get('/online/list')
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

  /* ===== 舞台：容器查询的容器，宽度与导航 / 主面板同一套页面外壳公式 ===== */
  .sf-stage {
    container-type: inline-size;
    box-sizing: border-box;
    /* 与 .mv-card 同源：min(92vw,1792px) 居中 + 页面内边距，1440 → 73.6 / 1024 → 16 / 1920 → 92.8 */
    width: 100%;
    max-width: var(--ui-page-width);
    margin: 0 auto;
    padding: 0 var(--ui-page-gutter);
    --sf-ink: var(--fontColor);
    --sf-muted: var(--maxGreyFont);
    --sf-accent: var(--textBlue);
    --sf-rule: var(--footerRule, color-mix(in oklab, var(--fontColor) 13%, transparent));
    --sf-star: #8dc1f8;
    --sf-gutter: clamp(14.4px, 3.6cqi, 36px);
    color: var(--sf-ink);
    text-align: center;
  }

  /* ===== 卡片本体：18px 圆角 + 1px 描边 + 两道 9%/7% 径向渐变 ===== */
  .site-footer {
    position: relative;
    z-index: 2;
    box-sizing: border-box;
    display: flex;
    flex-direction: column;
    /* 高度按内容自然排；块间留白沿用参考站的固定值 */
    justify-content: flex-start;
    padding: 22.4px var(--sf-gutter) 16px;
    border: 1px solid var(--footerBorder, var(--cardBorder, rgba(13, 17, 21, .10)));
    border-radius: 18px;
    background-color: var(--footerCard, var(--cardBg));
    background-image:
      radial-gradient(ellipse at 3% 0%, rgba(83, 163, 242, .09), transparent 52%),
      radial-gradient(ellipse at 100% 0%, rgba(167, 146, 251, .07), transparent 47%);
    transition: border-color .22s, background-color .15s;
  }

  /* ===== 吉祥物条：原版动物图（单张 660×80），底部越线压到卡片上沿 ===== */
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
    pointer-events: none;
  }

  /* 整组下移 25px：动物爪尖越线 8~13.5px，阴影落进卡片 */
  .pets-img {
    position: relative;
    top: 25px;
    z-index: 2;
    flex: none;
    display: block;
    width: 660px;
    height: auto;
    max-width: 100%;
  }

  @media (max-width: 768px) {
    .pets-bar {
      display: none;
    }
  }

  /* ===== intro：≤900 单列堆叠；≥901 三栏，内容铺满卡片 100% 宽度 ===== */
  .sf-intro {
    display: grid;
    grid-template-columns: minmax(0, 1fr);
    justify-items: stretch;
    align-content: start;
    gap: 14px;
    width: 100%;
  }

  .sf-identity,
  .sf-activity,
  .sf-recent {
    display: grid;
    justify-items: center;
    align-content: start;
    gap: 4.8px;
    width: 100%;
    min-width: 0;
  }

  /* 左 1.05 : 中 1.25 : 右 .95 —— 1440/1024 三栏，1920 同比例变宽 */
  @container (min-width: 901px) {
    .sf-intro {
      grid-template-columns: minmax(0, 1.05fr) minmax(0, 1.25fr) minmax(0, .95fr);
      align-items: start;
      gap: clamp(20px, 3.2cqi, 46px);
      text-align: left;
    }

    .sf-identity,
    .sf-activity,
    .sf-recent {
      justify-items: start;
    }

    .sf-nav,
    .sf-runtime {
      justify-content: flex-start;
    }

    .sf-traffic {
      width: 100%;
    }

    .sf-recent,
    .sf-activity {
      padding-left: clamp(18px, 2.6cqi, 40px);
      border-left: 1px solid var(--sf-rule);
    }
  }

  /* ===== 诗句：签名正下方一行，14px / 行高 22.4 ===== */
  .sf-poem {
    margin: 0;
    max-width: 100%;
    font-size: 14px;
    line-height: 22.4px;
    color: var(--sf-muted);
    text-wrap: pretty;
  }

  /* ===== 社交图标 ===== */
  .sf-social {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: 8px;
    margin-top: 2px;
  }

  .sf-social-link {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    width: 28px;
    height: 28px;
    border: 1px solid var(--sf-rule);
    border-radius: 9px;
    color: var(--sf-muted);
    text-decoration: none;
    transition: color .15s cubic-bezier(.4, 0, .2, 1), border-color .15s cubic-bezier(.4, 0, .2, 1);
  }

  .sf-social-link:hover,
  .sf-social-link:focus-visible {
    color: var(--sf-accent);
    border-color: var(--sf-accent);
  }

  .sf-social-link :deep(svg) {
    width: 15px;
    height: 15px;
  }

  /* ===== 最近更新 ===== */
  .sf-col-title {
    margin: 0;
    font-size: 12px;
    font-weight: 600;
    letter-spacing: .04em;
    line-height: 18px;
    color: var(--sf-muted);
  }

  .sf-recent-list {
    display: grid;
    gap: 1px;
    width: 100%;
    margin: 0;
    padding: 0;
    list-style: none;
    /* 列表按行对齐（标题左 / 日期右），不跟随卡片的居中对齐 */
    text-align: left;
  }

  .sf-recent-li {
    min-width: 0;
  }

  .sf-recent-item {
    display: flex;
    align-items: baseline;
    justify-content: space-between;
    gap: 12px;
    width: 100%;
    min-height: 27px;
    padding: 3px 0;
    font-size: max(.8rem, 12.5px);
    line-height: 20px;
    color: inherit;
    text-decoration: none;
  }

  .sf-recent-title {
    flex: 1 1 auto;
    min-width: 0;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
    transition: color .15s cubic-bezier(.4, 0, .2, 1);
  }

  .sf-recent-item:hover .sf-recent-title,
  .sf-recent-item:focus-visible .sf-recent-title {
    color: var(--sf-accent);
  }

  .sf-recent-date {
    flex: none;
    font-size: 11.5px;
    color: var(--sf-muted);
    font-variant-numeric: tabular-nums;
  }

  .sf-recent-empty {
    margin: 0;
    font-size: 12.5px;
    line-height: 20px;
    color: var(--sf-muted);
  }

  /* ===== 签名：30.4 渐变字 + 手写 SVG 装饰 ===== */
  .sf-sign {
    position: relative;
    display: inline-flex;
    align-items: center;
    justify-content: center;
    /* 参考站签名容器 159.89×52.28，这里用最小高度对齐节奏（不改字号） */
    min-height: 52px;
    padding: 0 4px 6px;
    text-decoration: none;
    transform: rotate(-4deg) skew(-8deg);
  }

  .sf-sign-name {
    display: inline-block;
    font-size: clamp(20.3px, 4vw, 30.4px);
    font-weight: 400;
    line-height: 1;
    background: linear-gradient(160deg, #3d6c9c 20%, #5669b4 90%);
    -webkit-background-clip: text;
    background-clip: text;
    color: transparent;
  }

  .sf-sign-orn {
    position: absolute;
    left: 50%;
    bottom: -6px;
    width: 150px;
    height: 49px;
    color: var(--sf-accent);
    opacity: .5;
    transform: translateX(-50%);
    pointer-events: none;
  }

  /* ===== 导航：5 个图标链接 ===== */
  .sf-nav {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    justify-content: center;
    gap: 3.2px clamp(12px, 1.8cqi, 20px);
    font-size: max(.8rem, 12px);
    font-weight: 550;
    line-height: 19.2px;
  }

  .sf-link {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    gap: 5.76px;
    min-height: 32px;
    color: inherit;
    text-decoration: none;
    white-space: nowrap;
    transition: color .15s cubic-bezier(.4, 0, .2, 1);
  }

  .sf-link:hover {
    color: var(--sf-accent);
  }

  .sf-link:focus-visible {
    outline: 2px solid var(--textBlue);
    outline-offset: 3px;
    border-radius: 6px;
  }

  .sf-link svg {
    flex: none;
    width: 1.3em;
    height: 1.3em;
  }

  /* ===== 运行时长 + 行星 ===== */
  .sf-runtime {
    display: flex;
    align-items: center;
    justify-content: center;
    gap: 2px;
    font-size: 14px;
    font-weight: 550;
    line-height: 21px;
    white-space: nowrap;
  }

  .sf-runtime time {
    white-space: nowrap;
  }

  .sf-runtime strong {
    display: inline-block;
    min-width: 2ch;
    font-size: 1.15em;
    font-weight: 750;
    color: var(--sf-accent);
    font-variant-numeric: tabular-nums;
    text-align: center;
  }

  /* 行星：FooterOrbit 自身是 64×64 绝对定位（旧徽章写法），这里改成静态盒子参与布局 */
  .sf-planet {
    position: relative;
    display: block;
    flex: none;
    width: clamp(51.2px, 7cqi, 66.4px);
    aspect-ratio: 1;
    margin-right: 4px;
  }

  .sf-planet :deep(.footer-orbit) {
    position: static;
    top: auto;
    left: auto;
    width: 100%;
    height: 100%;
    transform: none;
  }

  /* ===== 四格统计 ===== */
  .sf-traffic {
    display: grid;
    grid-template-columns: repeat(4, minmax(0, 1fr));
    width: min(100%, 416px);
    margin: 0;
    font-size: max(.75rem, 12px);
    line-height: 18px;
    color: var(--sf-muted);
  }

  .sf-traffic-cell {
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    min-width: 0;
  }

  .sf-traffic-cell + .sf-traffic-cell {
    border-left: 1px solid var(--sf-rule);
  }

  .sf-cell-label {
    font-weight: 400;
    white-space: nowrap;
  }

  .sf-cell-value {
    margin: 2px 0 0;
    color: var(--sf-ink);
    font-size: max(.9rem, 13px);
    font-weight: 700;
    line-height: 1.4;
    font-variant-numeric: tabular-nums;
  }

  .sf-cell-unit {
    margin-left: 1px;
    font-size: .82em;
    font-style: normal;
    font-weight: 500;
    color: var(--sf-muted);
  }

  /* ===== 星光分隔线 ===== */
  .sf-divider {
    display: flex;
    align-items: center;
    justify-content: center;
    gap: .6rem;
    margin: 16px 0 12px;
    color: var(--sf-star);
  }

  .sf-divider::before,
  .sf-divider::after {
    content: "";
    flex: 1;
    height: 1px;
    background: linear-gradient(90deg, var(--sf-rule), rgba(83, 163, 242, .35));
  }

  .sf-divider::after {
    transform: scaleX(-1);
  }

  /* ===== 技术栈徽章 + 署名 ===== */
  .sf-stack {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    justify-content: center;
    gap: .13rem clamp(14.4px, 2.8cqi, 30.4px);
    /* 参考站整行 32 高 */
    min-height: 32px;
    font-size: max(.8rem, 12px);
    font-weight: 550;
    line-height: 19.2px;
    color: var(--sf-muted);
  }

  .sf-badge {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    gap: 5.76px;
    white-space: nowrap;
    color: var(--brand, inherit);
  }

  .sf-badge span {
    color: var(--sf-muted);
  }

  .sf-badge svg {
    flex: none;
    width: 1.22em;
    height: 1.22em;
  }

  .sf-powered {
    padding-left: 1.35rem;
    border-left: 1px solid var(--sf-rule);
    color: var(--sf-accent);
  }

  /* ===== 版权 + 备案 ===== */
  .sf-legal {
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    gap: 3.2px;
    margin-top: 5.6px;
    font-size: max(.74rem, 12px);
    line-height: 18px;
    color: var(--sf-muted);
  }

  .sf-copy {
    text-wrap: balance;
  }

  .sf-records {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    justify-content: center;
    gap: 0 16px;
    font-size: max(.72rem, 11px);
    line-height: 18px;
  }

  .sf-records a {
    display: inline-flex;
    align-items: center;
    gap: 5px;
    min-height: 26px;
    color: inherit;
    text-decoration: none;
    white-space: nowrap;
    transition: color .3s;
  }

  .sf-records a:hover {
    color: var(--sf-accent);
  }

  .sf-records img,
  .sf-records svg {
    flex: none;
    width: 13.8px;
    height: 13.8px;
  }

  /* ===== ≤610 / ≤410 两档 ===== */
  @container (max-width: 610px) {
    .site-footer {
      padding-block: 16.8px 11.9px;
    }

    .sf-sign-name {
      font-size: 20.3px;
    }

    .sf-sign {
      /* 390 参考站签名容器高 34.87 */
      min-height: 34.87px;
    }

    .sf-sign-orn {
      width: 104px;
      height: 34px;
    }

    .sf-nav {
      column-gap: 11px;
    }

    .sf-link {
      min-height: 34px;
    }

    .sf-runtime {
      gap: 0;
      font-size: clamp(11px, 3.35cqi, 14px);
    }

    .sf-divider {
      margin-block: 12px 8px;
    }

    /* 技术栈：3 列网格两行 */
    .sf-stack {
      display: grid;
      grid-template-columns: auto auto auto;
      justify-content: space-evenly;
      width: min(100%, 336px);
      margin-inline: auto;
      column-gap: 5.6px;
      font-size: 12px;
    }

    .sf-powered {
      grid-column: 1 / -1;
      justify-self: center;
      border: 0;
      padding: 0;
    }

    .sf-legal {
      font-size: 11px;
    }
  }

  @container (max-width: 410px) {
    .sf-nav {
      column-gap: 7.52px;
      row-gap: 2px;
      font-size: 11px;
    }

    /* 导航改图标在上、文字在下 */
    .sf-link {
      flex-direction: column;
      gap: 1.9px;
      min-width: 42px;
      min-height: 36.2px;
    }

    .sf-link svg {
      width: 18px;
      height: 18px;
    }

    .sf-planet {
      width: 39.2px;
    }

    .sf-cell-value {
      font-size: 13px;
    }

    .sf-stack,
    .sf-records {
      font-size: 11px;
    }

    /* 窄屏三列徽章收窄，避开右侧固定的回到顶部按钮 */
    .sf-stack {
      width: min(100%, 288px);
    }

    .sf-badge svg {
      width: 14px;
      height: 14px;
    }

    .sf-records {
      gap: 0 10px;
    }

    .sf-records img,
    .sf-records svg {
      width: 12.64px;
      height: 12.64px;
    }
  }

  /* 窄屏（<1024）底部 Dock 为固定浮层（52px + 8px 底距 ≈ 60），给页脚补 76px 下留白，
     版权/备案可滚到 Dock 之上；桌面无 Dock，不加留白。/music 自带 150px，由 dockSafe 排除 */
  @media (max-width: 1023px) {
    .myFooter-wrap.is-dock-safe {
      padding-bottom: 76px;
    }
  }

  /* 在线人数：绿点 + 可点击，点击打开在线列表 */
  .stat-online {
    position: relative;
    display: inline-flex;
    align-items: center;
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
</style>

<!-- 在线列表弹窗传送到 body，窄屏宽度兜底放在非 scoped 样式中 -->
<style>
  .online-dialog.el-dialog {
    max-width: calc(100vw - 24px);
  }

  /* 暗色主题：签名换成冷白渐变（深蓝压在深色卡片上几乎不可见）；
     放在全局块里才能压过 scoped 的 .sf-sign-name[data-v-*] */
  html.dark .sf-sign-name {
    background: linear-gradient(160deg, #97c8fc 20%, #b8b2ff 90%);
    -webkit-background-clip: text;
    background-clip: text;
  }
</style>
