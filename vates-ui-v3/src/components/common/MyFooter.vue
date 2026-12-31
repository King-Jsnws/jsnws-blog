<template>
  <div class="myFooter-wrap" v-show="showFooter" :class="{ 'is-dock-safe': dockSafe }">
    <!-- 顶部角色条（对应 rainzt 页脚的 friends 角色条）：先用站点头像占位，行底压进卡片上沿 -->
    <div class="pets-bar" aria-hidden="true">
      <div class="pets-row">
        <span v-for="(pet, i) in petAvatars" :key="i" class="pets-item" :style="{ '--jitter': pet.jitter }">
          <img :src="pet.src" alt="" loading="lazy">
        </span>
      </div>
    </div>

    <!-- 页脚卡片：圆角 + 1px 描边，左栏签名/导航，右栏运行时长/统计 -->
    <footer class="site-footer">
      <div class="sf-cols">
        <!-- ① 左栏：手写签名 + 5 个图标导航 -->
        <div class="sf-col sf-col--left">
          <router-link class="sf-sign" to="/">{{ siteOwner }}</router-link>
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
        </div>

        <!-- ② 右栏：运行时长 + 四格统计 -->
        <div class="sf-col sf-col--right">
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

          <!-- 访问统计：在线 / 今日访客 / 今日访问 / 本站访客 -->
          <div class="sf-traffic">
            <div class="sf-traffic-cell">
              <span class="sf-cell-label stat-online" title="点击查看在线列表" @click="openOnline">
                <span class="online-dot"></span>在线
              </span>
              <span class="sf-cell-value">{{ onlineCount }}<i class="sf-cell-unit">人</i></span>
            </div>
            <div class="sf-traffic-cell">
              <span class="sf-cell-label">今日访客</span>
              <span class="sf-cell-value">{{ displayStat(historyInfo.ip_count_today) }}</span>
            </div>
            <div class="sf-traffic-cell">
              <span class="sf-cell-label">今日访问</span>
              <span class="sf-cell-value">{{ displayStat(historyInfo.page_view_today) }}</span>
            </div>
            <div class="sf-traffic-cell">
              <span class="sf-cell-label">本站访客</span>
              <span class="sf-cell-value">{{ displayStat(historyInfo.ip_history_count) }}</span>
            </div>
          </div>
        </div>
      </div>

      <!-- ③ 星光分隔线：两段渐变细线 + 中心星光 SVG -->
      <div class="sf-divider" aria-hidden="true">
        <svg width="24" height="16" viewBox="0 0 24 16" fill="currentColor">
          <path d="M12 0Q13 7 20 8Q13 9 12 16Q11 9 4 8Q11 7 12 0Z"/>
          <circle cx="1" cy="8" r="1"/>
          <circle cx="23" cy="8" r="1"/>
        </svg>
      </div>

      <!-- ⑥ 技术栈徽章 + 署名 -->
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

      <!-- ⑦ 版权 + 备案 -->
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
      // 窄屏底部 Dock 是固定浮层，会给页脚补 76px 下留白；/music 自己已有 150px，避免叠加
      dockSafe() {
        const path = this.$route ? this.$route.path : ''
        return path !== '/music'
      },
      // 角色条占位：rainzt 的 friends 角色图先用站点头像顶替，等有素材逐张换
      petAvatars() {
        const webInfo = this.$store.state.webInfo || {}
        const src = !this.$common.isEmpty(webInfo.avatar) ? webInfo.avatar : '/images/default-avatar.jpg'
        const jitter = [0, 6, 2, 9, 4, 10, 3, 7, 1]
        return jitter.map((offset) => ({ src, jitter: offset + 'px' }))
      },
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

  /* 角色条：行底压进卡片上沿 20px，高度仍占 80px（页脚总高预算不变） */
  .pets-bar {
    position: relative;
    z-index: 3;
    display: flex;
    justify-content: center;
    align-items: flex-end;
    width: 100%;
    max-width: 660px;
    height: 80px;
    margin: 0 auto;
    overflow: visible;
    background: transparent;
  }

  .pets-row {
    display: flex;
    align-items: flex-end;
    gap: 10px;
    transform: translateY(20px);
  }

  .pets-item {
    display: block;
    width: 40px;
    height: 40px;
    margin-bottom: var(--jitter, 0);
    border-radius: 50%;
    overflow: hidden;
    background: var(--cardBg, #fff);
    box-shadow: 0 0 0 2px var(--footerSurface, rgba(255, 255, 255, .92)),
                0 6px 14px -6px rgba(15, 23, 42, .28);
    transition: transform .2s cubic-bezier(.22, 1, .36, 1);
  }

  .pets-item:hover {
    transform: translateY(-4px);
  }

  .pets-item img {
    width: 100%;
    height: 100%;
    object-fit: cover;
    object-position: 50% 12%;
    display: block;
  }

  /* 窄屏（<1024）底部 Dock 为固定浮层（52px + 8px 底距 ≈ 60），给页脚补 76px 下留白，
     版权/备案可滚到 Dock 之上；桌面无 Dock，不加留白。/music 自带 150px，由 dockSafe 排除 */
  @media (max-width: 1023px) {
    .myFooter-wrap.is-dock-safe {
      padding-bottom: 76px;
    }
  }

  /* ===== 页脚卡片（对齐 rainzt：18px 圆角 + 1px 描边 + 两道极淡径向渐变） ===== */
  .site-footer {
    position: relative;
    z-index: 2;
    box-sizing: border-box;
    display: flex;
    flex-direction: column;
    justify-content: space-between;
    /* 总高锁定：卡片 326.55 + 动物条 80 = 406.55，外层 /music 再上下 14/8 → 428.55；
       段落间距由 space-between 均分，备案行有无都不会改变总高 */
    min-height: 326.55px;
    padding: 22.4px 25.23px 16px;
    border: 1px solid var(--footerRule, rgba(13, 17, 21, .10));
    border-radius: 18px;
    background-color: var(--footerSurface, var(--cardBg));
    background-image:
      radial-gradient(ellipse at 3% 0%, rgba(83, 163, 242, .09), transparent 52%),
      radial-gradient(ellipse at 100% 0%, rgba(167, 146, 251, .07), transparent 47%);
    color: var(--fontColor);
    text-align: center;
    transition: border-color .22s, background-color .15s;
  }

  /* ① 双栏：左签名 + 图标导航，右运行时长 + 四格统计 */
  .sf-cols {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 24px;
    width: 100%;
    text-align: left;
  }

  .sf-col {
    display: flex;
    flex-direction: column;
    min-width: 0;
  }

  .sf-col--left {
    align-items: flex-start;
    gap: 2px;
  }

  .sf-col--right {
    align-items: flex-end;
    gap: 4px;
  }

  .sf-sign {
    display: inline-block;
    font-size: 30.4px;
    font-weight: 400;
    line-height: 1;
    text-decoration: none;
    background: linear-gradient(160deg, #3d6c9c 20%, #5669b4 90%);
    -webkit-background-clip: text;
    background-clip: text;
    color: transparent;
    transform: rotate(-4deg) skew(-8deg);
    transition: filter .2s;
  }

  .sf-sign:hover {
    filter: brightness(1.12);
  }

  :global(html.dark) .sf-sign {
    background: linear-gradient(160deg, #97c8fc 20%, #b8b2ff 90%);
    -webkit-background-clip: text;
    background-clip: text;
  }

  /* ② 图标导航（左栏内左对齐） */
  .sf-nav {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    justify-content: flex-start;
    gap: .2rem 12.6px;
    margin-top: 4px;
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
    color: var(--textBlue);
  }

  .sf-link svg {
    flex: none;
    width: 16.63px;
    height: 16.63px;
  }

  /* ③ 运行时长 + 行星（右栏内右对齐） */
  .sf-runtime {
    display: flex;
    align-items: center;
    justify-content: flex-end;
    gap: 2px;
    margin-top: 2px;
    font-size: 14px;
    font-weight: 550;
    line-height: 21px;
    color: var(--fontColor);
  }

  .sf-runtime time {
    white-space: nowrap;
  }

  .sf-runtime strong {
    display: inline-block;
    min-width: 2ch;
    font-size: 1.15em;
    font-weight: 750;
    color: var(--textBlue);
    font-variant-numeric: tabular-nums;
    text-align: center;
  }

  /* 行星：FooterOrbit 自身是 64×64 绝对定位（旧徽章里的写法），这里改成静态盒子参与布局 */
  .sf-planet {
    position: relative;
    display: inline-flex;
    flex: none;
    width: 64px;
    height: 64px;
    margin-right: 6px;
  }

  .sf-planet :deep(.footer-orbit) {
    position: static;
    top: auto;
    left: auto;
    width: 100%;
    height: 100%;
    transform: none;
  }

  /* ④ 访问统计：4 格等宽 + 1px 竖线（右栏内右对齐） */
  .sf-traffic {
    display: flex;
    align-items: stretch;
    justify-content: flex-end;
    width: 100%;
    margin: 2px 0 0;
    font-size: max(.75rem, 12px);
    line-height: 18px;
    color: var(--maxGreyFont);
  }

  .sf-traffic-cell {
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    flex: 0 1 96px;
    min-width: 0;
    padding: 0 8px;
  }

  .sf-traffic-cell + .sf-traffic-cell {
    border-left: 1px solid var(--footerRule, rgba(36, 54, 73, .13));
  }

  .sf-cell-label {
    display: inline-flex;
    align-items: center;
    white-space: nowrap;
  }

  .sf-cell-value {
    display: block;
    margin-top: 2px;
    color: var(--fontColor);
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
    color: var(--maxGreyFont);
  }

  /* ⑤ 星光分隔线 */
  .sf-divider {
    display: flex;
    align-items: center;
    justify-content: center;
    gap: .6rem;
    margin: 14px 0 12px;
    color: var(--sf-star, #8dc1f8);
  }

  .sf-divider::before,
  .sf-divider::after {
    content: "";
    flex: 1;
    height: 1px;
    background: linear-gradient(90deg, var(--footerRule, rgba(36, 54, 73, .13)), rgba(83, 163, 242, .35));
  }

  .sf-divider::after {
    transform: scaleX(-1);
  }

  /* ⑥ 技术栈徽章 */
  .sf-stack {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    justify-content: center;
    gap: .13rem 18px;
    font-size: max(.8rem, 12px);
    font-weight: 550;
    line-height: 19.2px;
    color: var(--maxGreyFont);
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
    color: var(--maxGreyFont);
  }

  .sf-badge svg {
    flex: none;
    width: 15.61px;
    height: 15.61px;
  }

  .sf-powered {
    padding-left: 21.6px;
    border-left: 1px solid var(--footerRule, rgba(36, 54, 73, .13));
    color: var(--textBlue);
  }

  /* ⑦ 版权 + 备案 */
  .sf-legal {
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    gap: 3.2px;
    margin-top: 3px;
    font-size: max(.74rem, 12px);
    line-height: 18px;
    color: var(--maxGreyFont);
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
    color: var(--textBlue);
  }

  .sf-records img,
  .sf-records svg {
    flex: none;
    width: 13.8px;
    height: 13.8px;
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

  @media (max-width: 768px) {
    /* 窄屏隐藏动物条，卡片撑满可用宽（对应 rainzt 的 ≤410 容器档） */
    .pets-bar {
      display: none;
    }

    .site-footer {
      /* 窄屏无动物条，卡片自身即 359.72（外层 14/8 → 381.72） */
      min-height: 359.72px;
      padding: 16.8px 13.54px 11.9px;
    }

    .sf-sign {
      font-size: 20.3px;
    }

    /* 窄屏：双栏改上下堆叠并居中 */
    .sf-cols {
      flex-direction: column;
      align-items: center;
      gap: 6px;
      text-align: center;
    }

    .sf-col--left,
    .sf-col--right {
      align-items: center;
    }

    /* 窄屏导航：图标在上、文字在下（11px / 图标 18） */
    .sf-nav {
      justify-content: center;
      column-gap: 7.52px;
      font-size: 11px;
    }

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

    .sf-runtime {
      justify-content: center;
      font-size: 12.6px;
      line-height: 18.9px;
      gap: 0;
    }

    .sf-planet {
      /* 窄屏高度预算只剩 4.86px，行星隐藏（只是装饰） */
      display: none;
    }

    /* 窄屏统计：4 格排成一行（标签 12 / 数值 13） */
    .sf-traffic {
      justify-content: center;
      flex-wrap: wrap;
      row-gap: 2px;
      font-size: 12px;
      line-height: 19.2px;
    }

    .sf-traffic-cell {
      flex: 1 1 0;
      padding: 0 4px;
    }

    .sf-cell-value {
      font-size: 13px;
    }

    .sf-divider {
      margin: 12.32px 0 7.7px;
      gap: 8px;
    }

    /* 窄屏技术栈：3 列网格两行，11px */
    .sf-stack {
      display: grid;
      grid-template-columns: auto auto auto;
      justify-content: space-evenly;
      width: min(100%, 336px);
      margin-inline: auto;
      column-gap: 5.6px;
      font-size: 11px;
    }

    .sf-badge svg {
      width: 14px;
      height: 14px;
    }

    .sf-powered {
      grid-column: 1 / -1;
      justify-self: center;
      border: 0;
      padding: 0;
      font-size: 11px;
    }

    .sf-legal {
      gap: 2px;
      margin-top: 4px;
      font-size: 11px;
      line-height: 17px;
    }

    .sf-records {
      gap: 0 10px;
      font-size: 11px;
    }

    .sf-records a {
      min-height: 24px;
    }

    .sf-records img,
    .sf-records svg {
      width: 12.64px;
      height: 12.64px;
    }
  }
</style>

<!-- 在线列表弹窗传送到 body，窄屏宽度兜底放在非 scoped 样式中 -->
<style>
  .online-dialog.el-dialog {
    max-width: calc(100vw - 24px);
  }
</style>
