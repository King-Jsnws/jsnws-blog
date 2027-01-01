<template>
  <div class="myFooter-wrap" v-show="showFooter" :class="{ 'is-dock-safe': dockSafe }">
    <div class="sf-stage">
      <!-- 吉祥物条：原版动物图（单张 /images/pets-line.webp，660×80），与卡片顶边留 12px 间距，
           不再负 margin 压住卡片边框；<768px 按原版隐藏 -->
      <div class="pets-bar" aria-hidden="true">
        <img class="pets-img" src="/images/pets-line.webp" alt="动物" width="660" height="80">
      </div>

      <!-- 页脚主卡片：18px 圆角 + 1px 描边 + 两道极淡径向渐变；内部两栏（左 42% 品牌 / 右 58% 统计） -->
      <footer class="site-footer">
        <div class="sf-intro">
          <!-- 左栏：签名 + 诗句 + 导航/社交图标 -->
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

            <!-- 联系方式图标行：与站点侧边个人卡（SiteInfoCard）同一套图标、同一顺序与尺寸：
                 QQ → GitHub → Gitee(G) → 邮箱 → Bilibili；链接目标也与个人卡完全一致。
                 TODO：需求里提到的「日历」在个人卡和 webInfo 里都没有对应字段/图标，先不臆造链接。 -->
            <div class="sf-links">
              <div class="sf-contact">
                <a v-if="webInfo.qq" :href="webInfo.qq" target="_blank" rel="noopener" title="QQ" aria-label="QQ">
                  <i class="fa fa-qq"></i>
                </a>
                <a v-if="webInfo.github" :href="webInfo.github" target="_blank" rel="noopener"
                   title="GitHub" aria-label="GitHub">
                  <svg viewBox="0 0 16 16" width="17" height="17" fill="currentColor" aria-hidden="true">
                    <path d="M8 0C3.58 0 0 3.58 0 8c0 3.54 2.29 6.53 5.47 7.59.4.07.55-.17.55-.38 0-.19-.01-.82-.01-1.49-2.01.37-2.53-.49-2.69-.94-.09-.23-.48-.94-.82-1.13-.28-.15-.68-.52-.01-.53.63-.01 1.08.58 1.23.82.72 1.21 1.87.87 2.33.66.07-.52.28-.87.51-1.07-1.78-.2-3.64-.89-3.64-3.95 0-.87.31-1.59.82-2.15-.08-.2-.36-1.02.08-2.12 0 0 .67-.21 2.2.82.64-.18 1.32-.27 2-.27.68 0 1.36.09 2 .27 1.53-1.04 2.2-.82 2.2-.82.44 1.1.16 1.92.08 2.12.51.56.82 1.27.82 2.15 0 3.07-1.87 3.75-3.65 3.95.29.25.54.73.54 1.48 0 1.07-.01 1.93-.01 2.2 0 .21.15.46.55.38A8.013 8.013 0 0 0 16 8c0-4.42-3.58-8-8-8z"/>
                  </svg>
                </a>
                <a v-if="webInfo.gitee" :href="webInfo.gitee" target="_blank" rel="noopener"
                   title="Gitee" aria-label="Gitee">
                  <svg viewBox="0 0 16 16" width="17" height="17" fill="currentColor" aria-hidden="true">
                    <path fill-rule="evenodd"
                          d="M0 8a8 8 0 1 0 16 0a8 8 0 1 0-16 0ZM3.82 2.82H12.18A1 1 0 0 1 13.18 3.82V4.21A0.5 0.5 0 0 1 12.68 4.71H5.21A0.5 0.5 0 0 0 4.71 5.21V10.79A0.5 0.5 0 0 0 5.21 11.29H10.79A0.5 0.5 0 0 0 11.29 10.79V9.91A0.5 0.5 0 0 0 10.79 9.41H8.03A0.5 0.5 0 0 1 7.53 8.91V8.03A0.5 0.5 0 0 1 8.03 7.53H12.68A0.5 0.5 0 0 1 13.18 8.03V12.18A1 1 0 0 1 12.18 13.18H3.82A1 1 0 0 1 2.82 12.18V3.82A1 1 0 0 1 3.82 2.82Z"/>
                  </svg>
                </a>
                <a v-if="webInfo.email" :href="'mailto:' + webInfo.email" title="邮箱" aria-label="邮箱">
                  <i class="fa fa-envelope-o"></i>
                </a>
                <a v-if="webInfo.bilibili" :href="webInfo.bilibili" target="_blank" rel="noopener"
                   title="Bilibili" aria-label="Bilibili">
                  <svg viewBox="3 3 18 17" width="17" height="17" fill="currentColor" aria-hidden="true">
                    <path d="M7.2 3.2 9 5h6l1.8-1.8 1.4 1.4L17 6h1.5A2.5 2.5 0 0 1 21 8.5v9A2.5 2.5 0 0 1 18.5 20h-13A2.5 2.5 0 0 1 3 17.5v-9A2.5 2.5 0 0 1 5.5 6H7L5.8 4.6l1.4-1.4zM5.5 8a.5.5 0 0 0-.5.5v9c0 .28.22.5.5.5h13a.5.5 0 0 0 .5-.5v-9a.5.5 0 0 0-.5-.5h-13z"/>
                    <circle cx="9" cy="12" r="1.2"/>
                    <circle cx="15" cy="12" r="1.2"/>
                  </svg>
                </a>
              </div>

              <!-- 第二排：原有站内导航，样式与跳转保持不变 -->
              <nav class="sf-nav" aria-label="页脚导航">
                <router-link class="sf-link" to="/" title="返回博客首页">
                  <svg viewBox="0 0 24 24" aria-hidden="true"><path d="M3 9.6 12 3l9 6.6V20a1 1 0 0 1-1 1h-5v-6H9v6H4a1 1 0 0 1-1-1z" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linejoin="round"/></svg>
                  <span>博客</span>
                </router-link>
                <a class="sf-link" :href="rssUrl" target="_blank" rel="noopener" title="订阅本站 RSS">
                  <svg viewBox="0 0 24 24" aria-hidden="true"><circle cx="5" cy="19" r="2.6" fill="currentColor"/><path d="M3 10.4a10.6 10.6 0 0 1 10.6 10.6M3 4.6a16.4 16.4 0 0 1 16.4 16.4" fill="none" stroke="currentColor" stroke-width="2.6" stroke-linecap="round"/></svg>
                  <span>RSS</span>
                </a>
                <a class="sf-link" href="/atom.xml" target="_blank" rel="noopener" title="订阅本站 Atom">
                  <svg viewBox="0 0 24 24" aria-hidden="true"><circle cx="12" cy="12" r="2.2" fill="currentColor"/><ellipse cx="12" cy="12" rx="9.5" ry="4" fill="none" stroke="currentColor" stroke-width="1.6" transform="rotate(45 12 12)"/><ellipse cx="12" cy="12" rx="9.5" ry="4" fill="none" stroke="currentColor" stroke-width="1.6" transform="rotate(-45 12 12)"/></svg>
                  <span>Atom</span>
                </a>
                <a class="sf-link" :href="sitemapUrl" target="_blank" rel="noopener" title="查看本站 Sitemap">
                  <svg viewBox="0 0 24 24" aria-hidden="true"><rect x="9" y="2" width="6" height="5.6" rx="1" fill="currentColor"/><rect x="11.25" y="7.6" width="1.5" height="3.9" fill="currentColor"/><rect x="3.2" y="11.3" width="17.6" height="1.5" fill="currentColor"/><rect x="1.2" y="14.4" width="6.5" height="5.6" rx="1" fill="currentColor"/><rect x="16.3" y="14.4" width="6.5" height="5.6" rx="1" fill="currentColor"/></svg>
                  <span>站点地图</span>
                </a>
                <router-link class="sf-link" to="/about" title="关于本站">
                  <svg viewBox="0 0 24 24" aria-hidden="true"><circle cx="12" cy="12" r="9" fill="none" stroke="currentColor" stroke-width="1.8"/><path d="M12 11v5.4M12 7.8v.2" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round"/></svg>
                  <span>关于</span>
                </router-link>
              </nav>
            </div>
          </div>

          <!-- 右栏：运行时长 + 五格统计（在线并入统计行） -->
          <div class="sf-activity">
            <div class="sf-stat-group">
            <div class="sf-runtime-row">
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

            <!-- 五格统计：按内容紧凑排、格间 1px 竖线；在线点击仍打开在线列表 -->
            <dl class="sf-traffic">
              <div class="sf-traffic-cell sf-traffic-cell--online">
                <button type="button"
                        class="stat-online sf-online"
                        title="点击查看在线列表"
                        @click="openOnline">
                  <span class="sf-cell-label"><span class="online-dot"></span>在线</span>
                  <strong class="sf-cell-value">{{ onlineCount }}人</strong>
                </button>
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
                <dt class="sf-cell-label">累计访客</dt>
                <dd class="sf-cell-value">{{ displayStat(historyInfo.ip_history_count) }}</dd>
              </div>
              <div class="sf-traffic-cell">
                <dt class="sf-cell-label">累计访问</dt>
                <dd class="sf-cell-value">{{ displayStat(historyInfo.page_view_total != null ? historyInfo.page_view_total : historyInfo.page_view_history) }}</dd>
              </div>
            </dl>
            </div>
          </div>
        </div>
      <!-- 卡内分隔线（参考站 820×16 的那条） -->
      <div class="sf-rule"></div>

        <!-- 卡片下方：技术栈徽章 + 署名 -->
        <div class="sf-stack">
          <div class="sf-stack-row">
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
          </div>
          <span class="sf-powered">Powered by Vue 3 &amp; Spring Boot</span>
        </div>

        <!-- 卡片下方：版权 + 备案 -->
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
        onlineTimer: null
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
      // 站点信息：个人卡与页脚共用同一份 webInfo，图标行按同一字段渲染
      webInfo() {
        return this.$store.state.webInfo || {}
      },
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
    padding-bottom: 48px;
    container-type: inline-size;
    box-sizing: border-box;
    /* 与 .mv-card 同源：min(92vw,1792px) 居中 + 页面内边距，1440 → 73.6 / 1024 → 16 / 1920 → 92.8 */
    width: 100%;
    max-width: var(--ui-page-width);
    margin: 0 auto;
    /* 桌面无底部 Dock，卡下不再预留滚动留白（原来这里是 148px 空白） */
    padding: 0 var(--ui-page-gutter) 0;
    /* 亮色令牌（FOOTER.md A7）：正文 / 次级 / 强调 / 细线 / 卡底 / 描边 */
    --sf-ink: #243649;
    --sf-muted: #596776;
    --sf-accent: #3d6c9c;
    --sf-rule: rgba(36, 54, 73, .13);
    --sf-card: rgba(255, 255, 255, .94);
    --sf-border: #e6e6e6;
    --sf-star: #8dc1f8;
    --sf-sign-a: #3d6c9c;
    --sf-sign-b: #5669b4;
    /* 卡片左右内边距：随卡片宽等比（3.6cqi），390 档 13.54，1440 档封顶 36 */
    --sf-gutter: clamp(13.54px, 3.6cqi, 36px);
    color: var(--sf-ink);
    text-align: center;
  }

  /* 暗色：同一套令牌整体替换（卡片 #181e24 / 描边 #2e3339 / 正文 #cadef3 / 次级 #94a4b5 / 强调 #97c8fc） */
  :global(html.dark .sf-stage) {
    --sf-ink: #cadef3;
    --sf-muted: #94a4b5;
    --sf-accent: #97c8fc;
    --sf-rule: rgba(202, 222, 243, .13);
    --sf-card: rgba(24, 30, 36, .94);
    --sf-border: #2e3339;
    --sf-star: #4a7fb4;
    --sf-sign-a: #97c8fc;
    --sf-sign-b: #b8b2ff;
  }

  /* ===== 卡片本体：白底实色（.94）+ blur，18px 圆角 + 1px 描边 + 两道极淡径向渐变 ===== */
  .site-footer {
    position: relative;
    z-index: 2;
    box-sizing: border-box;
    overflow: hidden;
    padding: 22.4px var(--sf-gutter) 16px;
    border: 1px solid var(--sf-border);
    border-radius: 18px;
    background-color: var(--sf-card);
    background-image:
      radial-gradient(ellipse at 3% 0%, rgba(83, 163, 242, .09), transparent 52%),
      radial-gradient(ellipse at 100% 0%, rgba(167, 146, 251, .07), transparent 47%);
    -webkit-backdrop-filter: blur(14px) saturate(140%);
    backdrop-filter: blur(14px) saturate(140%);
    transition: border-color .22s, background-color .15s;
    text-align: center;
  }

  /* ===== 吉祥物条：660×80 居中，与卡片顶边留 12px 间距 ===== */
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

  .pets-img {
    display: block;
    flex: none;
    position: relative;
    top: 25px;
    z-index: 2;
    width: 660px;
    height: auto;
    max-width: 100%;
  }

  /* 窄屏：动物图跟着卡片宽度等比缩放（保持 660×80 比例），仍压住卡片上沿 */
  @media (max-width: 768px) {
    .pets-bar {
      display: flex;
      width: 100%;
      height: auto;
      /* 图片下沿压进卡片顶边，避免与卡片之间出现缝隙 */
      margin-bottom: -12px;
    }

    .pets-img {
      width: 100%;
      max-width: 100%;
      height: auto;
      top: 0;
    }
  }

  /* ===== intro：两栏 42% 品牌 / 58% 统计，栏间距 32~40，垂直居中 ===== */
  .sf-intro {
    /* 内容收窄成一组并居中：左栏 + 64px 间距 + 统计组，不再分居卡片两端 */
    display: grid;
    grid-template-columns: max-content max-content;
    justify-content: center;
    align-items: center;
    gap: 0;
    width: 100%;
    max-width: 100%;
  }

  .sf-identity {
    display: grid;
    justify-items: start;
    align-content: center;
    gap: 8px;
    min-width: 0;
  }

  .sf-activity {
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    gap: 10px;
    min-width: 0;
    /* 两栏之间一条随内容高度的 1px 竖线，间距 56px */
    padding-left: 56px;
    border-left: 1px solid var(--sf-rule);
  }

  /* ===== 诗句：签名下方一行小字，最多两行省略 ===== */
  .sf-poem {
    margin: 0;
    max-width: 100%;
    overflow: hidden;
    font-size: max(1.19rem, 19px);
    line-height: 1.7;
    line-height: 1.6;
    color: var(--sf-muted);
    display: -webkit-box;
    -webkit-box-orient: vertical;
    -webkit-line-clamp: 2;
    line-clamp: 2;
  }

  /* ===== 联系方式图标行：与个人卡 .web-social 同规格（每个 17×17，左右各 9px） ===== */
  .sf-links {
    display: flex;
    flex-direction: column;
    align-items: flex-start;
    justify-content: flex-start;
    gap: 9px;
    width: 100%;
    max-width: 100%;
  }

  /* 第二排：站内导航（图标 + 文字），与原样式一致 */
  .sf-nav {
    display: flex;
    align-items: center;
    gap: 18px;
    font-size: max(.875rem, 14px);
    line-height: 16px;
    min-width: 0;
  }

  .sf-link {
    display: inline-flex;
    align-items: center;
    gap: 5px;
    color: var(--sf-muted);
    text-decoration: none;
    white-space: nowrap;
    transition: color .15s ease;
  }

  .sf-link svg {
    width: 20px;
    height: 20px;
    flex: none;
  }

  .sf-link:hover {
    color: var(--sf-accent);
  }

  .sf-contact {
    display: flex;
    align-items: center;
    justify-content: flex-start;
    font-size: 21px;
    line-height: 1;
  }

  .sf-contact a {
    display: flex;
    align-items: center;
    justify-content: center;
    width: 21px;
    height: 21px;
    margin: 0 11px;
    color: var(--sf-muted);
    text-decoration: none;
    transition: color .15s ease;
  }

  .sf-contact a:hover {
    color: var(--sf-accent);
  }

  .sf-contact .fa {
    font-size: 21px;
    line-height: 1;
  }

  .sf-contact svg {
    display: block;
    width: 21px;
    height: 21px;
  }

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
    gap: 5px;
    justify-content: center;
    gap: 5.76px;
    min-height: 32px;
    color: inherit;
    text-decoration: none;
    white-space: nowrap;
    transition: color .15s cubic-bezier(.4, 0, .2, 1);
  }

  .sf-link svg {
    width: 20px;
    height: 20px;
    flex: none;
  }

  .sf-link:hover {
    color: var(--sf-accent);
  }

  .sf-link:focus-visible {
    outline: 2px solid var(--sf-accent);
    outline-offset: 3px;
    border-radius: 6px;
  }

  .sf-link svg {
    flex: none;
    width: 1.3em;
    height: 1.3em;
  }

  .sf-social {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: 2px 10px;
  }

  .sf-social-link {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    min-height: 32px;
    color: inherit;
    text-decoration: none;
    transition: color .15s cubic-bezier(.4, 0, .2, 1);
  }

  .sf-social-link:hover,
  .sf-social-link:focus-visible {
    color: var(--sf-accent);
  }

  .sf-social-link :deep(svg) {
    width: 1.3em;
    height: 1.3em;
  }

  /* ===== 签名：渐变字 + 手写 SVG 装饰 ===== */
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
    font-size: clamp(1.75rem, 4.6vw, 2.2rem);
    font-weight: 400;
    line-height: 1;
    background: linear-gradient(160deg, var(--sf-sign-a) 20%, var(--sf-sign-b) 90%);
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

  /* ===== 运行时长行：左行星 + 文案，右侧「在线」chip ===== */
  .sf-runtime-row {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    /* 运行时长整行居中于五格统计组正上方 */
    justify-content: center;
    gap: 6px 10px;
    width: 100%;
    min-width: 0;
  }

  .sf-runtime {
    display: flex;
    align-items: center;
    font-size: 17px;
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
    color: var(--sf-muted);
  }

  .sf-planet :deep(.footer-orbit) {
    position: static;
    top: auto;
    left: auto;
    width: 100%;
    height: 100%;
    transform: none;
  }

  /* 「在线」并入统计行首格：与其它格同构（标签在上、数字在下），点击仍打开在线列表 */
  .sf-online {
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    width: 100%;
    padding: 0;
    border: 0;
    background: transparent;
    color: var(--sf-muted);
    font-family: inherit;
    font-size: inherit;
    font-weight: 400;
    line-height: 18px;
    white-space: nowrap;
    cursor: pointer;
    transition: color .15s ease;
  }

  .sf-online .sf-cell-label {
    display: inline-flex;
    align-items: center;
    gap: 5px;
  }

  .sf-online:hover {
    color: var(--sf-accent);
  }

  /* 在线：运行时长行尾的小 chip（保留点击查看在线列表） */
  .sf-online-chip {
    display: inline-flex;
    align-items: center;
    gap: 5px;
    margin-left: 10px;
    padding: 2px 8px;
    border: 1px solid var(--sf-rule);
    border-radius: 999px;
    background: transparent;
    color: var(--sf-muted);
    font-family: inherit;
    font-size: max(.72rem, 11.5px);
    line-height: 16px;
    white-space: nowrap;
    cursor: pointer;
    transition: color .15s ease, border-color .15s ease;
  }

  .sf-online-chip:hover {
    color: var(--sf-accent);
    border-color: var(--sf-accent);
  }

  /* ===== 统计组：按内容紧凑排、整体右对齐到卡片内缘 ===== */
  .sf-stat-group {
    display: flex;
    flex-direction: column;
    align-items: center;
    gap: 10px;
    width: fit-content;
    max-width: 100%;
    margin-left: auto;
  }

  .sf-traffic {
    display: flex;
    width: auto;
    margin: 0;
    font-size: max(.84rem, 13.5px);
    line-height: 20px;
    color: var(--sf-muted);
  }

  .sf-traffic-cell {
    display: flex;
    flex: 0 0 auto;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    padding: 0 12px;
    min-width: 0;
  }

  .sf-traffic-cell:first-child {
    padding-left: 0;
    border-left: 0;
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
    font-size: max(.9rem, 14.4px);
    font-weight: 700;
    line-height: 1.4;
    font-variant-numeric: tabular-nums;
  }

  /* ===== 卡片下方：技术栈徽章 + 署名（居中、12.8px） ===== */
  .sf-stack {
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    gap: 6px;
    min-height: 32px;
    margin-top: 14px;
    font-size: max(.8rem, 12.8px);
    font-weight: 550;
    line-height: 19.2px;
    color: var(--sf-muted);
  }

  /* 四个芯片同一排、整排居中 */
  .sf-stack-row {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    justify-content: center;
    gap: .13rem clamp(14.4px, 2.8cqi, 30.4px);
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
    padding-left: 0;
    border-left: 0;
    color: var(--sf-accent);
    text-align: center;
  }

  /* ===== 卡片下方：版权 + 备案（居中、12px，图标 13.8，点击区 32） ===== */
  .sf-legal {
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    gap: 3.2px;
    margin-top: 6px;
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
    line-height: 18px;
  }

  .sf-records a {
    display: inline-flex;
    align-items: center;
    gap: 5px;
    min-height: 32px;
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

  /* ===== ≤610：两栏改上下堆叠，统计 2×2 ===== */
  @container (max-width: 610px) {
    .site-footer {
      padding: 16.8px 13.54px 11.9px;
    }

    .sf-intro {
      grid-template-columns: minmax(0, 1fr);
      justify-content: stretch;
      gap: 14px;
      gap: 12px;
    }

    .sf-identity {
      gap: 6px;
    }

    .sf-activity {
      align-items: center;
      gap: 8px;
    }

    .sf-runtime-row {
      justify-content: center;
    }

    .sf-runtime {
      gap: 0;
      font-size: clamp(11px, 3.35cqi, 14px);
    }

    /* 五格窄屏也排一排：总宽=卡片内容宽，标签 10px、数字 12px，不换行不截断 */
    .sf-traffic {
      grid-template-columns: repeat(5, minmax(0, 1fr));
      row-gap: 0;
      font-size: 10px;
      line-height: 15px;
    }

    .sf-cell-label {
      font-size: 10px;
    }

    .sf-cell-value {
      font-size: 12px;
      line-height: 1.35;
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

    /* 技术栈：四颗芯片同一行不换行，Powered 单独占第二行 */
    .sf-stack {
      display: flex;
      flex-wrap: wrap;
      justify-content: center;
      width: 100%;
      margin-inline: auto;
      margin-top: 12px;
      column-gap: 6px;
      row-gap: 4px;
      font-size: 11px;
      line-height: 16px;
    }

    .sf-badge {
      flex: none;
      gap: 4px;
    }

    .sf-badge svg {
      width: 12px;
      height: 12px;
    }

    .sf-powered {
      flex: 0 0 100%;
      border: 0;
      padding: 0;
      text-align: center;
    }

    .sf-legal {
      font-size: 11px;
    }

    .sf-records a {
      min-height: 28px;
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

    .sf-stack,
    .sf-records {
      font-size: 11px;
    }

    .sf-stack {
      width: 100%;
      column-gap: 4px;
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
    /* Dock 是 fixed 浮层（实测高 76）：只留 Dock 高度 + 10px 缓冲 + 安全区，
       让版权/备案能滚到 Dock 之上，又不留大片空白 */
    .sf-stage {
      padding-bottom: calc(76px + 10px + env(safe-area-inset-bottom, 0px));
    }

    .myFooter-wrap.is-dock-safe {
      padding-bottom: 0;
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
  /* 卡内分隔线 + 卡内技术栈/版权，与上方两栏留出节奏间距 */
  .sf-rule {
    max-width: 980px;
    margin: 16px auto 0;
    border-top: 1px solid var(--sf-rule);
  }

  /* ===== 按参考站 rainzt.cn 页脚排版（1440）：两栏紧邻、竖线居中、内容块 820 居中 ===== */
  @media (min-width: 640px) {
    .sf-intro {
      grid-template-columns: minmax(0, 1fr) minmax(0, 1fr);
      max-width: 980px;
      margin: 0 auto;
      gap: 0;
    }

    .sf-identity {
      /* 栏间距 32px 交给右侧统计栏的 padding-left，左栏四排才能在自己的盒子里严格居中 */
      padding-right: 0;
      gap: 9.6px;
    }

    .sf-activity {
      align-items: stretch;
      padding-left: 64px;
      border-left: 1px solid var(--sf-rule);
      text-align: center;
      gap: 4px;
      width: auto;
    }

    .sf-stat-group {
      width: 100%;
      margin-left: 0;
      align-items: stretch;
      gap: 4px;
    }

    .sf-runtime-row {
      justify-content: center;
    }

    .sf-traffic {
      display: grid;
      grid-template-columns: repeat(5, minmax(0, 1fr));
      width: 100%;
    }

    .sf-traffic-cell {
      padding: 0;
      border-left: 1px solid var(--sf-rule);
    }

    .sf-traffic-cell:first-child {
      padding-left: 0;
      border-left: 0;
    }

    .sf-stack,
    .sf-legal,
    .sf-rule {
      max-width: 980px;
      margin-inline: auto;
    }

    .sf-stack {
      margin-top: 12px;
    }

    .sf-stack {
      row-gap: 6px;
      font-size: 12.8px;
    }

    .sf-stack-row {
      column-gap: 24.8px;
    }

    .sf-legal {
      column-gap: 24px;
      font-size: 12px;
    }
  }

  /* ===== 按参考站 rainzt.cn 页脚排版（390）：上下堆叠、五格一排 ===== */
  @media (max-width: 639px) {
    .sf-intro {
      grid-template-columns: minmax(0, 1fr);
      max-width: 100%;
      gap: 6px;
    }

    .sf-identity {
      padding-right: 0;
      gap: 6px;
    }

    .sf-activity {
      align-items: stretch;
      width: 100%;
      padding: 6px 0 0;
      border-left: 0;
      text-align: center;
      gap: 4px;
    }

    .sf-stat-group {
      width: 100%;
      margin-left: 0;
      align-items: stretch;
      gap: 4px;
    }

    .sf-traffic {
      display: grid;
      grid-template-columns: repeat(5, minmax(0, 1fr));
      width: 100%;
    }

    .sf-traffic-cell {
      padding: 0;
      border-left: 1px solid var(--sf-rule);
    }

    .sf-traffic-cell:first-child {
      padding-left: 0;
      border-left: 0;
    }

    .sf-stack,
    .sf-legal {
      max-width: 100%;
    }

    .sf-legal {
      font-size: 11px;
      column-gap: 21px;
    }

    /* 窄屏：两排图标都必须显示，导航允许换行、字号略缩 */
    .sf-nav {
      display: flex;
      flex-wrap: wrap;
      column-gap: 10px;
      row-gap: 4px;
      font-size: 11px;
      line-height: 16px;
    }

    .sf-link {
      display: inline-flex;
      min-width: 0;
      min-height: 0;
    }

    .sf-link svg {
      width: 13px;
      height: 13px;
    }
  }

  /* ===== 字号 / 图标尺寸按参考站实测值校准（只调字号与尺寸，布局不动） ===== */
  .sf-sign-name {
    font-size: 30.4px;
    font-weight: 400;
    line-height: 1;
  }

  .sf-poem {
    font-size: 14.5px;
    line-height: 1.75;
  }

  .sf-contact a {
    width: 22px;
    height: 22px;
    margin: 0 12px;
  }

  .sf-contact .fa {
    font-size: 22px;
  }

  .sf-contact svg {
    width: 22px;
    height: 22px;
  }

  /* 导航行：图标 16.6×16.6、图标与文字间距 5.76、图标旁文字 12.8/550 */
  .sf-nav {
    gap: 20px;
    font-size: 12.8px;
    font-weight: 550;
  }

  .sf-link {
    gap: 5.76px;
  }

  .sf-link svg {
    width: 16.6px;
    height: 16.6px;
  }

  /* 运行时长：文字 14/550，数字 16.1/750 */
  .sf-runtime {
    font-size: 14px;
    font-weight: 550;
  }

  .sf-runtime strong {
    font-size: 16.1px;
    font-weight: 750;
  }

  .sf-runtime-row {
    gap: 8px;
  }

  /* 统计：标签 12/400、数字 14.4/700、数字上间距 2.24 */
  .sf-cell-label {
    font-size: 12px;
    font-weight: 400;
  }

  .sf-cell-value {
    margin-top: 2.24px;
    font-size: 14.4px;
    font-weight: 700;
    line-height: 1.4;
  }

  .sf-traffic-cell {
    padding: 0 14px;
  }

  .sf-traffic-cell:first-child {
    padding-left: 0;
  }

  /* 版权 12 / 备案 12；技术栈芯片文字 12.8/550、芯片图标 15.6 */
  .sf-legal {
    font-size: 12px;
  }

  .sf-stack {
    font-size: 12.8px;
    font-weight: 550;
  }

  .sf-badge svg {
    width: 15.6px;
    height: 15.6px;
  }

  /* ===== 左栏三排（站名 / 诗句 / 社交图标排）水平居中，尺寸不动 ===== */
  .sf-identity {
    justify-items: center;
    text-align: center;
  }

  .sf-links {
    align-items: center;
  }

  .sf-contact {
    justify-content: center;
  }

  /* 390 按参考站等比：站名 20.3、图标 18（竖排：图标在上文字在下）、统计 12/13、版权 11 */
  @media (max-width: 639px) {
    .sf-sign-name {
      font-size: 20.3px;
    }

    .sf-poem {
      font-size: 13.5px;
      line-height: 1.7;
    }

    .sf-contact a {
      width: 20px;
      height: 20px;
      margin: 0 10px;
    }

    .sf-contact .fa,
    .sf-contact svg {
      font-size: 20px;
      width: 20px;
      height: 20px;
    }

    .sf-nav {
      gap: 10px 12px;
      font-size: 12px;
    }

    .sf-link {
      flex-direction: column;
      gap: 5.76px;
      line-height: 1.15;
    }

    .sf-link svg {
      width: 18px;
      height: 18px;
    }

    .sf-runtime {
      font-size: 15px;
    }

    .sf-cell-label {
      font-size: 12px;
    }

    .sf-cell-value {
      font-size: 13px;
      line-height: 20px;
    }

    .sf-traffic-cell {
      padding: 0 6px;
    }

    .sf-legal {
      font-size: 11px;
    }
  }

  /* ≤768：运行时长整行略放大并上下各留 6px（电脑端保持 14 / 16.1 不动） */
  @media (max-width: 768px) {
    /* 左栏不再留桌面端那 32px 右内边距，四排才能整排居中 */
    .sf-identity {
      padding-right: 0;
    }

    .sf-runtime {
      font-size: 12.6px;
      font-weight: 550;
      padding: 5.6px 0 4.2px;
    }

    .sf-runtime strong {
      font-size: 14.5px;
      font-weight: 750;
      color: var(--sf-accent);
    }

    .sf-planet {
      width: 39.2px;
    }
  }

  /* 360 一档等比收一档（×0.92），不写死成与 390 相同的值 */
  @media (max-width: 375px) {
    .sf-runtime {
      font-size: 11.6px;
    }

    .sf-runtime strong {
      font-size: 13.3px;
    }
  }
</style>

<!-- 在线列表弹窗传送到 body，窄屏宽度兜底放在非 scoped 样式中 -->
<style>
  .online-dialog.el-dialog {
    max-width: calc(100vw - 24px);
  }

  /* ≤639 兜底：不依赖容器查询，卡片内边距与五格一排都写死，保证每格铺满卡片内容宽 */
  @media (max-width: 639px) {
    .site-footer {
      padding: 16.8px 13.54px 11.9px;
    }

    .sf-intro {
      grid-template-columns: minmax(0, 1fr);
      justify-content: stretch;
      gap: 14px;
      gap: 16px;
    }

    .sf-activity {
      align-items: center;
      width: 100%;
      padding-left: 0;
      border-left: 0;
      padding-top: 14px;
      border-top: 1px solid var(--sf-rule);
    }

    .sf-traffic {
      display: flex;
      width: auto;
      gap: 0;
    }

    .sf-traffic-cell {
      flex: 0 0 auto;
      padding: 0 10px;
      border-left: 1px solid var(--sf-rule);
    }

    .sf-traffic-cell:first-child {
      padding-left: 0;
      border-left: 0;
    }
  }


</style>
