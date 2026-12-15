<template>
  <div>
    <!-- 两句诗：与归档页、分类页共用同一组件 -->
    <div class="my-animation-slide-top">
      <TwoPoem :isHitokoto="false"></TwoPoem>
    </div>
    <div class="subscribe-page my-animation-slide-bottom">
      <aside class="subscribe-aside">
        <MyAside hide-calendar
                 @selectSort="selectSort"
                 @selectArticle="selectArticle"></MyAside>
      </aside>

      <main class="subscribe-main">
        <h1 class="sr-only">{{ config.pageTitle }}</h1>

        <!-- 页面标题与说明 -->
        <section class="subscribe-hero">
          <div class="hero-icon" aria-hidden="true">
            <svg v-if="kind === 'atom'" viewBox="0 0 640 640" fill="currentColor">
              <path d="M320 462.8c-11.8 5.1-23.4 9.7-34.9 13.5c16.7 33.8 31 35.7 34.9 35.7s18.1-1.9 34.9-35.7c-11.4-3.9-23.1-8.4-34.9-13.5M510 320c33 45.2 44.3 90.9 23.6 128c-20.2 36.3-62.5 49.3-115.2 43.2c-22 52.1-55.7 84.8-98.4 84.8s-76.4-32.7-98.4-84.8c-52.7 6.1-95-6.9-115.2-43.2c-20.7-37.1-9.4-82.8 23.6-128c-33-45.2-44.3-90.9-23.6-128c20.2-36.3 62.5-49.3 115.2-43.2C243.6 96.7 277.2 64 320 64s76.4 32.7 98.4 84.8c52.7-6.1 95 6.8 115.2 43.2c20.7 37.1 9.4 82.8-23.6 128m-65.8 67.4c-1.7 14.2-3.9 28-6.7 41.2c31.8 1.4 38.6-8.7 40.2-11.7c2.3-4.2 7-17.9-11.9-48.1q-10.2 9.45-21.6 18.6m-6.7-175.9c2.8 13.1 5 26.9 6.7 41.2q11.4 9.15 21.6 18.6c18.9-30.2 14.2-44 11.9-48.1c-1.6-2.9-8.4-13-40.2-11.7m-82.6-47.8c-16.8-33.8-31-35.7-34.9-35.7s-18.1 1.9-34.9 35.7c11.4 3.9 23.1 8.4 34.9 13.5c11.8-5.1 23.4-9.7 34.9-13.5m-159 88.9c1.7-14.3 3.9-28 6.7-41.2c-31.8-1.4-38.6 8.7-40.2 11.7c-2.3 4.2-7 17.9 11.9 48.1q10.2-9.45 21.6-18.6m-21.7 116.2c-18.9 30.2-14.2 44-11.9 48.1c1.6 2.9 8.4 13 40.2 11.7c-2.8-13.1-5-26.9-6.7-41.2q-11.4-9.15-21.6-18.6M400 320c0-44.2-35.8-80-80-80s-80 35.8-80 80s35.8 80 80 80s80-35.8 80-80m-80-32c17.7 0 32 14.3 32 32s-14.3 32-32 32s-32-14.3-32-32s14.3-32 32-32"/>
            </svg>
            <svg v-else viewBox="0 0 24 24" fill="currentColor">
              <path d="M3.588 20.413Q3 19.825 3 19t.588-1.412T5 17t1.413.588T7 19t-.587 1.413T5 21t-1.412-.587M18.5 21q-.65 0-1.088-.475T16.9 19.4q-.275-2.425-1.312-4.537T12.9 11.1T9.138 8.413T4.6 7.1q-.65-.075-1.125-.512T3 5.5t.45-1.062t1.075-.363q3.075.275 5.763 1.563t4.737 3.337t3.338 4.738t1.562 5.762q.05.625-.363 1.075T18.5 21m-6 0q-.625 0-1.075-.437T10.85 19.5q-.225-1.225-.787-2.262T8.65 15.35t-1.888-1.412T4.5 13.15q-.625-.125-1.062-.575T3 11.5q0-.65.45-1.075t1.075-.325q1.825.25 3.413 1.063t2.837 2.062t2.063 2.838t1.062 3.412q.1.625-.325 1.075T12.5 21"/>
            </svg>
          </div>
          <h2 class="hero-title">{{ config.heroTitle }}</h2>
          <p class="hero-desc">{{ config.heroDesc }}</p>
        </section>

        <!-- 订阅源条目：名称 / 格式标识 / 地址 / 复制 -->
        <section class="subscribe-card feed-card">
          <div class="feed-item">
            <div class="feed-head">
              <span class="feed-icon" aria-hidden="true">
                <svg viewBox="0 0 24 24" fill="currentColor">
                  <path d="M11 17H7q-2.075 0-3.537-1.463T2 12t1.463-3.537T7 7h4v2H7q-1.25 0-2.125.875T4 12t.875 2.125T7 15h4zm-3-4v-2h8v2zm5 4v-2h4q1.25 0 2.125-.875T20 12t-.875-2.125T17 9h-4V7h4q2.075 0 3.538 1.463T22 12t-1.463 3.538T17 17z"/>
                </svg>
              </span>
              <div class="feed-copy">
                <div class="feed-title-row">
                  <h3 class="feed-name">{{ config.linkTitle }}</h3>
                  <span class="feed-format">{{ config.format }}</span>
                </div>
                <p class="feed-desc">{{ config.linkDesc }}</p>
              </div>
            </div>

            <div class="feed-actions">
              <a class="feed-url"
                 :href="feedUrl"
                 target="_blank"
                 rel="noopener">{{ feedUrl }}</a>
              <button type="button"
                      class="copy-btn"
                      :class="{ 'is-copied': copied }"
                      :aria-label="'复制' + config.pageTitle + '链接'"
                      @click="copyLink">
                <svg v-if="!copied" class="btn-icon" viewBox="0 0 24 24" fill="none"
                     stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                  <rect x="9" y="9" width="11" height="11" rx="2"></rect>
                  <path d="M5 15V6a2 2 0 0 1 2-2h9"></path>
                </svg>
                <svg v-else class="btn-icon" viewBox="0 0 24 24" fill="none"
                     stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                  <path d="M20 6 9 17l-5-5"></path>
                </svg>
                <span>{{ copied ? '已复制' : '复制链接' }}</span>
              </button>
            </div>
          </div>
        </section>

        <!-- 最新文章：内容直接读取对应订阅源 -->
        <section class="subscribe-card latest-card">
          <h2 class="card-title">
            <svg viewBox="0 0 24 24" fill="currentColor" aria-hidden="true">
              <path d="M5 21q-.825 0-1.412-.587T3 19V5q0-.825.588-1.412T5 3h14q.825 0 1.413.588T21 5v14q0 .825-.587 1.413T19 21zm2-4h7v-2H7zm0-4h10v-2H7zm0-4h10V7H7z"/>
            </svg>
            <span>最新文章</span>
          </h2>

          <p v-if="loading" class="feed-state">正在读取订阅源…</p>
          <p v-else-if="error" class="feed-state">
            {{ error }}
            <a :href="feedUrl" target="_blank" rel="noopener">直接访问订阅源</a>
          </p>
          <p v-else-if="!latest.length" class="feed-state">订阅源里还没有文章。</p>
          <div v-else class="latest-list">
            <article v-for="item in latest" :key="item.link || item.title" class="latest-item">
              <h3 class="latest-title">
                <router-link v-if="isInternal(item.link)"
                             class="latest-link"
                             :to="articlePath(item.link)">{{ item.title }}</router-link>
                <a v-else
                   class="latest-link"
                   :href="item.link"
                   target="_blank"
                   rel="noopener">{{ item.title }}</a>
              </h3>
              <p v-if="item.summary" class="latest-summary">{{ item.summary }}</p>
              <div class="latest-meta">
                <time v-if="item.dateText" class="latest-date" :datetime="item.dateRaw">{{ item.dateText }}</time>
              </div>
            </article>
          </div>
        </section>

        <!-- 格式说明 -->
        <section class="subscribe-card about-card">
          <h2 class="card-title">
            <svg viewBox="0 0 24 24" fill="currentColor" aria-hidden="true">
              <path d="M12.838 17.638q.362-.363.362-.888t-.362-.888t-.888-.362t-.887.363t-.363.887t.363.888t.887.362t.888-.363M11.05 14.15h1.85q0-.825.188-1.3t1.062-1.3q.65-.65 1.025-1.238T15.55 8.9q0-1.4-1.025-2.15T12.1 6q-1.425 0-2.312.75T8.55 8.55l1.65.65q.125-.45.563-.975T12.1 7.7q.8 0 1.2.438t.4.962q0 .5-.3.938t-.75.812q-1.1.975-1.35 1.475t-.25 1.825M12 22q-2.075 0-3.9-.787t-3.175-2.138T2.788 15.9T2 12t.788-3.9t2.137-3.175T8.1 2.788T12 2t3.9.788t3.175 2.137T21.213 8.1T22 12t-.788 3.9t-2.137 3.175t-3.175 2.138T12 22m0-2q3.35 0 5.675-2.325T20 12t-2.325-5.675T12 4T6.325 6.325T4 12t2.325 5.675T12 20m0-8"/>
            </svg>
            <span>{{ config.aboutTitle }}</span>
          </h2>
          <p class="about-text">{{ config.aboutIntro }}</p>
          <ul class="about-list">
            <li v-for="line in config.aboutPoints" :key="line">{{ line }}</li>
          </ul>
          <p v-if="config.aboutOutro" class="about-text about-outro">{{ config.aboutOutro }}</p>
          <div class="about-footer">
            <span>{{ config.crossText }}</span>
            <router-link class="about-cross" :to="config.crossTo">
              <span>{{ config.crossLabel }}</span>
              <span aria-hidden="true">→</span>
            </router-link>
          </div>
        </section>
      </main>

      <aside class="subscribe-side">
        <ArchiveSidebar></ArchiveSidebar>
      </aside>
    </div>

    <MyFooter></MyFooter>
  </div>
</template>

<script>
  import MyAside from '../components/common/MyAside.vue'
  import ArchiveSidebar from '../components/common/ArchiveSidebar.vue'
  import MyFooter from '../components/common/MyFooter.vue'
  import TwoPoem from '../components/common/TwoPoem.vue'

  // 两种订阅格式共用同一套页面结构，仅文案、图标与 feed 文件名不同
  const FEED_CONFIG = {
    rss: {
      pageTitle: 'RSS 订阅',
      heroTitle: 'RSS 订阅',
      heroDesc: '通过 RSS 订阅，第一时间获取最新文章和动态',
      linkTitle: 'RSS 链接',
      linkDesc: '复制链接到你的 RSS 阅读器',
      format: 'RSS 2.0',
      fileName: 'rss.xml',
      aboutTitle: '什么是 RSS？',
      aboutIntro: 'RSS（Really Simple Syndication）是一种用于发布经常更新内容的标准格式。通过 RSS，你可以：',
      aboutPoints: [
        '及时获取网站最新内容，无需手动访问',
        '在一个地方管理多个网站的订阅',
        '避免错过重要更新和文章',
        '享受无广告的纯净阅读体验'
      ],
      aboutOutro: '推荐使用 Feedly、Inoreader 或其他 RSS 阅读器来订阅本站。',
      crossText: '想要订阅新一代 Atom 1.0 格式？',
      crossLabel: '前往 Atom 订阅页面',
      crossTo: '/atom'
    },
    atom: {
      pageTitle: 'Atom 订阅',
      heroTitle: 'Atom 订阅',
      heroDesc: '通过 Atom 订阅，第一时间获取最新文章和动态',
      linkTitle: 'Atom 链接',
      linkDesc: '复制链接到你的 Atom 阅读器',
      format: 'ATOM 1.0',
      fileName: 'atom.xml',
      aboutTitle: '关于 Atom 订阅',
      aboutIntro: 'Atom（RFC 4287）是专为网络内容聚合设计的新一代规范，相比传统 RSS 具备更严谨的结构、标准化的 ISO 8601 时区时间与完善的内容类型支持。',
      aboutPoints: [
        '及时获取博客最新文章与更新动态，无需手动刷新网页',
        '广泛兼容现代 RSS / Feed 阅读器（如 Feedly、Inoreader、Follow、NetNewsWire 等）',
        '无算法干扰与广告推荐，专注纯粹的高质量阅读体验'
      ],
      aboutOutro: '',
      crossText: '想要订阅传统 RSS 2.0 格式？',
      crossLabel: '前往 RSS 订阅页面',
      crossTo: '/rss'
    }
  }

  export default {
    name: 'SubscribeView',
    components: {
      MyAside,
      ArchiveSidebar,
      MyFooter,
      TwoPoem
    },
    data() {
      return {
        latest: [],
        loading: true,
        error: '',
        copied: false,
        copyTimer: null,
        loadToken: 0
      }
    },
    computed: {
      kind() {
        return this.$route.meta && this.$route.meta.feed === 'atom' ? 'atom' : 'rss'
      },
      config() {
        return FEED_CONFIG[this.kind]
      },
      // 对外展示与复制的地址：正式域名的根路径 feed
      feedUrl() {
        return window.location.origin + '/' + this.config.fileName
      },
      // 页面读取 feed 内容走接口前缀，开发环境与线上 nginx 反代都能命中后端
      requestUrl() {
        return this.$constant.baseURL + '/' + this.config.fileName
      }
    },
    watch: {
      // /rss 与 /atom 复用同一组件，切换时重新读取对应订阅源并重播进场动画
      kind() {
        this.loadFeed()
        this.replayPageAnimation()
      }
    },
    created() {
      this.loadFeed()
    },
    beforeUnmount() {
      clearTimeout(this.copyTimer)
    },
    methods: {
      loadFeed() {
        const token = ++this.loadToken
        this.loading = true
        this.error = ''
        this.latest = []
        fetch(this.requestUrl, {
          cache: 'no-cache',
          headers: {Accept: 'application/xml, text/xml, */*'}
        })
          .then((response) => {
            if (!response.ok) {
              throw new Error('HTTP ' + response.status)
            }
            return response.text()
          })
          .then((text) => {
            if (token !== this.loadToken) {
              return
            }
            this.latest = this.parseFeed(text).slice(0, 6)
          })
          .catch(() => {
            if (token === this.loadToken) {
              this.error = '订阅源暂时无法读取，请稍后重试。'
            }
          })
          .finally(() => {
            if (token === this.loadToken) {
              this.loading = false
            }
          })
      },
      // 同一组件实例切换 /rss 与 /atom 时，CSS 动画不会自动重播：
      // 先清空 animation 并强制回流，再恢复类名对应的动画，实现稳定重播。
      replayPageAnimation() {
        this.$nextTick(() => {
          const root = this.$el
          if (!root || !root.querySelectorAll) {
            return
          }
          const nodes = root.querySelectorAll('.my-animation-slide-top, .my-animation-slide-bottom')
          nodes.forEach((node) => {
            node.style.animation = 'none'
            // 读取布局属性触发回流，确保浏览器把动画当作一次全新播放
            void node.offsetWidth
            node.style.animation = ''
          })
        })
      },
      parseFeed(text) {
        const doc = new DOMParser().parseFromString(text, 'application/xml')
        if (doc.getElementsByTagName('parsererror').length) {
          throw new Error('invalid feed')
        }
        const isAtom = this.kind === 'atom'
        const nodes = doc.getElementsByTagName(isAtom ? 'entry' : 'item')
        const list = []
        for (let index = 0; index < nodes.length; index += 1) {
          const node = nodes[index]
          const title = this.childText(node, 'title')
          if (!title) {
            continue
          }
          const rawDate = this.childText(node, isAtom ? 'published' : 'pubDate') ||
            this.childText(node, isAtom ? 'updated' : 'pubDate')
          list.push({
            title,
            link: isAtom ? this.atomLink(node) : this.childText(node, 'link'),
            summary: this.cleanText(this.childText(node, isAtom ? 'summary' : 'description')),
            dateRaw: rawDate,
            dateText: this.formatDate(rawDate)
          })
        }
        return list
      },
      childText(node, tagName) {
        const el = node.getElementsByTagName(tagName)[0]
        return el ? (el.textContent || '').trim() : ''
      },
      atomLink(node) {
        const links = node.getElementsByTagName('link')
        for (let index = 0; index < links.length; index += 1) {
          if (links[index].getAttribute('rel') === 'alternate') {
            return links[index].getAttribute('href') || ''
          }
        }
        return links.length ? (links[0].getAttribute('href') || '') : ''
      },
      // 订阅源摘要已是纯文本，这里只做兜底去标签与空白压缩
      cleanText(value) {
        return String(value || '')
          .replace(/<[^>]*>/g, ' ')
          .replace(/\s+/g, ' ')
          .trim()
      },
      formatDate(value) {
        if (!value) {
          return ''
        }
        const date = new Date(value)
        if (Number.isNaN(date.getTime())) {
          return String(value).slice(0, 10)
        }
        const pad = (num) => String(num).padStart(2, '0')
        return date.getFullYear() + '-' + pad(date.getMonth() + 1) + '-' + pad(date.getDate())
      },
      isInternal(link) {
        if (!link) {
          return false
        }
        try {
          return new URL(link, window.location.origin).host === window.location.host
        } catch (e) {
          return false
        }
      },
      articlePath(link) {
        try {
          const url = new URL(link, window.location.origin)
          return url.pathname + url.search
        } catch (e) {
          return link
        }
      },
      copyLink() {
        this.writeClipboard(this.feedUrl)
          .then(() => {
            this.copied = true
            clearTimeout(this.copyTimer)
            this.copyTimer = setTimeout(() => {
              this.copied = false
            }, 2000)
          })
          .catch(() => {
            window.prompt('复制失败，请手动复制链接', this.feedUrl)
          })
      },
      writeClipboard(text) {
        if (navigator.clipboard && window.isSecureContext) {
          // 浏览器拒绝剪贴板权限时退回 execCommand，保证按钮始终能复制
          return navigator.clipboard.writeText(text).catch(() => this.execCommandCopy(text))
        }
        return this.execCommandCopy(text)
      },
      execCommandCopy(text) {
        return new Promise((resolve, reject) => {
          const input = document.createElement('textarea')
          input.value = text
          input.setAttribute('readonly', '')
          input.style.position = 'fixed'
          input.style.top = '-9999px'
          document.body.appendChild(input)
          input.select()
          try {
            if (document.execCommand('copy')) {
              resolve()
            } else {
              reject(new Error('copy failed'))
            }
          } catch (e) {
            reject(e)
          } finally {
            document.body.removeChild(input)
          }
        })
      },
      selectSort(sort) {
        this.$router.push({name: 'category', params: {slug: sort.slug || String(sort.id)}})
      },
      selectArticle(articleSearch) {
        if (!this.$common.isEmpty(articleSearch)) {
          this.$router.push({path: '/'})
        }
      }
    }
  }
</script>

<style scoped>
  /* 外层与归档页同一套栅格：单列 / 左 + 主 / 左 + 主 + 右，宽度与内边距沿用统一外壳变量 */
  .subscribe-page {
    display: grid;
    grid-template-columns: minmax(0, 1fr);
    gap: var(--ui-page-gap);
    align-items: start;
    width: var(--ui-page-inline);
    max-width: var(--ui-page-width);
    margin: 0 auto;
    padding: var(--ui-page-top-banner) var(--ui-page-gutter) var(--ui-page-bottom);
    background: var(--ui-page-bg);
    /* 文字层级与分隔线：跟随主题变量，深浅色自动切换 */
    --sub-90: var(--fontColor);
    --sub-75: color-mix(in oklab, var(--fontColor) 75%, transparent);
    --sub-60: color-mix(in oklab, var(--fontColor) 60%, transparent);
    --sub-line: var(--cardBorder);
  }

  .subscribe-aside,
  .subscribe-side {
    display: none;
    min-width: 0;
  }

  .subscribe-main {
    display: grid;
    grid-template-columns: minmax(0, 1fr);
    gap: var(--space-5);
    min-width: 0;
  }

  .sr-only {
    position: absolute;
    width: 1px;
    height: 1px;
    padding: 0;
    margin: -1px;
    overflow: hidden;
    clip: rect(0, 0, 0, 0);
    white-space: nowrap;
    border: 0;
  }

  /* 卡片外壳：与归档页卡片同一套描边、圆角、底色与阴影 */
  .subscribe-hero,
  .subscribe-card {
    border: 1px solid var(--sub-line);
    border-radius: var(--ui-card-radius);
    background: var(--ui-card-bg);
    box-shadow: var(--ui-card-shadow);
  }

  .subscribe-hero {
    padding: var(--ui-card-padding-y) var(--ui-card-padding-x);
    text-align: center;
  }

  .hero-icon {
    display: flex;
    align-items: center;
    justify-content: center;
    width: 64px;
    height: 64px;
    margin: 0 auto 16px;
    border-radius: 16px;
    background: var(--themeBackground);
    color: #ffffff;
    box-shadow: 0 1px 3px rgba(15, 23, 42, 0.16);
  }

  .hero-icon svg {
    width: 2.6rem;
    height: 2.6rem;
  }

  .hero-title {
    margin: 0 0 12px;
    color: var(--themeBackground);
    font-size: var(--text-xl);
    line-height: var(--leading-xl);
    font-weight: 700;
  }

  .hero-desc {
    max-width: 42rem;
    margin: 0 auto;
    color: var(--sub-75);
    font-size: var(--text-md);
    line-height: var(--leading-md);
  }

  .subscribe-card {
    padding: var(--ui-card-padding-y) var(--ui-card-padding-x);
  }

  /* 订阅源条目：左侧名称与说明，右侧地址与复制按钮 */
  .feed-item {
    display: flex;
    flex-direction: column;
    gap: 16px;
  }

  .feed-head {
    display: flex;
    align-items: center;
    min-width: 0;
  }

  .feed-icon {
    display: flex;
    align-items: center;
    justify-content: center;
    flex: none;
    width: 48px;
    height: 48px;
    margin-right: 16px;
    border-radius: 12px;
    background: var(--themeBackground);
    color: #ffffff;
  }

  .feed-icon svg {
    width: 24px;
    height: 24px;
  }

  .feed-copy {
    min-width: 0;
  }

  .feed-title-row {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: 8px;
    margin-bottom: 4px;
  }

  .feed-name {
    margin: 0;
    color: var(--sub-90);
    font-size: var(--text-md);
    line-height: 1.4;
    font-weight: 600;
  }

  .feed-format {
    display: inline-flex;
    align-items: center;
    height: 20px;
    padding: 0 8px;
    border: 1px solid color-mix(in oklab, var(--themeBackground) 28%, transparent);
    border-radius: var(--radius-pill);
    background: color-mix(in oklab, var(--themeBackground) 12%, transparent);
    color: var(--themeBackground);
    font-size: var(--text-xs);
    line-height: var(--leading-xs);
    font-weight: 700;
    letter-spacing: 0.04em;
  }

  .feed-desc {
    margin: 0;
    color: var(--sub-75);
    font-size: var(--text-sm);
    line-height: var(--leading-sm);
  }

  .feed-actions {
    display: flex;
    flex-direction: column;
    align-items: stretch;
    gap: 12px;
    min-width: 0;
  }

  .feed-url {
    display: block;
    padding: 8px 12px;
    border: 1px solid var(--sub-line);
    border-radius: 8px;
    background: var(--subtleBg);
    color: var(--sub-75);
    font-family: ui-monospace, SFMono-Regular, Menlo, Consolas, "Liberation Mono", monospace;
    font-size: var(--text-sm);
    line-height: 20px;
    text-decoration: none;
    overflow-wrap: anywhere;
    word-break: break-all;
    transition: border-color 0.2s ease, color 0.2s ease;
  }

  .feed-url:hover {
    border-color: var(--themeBackground);
    color: var(--textBlue);
  }

  .copy-btn {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    flex: none;
    gap: 6px;
    padding: 8px 16px;
    border: 0;
    border-radius: 8px;
    background: var(--themeBackground);
    color: #ffffff;
    font-family: inherit;
    font-size: var(--text-sm);
    line-height: 20px;
    font-weight: 500;
    white-space: nowrap;
    cursor: pointer;
    transition: opacity 0.2s ease, background 0.2s ease;
  }

  .copy-btn:hover {
    opacity: 0.8;
  }

  .copy-btn.is-copied {
    background: #10b981;
    opacity: 1;
  }

  .btn-icon {
    flex: none;
    width: 16px;
    height: 16px;
  }

  /* 最新文章 */
  .card-title {
    display: flex;
    align-items: center;
    gap: 8px;
    margin: 0 0 16px;
    color: var(--sub-90);
    font-size: var(--text-lg);
    line-height: var(--leading-lg);
    font-weight: 700;
  }

  .card-title svg {
    flex: none;
    width: 1.1em;
    height: 1.1em;
    color: var(--themeBackground);
  }

  .latest-list {
    display: grid;
    gap: 16px;
  }

  .latest-item {
    padding: 16px;
    border: 1px solid var(--sub-line);
    border-radius: var(--radius-md);
    background: var(--cardBg);
    transition: border-color 0.3s ease;
  }

  .latest-item:hover {
    border-color: var(--themeBackground);
  }

  .latest-title {
    margin: 0 0 8px;
    font-size: var(--text-md);
    line-height: 1.5;
    font-weight: 700;
  }

  .latest-link {
    color: var(--sub-90);
    text-decoration: none;
    transition: color 0.2s ease;
  }

  .latest-item:hover .latest-link,
  .latest-link:hover {
    color: var(--themeBackground);
    text-decoration: underline;
  }

  .latest-summary {
    display: -webkit-box;
    -webkit-line-clamp: 2;
    -webkit-box-orient: vertical;
    overflow: hidden;
    margin: 0 0 12px;
    color: var(--sub-75);
    font-size: var(--text-md);
    line-height: var(--leading-md);
  }

  .latest-meta {
    display: flex;
    align-items: center;
    gap: 16px;
  }

  .latest-date {
    color: var(--sub-75);
    font-size: var(--text-sm);
    line-height: var(--leading-sm);
  }

  .feed-state {
    margin: 0;
    padding: 24px 0;
    color: var(--sub-60);
    font-size: var(--text-sm);
    line-height: var(--leading-sm);
  }

  .feed-state a {
    color: var(--textBlue);
    text-decoration: none;
  }

  .feed-state a:hover {
    text-decoration: underline;
  }

  /* 格式说明 */
  .about-text {
    margin: 0;
    color: var(--sub-75);
    font-size: var(--text-md);
    line-height: var(--leading-md);
  }

  .about-list {
    margin: 12px 0 0;
    padding-left: 22px;
    color: var(--sub-75);
    font-size: var(--text-md);
    line-height: var(--leading-md);
  }

  .about-list li + li {
    margin-top: 4px;
  }

  .about-outro {
    margin-top: 12px;
  }

  .about-footer {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    justify-content: space-between;
    gap: 8px;
    margin-top: 16px;
    padding-top: 12px;
    border-top: 1px solid var(--sub-line);
    color: var(--sub-60);
    font-size: var(--text-sm);
    line-height: var(--leading-sm);
  }

  .about-cross {
    display: inline-flex;
    align-items: center;
    gap: 4px;
    color: var(--themeBackground);
    font-weight: 500;
    text-decoration: none;
  }

  .about-cross:hover {
    text-decoration: underline;
  }

  .copy-btn:focus-visible,
  .feed-url:focus-visible,
  .latest-link:focus-visible,
  .about-cross:focus-visible {
    outline: 2px solid var(--themeBackground);
    outline-offset: 2px;
  }

  /* 768 起：左栏 + 主栏 */
  @media (min-width: 768px) {
    .subscribe-page {
      grid-template-columns: var(--ui-aside-width) minmax(0, 1fr);
    }

    .subscribe-aside {
      display: grid;
    }
  }

  /* 1280 起：左 280 / 主栏自适应 / 右 280 */
  @media (min-width: 1280px) {
    .subscribe-page {
      grid-template-columns: var(--ui-aside-width) minmax(0, 1fr) var(--ui-aside-width);
    }

    .subscribe-side {
      display: grid;
    }
  }

  /* 主栏宽度足够时，订阅源条目改为左右排布 */
  @media (min-width: 1024px) {
    .feed-item {
      flex-direction: row;
      align-items: center;
      justify-content: space-between;
      gap: 24px;
    }

    .feed-actions {
      flex-direction: row;
      align-items: center;
      flex: 0 1 auto;
      max-width: 62%;
    }
  }

  @media (max-width: 767px) {
    .hero-icon {
      width: 56px;
      height: 56px;
      border-radius: 14px;
    }

    .hero-icon svg {
      width: 2.2rem;
      height: 2.2rem;
    }

    .feed-icon {
      width: 44px;
      height: 44px;
      margin-right: 12px;
      border-radius: 11px;
    }

    .latest-item {
      padding: 14px;
    }

    .latest-summary {
      font-size: var(--text-sm);
    }
  }
</style>
