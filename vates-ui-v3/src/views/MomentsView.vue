<template>
  <div>
    <!-- 两句诗：与关于页、标签页共用同一组件 -->
    <div class="my-animation-slide-top">
      <TwoPoem :isHitokoto="false"></TwoPoem>
    </div>
    <div class="moments-page my-animation-slide-bottom">
      <!-- 左栏：沿用站内标准侧栏（日历在右栏，这里关闭日历卡） -->
      <aside class="moments-aside">
        <MyAside hide-calendar
                 @selectSort="selectSort"
                 @selectArticle="selectArticle"></MyAside>
      </aside>

      <main class="moments-main">
      <section class="moments-shell" aria-labelledby="moments-title">
        <header class="moments-header">
          <div class="moments-heading">
            <div class="moments-heading-icon" aria-hidden="true">
              <svg viewBox="0 0 24 24" width="1em" height="1em">
                <path fill="currentColor"
                      d="M3.588 20.413Q3 19.825 3 19t.588-1.412T5 17t1.413.588T7 19t-.587 1.413T5 21t-1.412-.587M18.5 21q-.65 0-1.088-.475T16.9 19.4q-.275-2.425-1.312-4.537T12.9 11.1T9.138 8.413T4.6 7.1q-.65-.075-1.125-.512T3 5.5t.45-1.062t1.075-.363q3.075.275 5.763 1.563t4.737 3.337t3.338 4.738t1.562 5.762q.05.625-.363 1.075T18.5 21m-6 0q-.625 0-1.075-.437T10.85 19.5q-.225-1.225-.787-2.262T8.65 15.35t-1.888-1.412T4.5 13.15q-.625-.125-1.062-.575T3 11.5q0-.65.45-1.075t1.075-.325q1.825.25 3.413 1.063t2.837 2.062t2.063 2.838t1.062 3.412q.1.625-.325 1.075T12.5 21"/>
              </svg>
            </div>
            <div>
              <h1 id="moments-title">朋友圈</h1>
              <p>来自友链站点的最近更新，偶尔路过，也别忘了留下你的脚印。</p>
            </div>
          </div>

          <div class="moments-stats" aria-label="朋友圈更新统计">
            <strong>{{ stats.total || 0 }}</strong>
            <span>篇更新</span>
          </div>

          <div class="moments-note">
            <svg viewBox="0 0 24 24" width="1em" height="1em" aria-hidden="true">
              <path fill="currentColor"
                    d="M19 8.3q-.125 0-.263-.075T18.55 8l-.8-1.75l-1.75-.8q-.15-.05-.225-.187T15.7 5q0-.125.075-.262T16 4.55l1.75-.8l.8-1.75q.05-.15.188-.225T19 1.7q.125 0 .263.075T19.45 2l.8 1.75l1.75.8q.15.05.225.188T22.3 5q0 .125-.075.263T22 5.45l-1.75.8l-.8 1.75q-.05.15-.188.225T19 8.3Zm0 14q-.125 0-.263-.075T18.55 22l-.8-1.75l-1.75-.8q-.15-.05-.225-.188T15.7 19q0-.125.075-.263T16 18.55l1.75-.8l.8-1.75q.05-.15.188-.225T19 15.7q.125 0 .263.075t.187.225l.8 1.75l1.75.8q.15.05.225.188T22.3 19q0 .125-.075.263T22 19.45l-1.75.8l-.8 1.75q-.05.15-.188.225T19 22.3ZM9 18.575q-.275 0-.525-.15T8.1 18l-1.6-3.5L3 12.9q-.275-.125-.425-.375T2.425 12q0-.275.15-.525T3 11.1l3.5-1.6L8.1 6q.125-.275.375-.425T9 5.425q.275 0 .525.15T9.9 6l1.6 3.5l3.5 1.6q.275.125.425.375t.15.525q0 .275-.15.525T15 12.9l-3.5 1.6L9.9 18q-.125.275-.375.425t-.525.15Z"/>
            </svg>
            <span>显示 {{ stats.sources || 0 }}/{{ stats.approvedFriends || 0 }} 个友链来源（已订阅 RSS/Atom {{ stats.rssFriends || 0 }} 个）。</span>
          </div>

          <p class="moments-unsubscribed" role="status" v-if="unsubscribedText">
            <svg viewBox="0 0 24 24" width="1em" height="1em" aria-hidden="true">
              <path fill="currentColor"
                    d="M12.713 16.713Q13 16.425 13 16v-4q0-.425-.288-.712T12 11t-.712.288T11 12v4q0 .425.288.713T12 17t.713-.288m0-8Q13 8.425 13 8t-.288-.712T12 7t-.712.288T11 8t.288.713T12 9t.713-.288M12 22q-2.075 0-3.9-.788t-3.175-2.137T2.788 15.9T2 12t.788-3.9t2.137-3.175T8.1 2.788T12 2t3.9.788t3.175 2.137T21.213 8.1T22 12t-.788 3.9t-2.137 3.175t-3.175 2.138T12 22m0-2q3.35 0 5.675-2.325T20 12t-2.325-5.675T12 4T6.325 6.325T4 12t2.325 5.675T12 20m0-8"/>
            </svg>
            <span>未订阅的站点：{{ unsubscribedText }}，如有需要，请与本站站长联系添加 RSS/Atom</span>
          </p>

          <article class="moments-random-article"
                   :class="randomRoleClass"
                   :data-state="randomState"
                   aria-label="随机一篇文章">
            <span class="moments-random-article__noise" aria-hidden="true"></span>
            <span class="moments-random-article__sheen" aria-hidden="true"></span>

            <div class="moments-random-article__icon">
              <img v-if="random && random.avatar && !randomAvatarError"
                   :src="random.avatar" alt="" width="40" height="40"
                   loading="lazy" decoding="async" @error="randomAvatarError = true">
              <span v-else aria-hidden="true">
                <svg viewBox="0 0 24 24" width="1em" height="1em">
                  <path fill="currentColor"
                        d="M15 20q-.425 0-.712-.288T14 19t.288-.712T15 18h1.6l-2.475-2.475q-.3-.3-.287-.712t.312-.713t.713-.3t.712.3L18 16.55V15q0-.425.288-.712T19 14t.713.288T20 15v4q0 .425-.288.713T19 20zm-10.7-.3q-.275-.275-.275-.7t.275-.7L16.6 6H15q-.425 0-.712-.288T14 5t.288-.712T15 4h4q.425 0 .713.288T20 5v4q0 .425-.288.713T19 10t-.712-.288T18 9V7.4L5.7 19.7q-.275.275-.7.275t-.7-.275m-.025-14Q4 5.425 4 5t.275-.7t.687-.275t.713.275l4.2 4.175q.275.275.288.688t-.288.712q-.275.275-.7.275t-.7-.275z"/>
                </svg>
              </span>
            </div>

            <div class="moments-random-article__body">
              <div class="moments-random-article__eyebrow">
                <span>随机一篇文章</span>
                <span>随手翻翻</span>
                <span v-if="randomRoleLabel" class="moment-identity-badge"
                      :class="'moment-identity-badge--' + random.role">{{ randomRoleLabel }}</span>
              </div>
              <a class="moments-random-article__link"
                 :href="random ? random.link : undefined"
                 :aria-disabled="random ? 'false' : 'true'"
                 target="_blank" rel="noopener noreferrer">
                <strong>{{ randomTitle }}</strong>
                <span>{{ randomDesc }}</span>
                <span class="random-meta" aria-hidden="true">{{ randomMeta }}</span>
              </a>
            </div>

            <span class="moments-random-article__countdown"
                  :data-auto="autoRandom ? 'true' : 'false'" aria-hidden="true">{{ autoRandom ? countdown : '' }}</span>

            <button type="button" class="moments-random-article__auto"
                    :class="{ 'is-active': autoRandom }"
                    :aria-pressed="autoRandom ? 'true' : 'false'"
                    :aria-label="autoRandom ? '关闭自动随机' : '开启自动随机'"
                    @click="autoRandom = !autoRandom">
              <svg viewBox="0 0 24 24" width="1em" height="1em" aria-hidden="true">
                <path fill="currentColor"
                      d="M6 12.05q0 .4.05.788t.175.762q.125.425-.025.813t-.525.562q-.4.2-.787.038t-.513-.588q-.2-.575-.288-1.175T4 12.05q0-3.35 2.325-5.7T12 4h.175l-.9-.9Q11 2.825 11 2.4t.275-.7t.7-.275t.7.275l2.6 2.6q.3.3.3.7t-.3.7l-2.6 2.6q-.275.275-.7.275t-.7-.275T11 7.6t.275-.7l.9-.9H12Q9.5 6 7.75 7.763T6 12.05m12-.1q0-.4-.05-.787t-.175-.763q-.125-.425.025-.812t.525-.563q.4-.2.787-.037t.513.587q.2.575.288 1.175t.087 1.2q0 3.35-2.325 5.7T12 20h-.175l.9.9q.275.275.275.7t-.275.7t-.7.275t-.7-.275l-2.6-2.6q-.3-.3-.3-.7t.3-.7l2.6-2.6q.275-.275.7-.275t.7.275t.275.7t-.275.7l-.9.9H12q2.5 0 4.25-1.762T18 11.95"/>
              </svg>
              <span>自动随机</span>
            </button>

            <button type="button" class="moments-random-article__refresh"
                    aria-label="换一篇随机文章" @click="loadRandom">
              <svg viewBox="0 0 24 24" width="1em" height="1em" aria-hidden="true">
                <path fill="currentColor"
                      d="M12 20q-3.35 0-5.675-2.325T4 12t2.325-5.675T12 4q1.725 0 3.3.712T18 6.75V5q0-.425.288-.712T19 4t.713.288T20 5v5q0 .425-.288.713T19 11h-5q-.425 0-.712-.288T13 10t.288-.712T14 9h3.2q-.8-1.4-2.187-2.2T12 6Q9.5 6 7.75 7.75T6 12t1.75 4.25T12 18q1.7 0 3.113-.862t2.187-2.313q.2-.35.563-.487t.737-.013q.4.125.575.525t-.025.75q-1.025 2-2.925 3.2T12 20"/>
              </svg>
              <span>换一篇</span>
            </button>
          </article>
        </header>

        <div class="moments-grid" aria-label="友链文章更新">
          <a v-for="item in list"
             :key="item.id"
             :href="item.link"
             target="_blank"
             rel="noopener noreferrer"
             class="moment-card"
             :class="[{ 'moment-card--own': item.role === 'own', 'moment-card--recommended': item.role === 'recommended', 'moment-card--excellent': item.role === 'excellent', 'moment-card--normal': item.role === 'normal' }]"
             :aria-label="item.title + '，来自 ' + item.friendTitle">
            <span v-if="item.role" class="moment-flow" aria-hidden="true">
              <span class="moment-flow-silk"></span>
            </span>
            <span v-if="item.role" class="moment-decor" aria-hidden="true"></span>
            <canvas v-if="item.role"
                    :ref="el => setMeteorCanvas(el, item.id)"
                    class="moment-meteor"
                    aria-hidden="true"></canvas>
            <span v-if="item.role" class="moment-sheen" aria-hidden="true"></span>
            <div class="moment-avatar">
              <img v-if="item.avatar" :src="item.avatar" alt="" width="48" height="48" loading="lazy" decoding="async">
              <span v-else class="moment-avatar-fallback">{{ initial(item.friendTitle) }}</span>
            </div>
            <div class="moment-content">
              <div class="moment-title-row">
                <h2>{{ item.title }}</h2>
                <svg viewBox="0 0 24 24" width="1em" height="1em" aria-hidden="true">
                  <path fill="currentColor"
                        d="m16 8.4l-8.9 8.9q-.275.275-.7.275t-.7-.275t-.275-.7t.275-.7L14.6 7H7q-.425 0-.712-.288T6 6t.288-.712T7 5h10q.425 0 .713.288T18 6v10q0 .425-.288.713T17 17t-.712-.288T16 16z"/>
                </svg>
              </div>
              <p class="moment-meta">
                <span>{{ item.friendTitle }}</span>
                <span v-if="item.role" class="moment-identity-badge"
                      :class="'moment-identity-badge--' + item.role">
                  <svg v-if="item.role === 'recommended'" viewBox="0 0 24 24" width="1em" height="1em" aria-hidden="true">
                    <path fill="currentColor"
                          d="m12 17.275l-4.15 2.5q-.275.175-.575.15t-.525-.2t-.35-.437t-.05-.588l1.1-4.725L3.775 10.8q-.25-.225-.312-.513t.037-.562t.3-.45t.55-.225l4.85-.425l1.875-4.45q.125-.3.388-.45t.5-.15t.5.15t.387.45l1.875 4.45l4.85.425q.325.025.55.225t.3.45t.037.562t-.312.513L16.55 13.45l1.1 4.725q.075.325-.05.588t-.35.437t-.525.2t-.575-.15z"/>
                  </svg>
                  {{ roleLabel(item.role) }}
                </span>
                <span aria-hidden="true">·</span>
                <time :datetime="item.publishedAt">{{ formatDate(item.publishedAt) }}</time>
              </p>
              <p class="moment-description" v-if="item.summary">{{ item.summary }}</p>
            </div>
          </a>
        </div>

        <div class="moments-empty" v-if="loading">
          <svg viewBox="0 0 24 24" width="1em" height="1em" aria-hidden="true">
            <path fill="currentColor"
                  d="M12 20q-3.35 0-5.675-2.325T4 12t2.325-5.675T12 4q1.725 0 3.3.712T18 6.75V5q0-.425.288-.712T19 4t.713.288T20 5v5q0 .425-.288.713T19 11h-5q-.425 0-.712-.288T13 10t.288-.712T14 9h3.2q-.8-1.4-2.187-2.2T12 6Q9.5 6 7.75 7.75T6 12t1.75 4.25T12 18q1.7 0 3.113-.862t2.187-2.313q.2-.35.563-.487t.737-.013q.4.125.575.525t-.025.75q-1.025 2-2.925 3.2T12 20"/>
          </svg>
          <h2>正在加载友链文章…</h2>
          <p>稍等片刻，正在从已订阅的友链站点读取最近更新。</p>
        </div>
        <div class="moments-empty" v-else-if="!list.length">
          <svg viewBox="0 0 24 24" width="1em" height="1em" aria-hidden="true">
            <path fill="currentColor"
                  d="M3.588 20.413Q3 19.825 3 19t.588-1.412T5 17t1.413.588T7 19t-.587 1.413T5 21t-1.412-.587M18.5 21q-.65 0-1.088-.475T16.9 19.4q-.275-2.425-1.312-4.537T12.9 11.1T9.138 8.413T4.6 7.1q-.65-.075-1.125-.512T3 5.5t.45-1.062t1.075-.363q3.075.275 5.763 1.563t4.737 3.337t3.338 4.738t1.562 5.762q.05.625-.363 1.075T18.5 21m-6 0q-.625 0-1.075-.437T10.85 19.5q-.225-1.225-.787-2.262T8.65 15.35t-1.888-1.412T4.5 13.15q-.625-.125-1.062-.575T3 11.5q0-.65.45-1.075t1.075-.325q1.825.25 3.413 1.063t2.837 2.062t2.063 2.838t1.062 3.412q.1.625-.325 1.075T12.5 21"/>
          </svg>
          <h2>暂时没有可展示的友链更新</h2>
          <p>友链站点还没有抓到 RSS/Atom 条目，稍后再来看看。</p>
        </div>

        <nav class="moments-pagination" :class="{ 'is-visible': pages > 1 }" aria-label="朋友圈分页">
          <button type="button" aria-label="上一页" :disabled="current <= 1" @click="goPage(current - 1)">
            <svg viewBox="0 0 24 24" width="1em" height="1em" aria-hidden="true">
              <path fill="currentColor"
                    d="m10.8 12l3.9 3.9q.275.275.275.7t-.275.7t-.7.275t-.7-.275l-4.6-4.6q-.15-.15-.212-.325T8.425 12t.063-.375t.212-.325l4.6-4.6q.275-.275.7-.275t.7.275t.275.7t-.275.7z"/>
            </svg>
            <span>上一页</span>
          </button>
          <span class="moments-page-indicator">第 {{ current }} / {{ pages || 1 }} 页 · 共 {{ total }} 篇</span>
          <form class="moments-page-jump" aria-label="跳转到朋友圈页" @submit.prevent="jumpToPage">
            <label>跳转至</label>
            <input v-model="jumpPage" type="number" min="1" inputmode="numeric" placeholder="页码" aria-label="页码">
            <span aria-hidden="true">页</span>
            <button type="submit">前往</button>
          </form>
          <button type="button" aria-label="下一页" :disabled="current >= pages" @click="goPage(current + 1)">
            <span>下一页</span>
            <svg viewBox="0 0 24 24" width="1em" height="1em" aria-hidden="true">
              <path fill="currentColor"
                    d="M12.6 12L8.7 8.1q-.275-.275-.275-.7t.275-.7t.7-.275t.7.275l4.6 4.6q.15.15.213.325t.062.375t-.062.375t-.213.325l-4.6 4.6q-.275.275-.7.275t-.7-.275t-.275-.7t.275-.7z"/>
            </svg>
          </button>
        </nav>
      </section>
      </main>

      <!-- 右栏：复用站内已有侧栏模块（问候卡 + 站点统计 + 站点信息） -->
      <aside class="moments-side">
        <ArchiveSidebar></ArchiveSidebar>
      </aside>
    </div>

    <!-- 页脚：与首页/归档页共用同一组件，放在栅格之外，避免被三栏背景遮挡 -->
    <MyFooter></MyFooter>
  </div>
</template>

<script>
  import MyAside from '../components/common/MyAside.vue'
  import ArchiveSidebar from '../components/common/ArchiveSidebar.vue'
  import MyFooter from '../components/common/MyFooter.vue'
  import TwoPoem from '../components/common/TwoPoem.vue'

  export default {
    name: 'MomentsView',
    components: {
      MyAside,
      ArchiveSidebar,
      MyFooter,
      TwoPoem
    },
    data() {
      return {
        loading: true,
        stats: {},
        list: [],
        total: 0,
        current: 1,
        pages: 0,
        size: 20,
        jumpPage: '',
        random: null,
        randomState: 'loading',
        randomAvatarError: false,
        autoRandom: true,
        countdown: 5,
        countdownTimer: null,
        randomTimer: null
      }
    },
    computed: {
      unsubscribedText() {
        const list = this.stats.unsubscribed
        return Array.isArray(list) && list.length ? list.join('、') : ''
      },
      randomRoleLabel() {
        return this.random && this.random.role ? this.roleLabel(this.random.role) : ''
      },
      randomRoleClass() {
        if (!this.random || !this.random.role) {
          return ''
        }
        return 'moments-random-article--' + this.random.role
      },
      randomTitle() {
        if (this.randomState === 'empty') {
          return '暂时没有可推荐的文章'
        }
        return this.random ? this.random.title : '正在挑选一篇文章…'
      },
      randomDesc() {
        if (this.randomState === 'empty') {
          return '朋友圈暂时没有可读取的更新，请稍后再试。'
        }
        return this.random && this.random.summary
          ? this.random.summary
          : '从朋友圈文章里随机选一篇，换个角度继续阅读。'
      },
      randomMeta() {
        if (!this.random) {
          return ''
        }
        return (this.random.friendTitle || '友链文章') + ' · ' + this.formatDate(this.random.publishedAt, '/')
      }
    },
    created() {
      // canvas 节点与 rAF 句柄不放进响应式数据，避免 Vue 深度代理影响绘制
      this.meteorCanvases = {}
      this.meteorRaf = 0
      this.scrollQuietUntil = 0
      // 取色探针：挂在 body 上，用于把主题变量归一化成 rgb()
      this.colorProbe = null
    },
    mounted() {
      // 只绘制视口内的画布；离屏画布直接跳过，滚动时短暂停帧
      this.effectObserver = new IntersectionObserver((entries) => {
        entries.forEach((entry) => {
          entry.target._effectVisible = entry.isIntersecting
        })
      }, {rootMargin: '100px'})
      this.effectResize = new ResizeObserver((entries) => {
        entries.forEach((entry) => {
          entry.target._effectW = Math.round(entry.contentRect.width)
          entry.target._effectH = Math.round(entry.contentRect.height)
        })
      })
      this.onEffectScroll = () => {
        this.scrollQuietUntil = performance.now() + 150
      }
      window.addEventListener('scroll', this.onEffectScroll, {passive: true})
      this.loadStats()
      this.loadList(1)
      this.loadRandom()
      // 自动随机：每 5 秒换一篇，可手动关闭
      this.countdownTimer = setInterval(() => {
        if (!this.autoRandom || !this.stats.total || this.stats.total < 2) {
          return
        }
        this.countdown -= 1
        if (this.countdown <= 0) {
          this.countdown = 5
          this.loadRandom()
        }
      }, 1000)
    },
    beforeUnmount() {
      clearInterval(this.countdownTimer)
      clearTimeout(this.randomTimer)
      window.removeEventListener('scroll', this.onEffectScroll)
      if (this.effectObserver) {
        this.effectObserver.disconnect()
      }
      if (this.effectResize) {
        this.effectResize.disconnect()
      }
      if (this.meteorRaf) {
        cancelAnimationFrame(this.meteorRaf)
        this.meteorRaf = 0
      }
      // 取色探针挂在 body 上，组件卸载时一并移除
      if (this.colorProbe) {
        this.colorProbe.remove()
        this.colorProbe = null
      }
    },
    methods: {
      roleLabel(role) {
        const labels = {
          own: '本站主理人',
          recommended: '推荐友链',
          excellent: '优秀友链',
          normal: '普通友链'
        }
        return labels[role] || ''
      },
      // 流星画布：与友链卡片同一套绘制逻辑，颜色取所在档位的主题变量
      setMeteorCanvas(el, id) {
        if (!el) {
          const old = this.meteorCanvases[id]
          if (old) {
            this.effectObserver?.unobserve(old)
            this.effectResize?.unobserve(old)
          }
          delete this.meteorCanvases[id]
          return
        }
        this.meteorCanvases[id] = el
        this.effectObserver?.observe(el)
        this.effectResize?.observe(el)
        if (!this.motionAllowed()) {
          requestAnimationFrame(() => {
            if (el.isConnected) {
              this.drawEffects(el, 0, 7100)
            }
          })
          return
        }
        this.startMeteors()
      },
      startMeteors() {
        if (this.meteorRaf) {
          return
        }
        // 30fps 上限 + 视口内才绘制 + 滚动中暂停，避免滚动时和页面抢帧
        const frameInterval = 1000 / 30
        let last = 0
        let budget = frameInterval
        const step = (timestamp) => {
          this.meteorRaf = requestAnimationFrame(step)
          const dt = last ? Math.min(48, timestamp - last) : 0
          last = timestamp
          if (document.hidden) {
            return
          }
          if (performance.now() < this.scrollQuietUntil) {
            budget = frameInterval
            return
          }
          budget += dt
          if (budget < frameInterval) {
            return
          }
          const paintDt = Math.min(90, budget)
          budget = 0
          Object.keys(this.meteorCanvases).forEach((key) => {
            const canvas = this.meteorCanvases[key]
            if (!canvas || canvas._effectVisible === false) {
              return
            }
            try {
              this.drawEffects(canvas, paintDt)
            } catch (error) {
              // 忽略单帧异常，保留循环
            }
          })
        }
        this.meteorRaf = requestAnimationFrame(step)
      },
      motionAllowed() {
        return !(window.matchMedia && window.matchMedia('(prefers-reduced-motion: reduce)').matches)
      },
      // 主题色变量的取值格式不可控：源码写的是 rgb()，生产构建会压缩成 #rrggbb。
      // 统一交给浏览器解析成 rgb() 再取通道值，避免格式不匹配时取色失败退化成白色
      colorToRgb(value) {
        const raw = String(value || '').trim()
        if (!raw) {
          return null
        }
        let probe = this.colorProbe
        if (!probe) {
          probe = document.createElement('span')
          probe.setAttribute('aria-hidden', 'true')
          probe.style.cssText = 'position:absolute;left:-9999px;top:0;width:0;height:0;overflow:hidden;visibility:hidden;pointer-events:none'
          document.body.appendChild(probe)
          this.colorProbe = probe
        }
        // 先清空再赋值，非法颜色会被浏览器丢弃，据此判定取值是否有效
        probe.style.color = ''
        probe.style.color = raw
        if (!probe.style.color) {
          return null
        }
        const match = getComputedStyle(probe).color
          .match(/rgba?\(\s*([\d.]+)\s*,\s*([\d.]+)\s*,\s*([\d.]+)/)
        return match
          ? [Math.round(Number(match[1])), Math.round(Number(match[2])), Math.round(Number(match[3]))]
          : null
      },
      meteorPalette(canvas) {
        const theme = document.documentElement.classList.contains('dark') ? 'dark' : 'light'
        // 主题不变时直接复用，避免每帧读取计算样式
        if (canvas._meteorPalette && canvas._paletteTheme === theme) {
          return canvas._meteorPalette
        }
        const styles = getComputedStyle(canvas)
        const core = this.colorToRgb(styles.getPropertyValue('--moment-ink')) || [255, 255, 255]
        const halo = this.colorToRgb(styles.getPropertyValue('--moment-accent')) || core
        canvas._paletteTheme = theme
        const lighten = (rgb, ratio) => rgb.map((channel) =>
          Math.round(channel + (255 - channel) * ratio)).join(', ')
        canvas._meteorPalette = {
          core: core.join(', '),
          halo: halo.join(', '),
          // 星点三层由浅到深：浅层用本档 halo 与白色混合，深层用本档 core
          fills: [lighten(halo, 0.52), lighten(halo, 0.24), core.join(', ')],
          stroke: lighten(core, 0.55),
          meteorHead: lighten(core, theme === 'dark' ? 0.82 : 0.74),
          petalTip: lighten(core, theme === 'dark' ? 0.34 : 0.5)
        }
        return canvas._meteorPalette
      },
      createMeteors(width, height) {
        const count = Math.max(14, Math.min(22, Math.round((width * height) / 2100)))
        const scale = Math.max(.55, Math.min(1.12, width / 838))
        const list = []
        for (let i = 0; i < count; i += 1) {
          const hero = i < 4
          const phase = (i * .61803398875) % 1
          const at = Math.max(0, Math.min(.94,
            (i + .5) / count + (phase - .5) * (.9 / count)))
          const startAt = at * width
          const ratio = hero ? .2 + (i % 3) * .02 : .1 + ((i * 3) % 4) * .018
          const length = Math.min(width * .34, Math.max(26, ratio * width))
          const travelX = width + length * .5 - startAt
          const slope = (hero ? .16 : .18) * (i % 2 ? 1 : -1)
          list.push({
            startAt: startAt,
            lane: .12 + ((i * .61803398875 * 1.7) % 1) * .76,
            duration: (hero ? 2800 : 3600) + ((i * 1367) % 4200),
            length: length,
            travelX: travelX,
            width: (hero ? 2.6 + (i % 3) * .3 : 1.4 + ((i * 3) % 4) * .16) * scale,
            head: (hero ? 3.2 : 2) * scale,
            dy: slope * height,
            slopeRatio: slope * height / travelX,
            phase: phase,
            glint: hero ? .95 : .6,
            alphaScale: hero ? 1 : .58,
            duty: hero ? .64 : .44 + (i % 3) * .03
          })
        }
        return list
      },
      // 四档各用一套动效：主理人花瓣、推荐星点流、优秀圆点流、普通流星
      drawEffects(canvas, dt = 0, forceElapsed = null) {
        if (!canvas || !canvas.isConnected) {
          return
        }
        // 尺寸由 ResizeObserver 缓存，避免每帧读取布局
        const width = Math.max(1, canvas._effectW || canvas.clientWidth)
        const height = Math.max(1, canvas._effectH || canvas.clientHeight)
        if (width <= 1 || height <= 1) {
          return
        }
        const ctx = canvas.getContext('2d')
        if (!ctx) {
          return
        }
        // 小幅动效不需要 2 倍像素密度，1.5 倍即可，填充量减少约 44%
        const dpr = Math.min(window.devicePixelRatio || 1, 1.5)
        if (canvas.width !== Math.round(width * dpr) || canvas.height !== Math.round(height * dpr)) {
          canvas.width = Math.round(width * dpr)
          canvas.height = Math.round(height * dpr)
          canvas._meteors = null
          canvas._petals = null
          canvas._dots = null
          canvas._flow = null
        }
        ctx.setTransform(dpr, 0, 0, dpr, 0, 0)
        ctx.clearRect(0, 0, width, height)
        const palette = this.meteorPalette(canvas)
        if (!canvas._effectRole) {
          canvas._effectRole = canvas.closest('.moment-card--own') ? 'own'
            : canvas.closest('.moment-card--excellent') ? 'excellent'
              : canvas.closest('.moment-card--normal') ? 'normal' : 'recommended'
        }
        if (canvas._effectRole === 'own') {
          this.drawPetals(canvas, ctx, width, height, dt, forceElapsed, palette)
          return
        }
        if (canvas._effectRole === 'excellent') {
          this.drawDotStars(canvas, ctx, width, height, dt, palette)
          return
        }
        if (canvas._effectRole === 'normal') {
          this.drawMeteors(canvas, ctx, width, height, dt, forceElapsed, palette)
          return
        }
        this.drawFlowStars(canvas, ctx, width, height, dt, forceElapsed, palette)
      },
      drawMeteors(canvas, ctx, width, height, dt, forceElapsed, palette) {
        const state = canvas._meteors || (canvas._meteors = {width: 0, height: 0, elapsed: 0, list: null})
        if (state.width !== width || state.height !== height || !state.list) {
          state.width = width
          state.height = height
          state.list = this.createMeteors(width, height)
        }
        state.elapsed = forceElapsed !== null ? forceElapsed : state.elapsed + dt
        ctx.save()
        ctx.beginPath()
        ctx.rect(0, 0, width, height)
        ctx.clip()
        state.list.forEach((meteor) => {
          const cycle = (state.elapsed / meteor.duration + meteor.phase) % 1
          if (cycle > meteor.duty) {
            return
          }
          const progress = cycle / meteor.duty
          const fade = Math.min(1, progress / .18) * Math.min(1, (1 - progress) / .24)
          const alpha = fade * fade * (3 - 2 * fade) * meteor.alphaScale
          if (alpha < .02) {
            return
          }
          const headX = meteor.startAt + progress * meteor.travelX
          const headY = Math.max(6, Math.min(height - 6,
            meteor.lane * height + (progress - .5) * meteor.dy))
          this.drawMeteor(ctx, meteor, headX, headY, alpha, palette)
        })
        ctx.restore()
      },
      drawMeteor(ctx, meteor, x, y, alpha, palette) {
        const tailX = x - meteor.length
        const tailY = y - meteor.slopeRatio * meteor.length
        const controlX = (tailX + x) / 2
        const controlY = (tailY + y) / 2 + meteor.width * 2.6
        const trail = ctx.createLinearGradient(tailX, tailY, x, y)
        trail.addColorStop(0, 'rgba(' + palette.halo + ', 0)')
        trail.addColorStop(.55, 'rgba(' + palette.halo + ', ' + (alpha * .2).toFixed(3) + ')')
        trail.addColorStop(1, 'rgba(' + palette.core + ', ' + (alpha * .78).toFixed(3) + ')')
        ctx.save()
        ctx.lineCap = 'round'
        ctx.strokeStyle = trail
        ctx.shadowColor = 'rgba(' + palette.halo + ', ' + (alpha * .6).toFixed(3) + ')'
        ctx.globalAlpha = .32
        ctx.lineWidth = meteor.width * 3.6
        ctx.shadowBlur = 14
        ctx.beginPath()
        ctx.moveTo(tailX, tailY)
        ctx.quadraticCurveTo(controlX, controlY, x, y)
        ctx.stroke()
        ctx.globalAlpha = 1
        ctx.lineWidth = meteor.width
        ctx.shadowBlur = 8
        ctx.beginPath()
        ctx.moveTo(tailX, tailY)
        ctx.quadraticCurveTo(controlX, controlY, x, y)
        ctx.stroke()
        const radius = meteor.head * 3.8
        const glow = ctx.createRadialGradient(x, y, 0, x, y, radius)
        glow.addColorStop(0, 'rgba(255, 255, 255, ' + (alpha * .95).toFixed(3) + ')')
        glow.addColorStop(.28, 'rgba(' + palette.meteorHead + ', ' + (alpha * .9).toFixed(3) + ')')
        glow.addColorStop(.62, 'rgba(' + palette.halo + ', ' + (alpha * .32).toFixed(3) + ')')
        glow.addColorStop(1, 'rgba(' + palette.halo + ', 0)')
        ctx.fillStyle = glow
        ctx.beginPath()
        ctx.arc(x, y, radius, 0, Math.PI * 2)
        ctx.fill()
        if (meteor.glint > 0) {
          ctx.globalAlpha = alpha * .55 * meteor.glint
          ctx.strokeStyle = 'rgba(255, 255, 255, 1)'
          ctx.lineWidth = Math.max(.6, meteor.width * .5)
          ctx.shadowBlur = 6
          ctx.beginPath()
          ctx.moveTo(x - meteor.head * 2.8, y - meteor.head * 2.8 * meteor.slopeRatio)
          ctx.lineTo(x + meteor.head * 1.6, y + meteor.head * 1.6 * meteor.slopeRatio)
          ctx.moveTo(x - meteor.head * .45, y + meteor.head * 1.9)
          ctx.lineTo(x + meteor.head * .45, y - meteor.head * 1.9)
          ctx.stroke()
        }
        ctx.restore()
      },
      // 推荐档星点流：星形粒子 + 拖尾，横向光带扫过时靠近的星点更亮
      createFlowParticles(areaRatio) {
        const layerSlots = [0, 1, 0, 2, 1, 0, 1, 2, 0, 1, 0, 2, 1, 0, 1, 2]
        const baseY = [.2, .7, .43, .77, .17, .57, .32, .64, .82, .5, .25, .73, .16, .84, .39, .58]
        const layerParams = [
          {radius: [3.1, 4.35], alpha: [.56, .7], float: [1.9, 3.5], curve: [2.1, 3.9], glow: [4, 7]},
          {radius: [4.5, 6.25], alpha: [.72, .88], float: [2.9, 5], curve: [3.5, 6], glow: [7, 11]},
          {radius: [6.3, 8.35], alpha: [.88, 1], float: [4, 6.4], curve: [4.8, 7.8], glow: [11, 16]}
        ]
        let seed = 1369948382
        const random = () => {
          seed = seed * 1664525 + 1013904223 >>> 0
          return seed / 4294967296
        }
        const range = (pair) => pair[0] + (pair[1] - pair[0]) * random()
        const count = Math.min(28, Math.max(16, Math.round(16 * areaRatio)))
        return Array.from({length: count}, (value, index) => {
          const slot = index % 16
          const layer = layerSlots[slot]
          const params = layerParams[layer]
          return {
            layer: layer,
            phase: index / count,
            baseY: baseY[slot],
            radius: range(params.radius),
            baseAlpha: range(params.alpha),
            floatAmplitude: range(params.float),
            curveAmplitude: range(params.curve),
            glow: range(params.glow),
            xDrift: .8 + random() * (1.3 + layer * .85),
            driftFrequency: .62 + random() * .72,
            curvePhase: random() * Math.PI * 2,
            twinklePhase: random() * Math.PI * 2,
            twinkleSpeed: .88 + random() * 1.05,
            rotation: random() * Math.PI * 2,
            rotationSpeed: (.2 + random() * (.18 + layer * .09)) * (random() > .5 ? 1 : -1),
            hasTrail: layer > 0 || slot % 4 === 0,
            tailScale: 3.2 + random() * 1.7 + layer * .75
          }
        }).sort((a, b) => a.layer - b.layer)
      },
      drawFlowStars(canvas, ctx, width, height, dt, forceElapsed, palette) {
        let flow = canvas._flow
        if (!flow || flow.width !== width || flow.height !== height) {
          flow = canvas._flow = {
            width: width,
            height: height,
            particles: this.createFlowParticles(width * height / (640 * 148)),
            elapsed: 0,
            hover: 0
          }
        }
        if (forceElapsed !== null) {
          flow.elapsed = forceElapsed
        } else {
          const hoverTarget = canvas.closest('.moment-card:hover') ? 1 : 0
          flow.hover += (hoverTarget - flow.hover) * Math.min(1, dt / 180)
          flow.elapsed += dt * (1 + flow.hover * .14)
        }
        const time = flow.elapsed / 1000
        // 横向光带：3800ms 扫过一次，星点靠近光带时更亮更大
        const bandProgress = flow.elapsed % 3800 / 3800
        const bandX = (-.16 + bandProgress * bandProgress * (3 - 2 * bandProgress) * 1.32) * width
        const bandRadius = Math.max(24, width * .13)
        flow.particles.forEach((particle) => {
          // 4600ms 一条完整行程：左进右出，两端淡入淡出
          const n = (particle.phase + flow.elapsed / 4600) % 1
          const radius = particle.radius
          const fadeIn = Math.max(0, Math.min(1, n / .14))
          const fadeOut = Math.max(0, Math.min(1, (1 - n) / .2))
          const fade = fadeIn * fadeIn * (3 - 2 * fadeIn) * (fadeOut * fadeOut * (3 - 2 * fadeOut))
          const drift = Math.sin(time * particle.driftFrequency + particle.twinklePhase)
          const wave = n * Math.PI * 2 + particle.curvePhase
          const rawX = radius + n * Math.max(1, width - radius * 2) + drift * particle.xDrift
          const x = Math.max(radius, Math.min(width - radius, rawX))
          const rawY = particle.baseY * height + Math.sin(wave) * particle.curveAmplitude +
            Math.sin(n * Math.PI * 2 - time * .72) * (1.6 + particle.layer * 1.15) + drift * particle.floatAmplitude
          const margin = radius + Math.min(5, particle.glow * .34) + 2
          const y = Math.max(margin, Math.min(height - margin, rawY))
          const distance = x - bandX
          const bandFactor = Math.exp(-(distance * distance) / (2 * bandRadius * bandRadius))
          const twinkle = .9 + Math.sin(time * particle.twinkleSpeed + particle.twinklePhase) * .08
          const scale = .94 + twinkle * .06 + bandFactor * .24 + flow.hover * .08
          const alpha = Math.min(1, particle.baseAlpha * fade * (twinkle + bandFactor * .38 + flow.hover * .13))
          const rotation = particle.rotation + time * particle.rotationSpeed + Math.sin(wave) * .08
          if (particle.hasTrail) {
            this.drawStarTrail(ctx, particle, x, y, radius * scale, wave, alpha, bandFactor, palette, width)
          }
          this.drawFlowStar(ctx, particle, x, y, radius * scale, rotation, alpha, bandFactor, palette)
        })
      },
      drawStarTrail(ctx, particle, x, y, radius, wave, alpha, bandFactor, palette, width) {
        const length = radius * particle.tailScale
        const slope = particle.curveAmplitude * Math.PI * 2 * Math.cos(wave) / Math.max(width, 1)
        const startX = x - length
        const startY = y - slope * length
        const gradient = ctx.createLinearGradient(startX, startY, x, y)
        gradient.addColorStop(0, 'rgba(' + palette.halo + ', 0)')
        gradient.addColorStop(1, 'rgba(' + palette.core + ', ' +
          Math.min(.7, alpha * (.45 + bandFactor * .22)).toFixed(3) + ')')
        ctx.save()
        ctx.globalCompositeOperation = 'source-over'
        ctx.strokeStyle = gradient
        ctx.lineWidth = Math.max(.9, radius * .48)
        ctx.lineCap = 'round'
        ctx.shadowColor = 'rgba(' + palette.halo + ', ' + (.38 + bandFactor * .3).toFixed(3) + ')'
        ctx.shadowBlur = 5 + bandFactor * 7
        ctx.beginPath()
        ctx.moveTo(startX, startY)
        ctx.quadraticCurveTo(x - length * .45, y - slope * length * .24, x - radius * .7, y)
        ctx.stroke()
        ctx.restore()
      },
      traceRoundedStar(ctx, outer, rotation, round) {
        const inner = outer * .48
        const points = Array.from({length: 10}, (value, index) => {
          const radius = index % 2 === 0 ? outer : inner
          const angle = rotation - Math.PI / 2 + index * Math.PI / 5
          return {x: Math.cos(angle) * radius, y: Math.sin(angle) * radius}
        })
        const first = points[0]
        const last = points[points.length - 1]
        ctx.beginPath()
        ctx.moveTo(first.x + (last.x - first.x) * round, first.y + (last.y - first.y) * round)
        points.forEach((point, index) => {
          const previous = points[(index + points.length - 1) % points.length]
          const next = points[(index + 1) % points.length]
          const inX = point.x + (previous.x - point.x) * round
          const inY = point.y + (previous.y - point.y) * round
          const outX = point.x + (next.x - point.x) * round
          const outY = point.y + (next.y - point.y) * round
          if (index > 0) {
            ctx.lineTo(inX, inY)
          }
          ctx.quadraticCurveTo(point.x, point.y, outX, outY)
        })
        ctx.closePath()
      },
      drawFlowStar(ctx, particle, x, y, radius, rotation, alpha, bandFactor, palette) {
        ctx.save()
        ctx.translate(x, y)
        ctx.globalCompositeOperation = 'source-over'
        ctx.shadowColor = 'rgba(' + palette.halo + ', ' + (.48 + bandFactor * .3).toFixed(3) + ')'
        ctx.shadowBlur = particle.glow + bandFactor * 10
        this.traceRoundedStar(ctx, radius, rotation, .18)
        ctx.fillStyle = 'rgba(' + palette.fills[particle.layer] + ', ' + alpha.toFixed(3) + ')'
        ctx.fill()
        ctx.strokeStyle = 'rgba(' + palette.stroke + ', ' + Math.min(1, alpha + .16).toFixed(3) + ')'
        ctx.lineWidth = .72 + particle.layer * .18
        ctx.stroke()
        ctx.restore()
      },
      // 优秀档：圆点星点流，小圆点 + 光晕 + 短拖尾，缓慢漂移
      drawDotStars(canvas, ctx, width, height, dt, palette) {
        if (!canvas._dots || canvas._dots.width !== width || canvas._dots.height !== height) {
          const count = Math.min(90, Math.max(30, Math.round(width * height / 1800)))
          canvas._dots = {
            width: width,
            height: height,
            list: Array.from({length: count}, () => this.createDot(width, height))
          }
        }
        const step = Math.min(3, dt / 16.7)
        const time = performance.now() / 1000
        canvas._dots.list.forEach((dot) => {
          dot.x += dot.vx * step
          dot.y += dot.vy * step
          if (dot.y > height + 8) {
            dot.y = -8
            dot.x = Math.random() * width
          }
          if (dot.x < -8) {
            dot.x = width + 8
            dot.y = Math.random() * height
          }
          const alpha = Math.min(1, dot.a * (0.62 + 0.38 * Math.sin(time * 1.2 + dot.p)))
          ctx.beginPath()
          ctx.moveTo(dot.x - dot.vx * 5, dot.y - dot.vy * 5)
          ctx.lineTo(dot.x, dot.y)
          ctx.strokeStyle = 'rgba(' + palette.halo + ', ' + (alpha * 0.28).toFixed(3) + ')'
          ctx.lineWidth = dot.r * 0.9
          ctx.lineCap = 'round'
          ctx.stroke()
          ctx.beginPath()
          ctx.arc(dot.x, dot.y, dot.r * 3.1, 0, Math.PI * 2)
          ctx.fillStyle = 'rgba(' + palette.halo + ', ' + (alpha * 0.14).toFixed(3) + ')'
          ctx.fill()
          ctx.beginPath()
          ctx.arc(dot.x, dot.y, dot.r, 0, Math.PI * 2)
          ctx.fillStyle = 'rgba(' + palette.core + ', ' + alpha.toFixed(3) + ')'
          ctx.fill()
        })
      },
      createDot(width, height) {
        return {
          x: Math.random() * width,
          y: Math.random() * height,
          r: 0.9 + Math.random() * 1.7,
          vx: -0.9 - Math.random() * 0.9,
          vy: 0.8 + Math.random() * 0.8,
          a: 0.5 + Math.random() * 0.5,
          p: Math.random() * Math.PI * 2
        }
      },
      // 主理人档：花瓣自上而下飘落
      createPetals(width, height) {
        const count = Math.max(14, Math.min(34, Math.round((width * height) / 1900)))
        const scale = Math.max(.72, Math.min(1.08, width / 500))
        const petals = []
        for (let i = 0; i < count; i += 1) {
          const phase = (i * .61803398875) % 1
          const at = (i + .5) / count + (phase - .5) * (.9 / count)
          const size = (10.5 + ((i * 7) % 5) * 1.9 + (i % 2) * .8) * scale
          petals.push({
            centerX: size * .5 + Math.max(0, Math.min(1, at)) * (width - size),
            size: size,
            width: size * .68,
            duration: 9200 + ((i * 1367) % 9000),
            phase: phase,
            sway: 6 + ((i * 5) % 4) * 2.4,
            swaySpeed: .62 + ((i * 3) % 5) * .14,
            spin: (i % 2 ? 1 : -1) * (.55 + ((i * 3) % 4) * .18),
            tilt: i * 1.37 % (Math.PI * 2),
            alphaScale: .46 + ((i * 3) % 4) * .07
          })
        }
        return petals
      },
      drawPetals(canvas, ctx, width, height, dt, forceElapsed, palette) {
        const state = canvas._petals || (canvas._petals = {width: 0, height: 0, elapsed: 0, list: null})
        if (state.width !== width || state.height !== height || !state.list) {
          state.width = width
          state.height = height
          state.list = this.createPetals(width, height)
        }
        state.elapsed = forceElapsed !== null ? forceElapsed : state.elapsed + dt
        const seconds = state.elapsed / 1000
        state.list.forEach((petal) => {
          const progress = (state.elapsed / petal.duration + petal.phase) % 1
          const fade = Math.min(1, progress / .1) * Math.min(1, (1 - progress) / .16)
          const alpha = fade * fade * (3 - 2 * fade) * petal.alphaScale
          if (alpha < .02) {
            return
          }
          const sway = Math.sin(seconds * petal.swaySpeed + petal.phase * Math.PI * 2)
          const x = Math.max(petal.size * .5, Math.min(width - petal.size * .5, petal.centerX + sway * petal.sway))
          const y = -petal.size + progress * (height + petal.size * 2)
          const rotation = petal.tilt + seconds * petal.spin + sway * .32
          const squeeze = .68 + .32 * Math.abs(Math.cos(seconds * petal.swaySpeed * .9 + petal.phase * 5))
          this.drawPetal(ctx, petal, x, y, rotation, squeeze, alpha, palette)
        })
      },
      drawPetal(ctx, petal, x, y, rotation, squeeze, alpha, palette) {
        const half = petal.size / 2
        const wid = petal.width * squeeze
        ctx.save()
        ctx.translate(x, y)
        ctx.rotate(rotation)
        ctx.beginPath()
        ctx.moveTo(0, half)
        ctx.bezierCurveTo(wid * .7, half * .5, wid * .62, -half * .34, wid * .18, -half)
        ctx.bezierCurveTo(wid * .08, -half * .68, -wid * .08, -half * .68, -wid * .18, -half)
        ctx.bezierCurveTo(-wid * .62, -half * .34, -wid * .7, half * .5, 0, half)
        ctx.closePath()
        const fill = ctx.createLinearGradient(0, -half, 0, half)
        fill.addColorStop(0, 'rgba(' + palette.petalTip + ', ' + (alpha * .95).toFixed(3) + ')')
        fill.addColorStop(.5, 'rgba(' + palette.core + ', ' + (alpha * .82).toFixed(3) + ')')
        fill.addColorStop(1, 'rgba(' + palette.halo + ', ' + (alpha * .5).toFixed(3) + ')')
        ctx.fillStyle = fill
        ctx.fill()
        ctx.strokeStyle = 'rgba(' + palette.petalTip + ', ' + (alpha * .7).toFixed(3) + ')'
        ctx.lineWidth = Math.max(.5, petal.size * .045)
        ctx.beginPath()
        ctx.moveTo(0, half * .86)
        ctx.quadraticCurveTo(wid * .1, 0, 0, -half * .58)
        ctx.stroke()
        ctx.restore()
      },
      baseURL() {
        return this.$constant.baseURL
      },
      loadStats() {
        this.$http.get(this.baseURL() + '/friendFeed/stats').then(res => {
          if (res && res.code === 200 && res.data) {
            this.stats = res.data
          }
        }).catch(() => {})
      },
      loadList(page) {
        this.loading = true
        this.$http.post(this.baseURL() + '/friendFeed/list', {
          current: page,
          size: this.size
        }).then(res => {
          if (res && res.code === 200 && res.data) {
            const data = res.data
            this.list = data.records || []
            this.total = Number(data.total) || 0
            this.current = Number(data.current) || page
            this.pages = Number(data.pages) || 0
            this.jumpPage = ''
          }
        }).catch(() => {
          this.list = []
          this.total = 0
          this.pages = 0
        }).finally(() => {
          this.loading = false
        })
      },
      loadRandom() {
        this.randomAvatarError = false
        this.$http.get(this.baseURL() + '/friendFeed/random').then(res => {
          if (res && res.code === 200) {
            this.random = res.data || null
            this.randomState = this.random ? 'ready' : 'empty'
            this.countdown = 5
          }
        }).catch(() => {
          this.randomState = 'empty'
        })
      },
      goPage(page) {
        if (page < 1 || (this.pages && page > this.pages) || page === this.current) {
          return
        }
        this.loadList(page)
        const shell = this.$el && this.$el.querySelector('.moments-shell')
        if (shell) {
          const top = shell.getBoundingClientRect().top + window.pageYOffset - 76
          window.scrollTo({ top: Math.max(top, 0), behavior: 'smooth' })
        }
      },
      jumpToPage() {
        const page = parseInt(this.jumpPage, 10)
        if (!page || page < 1) {
          return
        }
        this.goPage(Math.min(page, this.pages || 1))
      },
      selectSort(sort) {
        this.$router.push({name: 'category', params: {slug: sort.slug || String(sort.id)}})
      },
      selectArticle(articleSearch) {
        if (!this.$common.isEmpty(articleSearch)) {
          this.$router.push({path: '/'})
        }
      },
      formatDate(value, separator) {
        const sep = separator || '-'
        if (!value) {
          return '最近更新'
        }
        const date = new Date(String(value).replace(/-/g, '/'))
        if (isNaN(date.getTime())) {
          return String(value).slice(0, 10).replace(/-/g, sep)
        }
        const month = String(date.getMonth() + 1).padStart(2, '0')
        const day = String(date.getDate()).padStart(2, '0')
        return date.getFullYear() + sep + month + sep + day
      },
      initial(title) {
        return title ? String(title).trim().charAt(0).toUpperCase() : '友'
      }
    }
  }
</script>

<style scoped>
  /* 与分类/归档页同一套栅格：<768 单列；768–1279 左栏 + 主栏；≥1280 三栏 */
  .moments-page {
    display: grid;
    grid-template-columns: minmax(0, 1fr);
    gap: var(--ui-page-gap);
    align-items: start;
    width: var(--ui-page-inline);
    max-width: var(--ui-page-width);
    margin: 0 auto;
    padding: var(--ui-page-top-banner) var(--ui-page-gutter) var(--ui-page-bottom);
    background: var(--ui-page-bg);
  }

  .moments-aside,
  .moments-side {
    display: none;
    grid-template-columns: minmax(0, 1fr);
    gap: 16px;
    align-content: start;
    min-width: 0;
  }

  .moments-main {
    min-width: 0;
  }

  /* 整块内容卡：与站内其他页面一致的浅色卡片外壳 */
  .moments-shell {
    --m-primary: var(--themeBackground);
    --m-card: var(--cardBg);
    --m-text: var(--fontColor);
    --m-meta: var(--articleGreyFontColor);
    --m-divider: var(--border-subtle);
    position: relative;
    display: block;
    padding: 24px 32px;
    border: 1px solid var(--m-divider);
    border-radius: 16px;
    background: var(--m-card);
    box-shadow: var(--shadow-card);
  }

  /* ---------- 页头 ---------- */
  .moments-header {
    position: relative;
    display: grid;
    grid-template-columns: minmax(0, 1fr) auto;
    gap: 1.25rem 2rem;
    overflow: hidden;
  }

  .moments-header::after {
    content: "";
    position: absolute;
    right: 1.25rem;
    bottom: -3.5rem;
    width: 10rem;
    height: 10rem;
    border: 1px solid color-mix(in srgb, var(--m-primary) 16%, transparent);
    border-radius: 50%;
    pointer-events: none;
  }

  .moments-heading {
    display: flex;
    align-items: center;
    gap: 0.85rem;
    min-width: 0;
  }

  .moments-heading-icon {
    display: grid;
    place-items: center;
    width: 2.75rem;
    height: 2.75rem;
    flex: none;
    border-radius: 0.85rem;
    color: #fff;
    background: var(--m-primary);
    box-shadow: 0 0.7rem 1.6rem color-mix(in srgb, var(--m-primary) 22%, transparent);
    font-size: 1.45rem;
  }

  .moments-heading h1 {
    margin: 0;
    font-size: clamp(1.35rem, 3vw, 1.85rem);
    font-weight: 800;
    letter-spacing: -0.02em;
    color: var(--ui-title-color);
  }

  .moments-heading p {
    margin: 0.3rem 0 0;
    color: var(--m-meta);
    font-size: 0.9rem;
    line-height: 1.6;
  }

  .moments-stats {
    position: relative;
    z-index: 1;
    display: flex;
    align-items: baseline;
    gap: 0.4rem;
    align-self: center;
    white-space: nowrap;
    color: var(--m-meta);
  }

  .moments-stats strong {
    color: var(--m-primary);
    font-size: 1.55rem;
    font-variant-numeric: tabular-nums;
  }

  .moments-stats span {
    font-size: 0.8rem;
  }

  .moments-note {
    display: flex;
    grid-column: 1 / -1;
    align-items: center;
    gap: 0.45rem;
    padding-top: 0.8rem;
    border-top: 1px solid var(--m-divider);
    color: var(--m-text);
    font-size: 0.76rem;
    line-height: 1.55;
  }

  .moments-note svg {
    flex: none;
    color: var(--m-primary);
  }

  .moments-unsubscribed {
    display: flex;
    grid-column: 1 / -1;
    align-items: flex-start;
    gap: 0.45rem;
    margin: -0.55rem 0 0;
    padding: 0.55rem 0.7rem;
    border: 1px solid color-mix(in srgb, var(--m-primary) 18%, var(--m-divider));
    border-radius: 0.65rem;
    background: color-mix(in srgb, var(--m-primary) 5%, var(--m-card));
    color: var(--m-meta);
    font-size: 0.74rem;
    line-height: 1.55;
  }

  .moments-unsubscribed svg {
    flex: none;
    margin-top: 0.12rem;
    color: var(--m-primary);
  }

  /* ---------- 随机文章卡 ---------- */
  .moments-random-article {
    --pointer-x: 50%;
    --pointer-y: 50%;
    --beam-accent: var(--m-primary);
    --jm-beam-angle: 0deg;
    display: grid;
    position: relative;
    overflow: visible;
    isolation: isolate;
    grid-column: 1 / -1;
    grid-template-columns: auto minmax(0, 1fr) auto;
    align-items: center;
    gap: 0.75rem;
    margin: -0.15rem 0 0.1rem;
    padding: 1.04rem 0.78rem 0.68rem;
    border: 1px solid color-mix(in srgb, var(--m-primary) 18%, var(--m-divider));
    border-radius: 0.8rem;
    background:
      linear-gradient(118deg,
        color-mix(in srgb, var(--m-card) 82%, transparent),
        color-mix(in srgb, var(--m-primary) 8%, var(--m-card)) 52%,
        color-mix(in srgb, var(--m-card) 72%, transparent)),
      color-mix(in srgb, var(--m-card) 82%, transparent);
    backdrop-filter: blur(16px) saturate(142%);
    -webkit-backdrop-filter: blur(16px) saturate(142%);
    box-shadow:
      0 0.75rem 1.8rem color-mix(in srgb, var(--m-primary) 11%, transparent),
      inset 0 1px rgba(255, 255, 255, 0.62),
      inset 0 -1px color-mix(in srgb, var(--m-primary) 10%, transparent);
    transition: border-color 0.22s, box-shadow 0.22s, background-color 0.22s;
  }

  .moments-random-article:hover {
    border-color: color-mix(in srgb, var(--m-primary) 34%, var(--m-divider));
    box-shadow:
      0 1rem 2.1rem color-mix(in srgb, var(--m-primary) 16%, transparent),
      inset 0 1px rgba(255, 255, 255, 0.78),
      inset 0 -1px color-mix(in srgb, var(--m-primary) 14%, transparent);
  }

  .moments-random-article::before,
  .moments-random-article::after,
  .moments-random-article__noise,
  .moments-random-article__sheen {
    position: absolute;
    pointer-events: none;
  }

  .moments-random-article::before {
    inset: 0;
    z-index: 0;
    border-radius: inherit;
    background:
      radial-gradient(23rem 12rem at var(--pointer-x) var(--pointer-y),
        rgba(255, 255, 255, 0.62) 0%,
        color-mix(in srgb, var(--m-primary) 10%, transparent) 34%,
        transparent 72%),
      linear-gradient(138deg, rgba(255, 255, 255, 0.24), transparent 42% 66%, color-mix(in srgb, var(--m-primary) 9%, transparent));
    mix-blend-mode: screen;
    opacity: 0.7;
    transition: opacity 0.26s;
  }

  .moments-random-article:hover::before {
    opacity: 0.94;
  }

  .moments-random-article::after {
    inset: -1px;
    z-index: 4;
    padding: 1px;
    border-radius: inherit;
    background: conic-gradient(from var(--jm-beam-angle),
      transparent 0deg 304deg,
      color-mix(in srgb, var(--beam-accent) 18%, transparent) 320deg,
      color-mix(in srgb, var(--beam-accent) 72%, #fff) 328deg,
      #fff 333deg,
      color-mix(in srgb, var(--beam-accent) 46%, transparent) 339deg,
      transparent 350deg 360deg);
    -webkit-mask: linear-gradient(#000 0 0) content-box, linear-gradient(#000 0 0);
    -webkit-mask-composite: xor;
    mask: linear-gradient(#000 0 0) content-box, linear-gradient(#000 0 0);
    mask-composite: exclude;
    opacity: 0.62;
    animation: jm-border-beam 7.5s linear infinite;
    transition: opacity 0.26s;
  }

  .moments-random-article:hover::after {
    opacity: 0.9;
  }

  .moments-random-article__noise {
    inset: 0;
    z-index: 0;
    border-radius: inherit;
    clip-path: inset(0 round 0.8rem);
    background-image: url("data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' width='160' height='160' viewBox='0 0 160 160'%3E%3Cfilter id='n'%3E%3CfeTurbulence type='fractalNoise' baseFrequency='.82' numOctaves='2' stitchTiles='stitch'/%3E%3C/filter%3E%3Crect width='100%25' height='100%25' filter='url(%23n)' opacity='.38'/%3E%3C/svg%3E");
    background-size: 160px 160px;
    mix-blend-mode: soft-light;
    opacity: 0.075;
    animation: jm-noise-shift 2.8s steps(3, end) infinite;
  }

  .moments-random-article__sheen {
    inset: -42% -16%;
    z-index: 0;
    border-radius: inherit;
    clip-path: inset(42% 16% round 0.8rem);
    background: linear-gradient(112deg, transparent 39%, rgba(255, 255, 255, 0.1) 46%, rgba(255, 255, 255, 0.58) 49%, color-mix(in srgb, var(--m-primary) 12%, transparent) 52%, transparent 59%);
    mix-blend-mode: screen;
    opacity: 0.36;
    transform: rotate(-3deg);
    animation: jm-sheen-sweep 8.5s cubic-bezier(0.42, 0, 0.22, 1) infinite;
  }

  @property --jm-beam-angle {
    syntax: "<angle>";
    inherits: false;
    initial-value: 0deg;
  }

  @keyframes jm-border-beam {
    0% { --jm-beam-angle: 0deg; }
    100% { --jm-beam-angle: 360deg; }
  }

  @keyframes jm-noise-shift {
    0%, 100% { transform: scale(1); }
    33% { transform: translate3d(-0.8%, 0.45%, 0) scale(1.012); }
    66% { transform: translate3d(0.6%, -0.35%, 0) scale(0.996); }
  }

  @keyframes jm-sheen-sweep {
    0%, 18% { transform: translate3d(-16%, 0, 0) rotate(-3deg); opacity: 0; }
    42% { opacity: 0.42; }
    68%, 100% { transform: translate3d(16%, 0, 0) rotate(-3deg); opacity: 0; }
  }

  .moments-random-article__icon {
    position: relative;
    z-index: 1;
    display: grid;
    place-items: center;
    width: 2.2rem;
    height: 2.2rem;
    flex: none;
    border-radius: 0.68rem;
    background: color-mix(in srgb, var(--m-primary) 14%, var(--m-card));
    color: var(--m-primary);
    font-size: 1.22rem;
    overflow: hidden;
  }

  .moments-random-article__icon img {
    display: block;
    width: 100%;
    height: 100%;
    border-radius: 0.58rem;
    object-fit: cover;
  }

  .moments-random-article__icon > span {
    display: grid;
    place-items: center;
  }

  .moments-random-article__body {
    position: relative;
    z-index: 1;
    min-width: 0;
  }

  .moments-random-article__eyebrow {
    display: flex;
    align-items: center;
    gap: 0.45rem;
    margin-bottom: 0.12rem;
    color: var(--m-primary);
    font-size: 0.68rem;
    font-weight: 760;
    letter-spacing: 0.01em;
  }

  .moments-random-article__eyebrow > span:nth-child(2) {
    padding: 0.16rem 0.42rem;
    border-radius: 999px;
    background: color-mix(in srgb, var(--m-primary) 10%, var(--m-card));
    color: var(--m-meta);
    font-size: 0.62rem;
    font-weight: 600;
  }

  .moments-random-article__link {
    display: block;
    min-width: 0;
    color: inherit;
    text-decoration: none;
  }

  .moments-random-article__link strong,
  .moments-random-article__link span {
    display: block;
    min-width: 0;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  .moments-random-article__link strong {
    color: var(--moment-ink, var(--m-text));
    font-size: 0.88rem;
    font-weight: 780;
    text-shadow: 0 0 0.3rem color-mix(in srgb, var(--moment-ink, var(--m-text)) 30%, transparent);
    transition: color 0.18s;
  }

  .moments-random-article__link:hover strong {
    color: var(--moment-ink, var(--m-primary));
  }

  /* 随机文章卡与朋友圈卡片共用四档主题变量 */
  .moments-random-article--own {
    --moment-accent: rgb(230, 0, 18);
    --moment-ink: rgb(230, 0, 18);
    --beam-accent: rgb(230, 0, 18);
  }

  .moments-random-article--recommended {
    --moment-accent: rgb(232, 173, 37);
    --moment-ink: rgb(150, 112, 20);
    --beam-accent: rgb(232, 173, 37);
  }

  .moments-random-article--excellent {
    --moment-accent: rgb(83, 163, 242);
    --moment-ink: rgb(23, 139, 192);
    --beam-accent: rgb(83, 163, 242);
  }

  .moments-random-article--normal {
    --moment-accent: rgb(148, 163, 184);
    --moment-ink: rgb(54, 72, 88);
    --beam-accent: rgb(148, 163, 184);
  }

  .moments-random-article__link .random-meta {
    margin-top: 0.12rem;
    color: color-mix(in srgb, var(--m-meta) 76%, var(--m-primary));
    font-size: 0.64rem;
    line-height: 1.35;
  }

  .moments-random-article__link span:not(.random-meta) {
    margin-top: 0.13rem;
    color: var(--m-meta);
    font-size: 0.72rem;
    line-height: 1.45;
  }

  .moments-random-article__countdown {
    position: absolute;
    z-index: 0;
    top: 50%;
    left: 50%;
    color: color-mix(in srgb, var(--m-meta) 68%, transparent);
    font-size: clamp(2.8rem, 7.4vw, 5rem);
    font-variant-numeric: tabular-nums;
    font-weight: 850;
    line-height: 1;
    pointer-events: none;
    transform: translate(-50%, -50%);
    text-shadow: 0 0 1rem color-mix(in srgb, var(--m-meta) 14%, transparent);
    animation: jm-countdown 1s ease-in-out infinite;
    user-select: none;
  }

  .moments-random-article__countdown[data-auto="false"] {
    opacity: 0.48;
    animation-play-state: paused;
  }

  @keyframes jm-countdown {
    0%, 100% { opacity: 0.34; transform: translate(-50%, -50%) scale(0.9); }
    50% { opacity: 0.52; transform: translate(-50%, -50%) scale(1); }
  }

  .moments-random-article__auto,
  .moments-random-article__refresh {
    position: relative;
    z-index: 2;
  }

  .moments-random-article__auto {
    position: absolute;
    top: 0;
    left: 50%;
    display: inline-flex;
    align-items: center;
    justify-content: center;
    gap: 0.25rem;
    min-height: 1.65rem;
    padding: 0.25rem 0.52rem;
    border: 1px solid var(--m-divider);
    border-radius: 999px;
    background: none;
    color: var(--m-primary);
    font-size: 0.62rem;
    font-weight: 720;
    transform: translate(-50%, -50%);
    cursor: pointer;
    transition: border-color 0.18s, background-color 0.18s, color 0.18s;
  }

  .moments-random-article__auto svg {
    font-size: 0.82rem;
  }

  .moments-random-article__auto.is-active {
    border-color: color-mix(in srgb, var(--m-primary) 44%, var(--m-divider));
    color: var(--m-primary);
  }

  .moments-random-article__auto:hover,
  .moments-random-article__auto:focus-visible {
    border-color: var(--m-primary);
    color: var(--m-primary);
    outline: none;
  }

  .moments-random-article__refresh {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    gap: 0.28rem;
    min-height: 2rem;
    padding: 0.45rem 0.62rem;
    border: 1px solid var(--m-divider);
    border-radius: 0.62rem;
    background: none;
    color: var(--m-primary);
    font-size: 0.68rem;
    font-weight: 720;
    white-space: nowrap;
    cursor: pointer;
    transition: background 0.18s, border-color 0.18s, transform 0.18s;
  }

  .moments-random-article__refresh:hover {
    border-color: color-mix(in srgb, var(--m-primary) 38%, var(--m-divider));
    transform: translateY(-1px);
  }

  /* ---------- 卡片流 ---------- */
  .moments-grid {
    display: grid;
    grid-template-columns: repeat(2, minmax(0, 1fr));
    gap: 0.75rem;
    margin: 1rem 0;
  }

  .moment-card {
    position: relative;
    isolation: isolate;
    contain: paint;
    display: flex;
    align-items: flex-start;
    gap: 0.75rem;
    min-width: 0;
    padding: 0.85rem;
    border: 1px solid var(--m-divider);
    border-radius: 0.9rem;
    background: var(--m-card);
    color: inherit;
    text-decoration: none;
    transition: border-color 0.22s, box-shadow 0.22s, background-color 0.22s;
  }

  .moment-card:hover,
  .moment-card:focus-visible {
    border-color: color-mix(in srgb, var(--m-primary) 58%, var(--m-divider));
    background: color-mix(in srgb, var(--m-card) 96%, var(--m-primary));
    box-shadow: 0 0.8rem 1.8rem color-mix(in srgb, var(--m-primary) 12%, transparent);
  }

  .moment-card:focus-visible {
    outline: 2px solid color-mix(in srgb, var(--m-primary) 72%, white);
    outline-offset: 3px;
  }

  /* 四档主题取自友链卡片：主理人粉红(tier-2) / 推荐金黄(tier-1) / 优秀蓝(tier-3) / 普通灰白(tier-0) */
  .moment-card--own {
    --moment-accent: rgb(230, 0, 18);
    --moment-ink: rgb(230, 0, 18);
    --moment-desc: rgb(150, 60, 66);
    --moment-bg: color-mix(in srgb, rgb(230, 0, 18) 8%, var(--m-card));
    --moment-bg-hover: color-mix(in srgb, rgb(230, 0, 18) 14%, var(--m-card));
    --moment-border: color-mix(in srgb, rgb(230, 0, 18) 34%, transparent);
    --moment-border-hover: color-mix(in srgb, rgb(230, 0, 18) 42%, transparent);
  }

  .moment-card--recommended {
    --moment-accent: rgb(232, 173, 37);
    --moment-ink: rgb(150, 112, 20);
    --moment-desc: rgb(122, 103, 52);
    --moment-bg: color-mix(in srgb, rgb(255, 241, 184) 25%, var(--m-card));
    --moment-bg-hover: color-mix(in srgb, rgb(255, 241, 184) 31%, var(--m-card));
    --moment-border: color-mix(in srgb, rgb(232, 173, 37) 40%, transparent);
    --moment-border-hover: color-mix(in srgb, rgb(232, 173, 37) 47%, transparent);
  }

  .moment-card--excellent {
    --moment-accent: rgb(83, 163, 242);
    --moment-ink: rgb(23, 139, 192);
    --moment-desc: rgb(63, 113, 133);
    --moment-bg: color-mix(in srgb, rgb(83, 163, 242) 12%, var(--m-card));
    --moment-bg-hover: color-mix(in srgb, rgb(83, 163, 242) 18%, var(--m-card));
    --moment-border: color-mix(in srgb, rgb(83, 163, 242) 40%, transparent);
    --moment-border-hover: color-mix(in srgb, rgb(83, 163, 242) 47%, transparent);
  }

  .moment-card--normal {
    --moment-accent: rgb(148, 163, 184);
    --moment-ink: rgb(54, 72, 88);
    --moment-desc: rgb(90, 106, 122);
    --moment-bg: color-mix(in srgb, #fff 26%, var(--m-card));
    --moment-bg-hover: color-mix(in srgb, #fff 36%, var(--m-card));
    --moment-border: color-mix(in srgb, rgb(148, 163, 184) 34%, transparent);
    --moment-border-hover: color-mix(in srgb, rgb(148, 163, 184) 46%, transparent);
  }

  .moment-card--own,
  .moment-card--recommended,
  .moment-card--excellent,
  .moment-card--normal {
    overflow: hidden;
    border-color: var(--moment-border);
    background: var(--moment-bg);
    box-shadow: 0 0.28rem 0.9rem color-mix(in srgb, var(--moment-accent) 20%, transparent);
  }

  .moment-card--own:hover,
  .moment-card--recommended:hover,
  .moment-card--excellent:hover,
  .moment-card--normal:hover {
    border-color: var(--moment-border-hover);
    background: var(--moment-bg-hover);
    box-shadow: 0 0.45rem 1.15rem color-mix(in srgb, var(--moment-accent) 26%, transparent);
  }

  .moment-card > *:not(.moment-flow) {
    position: relative;
    z-index: 2;
  }

  /* 背景点缀线稿：四档各一张画稿（星 / 太阳 / 房子 / 月亮），颜色取本档主题色 */
  .moment-card > .moment-decor {
    position: absolute !important;
    top: 50%;
    right: -0.2rem;
    z-index: 0 !important;
    width: 7.2rem;
    height: 7.2rem;
    background: linear-gradient(138deg, var(--moment-accent),
      color-mix(in srgb, var(--moment-accent) 55%, #fff) 70%, var(--moment-ink));
    -webkit-mask-image: var(--moment-decor);
    mask-image: var(--moment-decor);
    -webkit-mask-position: center;
    mask-position: center;
    -webkit-mask-repeat: no-repeat;
    mask-repeat: no-repeat;
    -webkit-mask-size: contain;
    mask-size: contain;
    opacity: .24;
    transform: translateY(-50%) rotate(-8deg);
    transition: opacity .3s, transform .5s cubic-bezier(.2, .8, .2, 1);
    pointer-events: none;
    --moment-decor: url("data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 120 120'%3E%3Cg fill='none' stroke='white' stroke-linecap='round' stroke-linejoin='round'%3E%3Cpath d='M60 14c4 0 7 3 9 7l10 21 24 4c4 1 7 3 8 7 1 3 0 7-3 10L90 80l4 24c1 4-1 8-4 10-3 2-7 2-11 0L60 102l-19 12c-4 2-8 2-11 0-3-2-5-6-4-10l4-24-18-17c-3-3-4-7-3-10 1-4 4-6 8-7l24-4 10-21c2-4 5-7 9-7Z' stroke-width='4'/%3E%3Cpath d='m23 26 2 6 6 2-6 2-2 6-2-6-6-2 6-2 2-6Zm79 65 1.5 4 4 1.5-4 1.5-1.5 4-1.5-4-4-1.5 4-1.5-4Z' stroke-width='2.5'/%3E%3C/g%3E%3C/svg%3E");
  }

  .moment-card:hover > .moment-decor {
    opacity: .36;
    transform: translate(-0.2rem, -50%) rotate(-12deg) scale(1.05);
  }

  /* 优秀档：月亮 */
  .moment-card--excellent > .moment-decor {
    --moment-decor: url("data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 120 120'%3E%3Cg fill='none' stroke='white' stroke-linecap='round' stroke-linejoin='round'%3E%3Cpath d='M57.2 20.1A40 40 0 1 0 99.2 68.1A32 32 0 1 1 57.2 20.1Z' stroke-width='4'/%3E%3Cpath d='m23 26 2 6 6 2-6 2-2 6-2-6-6-2 6-2 2-6Zm79 65 1.5 4 4 1.5-4 1.5-1.5 4-1.5-4-4-1.5 4-1.5-4Z' stroke-width='2.5'/%3E%3C/g%3E%3C/svg%3E");
  }

  /* 推荐档：太阳 */
  .moment-card--recommended > .moment-decor {
    --moment-decor: url("data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 120 120'%3E%3Cg fill='none' stroke='white' stroke-linecap='round' stroke-linejoin='round'%3E%3Ccircle cx='60' cy='60' r='24' stroke-width='4.5'/%3E%3Cpath d='M60 26V8M60 94v18M26 60H8M94 60h18M36 36l-7.8-7.8M84 84l7.8 7.8M84 36l7.8-7.8M36 84l-7.8 7.8' stroke-width='4.5'/%3E%3C/g%3E%3C/svg%3E");
  }

  /* 主理人档：房子，位置更靠内、竖直居中，尺寸按卡高收窄 */
  .moment-card--own > .moment-decor {
    right: -0.35rem;
    width: auto;
    height: min(7rem, 92%);
    aspect-ratio: 160 / 156;
    opacity: .2;
    transform: translateY(-50%) rotate(-2deg);
    --moment-decor: url("data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 160 156'%3E%3Cg fill='none' stroke='white' stroke-width='6' stroke-linecap='round' stroke-linejoin='round'%3E%3Cpath d='M3 75 80 4 157 72'/%3E%3Cpath d='M123 3v38'/%3E%3Cpath d='M18.8 72v69a9 9 0 0 0 9 9h104.4a9 9 0 0 0 9-9V72'/%3E%3Cpath d='M82 75c-9.4-8.6-18-15-18-20.2 0-4.4 3.4-7.8 7.6-7.8 3.5 0 7 2 10.4 5.4 3.4-3.4 6.9-5.4 10.4-5.4 4.2 0 7.6 3.4 7.6 7.8 0 5.2-8.6 11.6-18 20.2Z'/%3E%3Crect x='38' y='79' width='21' height='24' rx='2'/%3E%3Crect x='104' y='79' width='21' height='24' rx='2'/%3E%3Cpath d='M64.7 150V100.9a17.4 17.4 0 0 1 34.8 0V150'/%3E%3C/g%3E%3C/svg%3E");
  }

  .moment-card--own:hover > .moment-decor {
    opacity: .25;
    transform: translateY(-50%) rotate(-2deg) scale(1.05);
  }

  /* 流星画布：铺满卡面，位于光带之上、内容之下 */
  .moment-card > .moment-meteor {
    position: absolute !important;
    inset: 0;
    z-index: 1 !important;
    width: 100%;
    height: 100%;
    pointer-events: none;
  }

  /* 扫光：与友链卡片同参数，45% 宽、-25deg 斜切、3s 线性循环 */
  .moment-card > .moment-sheen {
    position: absolute !important;
    top: 0;
    bottom: 0;
    left: 0;
    z-index: 1 !important;
    width: 45%;
    pointer-events: none;
    background: linear-gradient(90deg,
      transparent 0,
      transparent 20%,
      color-mix(in srgb, var(--moment-accent) 10%, transparent) 35%,
      color-mix(in srgb, var(--moment-accent) 48%, transparent) 50%,
      color-mix(in srgb, var(--moment-accent) 10%, transparent) 65%,
      transparent 80%,
      transparent 100%);
    transform: translate(-80%) skew(-25deg);
    animation: jm-card-sheen 3s linear infinite;
    will-change: transform;
  }

  @keyframes jm-card-sheen {
    from {
      transform: translate(-80%) skew(-25deg);
    }
    to {
      transform: translate(205%) skew(-25deg);
    }
  }

  /* 主理人档扫光：与通用同行程，粉带更紧、峰值更亮 */
  .moment-card--own > .moment-sheen {
    background: linear-gradient(90deg,
      transparent 0,
      transparent 30%,
      color-mix(in srgb, var(--moment-accent) 38%, transparent) 41%,
      color-mix(in srgb, var(--moment-accent) 66%, #fff) 50%,
      color-mix(in srgb, var(--moment-accent) 38%, transparent) 59%,
      transparent 70%,
      transparent 100%);
  }

  html.dark .moment-sheen {
    opacity: .7;
  }

  html.dark .moment-card--own > .moment-sheen {
    opacity: .58;
    background: linear-gradient(90deg,
      transparent 0,
      transparent 28%,
      color-mix(in srgb, var(--moment-accent) 20%, transparent) 40%,
      color-mix(in srgb, var(--moment-accent) 48%, transparent) 50%,
      color-mix(in srgb, var(--moment-accent) 20%, transparent) 60%,
      transparent 72%,
      transparent 100%);
  }

  /* 减少动态：扫光静止，流星只画一帧 */
  @media (prefers-reduced-motion: reduce) {
    .moment-sheen {
      animation: none;
      opacity: 0;
    }
  }

  /* 四档共用的流动光带，颜色跟随卡片主题色 */
  .moment-flow {
    position: absolute !important;
    inset: 0;
    z-index: 1 !important;
    overflow: hidden;
    border-radius: inherit;
    pointer-events: none;
    opacity: 0.46;
    background: linear-gradient(100deg,
      color-mix(in srgb, var(--moment-accent, var(--m-primary)) 42%, #fff) 0%,
      color-mix(in srgb, var(--moment-accent, var(--m-primary)) 22%, #fff) 19%,
      color-mix(in srgb, var(--moment-accent, var(--m-primary)) 10%, #fff) 42%,
      #fff 65%,
      #fff 84%,
      color-mix(in srgb, var(--moment-accent, var(--m-primary)) 34%, #fff) 100%);
    /* 静态底色：原先的 background-position 动画会让每张卡每帧重绘，滚动时开销很大；
       动态光效改由扫光与 canvas 承担 */
    background-size: 100% 100%;
  }

  .moment-card--own .moment-flow {
    opacity: 0.58;
  }

  .moment-card--recommended .moment-flow {
    opacity: 0.62;
  }

  .moment-card--excellent .moment-flow {
    opacity: 0.58;
  }

  .moment-card--normal .moment-flow {
    opacity: 0.34;
  }

  .moment-flow::before {
    position: absolute;
    inset: -70% -45%;
    content: "";
    background:
      radial-gradient(ellipse at 18% 48%,
        color-mix(in srgb, var(--moment-accent, var(--m-primary)) 62%, transparent) 0 6%,
        color-mix(in srgb, var(--moment-accent, var(--m-primary)) 30%, transparent) 17%,
        transparent 37%),
      radial-gradient(ellipse at 49% 45%,
        color-mix(in srgb, var(--moment-accent, var(--m-primary)) 52%, #fff) 0 7%,
        color-mix(in srgb, var(--moment-accent, var(--m-primary)) 26%, transparent) 20%,
        transparent 42%),
      radial-gradient(ellipse at 77% 52%,
        color-mix(in srgb, var(--moment-accent, var(--m-primary)) 34%, transparent) 0 7%,
        color-mix(in srgb, var(--moment-accent, var(--m-primary)) 18%, transparent) 22%,
        transparent 42%);
    filter: blur(9px) saturate(1.22);
    animation: jm-flow-aurora 3.6s cubic-bezier(0.45, 0, 0.55, 1) infinite alternate;
  }

  .moment-flow::after {
    position: absolute;
    top: -60%;
    bottom: -60%;
    left: -58%;
    width: 58%;
    content: "";
    background: linear-gradient(105deg, transparent, rgba(255, 255, 255, 0.03) 23%, rgba(255, 255, 255, 0.1) 43%, rgba(255, 255, 255, 0.24) 50%, rgba(255, 255, 255, 0.1) 59%, transparent 78%);
    filter: blur(7px);
    transform: skew(-14deg);
    animation: jm-flow-shimmer 4.2s cubic-bezier(0.38, 0.05, 0.25, 1) infinite;
  }

  /* 大范围 blur + left 位移动画会让整卡反复布局重绘，滚动时是主要掉帧源，停用这三层 */
  .moment-flow::before,
  .moment-flow::after,
  .moment-flow-silk {
    display: none;
  }

  @keyframes jm-flow-base {
    0% { background-position: 0%; }
    100% { background-position: 100%; }
  }

  @keyframes jm-flow-aurora {
    0% { transform: translate3d(-14%, -2%, 0) scale(1.08) rotate(-2deg); }
    55% { transform: translate3d(4%, 2%, 0) scale(1.16) rotate(1deg); }
    100% { transform: translate3d(16%, -1%, 0) scale(1.1) rotate(-1deg); }
  }

  @keyframes jm-flow-shimmer {
    0% { left: -66%; opacity: 0; }
    13% { opacity: 0.8; }
    58% { opacity: 0.95; }
    82% { opacity: 0.55; }
    100% { left: 122%; opacity: 0; }
  }

  @keyframes jm-flow-silk-move {
    0% { left: -48%; transform: translateY(1px) scaleX(0.85); opacity: 0; }
    15% { opacity: 0.5; }
    48% { opacity: 0.83; }
    100% { left: 118%; transform: translateY(-2px) scaleX(1.18); opacity: 0; }
  }

  .moment-avatar {
    width: 2.9rem;
    height: 2.9rem;
    flex: none;
    overflow: hidden;
    border: 1px solid color-mix(in srgb, var(--m-primary) 15%, var(--m-divider));
    border-radius: 50%;
    background: color-mix(in srgb, var(--m-primary) 8%, var(--m-card));
  }

  .moment-avatar img {
    display: block;
    width: 100%;
    height: 100%;
    object-fit: cover;
  }

  .moment-avatar-fallback {
    display: grid;
    place-items: center;
    width: 100%;
    height: 100%;
    color: var(--m-primary);
    font-weight: 700;
    font-size: 0.95rem;
  }

  /* 头像圆环与友链卡片同为 1px 细描边，只做本档主题色的淡染 */
  .moment-card--own .moment-avatar,
  .moment-card--recommended .moment-avatar,
  .moment-card--excellent .moment-avatar,
  .moment-card--normal .moment-avatar {
    border: 1px solid color-mix(in srgb, var(--moment-accent) 46%, transparent);
    background: color-mix(in srgb, var(--moment-accent) 12%, var(--m-card));
    box-shadow: 0 0 0 2px color-mix(in srgb, var(--moment-accent) 10%, transparent);
  }

  .moment-content {
    min-width: 0;
    flex: 1;
  }

  .moment-title-row {
    display: flex;
    align-items: center;
    gap: 0.35rem;
    min-width: 0;
  }

  .moment-title-row h2 {
    min-width: 0;
    margin: 0;
    overflow: hidden;
    color: var(--m-text);
    font-size: 0.98rem;
    font-weight: 750;
    letter-spacing: -0.01em;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  .moment-title-row svg {
    flex: none;
    color: var(--m-primary);
    opacity: 0;
    transform: translate(-0.2rem, 0.15rem);
    transition: opacity 0.18s, transform 0.18s;
  }

  .moment-card:hover .moment-title-row svg,
  .moment-card:focus-visible .moment-title-row svg {
    opacity: 1;
    transform: translateY(0.15rem);
  }

  .moment-meta {
    display: flex;
    align-items: center;
    flex-wrap: wrap;
    gap: 0.35rem;
    margin: 0.22rem 0 0;
    overflow: hidden;
    color: var(--m-meta);
    font-size: 0.72rem;
    line-height: 1.4;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  .moment-meta > span:first-child {
    overflow: hidden;
    text-overflow: ellipsis;
  }

  /* 徽标颜色跟随所在卡片的主题色（--moment-accent / --moment-ink） */
  .moment-identity-badge {
    --moment-role-accent: var(--moment-accent, var(--m-primary));
    --moment-role-ink: var(--moment-ink, var(--m-primary));
    display: inline-flex;
    align-items: center;
    justify-content: center;
    gap: 0.18rem;
    min-height: 1.05rem;
    padding: 0.08rem 0.42rem;
    border: 1px solid color-mix(in srgb, var(--moment-role-accent) 46%, transparent);
    border-radius: 999px;
    overflow: hidden;
    background-color: color-mix(in srgb, var(--moment-role-accent) 14%, transparent);
    background-image: linear-gradient(112deg, transparent, rgba(255, 255, 255, 0.2) 38%, rgba(255, 255, 255, 0.88) 50%, rgba(255, 255, 255, 0.2) 62%, transparent);
    background-repeat: no-repeat;
    background-size: 220% 100%;
    background-position: 130% 0;
    color: var(--moment-role-ink);
    font-size: 0.62rem;
    font-weight: 800;
    line-height: 1.25;
    letter-spacing: 0.025em;
    white-space: nowrap;
    box-shadow: inset 0 0 0 1px rgba(255, 255, 255, 0.46), 0 0 0.5rem color-mix(in srgb, var(--moment-role-accent) 22%, transparent);
    animation: jm-identity-sweep 7.2s cubic-bezier(0.42, 0, 0.22, 1) infinite;
  }

  .moment-identity-badge svg {
    width: 0.72rem;
    height: 0.72rem;
    flex: none;
  }

  @keyframes jm-identity-sweep {
    0%, 58% { background-position: 130% 0; }
    78%, 100% { background-position: -130% 0; }
  }

  .moment-card--own .moment-title-row h2,
  .moment-card--recommended .moment-title-row h2,
  .moment-card--excellent .moment-title-row h2,
  .moment-card--normal .moment-title-row h2 {
    color: var(--moment-ink);
    text-shadow: 0 0 0.3rem color-mix(in srgb, var(--moment-ink) 30%, transparent);
  }

  .moment-description {
    display: -webkit-box;
    margin: 0.45rem 0 0;
    overflow: hidden;
    color: var(--moment-desc, var(--m-meta));
    font-size: 0.78rem;
    line-height: 1.55;
    -webkit-box-orient: vertical;
    -webkit-line-clamp: 2;
  }

  /* ---------- 空态 / 分页 ---------- */
  .moments-empty {
    display: grid;
    place-items: center;
    gap: 0.5rem;
    padding: 3.5rem 1.5rem;
    text-align: center;
  }

  .moments-empty svg {
    color: var(--m-primary);
    font-size: 2rem;
  }

  .moments-empty h2,
  .moments-empty p {
    margin: 0;
  }

  .moments-empty h2 {
    color: var(--m-text);
    font-size: 1rem;
  }

  .moments-empty p {
    color: var(--m-meta);
    font-size: 0.85rem;
  }

  .moments-pagination {
    display: none;
    align-items: center;
    justify-content: center;
    gap: 0.75rem;
    margin-top: 0.25rem;
  }

  .moments-pagination.is-visible {
    display: flex;
  }

  .moments-pagination button,
  .moments-pagination > span {
    display: inline-flex;
    min-height: 2.25rem;
    align-items: center;
    justify-content: center;
    gap: 0.25rem;
    border: 1px solid color-mix(in srgb, var(--m-primary) 18%, var(--m-divider));
    border-radius: 0.75rem;
    background: color-mix(in srgb, var(--m-card) 90%, transparent);
    color: var(--m-meta);
    font-size: 0.8rem;
    line-height: 1;
  }

  .moments-pagination button {
    padding: 0.55rem 0.75rem;
    cursor: pointer;
    transition: border-color 0.18s, background-color 0.18s, color 0.18s, opacity 0.18s;
  }

  .moments-pagination button:hover:not(:disabled),
  .moments-pagination button:focus-visible {
    border-color: var(--m-primary);
    background: color-mix(in srgb, var(--m-primary) 10%, var(--m-card));
    color: var(--m-primary);
    outline: none;
  }

  .moments-pagination button:disabled {
    cursor: not-allowed;
    opacity: 0.42;
  }

  .moments-pagination > span {
    padding: 0 0.85rem;
    color: var(--m-primary);
    font-weight: 650;
    white-space: nowrap;
  }

  .moments-page-jump {
    display: inline-flex;
    min-height: 2.25rem;
    align-items: center;
    gap: 0.35rem;
    padding: 0.22rem 0.35rem 0.22rem 0.65rem;
    border: 1px solid color-mix(in srgb, var(--m-primary) 18%, var(--m-divider));
    border-radius: 0.75rem;
    background: color-mix(in srgb, var(--m-card) 90%, transparent);
    color: var(--m-meta);
    font-size: 0.78rem;
    line-height: 1;
  }

  .moments-page-jump label {
    white-space: nowrap;
  }

  .moments-page-jump input {
    width: 3.15rem;
    min-height: 1.8rem;
    padding: 0.25rem 0.3rem;
    border: 1px solid color-mix(in srgb, var(--m-primary) 22%, var(--m-divider));
    border-radius: 0.5rem;
    background: var(--m-card);
    color: var(--m-primary);
    font: inherit;
    font-variant-numeric: tabular-nums;
    text-align: center;
    outline: none;
  }

  .moments-page-jump input::placeholder {
    color: color-mix(in srgb, var(--m-meta) 78%, transparent);
  }

  .moments-page-jump input:focus-visible {
    border-color: var(--m-primary);
    box-shadow: 0 0 0 3px color-mix(in srgb, var(--m-primary) 16%, transparent);
  }

  .moments-page-jump input::-webkit-outer-spin-button,
  .moments-page-jump input::-webkit-inner-spin-button {
    margin: 0;
    -webkit-appearance: none;
  }

  .moments-page-jump button {
    min-height: 1.8rem;
    padding: 0.35rem 0.55rem;
    border: 0;
    border-radius: 0.5rem;
    background: color-mix(in srgb, var(--m-primary) 12%, var(--m-card));
    color: var(--m-primary);
    font: inherit;
    cursor: pointer;
  }

  .moments-page-jump button:hover,
  .moments-page-jump button:focus-visible {
    background: var(--m-primary);
    color: #fff;
    outline: none;
  }

  /* ---------- 深色主题 ---------- */
  /* 只改四档主题变量，卡片/光带/徽标/标题复用同一套规则 */
  html.dark .moment-card--own {
    --moment-accent: rgb(255, 59, 74);
    --moment-ink: rgb(255, 120, 130);
    --moment-desc: rgb(226, 170, 175);
    --moment-bg: color-mix(in srgb, rgb(255, 59, 74) 14%, var(--m-card));
    --moment-bg-hover: color-mix(in srgb, rgb(255, 59, 74) 20%, var(--m-card));
    --moment-border: color-mix(in srgb, rgb(255, 59, 74) 40%, var(--m-divider));
    --moment-border-hover: color-mix(in srgb, rgb(255, 59, 74) 48%, var(--m-divider));
  }

  html.dark .moment-card--recommended {
    --moment-accent: rgb(232, 173, 37);
    --moment-ink: rgb(240, 210, 140);
    --moment-desc: rgb(206, 190, 150);
    --moment-bg: color-mix(in srgb, rgb(255, 241, 184) 14%, var(--m-card));
    --moment-bg-hover: color-mix(in srgb, rgb(255, 241, 184) 20%, var(--m-card));
    --moment-border: color-mix(in srgb, rgb(232, 173, 37) 38%, var(--m-divider));
    --moment-border-hover: color-mix(in srgb, rgb(232, 173, 37) 46%, var(--m-divider));
  }

  html.dark .moment-card--excellent {
    --moment-accent: rgb(99, 179, 255);
    --moment-ink: rgb(147, 205, 255);
    --moment-desc: rgb(176, 196, 212);
    --moment-bg: color-mix(in srgb, rgb(99, 179, 255) 16%, var(--m-card));
    --moment-bg-hover: color-mix(in srgb, rgb(99, 179, 255) 22%, var(--m-card));
    --moment-border: color-mix(in srgb, rgb(99, 179, 255) 40%, var(--m-divider));
    --moment-border-hover: color-mix(in srgb, rgb(99, 179, 255) 48%, var(--m-divider));
  }

  html.dark .moment-card--normal {
    --moment-accent: rgb(170, 178, 186);
    --moment-ink: rgb(230, 232, 234);
    --moment-desc: rgb(170, 178, 186);
    --moment-bg: color-mix(in srgb, #fff 6%, var(--m-card));
    --moment-bg-hover: color-mix(in srgb, #fff 10%, var(--m-card));
    --moment-border: color-mix(in srgb, rgb(230, 232, 234) 26%, var(--m-divider));
    --moment-border-hover: color-mix(in srgb, rgb(230, 232, 234) 34%, var(--m-divider));
  }

  html.dark .moments-random-article--own {
    --moment-accent: rgb(255, 59, 74);
    --moment-ink: rgb(255, 120, 130);
    --beam-accent: rgb(255, 59, 74);
  }

  html.dark .moments-random-article--recommended {
    --moment-accent: rgb(232, 173, 37);
    --moment-ink: rgb(240, 210, 140);
    --beam-accent: rgb(232, 173, 37);
  }

  html.dark .moments-random-article--excellent {
    --moment-accent: rgb(99, 179, 255);
    --moment-ink: rgb(147, 205, 255);
    --beam-accent: rgb(99, 179, 255);
  }

  html.dark .moments-random-article--normal {
    --moment-accent: rgb(170, 178, 186);
    --moment-ink: rgb(230, 232, 234);
    --beam-accent: rgb(170, 178, 186);
  }

  html.dark .moment-identity-badge {
    border-color: color-mix(in srgb, var(--moment-role-accent) 42%, transparent);
    background-color: color-mix(in srgb, var(--moment-role-accent) 16%, transparent);
  }

  html.dark .moment-flow {
    opacity: 0.46;
    background: linear-gradient(100deg,
      color-mix(in srgb, var(--moment-accent, var(--m-primary)) 30%, transparent),
      color-mix(in srgb, var(--moment-accent, var(--m-primary)) 16%, transparent) 19%,
      color-mix(in srgb, var(--moment-accent, var(--m-primary)) 9%, transparent) 42%,
      color-mix(in srgb, var(--moment-accent, var(--m-primary)) 22%, transparent) 65%,
      color-mix(in srgb, var(--moment-accent, var(--m-primary)) 14%, transparent) 84%,
      color-mix(in srgb, var(--moment-accent, var(--m-primary)) 30%, transparent) 100%);
    background-size: 360% 100%;
  }

  /* ---------- 窄屏 ---------- */
  /* 768 起显示左栏；1280 起再显示右栏，与分类/归档页一致 */
  @media (min-width: 768px) {
    .moments-page {
      grid-template-columns: var(--ui-aside-width) minmax(0, 1fr);
    }

    .moments-aside {
      display: grid;
    }
  }

  @media (min-width: 1280px) {
    .moments-page {
      grid-template-columns: var(--ui-aside-width) minmax(0, 1fr) var(--ui-aside-width);
    }

    .moments-side {
      display: grid;
    }
  }

  @media (max-width: 760px) {
    .moments-page {
      width: 100%;
      padding: var(--ui-page-top-banner) var(--ui-page-gutter) var(--ui-page-bottom);
    }

    .moments-shell {
      padding: 18px 16px;
      border-radius: 14px;
    }

    .moments-header {
      gap: 1rem;
    }

    .moments-heading {
      align-items: flex-start;
    }

    .moments-heading p {
      font-size: 0.82rem;
    }

    .moments-note {
      align-items: flex-start;
    }

    .moments-grid {
      grid-template-columns: 1fr;
      margin: 0.85rem 0;
    }

    .moments-random-article {
      grid-template-columns: auto minmax(0, 1fr) auto;
      gap: 0.55rem;
      padding: 1rem 0.6rem 0.6rem;
    }

    .moments-pagination {
      gap: 0.5rem;
    }

    .moments-pagination button span {
      display: none;
    }

    .moments-pagination button {
      width: 2.25rem;
      padding: 0.5rem;
    }

    .moments-pagination > span {
      padding-inline: 0.65rem;
      font-size: 0.75rem;
    }

    .moments-page-jump {
      order: 3;
      flex: 100%;
      justify-content: center;
      padding-inline: 0.45rem;
    }

    .moments-page-jump label {
      display: none;
    }

    .moments-page-jump > span {
      min-height: 0;
      padding: 0;
      border: 0;
      background: none;
      color: var(--m-meta);
    }

    .moments-page-jump button {
      width: auto;
      padding-inline: 0.65rem;
    }
  }

  @media (prefers-reduced-motion: reduce) {
    .moments-random-article::after,
    .moments-random-article__noise,
    .moments-random-article__sheen,
    .moments-random-article__countdown,
    .moment-flow,
    .moment-flow::before,
    .moment-flow::after,
    .moment-flow-silk,
    .moment-identity-badge {
      animation: none;
    }
  }
</style>
