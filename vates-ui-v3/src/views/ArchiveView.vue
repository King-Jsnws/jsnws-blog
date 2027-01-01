<template>
  <div>
    <!-- 两句诗：与关于页、标签页共用同一组件 -->
    <div class="my-animation-slide-top">
      <TwoPoem :isHitokoto="false"></TwoPoem>
    </div>
    <div class="archive-page my-animation-slide-bottom">
      <aside class="archive-aside">
        <!-- 右栏已有日历，左栏关闭日历卡，避免同页重复 -->
        <MyAside hide-calendar
                 @selectSort="selectSort"
                 @selectArticle="selectArticle"></MyAside>
      </aside>

      <main class="archive-main">
        <!-- 页头卡：与分类页 cat-head-card 同一套外壳与字号 -->
        <section class="archive-head-card">
          <div class="page-head-row">
            <span class="page-head-icon" aria-hidden="true"><ArchiveSolidIcon /></span>
            <div class="archive-head-title">归档</div>
          </div>
          <p class="archive-head-sub">{{ archiveSubtitle }}</p>
        </section>

        <section class="archive-card">
          <!-- 筛选摘要：仅在带 category / tag 参数时出现 -->
          <div v-if="categoryName || tagNames.length" class="archive-breadcrumb">
            <div class="crumb-left">
              <template v-if="categoryName">
                <router-link class="crumb-root" to="/categories">分类</router-link>
                <span class="crumb-sep">/</span>
                <span class="crumb-tag">{{ categoryName }}</span>
              </template>
              <template v-else>
                <router-link class="crumb-root" to="/tags">标签</router-link>
                <span class="crumb-sep">/</span>
                <template v-for="(name, index) in tagNames" :key="'crumb-' + name">
                  <router-link class="crumb-tag"
                               :to="{name: 'tag', params: {slug: name}}"><TagIcon :size="12" />{{ name }}</router-link>
                  <span v-if="index < tagNames.length - 1" class="crumb-sep">/</span>
                </template>
              </template>
            </div>
            <div class="crumb-count">{{ filteredArticles.length }} 篇文章</div>
          </div>

          <div v-if="loading" class="archive-state">正在加载归档…</div>

          <div v-else-if="error" class="archive-state">
            <p>{{ error }}</p>
            <p class="state-tip">请检查网络或稍后重试</p>
          </div>

          <template v-else>
            <div v-for="year in yearGroups" :key="year.key" class="archive-year">
              <button type="button"
                      class="year-head"
                      :aria-expanded="String(isYearOpen(year.key))"
                      @click="toggleYear(year.key)">
                <div class="col-year">
                  <span class="year-num">{{ year.key }}</span>
                </div>
                <div class="col-axis">
                  <span class="year-dot"></span>
                </div>
                <div class="col-summary">
                  <span class="year-count">{{ year.count }} 篇文章</span>
                  <svg class="year-arrow"
                       :class="{ 'is-closed': !isYearOpen(year.key) }"
                       viewBox="0 0 24 24" width="16" height="16"
                       fill="none" stroke="currentColor" stroke-width="2"
                       stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                    <path d="M6 9l6 6 6-6"></path>
                  </svg>
                </div>
              </button>

              <div v-show="isYearOpen(year.key)" class="year-body">
                <router-link v-for="article in year.articles"
                             :key="article.id"
                             class="archive-row"
                             :to="`/article/${article.slug || article.id}`">
                  <div class="col-year">
                    <span class="row-date">{{ formatMonthDay(article.createTime) }}</span>
                  </div>
                  <div class="col-axis">
                    <span class="dash-line"></span>
                    <span class="row-dot"></span>
                  </div>
                  <div class="col-title">
                    <MetaChips v-if="getSortName(article)"
                               :sort="article.sort || getSortName(article)"
                               :show-tags="false"
                               size="sm"
                               variant="outline" />
                    <span class="row-title">{{ article.articleTitle }}</span>
                  </div>
                  <div class="col-tags">
                    <template v-if="getLabelNames(article).length">
                      <template v-for="(name, labelIndex) in getLabelNames(article)" :key="'al-' + labelIndex">
                        <TagIcon :size="11" />{{ name }}<span v-if="labelIndex < getLabelNames(article).length - 1" class="col-tags-sep"> </span>
                      </template>
                    </template>
                  </div>
                </router-link>
              </div>
            </div>
          </template>
        </section>
      </main>

      <!-- 右栏：归档页侧栏模块（外壳类名不能与 ArchiveSidebar 根节点同名，
           否则 scoped 属性会同时命中内外两层，把内层 flex 覆盖成 grid） -->
      <aside class="archive-rail">
        <ArchiveSidebar :articles="articles"></ArchiveSidebar>
      </aside>
    </div>

    <MyFooter></MyFooter>
  </div>
</template>

<script>
  import MyAside from '../components/common/MyAside.vue'
  import ArchiveSidebar from '../components/common/ArchiveSidebar.vue'
  import MetaChips from '../components/common/MetaChips.vue'
  import MyFooter from '../components/common/MyFooter.vue'
  import TwoPoem from '../components/common/TwoPoem.vue'
  import TagIcon from '../components/common/TagIcon.vue'
  import { fetchAllArticles } from '../utils/article'
  import { ArchiveSolidIcon } from '../components/common/articleMenuIcons'

  export default {
    name: 'ArchiveView',
    components: {
      MyAside,
      ArchiveSidebar,
      MetaChips,
      MyFooter,
      TwoPoem,
      TagIcon,
      ArchiveSolidIcon
    },
    data() {
      return {
        loading: true,
        error: '',
        articles: [],
        openYears: {}
      }
    },
    computed: {
      // 支持 /archive?tag=标签名，重复参数取并集
      tagNames() {
        const tag = this.$route.query.tag
        if (tag === undefined || tag === null || tag === '') {
          return []
        }
        return (Array.isArray(tag) ? tag : [tag]).filter((name) => name !== '')
      },
      // 分类页整卡跳转：/archive?category=分类名
      categoryName() {
        const category = this.$route.query.category
        if (category === undefined || category === null || category === '') {
          return ''
        }
        return Array.isArray(category) ? (category[0] || '') : String(category)
      },
      filteredArticles() {
        let list = this.articles.slice()
        if (this.categoryName) {
          list = list.filter((article) => this.getSortName(article) === this.categoryName)
        }
        if (this.tagNames.length) {
          list = list.filter((article) => {
            const names = this.getLabelNames(article)
            return this.tagNames.some((name) => names.includes(name))
          })
        }
        return list.sort((a, b) => String(b.createTime || '').localeCompare(String(a.createTime || '')))
      },
      yearGroups() {
        const years = new Map()

        this.filteredArticles.forEach((article) => {
          const year = String(article.createTime || '').split('-')[0]
          if (!year) {
            return
          }
          if (!years.has(year)) {
            years.set(year, { key: year, count: 0, articles: [] })
          }
          const group = years.get(year)
          group.articles.push(article)
          group.count += 1
        })

        return Array.from(years.values()).sort((a, b) => b.key.localeCompare(a.key))
      },
      // 页头副标题：按归档实际统计（筛选时显示当前筛选范围）
      archiveSubtitle() {
        const scope = this.categoryName || this.tagNames.length ? '当前筛选' : '全部文章'
        return scope + ' · ' + this.filteredArticles.length + ' 篇文章 · ' + this.yearGroups.length + ' 个年份'
      }
    },
    watch: {
      // 年份折叠状态跟随筛选结果，默认只展开第一个年份
      yearGroups: {
        immediate: true,
        handler(groups) {
          const next = {}
          groups.forEach((group, index) => {
            next[group.key] = index === 0
          })
          this.openYears = next
        }
      }
    },
    created() {
      this.loadArticles()
    },
    methods: {
      loadArticles() {
        this.loading = true
        this.error = ''
        fetchAllArticles(this.$http)
          .then((articles) => {
            this.articles = articles
          })
          .catch((error) => {
            this.error = error.message || '归档加载失败'
          })
          .finally(() => {
            this.loading = false
          })
      },
      getLabelNames(article) {
        if (Array.isArray(article.labels) && article.labels.length) {
          return article.labels.map((label) => label.labelName).filter(Boolean)
        }
        return article.label && article.label.labelName ? [article.label.labelName] : []
      },
      getSortName(article) {
        return article.sort ? article.sort.sortName : ''
      },
      isYearOpen(year) {
        return this.openYears[year] === true
      },
      toggleYear(year) {
        this.openYears = {
          ...this.openYears,
          [year]: !this.isYearOpen(year)
        }
      },
      // 条目日期只显示 MM-DD
      formatMonthDay(createTime) {
        const date = String(createTime || '').split(' ')[0]
        const parts = date.split('-')
        return parts.length >= 3 ? `${parts[1]}-${parts[2]}` : date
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
  .archive-page {
    /* 有诗句横幅：与标签/分类/文章列表页一致，从横幅下方 --ui-page-top-banner（24px）开始 */
    /* 栅格：92vw（上限 112rem），<768 单列；768–1279 左+主；≥1280 三栏 280/1fr/280 */
    display: grid;
    grid-template-columns: minmax(0, 1fr);
    gap: var(--ui-page-gap);
    align-items: start;
    width: var(--ui-page-inline);
    max-width: var(--ui-page-width);
    margin: 0 auto;
    padding: var(--ui-page-top-banner) var(--ui-page-gutter) var(--ui-page-bottom);
    background: var(--ui-page-bg);
    /* 文字层级：75% / 50% / 30% */
    --arch-75: rgba(0, 0, 0, 0.75);
    --arch-50: rgba(0, 0, 0, 0.5);
    --arch-30: rgba(0, 0, 0, 0.3);
    --arch-line: rgba(0, 0, 0, 0.1);
    --arch-hover: rgba(0, 0, 0, 0.03);
    --arch-chip-border: rgba(120, 120, 120, 0.17);
  }

  html.dark .archive-page {
    --arch-75: rgba(255, 255, 255, 0.75);
    --arch-50: rgba(255, 255, 255, 0.5);
    --arch-30: rgba(255, 255, 255, 0.3);
    --arch-line: rgba(255, 255, 255, 0.12);
    --arch-hover: rgba(255, 255, 255, 0.06);
    --arch-chip-border: rgba(224, 224, 224, 0.22);
  }

  .archive-aside {
    display: none;
    grid-template-columns: minmax(0, 1fr);
    gap: 16px;
    align-content: start;
    min-width: 0;
  }

  .archive-rail {
    display: none;
    min-width: 0;
    align-self: stretch;
  }

  .archive-main {
    min-width: 0;
  }

  /* 卡片：24px 上下 / 32px 左右内边距，16px 圆角，1px 描边，无阴影 */
  .archive-head-card {
    margin-bottom: var(--ui-page-gap);
    padding: var(--ui-card-padding-y) var(--ui-card-padding-x);
    border: var(--ui-card-border);
    border-radius: var(--ui-card-radius);
    background: var(--ui-card-bg);
    box-shadow: var(--ui-card-shadow);
  }

  .archive-head-title {
    margin-bottom: 8px;
    font-size: var(--text-xl);
    line-height: 32px;
    font-weight: 700;
    color: var(--ui-title-color);
  }

  .archive-head-sub {
    margin: 0;
    font-size: var(--text-sm);
    line-height: 20px;
    color: var(--arch-50);
  }

  .archive-card {
    padding: 24px 32px;
    border: var(--ui-card-border);
    border-radius: var(--ui-card-radius);
    background: var(--ui-card-bg);
    box-shadow: var(--ui-card-shadow);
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

  /* 顶部筛选摘要：14px 面包屑 + 右侧 12px 计数，下方 20px 间距 */
  .archive-breadcrumb {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 16px;
    margin-bottom: 20px;
  }

  .crumb-left {
    display: flex;
    align-items: center;
    min-width: 0;
    font-size: var(--text-sm);
    line-height: var(--leading-sm);
    line-height: 20px;
  }

  .crumb-root {
    flex: none;
    color: var(--arch-50);
    text-decoration: none;
  }

  .crumb-root:hover {
    color: var(--textBlue);
  }

  .crumb-sep {
    margin: 0 8px;
    color: var(--arch-30);
  }

  .crumb-tag {
    overflow: hidden;
    color: var(--textBlue);
    font-weight: 500;
    text-overflow: ellipsis;
    white-space: nowrap;
    text-decoration: none;
  }

  .crumb-tag:hover {
    opacity: 0.7;
  }

  .crumb-count {
    flex: none;
    font-size: var(--text-xs);
    line-height: var(--leading-xs);
    line-height: 16px;
    color: var(--arch-50);
  }

  .archive-state {
    padding: 40px 0;
    text-align: center;
    font-size: var(--text-sm);
    line-height: var(--leading-sm);
    color: var(--arch-50);
  }

  .state-tip {
    margin-top: 6px;
    font-size: var(--text-sm);
    line-height: var(--leading-sm);
    opacity: 0.8;
  }

  /* 年份行：60px 高、8px 圆角，10% / 10% / 80% 三列 */
  .year-head {
    display: flex;
    align-items: center;
    width: 100%;
    height: 60px;
    padding: 0;
    border: 0;
    border-radius: var(--radius-sm);
    background: transparent;
    font-family: inherit;
    text-align: left;
    cursor: pointer;
    transition: background 0.2s ease;
  }

  .year-head:hover {
    background: var(--arch-hover);
  }

  /* 年份列固定宽度：4 位年份必须单行，不再按百分比被挤到折行 */
  .col-year {
    flex: 0 0 84px;
    width: auto;
    padding-right: 8px;
    text-align: right;
  }

  .col-axis {
    position: relative;
    display: flex;
    align-items: center;
    justify-content: center;
    align-self: stretch;
    flex: 0 0 10%;
    width: auto;
  }

  .col-summary {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 8px;
    flex: 1 1 auto;
    width: auto;
    min-width: 0;
    padding-right: 4px;
  }

  .year-num {
    font-size: var(--text-xl);
    line-height: 32px;
    font-weight: 700;
    white-space: nowrap;
    color: var(--arch-75);
    transition: color 0.2s ease;
  }

  .year-head:hover .year-num {
    color: var(--textBlue);
  }

  /* 年份节点：12px 圆环（3px 主色内描边） */
  .year-dot {
    width: 12px;
    height: 12px;
    border-radius: 50%;
    background: var(--cardBg);
    box-shadow: inset 0 0 0 3px var(--ui-accent);
    transition: background 0.2s ease;
  }

  .year-head:hover .year-dot {
    background: var(--ui-accent);
  }

  .year-count {
    font-size: var(--text-md);
    line-height: 24px;
    white-space: nowrap;
    color: var(--arch-50);
  }

  .year-arrow {
    flex: none;
    color: var(--arch-50);
    transition: transform 0.2s ease;
  }

  .year-arrow.is-closed {
    transform: rotate(-90deg);
  }

  /* 文章行：40px 高，标题 65%、右侧标签 15% */
  .archive-row {
    display: flex;
    align-items: center;
    height: 40px;
    border-radius: var(--radius-sm);
    color: var(--arch-75);
    text-decoration: none;
  }

  .row-date {
    font-size: var(--text-sm);
    line-height: var(--leading-sm);
    line-height: 20px;
    color: var(--arch-50);
    transition: color 0.2s ease;
  }

  .archive-row:hover .row-date {
    color: var(--textBlue);
  }

  /* 时间轴虚线：2px dashed，贯穿整行 */
  .dash-line {
    position: absolute;
    top: 0;
    bottom: 0;
    left: 50%;
    border-left: 2px dashed var(--arch-line);
    transform: translateX(-1px);
  }

  /* 文章节点：4px 主色圆点，外圈用卡片底色垫出 4px 留白，悬停拉长成胶囊 */
  .row-dot {
    position: relative;
    z-index: 1;
    width: 4px;
    height: 4px;
    border-radius: 2px;
    background: var(--ui-accent);
    box-shadow: 0 0 0 4px var(--cardBg);
    transition: height 0.2s ease, width 0.2s ease, border-radius 0.2s ease;
  }

  .archive-row:hover .row-dot {
    width: 3px;
    height: 18px;
  }

  .col-title {
    display: flex;
    align-items: center;
    gap: 8px;
    flex: 1 1 auto;
    width: auto;
    min-width: 0;
    padding-right: 32px;
  }

  /* 分类 chip 保底宽度优先于标题，长分类名只在自己超过 60% 时才省略 */
  .col-title :deep(.meta-chips) {
    flex: 0 0 auto;
    max-width: 60%;
  }

  .row-title {
    flex: 1 1 auto;
    min-width: 0;
    overflow: hidden;
    font-size: var(--text-md);
    line-height: var(--leading-md);
    font-weight: 700;
    line-height: 24px;
    color: var(--arch-75);
    text-overflow: ellipsis;
    white-space: nowrap;
    transition: color 0.2s ease, transform 0.2s ease;
  }

  .archive-row:hover .row-title {
    color: var(--textBlue);
    transform: translateX(4px);
  }

  /* 右侧标签列：纯文本 #标签 #标签，单行省略（清晰灰，字号与正文注释一致） */
  .col-tags {
    flex: 0 0 15%;
    width: auto;
    min-width: 0;
    padding-left: 8px;
    overflow: hidden;
    font-size: var(--text-sm);
    line-height: 22px;
    letter-spacing: 0.01em;
    color: var(--arch-50);
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  /* 768 起：左栏 + 主栏 */
  @media (min-width: 768px) {
    .archive-page {
      grid-template-columns: var(--ui-aside-width) minmax(0, 1fr);
    }

    .archive-aside {
      display: grid;
    }
  }

  /* 1280 起：左 280 / 主栏自适应 / 右 280 */
  @media (min-width: 1280px) {
    .archive-page {
      grid-template-columns: var(--ui-aside-width) minmax(0, 1fr) var(--ui-aside-width);
    }

    .archive-rail {
      display: block;
    }
  }

  /* 767 以下隐藏右侧栏 */
  @media (max-width: 767px) {
    .archive-card {
      padding: 18px 16px;
    }

    .col-tags {
      display: none;
    }

    .col-title {
      width: 80%;
      padding-right: 8px;
    }

    .row-title {
      font-size: var(--text-md);
      line-height: var(--leading-md);
      line-height: var(--leading-md);
    }

    .col-summary {
      padding-right: 0;
    }
  }
</style>
