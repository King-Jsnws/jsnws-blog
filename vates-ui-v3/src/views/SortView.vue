<template>
  <div>
    <!-- 两句诗：与关于页、标签页共用同一组件 -->
    <div class="my-animation-slide-top">
      <TwoPoem :isHitokoto="false"></TwoPoem>
    </div>
    <div class="sort-page my-animation-slide-bottom">
      <!-- 左栏：与归档 / 标签页同一套侧栏 -->
      <aside class="sort-aside">
        <MyAside hide-calendar
                 @selectSort="selectSort"
                 @selectArticle="selectArticle"></MyAside>
      </aside>

      <main class="sort-main">
        <!-- 标题卡 -->
        <section class="sort-head-card">
          <div class="page-head-row">
            <span class="page-head-icon" aria-hidden="true"><DocumentSolidIcon /></span>
            <h1 class="sort-head-title">{{ scopeTitle }}</h1>
          </div>
          <p class="sort-head-sub">{{ scopeSubtitle }}</p>
        </section>

        <!-- 筛选：分类 + 标签，chip 风格与站内一致 -->
        <section class="sort-filter-card">
          <div class="sort-filter-row">
            <span class="sort-filter-label">分类</span>
            <div class="sort-chips">
              <button type="button"
                      class="sort-chip"
                      :class="{'sort-chip-active': activeSortId === null}"
                      @click="pickSort(null)">全部</button>
              <button type="button"
                      class="sort-chip"
                      v-for="sort in sortInfo"
                      :key="'sort-' + sort.id"
                      :class="{'sort-chip-active': isSortActive(sort)}"
                      @click="pickSort(sort)">{{ sort.sortName }}</button>
            </div>
          </div>

          <div class="sort-filter-row" v-if="labels.length">
            <span class="sort-filter-label">标签</span>
            <div class="sort-chips">
              <button type="button"
                      class="sort-chip"
                      :class="{'sort-chip-active': activeLabelId === null}"
                      @click="pickLabel(null)">全部</button>
              <button type="button"
                      class="sort-chip"
                      v-for="label in labels"
                      :key="'label-' + label.id"
                      :class="{'sort-chip-active': isLabelActive(label)}"
                      @click="pickLabel(label)"><TagIcon :size="12" />{{ label.labelName }}</button>
            </div>
          </div>
        </section>

        <!-- 列表：复用站内文章卡片（封面 / 摘要 / 分类标签 / 点击进详情） -->
        <section class="sort-list-card">
          <div v-if="loading && !articles.length" class="sort-state">正在加载文章…</div>
          <div v-else-if="error" class="sort-state">
            <p>{{ error }}</p>
            <button type="button" class="sort-retry" @click="resolveRoute()">重新加载</button>
          </div>
          <ArticleList v-else-if="articles.length" :articleList="articles"></ArticleList>
          <div v-else class="sort-state">
            <p>当前筛选下还没有文章。</p>
            <button type="button" class="sort-retry" @click="resetFilter()">查看全部文章</button>
          </div>

          <!-- 分页 -->
          <div class="sort-pagination" v-if="totalPages > 1">
            <button type="button"
                    class="sort-page-btn"
                    :disabled="page <= 1 || loading"
                    @click="goPage(page - 1)">上一页</button>
            <span class="sort-page-info">第 {{ page }} / {{ totalPages }} 页</span>
            <button type="button"
                    class="sort-page-btn"
                    :disabled="page >= totalPages || loading"
                    @click="goPage(page + 1)">下一页</button>
          </div>
        </section>
      </main>

      <!-- 右栏：与归档页同一套模块 -->
      <aside class="sort-side">
        <ArchiveSidebar :articles="articles"></ArchiveSidebar>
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
  import ArticleList from '../components/common/ArticleList.vue'
  import TagIcon from '../components/common/TagIcon.vue'
  import { DocumentSolidIcon } from '../components/common/articleMenuIcons'

  export default {
    name: 'SortView',
    components: {
      MyAside,
      ArchiveSidebar,
      MyFooter,
      ArticleList,
      TagIcon,
      TwoPoem,
      DocumentSolidIcon
    },
    data() {
      return {
        articles: [],
        total: 0,
        page: 1,
        size: 10,
        loading: false,
        error: '',
        activeSortId: null,
        activeLabelId: null,
        activeSortName: '',
        activeLabelName: ''
      }
    },
    computed: {
      sortInfo() {
        return this.$store.state.sortInfo || []
      },
      // 标签是分类下的子项，这里按 id 去重后按名称排序
      labels() {
        const map = new Map()
        this.sortInfo.forEach((sort) => {
          (sort.labels || []).forEach((label) => {
            if (!map.has(label.id)) {
              map.set(label.id, label)
            }
          })
        })
        return Array.from(map.values()).sort((a, b) => String(a.labelName)
          .localeCompare(String(b.labelName), 'zh-CN', {sensitivity: 'base'}))
      },
      totalPages() {
        return Math.max(1, Math.ceil(this.total / this.size))
      },
      // 当前路由类型：/categories/{slug} 为 category，/tags/{slug} 为 tag，/sort 为空
      routeKind() {
        if (this.$route.name === 'category') return 'category'
        if (this.$route.name === 'tag') return 'tag'
        return ''
      },
      scopeTitle() {
        if (this.routeKind === 'category' && this.activeSortName) {
          return '分类 · ' + this.activeSortName
        }
        if (this.routeKind === 'tag' && this.activeLabelName) {
          return '标签 · #' + this.activeLabelName
        }
        return '文章列表'
      },
      scopeSubtitle() {
        let scope = '全部文章'
        if (this.routeKind === 'category' && this.activeSortName) {
          scope = '分类「' + this.activeSortName + '」'
        } else if (this.routeKind === 'tag' && this.activeLabelName) {
          scope = '标签「#' + this.activeLabelName + '」'
        }
        return scope + ' · ' + this.total + ' 篇'
      }
    },
    watch: {
      '$route.fullPath'() {
        this.page = 1
        this.resolveRoute()
      }
    },
    created() {
      this.resolveRoute()
    },
    methods: {
      ensureSortInfo() {
        if (this.sortInfo.length) {
          return Promise.resolve(this.sortInfo)
        }
        return this.$http.get('/webInfo/getSortInfo')
          .then((res) => {
            if (!this.$common.isEmpty(res.data)) {
              this.$store.commit('loadSortInfo', res.data)
            }
            return this.sortInfo
          })
      },
      findSort(key) {
        const value = String(key == null ? '' : key)
        return this.sortInfo.find((sort) =>
          String(sort.id) === value || sort.sortName === value || sort.slug === value)
      },
      allLabels() {
        const map = new Map()
        this.sortInfo.forEach((sort) => {
          (sort.labels || []).forEach((label) => {
            if (!map.has(label.id)) {
              map.set(label.id, label)
            }
          })
        })
        return Array.from(map.values())
      },
      findLabel(key) {
        const value = String(key == null ? '' : key)
        return this.allLabels().find((label) =>
          String(label.id) === value || label.labelName === value || label.slug === value)
      },
      // 解析当前地址：slug 正常加载；旧 id / 中文名 / ?sortId= 地址自动替换成 slug
      resolveRoute() {
        this.loading = true
        this.error = ''
        const kind = this.routeKind
        const key = String(this.$route.params.slug || '')
        this.ensureSortInfo()
          .then(() => {
            if (kind === 'category') {
              const sort = this.findSort(key)
              if (!sort) {
                this.articles = []
                this.total = 0
                this.loading = false
                this.error = '分类不存在或已删除'
                return
              }
              if (sort.slug && key !== sort.slug) {
                this.$router.replace({name: 'category', params: {slug: sort.slug}})
                return
              }
              this.activeSortId = Number(sort.id)
              this.activeLabelId = null
              this.activeSortName = sort.sortName
              this.activeLabelName = ''
              this.loadArticles()
              return
            }
            if (kind === 'tag') {
              const label = this.findLabel(key)
              if (!label) {
                this.articles = []
                this.total = 0
                this.loading = false
                this.error = '标签不存在或已删除'
                return
              }
              if (label.slug && key !== label.slug) {
                this.$router.replace({name: 'tag', params: {slug: label.slug}})
                return
              }
              this.activeSortId = null
              this.activeLabelId = Number(label.id)
              this.activeSortName = ''
              this.activeLabelName = label.labelName
              this.loadArticles()
              return
            }
            // /sort 兼容旧收藏地址 /sort?sortId=1&labelId=2
            const queryLabel = parseInt(this.$route.query.labelId, 10)
            const querySort = parseInt(this.$route.query.sortId, 10)
            if (Number.isFinite(queryLabel)) {
              const label = this.findLabel(queryLabel)
              if (label) {
                this.$router.replace({name: 'tag', params: {slug: label.slug || String(label.id)}})
                return
              }
            }
            if (Number.isFinite(querySort)) {
              const sort = this.findSort(querySort)
              if (sort) {
                this.$router.replace({name: 'category', params: {slug: sort.slug || String(sort.id)}})
                return
              }
            }
            this.activeSortId = null
            this.activeLabelId = null
            this.activeSortName = ''
            this.activeLabelName = ''
            this.loadArticles()
          })
          .catch(() => {
            this.loading = false
            this.error = '分类与标签加载失败'
          })
      },
      buildParams() {
        const params = {
          current: this.page,
          size: this.size,
          searchKey: ''
        }
        // 后端对 null 值也会拼 SQL，未筛选时不能带这个键
        if (this.activeSortId !== null) {
          params.sortId = this.activeSortId
        }
        if (this.activeLabelId !== null) {
          params.labelId = this.activeLabelId
        }
        return params
      },
      loadArticles() {
        this.loading = true
        this.error = ''
        this.$http.post('/article/listArticle', this.buildParams())
          .then((res) => {
            const data = res.data || {}
            this.articles = data.records || []
            this.total = Number(data.total) || 0
            this.loading = false
          })
          .catch((err) => {
            this.error = (err && err.message) || '文章加载失败'
            this.loading = false
          })
      },
      isSortActive(sort) {
        return this.activeSortId !== null && Number(sort.id) === Number(this.activeSortId)
      },
      isLabelActive(label) {
        return this.activeLabelId !== null && Number(label.id) === Number(this.activeLabelId)
      },
      pickSort(sort) {
        if (!sort) {
          this.resetFilter()
          return
        }
        this.$router.push({name: 'category', params: {slug: sort.slug || String(sort.id)}})
      },
      pickLabel(label) {
        if (!label) {
          this.resetFilter()
          return
        }
        this.$router.push({name: 'tag', params: {slug: label.slug || String(label.id)}})
      },
      resetFilter() {
        if (this.$route.name === 'sort' && !this.$route.query.sortId && !this.$route.query.labelId) {
          this.page = 1
          this.loadArticles()
          return
        }
        this.$router.push({name: 'sort'})
      },
      goPage(next) {
        if (next < 1 || next > this.totalPages || this.loading) {
          return
        }
        this.page = next
        this.loadArticles()
        if (typeof window !== 'undefined') {
          window.scrollTo({top: 0, behavior: 'smooth'})
        }
      },
      selectSort(sort) {
        if (sort && !this.$common.isEmpty(sort.slug || sort.id)) {
          this.$router.push({name: 'category', params: {slug: sort.slug || String(sort.id)}})
        }
      },
      selectArticle(articleSearch) {
        if (!this.$common.isEmpty(articleSearch)) {
          this.resetFilter()
        }
      }
    }
  }
</script>

<style scoped>
  .sort-page {
    display: grid;
    grid-template-columns: minmax(0, 1fr);
    gap: var(--ui-page-gap);
    align-items: start;
    width: var(--ui-page-inline);
    max-width: var(--ui-page-width);
    margin: 0 auto;
    padding: var(--ui-page-top-banner) var(--ui-page-gutter) var(--ui-page-bottom);
    background: var(--ui-page-bg);
    --sort-chip-border: rgba(120, 120, 120, 0.2);
  }

  html.dark .sort-page {
    --sort-chip-border: rgba(224, 224, 224, 0.22);
  }

  .sort-aside {
    display: none;
    grid-template-columns: minmax(0, 1fr);
    gap: 16px;
    align-content: start;
    min-width: 0;
  }

  .sort-side {
    display: none;
    min-width: 0;
  }

  .sort-main {
    display: grid;
    gap: 16px;
    min-width: 0;
  }

  .sort-head-card,
  .sort-filter-card,
  .sort-list-card {
    min-width: 0;
    padding: var(--ui-card-padding-y) var(--ui-card-padding-x);
    border: var(--ui-card-border);
    border-radius: var(--ui-card-radius);
    background: var(--ui-card-bg);
    box-shadow: var(--ui-card-shadow);
  }

  .sort-head-title {
    margin: 0;
    font-size: var(--text-xl);
    line-height: var(--leading-xl);
    font-weight: 700;
    /* 与「赞助支持」页标题统一：--ui-title-color（浅色 #53a3f2 / 深色 #63b3ff） */
    color: var(--ui-title-color);
  }

  .sort-head-sub {
    margin: 6px 0 0;
    font-size: var(--text-sm);
    line-height: var(--leading-sm);
    color: var(--greyFont);
  }

  .sort-filter-card {
    display: grid;
    gap: 10px;
    padding-top: 14px;
    padding-bottom: 14px;
  }

  .sort-filter-row {
    display: flex;
    align-items: flex-start;
    gap: 10px;
    min-width: 0;
  }

  .sort-filter-label {
    flex: 0 0 auto;
    padding-top: 4px;
    font-size: var(--text-xs);
    line-height: var(--leading-xs);
    color: var(--greyFont);
  }

  .sort-chips {
    display: flex;
    flex-wrap: wrap;
    gap: 8px;
    min-width: 0;
  }

  .sort-chip {
    padding: 3px 12px;
    border: 1px solid var(--sort-chip-border);
    border-radius: var(--radius-pill);
    background: transparent;
    color: var(--greyFont);
    font-size: var(--text-xs);
    line-height: var(--leading-xs);
    line-height: 18px;
    cursor: pointer;
    transition: color 0.2s, border-color 0.2s, background 0.2s;
  }

  .sort-chip:hover {
    color: var(--textBlue);
    border-color: var(--themeBackground);
  }

  .sort-chip-active {
    color: var(--ui-accent-contrast);
    border-color: var(--themeBackground);
    background: var(--themeBackground);
  }

  .sort-list-card {
    min-height: 200px;
  }

  .sort-state {
    padding: 48px 0;
    text-align: center;
    font-size: var(--text-sm);
    line-height: var(--leading-sm);
    color: var(--greyFont);
  }

  .sort-retry {
    margin-top: 10px;
    padding: 4px 14px;
    border: 1px solid var(--themeBackground);
    border-radius: var(--radius-pill);
    background: transparent;
    color: var(--textBlue);
    font-size: var(--text-xs);
    line-height: var(--leading-xs);
    cursor: pointer;
  }

  .sort-pagination {
    display: flex;
    align-items: center;
    justify-content: center;
    gap: 14px;
    margin-top: 28px;
  }

  .sort-page-btn {
    padding: 6px 18px;
    border: 1px solid var(--sort-chip-border);
    border-radius: var(--radius-pill);
    background: transparent;
    color: var(--greyFont);
    font-size: var(--text-sm);
    line-height: var(--leading-sm);
    cursor: pointer;
    transition: color 0.2s, border-color 0.2s;
  }

  .sort-page-btn:hover:not(:disabled) {
    color: var(--textBlue);
    border-color: var(--themeBackground);
  }

  .sort-page-btn:disabled {
    opacity: 0.45;
    cursor: not-allowed;
  }

  .sort-page-info {
    font-size: var(--text-xs);
    line-height: var(--leading-xs);
    color: var(--greyFont);
  }

  @media (min-width: 768px) {
    .sort-page {
      grid-template-columns: var(--ui-aside-width) minmax(0, 1fr);
    }

    .sort-aside {
      display: grid;
    }
  }

  @media (min-width: 1280px) {
    .sort-page {
      grid-template-columns: var(--ui-aside-width) minmax(0, 1fr) var(--ui-aside-width);
    }

    .sort-side {
      display: grid;
    }
  }

  @media (max-width: 767px) {
    .sort-head-card,
    .sort-filter-card,
    .sort-list-card {
      padding: 18px 16px;
    }
  }
</style>
