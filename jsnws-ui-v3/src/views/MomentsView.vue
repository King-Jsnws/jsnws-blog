<template>
  <div>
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
             :class="[{ 'moment-card--recommended': item.role === 'recommended', 'moment-card--own': item.role === 'own' }]"
             :aria-label="item.title + '，来自 ' + item.friendTitle">
            <span v-if="item.role" class="moment-flow" aria-hidden="true">
              <span class="moment-flow-silk"></span>
            </span>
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
                  {{ item.role === 'own' ? '本站主理人' : '推荐友链' }}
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
  </div>
</template>

<script>
  import MyAside from '../components/common/MyAside.vue'
  import ArchiveSidebar from '../components/common/ArchiveSidebar.vue'

  export default {
    name: 'MomentsView',
    components: {
      MyAside,
      ArchiveSidebar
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
        if (!this.random || !this.random.role) {
          return ''
        }
        return this.random.role === 'own' ? '本站主理人' : '推荐友链'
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
    mounted() {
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
    },
    methods: {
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
        this.$router.push({path: '/archive', query: {category: sort.sortName}})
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
    padding: var(--ui-page-top) var(--ui-page-gutter) var(--ui-page-bottom);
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
    color: var(--m-text);
    font-size: 0.88rem;
    font-weight: 780;
    transition: color 0.18s;
  }

  .moments-random-article__link:hover strong {
    color: var(--m-primary);
  }

  .moments-random-article--recommended {
    --beam-accent: #e0a313;
  }

  .moments-random-article--recommended .moments-random-article__link strong {
    color: #e0a313;
    text-shadow: 0 0 0.3rem rgba(224, 163, 19, 0.26);
  }

  .moments-random-article--own {
    --beam-accent: #149ed8;
  }

  .moments-random-article--own .moments-random-article__link strong {
    color: #149ed8;
    text-shadow: 0 0 0.3rem rgba(20, 158, 216, 0.24);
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

  .moment-card--recommended {
    overflow: hidden;
    border-color: color-mix(in srgb, #e9bd51 42%, var(--m-divider));
    background: color-mix(in srgb, #fff9df 78%, var(--m-card));
    box-shadow: 0 0.28rem 0.9rem rgba(231, 184, 62, 0.14);
  }

  .moment-card--recommended:hover {
    border-color: color-mix(in srgb, #dfa92e 62%, var(--m-divider));
    background: color-mix(in srgb, #fff5c6 82%, var(--m-card));
    box-shadow: 0 0.45rem 1.15rem rgba(231, 184, 62, 0.2);
  }

  .moment-card--own {
    overflow: hidden;
    border-color: color-mix(in srgb, #1dbde8 34%, var(--m-divider));
    background: color-mix(in srgb, #effaff 78%, var(--m-card));
    box-shadow: 0 0.28rem 0.9rem rgba(29, 189, 232, 0.12);
  }

  .moment-card--own:hover {
    border-color: color-mix(in srgb, #1dbde8 58%, var(--m-divider));
    background: color-mix(in srgb, #d2f1ff 68%, var(--m-card));
    box-shadow: 0 0.45rem 1.15rem rgba(29, 189, 232, 0.18);
  }

  .moment-card > *:not(.moment-flow) {
    position: relative;
    z-index: 2;
  }

  /* 推荐 / 主理人卡片的流动光带 */
  .moment-flow {
    position: absolute !important;
    inset: 0;
    z-index: 1 !important;
    overflow: hidden;
    border-radius: inherit;
    pointer-events: none;
    opacity: 0.46;
    background: linear-gradient(100deg, #a9dcff 0%, #c8ebff 19%, #e1f4ff 42%, #f3fbff 65%, #fff 84%, #8ed0ff 100%);
    background-size: 240% 100%;
    animation: jm-flow-base 4.8s ease-in-out infinite alternate;
  }

  .moment-card--recommended .moment-flow {
    opacity: 0.62;
    background: linear-gradient(100deg, #ffe18a, #ffedac 19%, #fff4c8, #fffbe6 65%, #fff 84%, #ffe39b);
    background-size: 360% 100%;
  }

  .moment-card--own .moment-flow {
    opacity: 0.58;
    background: linear-gradient(100deg, #94d5ff, #b5e5ff 19%, #dbf3ff, #f4fbff 65%, #fff 84%, #a0ddff);
    background-size: 360% 100%;
  }

  .moment-flow::before {
    position: absolute;
    inset: -70% -45%;
    content: "";
    background:
      radial-gradient(ellipse at 18% 48%, rgba(180, 220, 255, 0.72) 0 6%, rgba(180, 220, 255, 0.38) 17%, transparent 37%),
      radial-gradient(ellipse at 49% 45%, rgba(210, 230, 255, 0.76) 0 7%, rgba(210, 230, 255, 0.35) 20%, transparent 42%),
      radial-gradient(ellipse at 77% 52%, rgba(200, 240, 255, 0.7) 0 7%, rgba(200, 240, 255, 0.31) 22%, transparent 42%);
    filter: blur(9px) saturate(1.22);
    animation: jm-flow-aurora 3.6s cubic-bezier(0.45, 0, 0.55, 1) infinite alternate;
  }

  .moment-card--recommended .moment-flow::before {
    background:
      radial-gradient(at 18% 48%, rgba(255, 209, 67, 0.55) 0 6%, rgba(255, 221, 109, 0.22) 17%, transparent 37%),
      radial-gradient(at 49% 45%, rgba(255, 231, 142, 0.76) 0 7%, rgba(255, 222, 110, 0.28) 20%, transparent 42%),
      radial-gradient(at 77% 52%, rgba(255, 244, 194, 0.68) 0 7%, rgba(255, 235, 159, 0.24) 22%, transparent 42%);
  }

  .moment-card--own .moment-flow::before {
    background:
      radial-gradient(at 18% 48%, rgba(82, 184, 255, 0.55) 0 6%, rgba(82, 184, 255, 0.22) 17%, transparent 37%),
      radial-gradient(at 49% 45%, rgba(180, 210, 255, 0.76) 0 7%, rgba(175, 205, 255, 0.28) 20%, transparent 42%),
      radial-gradient(at 77% 52%, rgba(183, 235, 255, 0.58) 0 7%, rgba(151, 220, 255, 0.22) 22%, transparent 42%);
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

  .moment-flow-silk {
    position: absolute;
    top: 3px;
    left: -45%;
    z-index: 2;
    width: 46%;
    height: 22px;
    border-radius: 50%;
    background: radial-gradient(rgba(255, 255, 255, 0.3), rgba(210, 219, 255, 0.15) 25%, transparent 68%);
    filter: blur(4px);
    opacity: 0.75;
    animation: jm-flow-silk-move 4.1s ease-in-out infinite;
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

  .moment-card--recommended .moment-avatar {
    border: 2px solid #f0bd32;
    background: #fff3b8;
    box-shadow: 0 0 0 3px rgba(247, 214, 107, 0.34), 0 0.35rem 0.9rem rgba(229, 174, 34, 0.24);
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

  .moment-identity-badge {
    --moment-role-accent: var(--m-primary);
    --moment-role-soft: color-mix(in srgb, var(--m-primary) 18%, var(--m-card));
    --moment-role-ink: var(--m-primary);
    display: inline-flex;
    align-items: center;
    justify-content: center;
    gap: 0.18rem;
    min-height: 1.05rem;
    padding: 0.08rem 0.42rem;
    border: 1px solid color-mix(in srgb, var(--moment-role-accent) 54%, transparent);
    border-radius: 999px;
    overflow: hidden;
    background-color: color-mix(in srgb, var(--moment-role-soft) 82%, var(--m-card));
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

  .moment-identity-badge--recommended {
    --moment-role-accent: #f4bb2e;
    --moment-role-soft: #fff0a2;
    --moment-role-ink: #d99808;
  }

  .moment-identity-badge--own {
    --moment-role-accent: #1dbde8;
    --moment-role-soft: #c6f3ff;
    --moment-role-ink: #109bd2;
  }

  @keyframes jm-identity-sweep {
    0%, 58% { background-position: 130% 0; }
    78%, 100% { background-position: -130% 0; }
  }

  .moment-card--recommended .moment-title-row h2 {
    color: #e0a313;
    text-shadow: 0 0 0.3rem rgba(224, 163, 19, 0.26);
  }

  .moment-card--own .moment-title-row h2 {
    color: #149ed8;
    text-shadow: 0 0 0.3rem rgba(20, 158, 216, 0.24);
  }

  .moment-description {
    display: -webkit-box;
    margin: 0.45rem 0 0;
    overflow: hidden;
    color: var(--m-meta);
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
  html.dark .moment-card--recommended {
    border-color: color-mix(in srgb, #e9bd51 32%, var(--m-divider));
    background: color-mix(in srgb, #7a5714 18%, var(--m-card));
  }

  html.dark .moment-card--own {
    border-color: color-mix(in srgb, #1dbde8 34%, var(--m-divider));
    background: color-mix(in srgb, #11627d 18%, var(--m-card));
  }

  html.dark .moment-card--recommended .moment-flow {
    opacity: 0.46;
    background: linear-gradient(100deg, #5b4818, #75602a 19%, #9a8240, #c3ae70 65%, #e3d39a 84%, #725a20);
    background-size: 360% 100%;
  }

  html.dark .moment-card--own .moment-flow {
    opacity: 0.42;
    background: linear-gradient(100deg, #1b4c6d, #266b91 19%, #438db0, #70b8d3 65%, #b5e7f4 84%, #245f84);
    background-size: 360% 100%;
  }

  html.dark .moment-identity-badge--recommended {
    --moment-role-ink: #f7d36f;
    --moment-role-soft: #5a4518;
    --moment-role-accent: #e5b83c;
  }

  html.dark .moment-identity-badge--own {
    --moment-role-ink: #79dcfa;
    --moment-role-soft: #174765;
    --moment-role-accent: #55c9f2;
  }

  html.dark .moment-card--recommended .moment-title-row h2 {
    color: #f7d36f;
  }

  html.dark .moment-card--own .moment-title-row h2 {
    color: #79dcfa;
  }

  html.dark .moments-random-article--recommended .moments-random-article__link strong {
    color: #f7d36f;
  }

  html.dark .moments-random-article--own .moments-random-article__link strong {
    color: #79dcfa;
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
      padding: 72px 8px 40px;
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
