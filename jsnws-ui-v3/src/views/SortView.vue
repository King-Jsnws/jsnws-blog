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
            <h1 class="sort-head-title">文章列表</h1>
          </div>
          <p class="sort-head-sub">全部文章 · {{ total }} 篇</p>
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
                      :class="{'sort-chip-active': activeSortId === Number(sort.id)}"
                      @click="pickSort(Number(sort.id))">{{ sort.sortName }}</button>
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
                      :class="{'sort-chip-active': activeLabelId === Number(label.id)}"
                      @click="pickLabel(Number(label.id))">#{{ label.labelName }}</button>
            </div>
          </div>
        </section>

        <!-- 列表：复用站内文章卡片（封面 / 摘要 / 分类标签 / 点击进详情） -->
        <section class="sort-list-card">
          <div v-if="loading && !articles.length" class="sort-state">正在加载文章…</div>
          <div v-else-if="error" class="sort-state">
            <p>{{ error }}</p>
            <button type="button" class="sort-retry" @click="loadArticles()">重新加载</button>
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
  import { DocumentSolidIcon } from '../components/common/articleMenuIcons'

  export default {
    name: 'SortView',
    components: {
      MyAside,
      ArchiveSidebar,
      MyFooter,
      ArticleList,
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
        activeLabelId: null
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
      }
    },
    created() {
      // 兼容旧收藏：/sort?sortId=1&labelId=2 直接进入对应筛选态
      const querySort = parseInt(this.$route.query.sortId, 10)
      const queryLabel = parseInt(this.$route.query.labelId, 10)
      this.activeSortId = Number.isFinite(querySort) ? querySort : null
      this.activeLabelId = Number.isFinite(queryLabel) ? queryLabel : null
      this.loadSortInfo()
      this.loadArticles()
    },
    methods: {
      loadSortInfo() {
        if (this.sortInfo.length) {
          return
        }
        this.$http.get(this.$constant.baseURL + '/webInfo/getSortInfo')
          .then((res) => {
            if (!this.$common.isEmpty(res.data)) {
              this.$store.commit('loadSortInfo', res.data)
            }
          })
          .catch(() => {
            // 分类筛选不可用时仍可浏览全部文章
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
        this.$http.post(this.$constant.baseURL + '/article/listArticle', this.buildParams())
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
      applyFilter() {
        this.page = 1
        this.syncQuery()
        this.loadArticles()
      },
      pickSort(id) {
        if (this.activeSortId === id) {
          return
        }
        this.activeSortId = id
        this.applyFilter()
      },
      pickLabel(id) {
        if (this.activeLabelId === id) {
          return
        }
        this.activeLabelId = id
        this.applyFilter()
      },
      resetFilter() {
        this.activeSortId = null
        this.activeLabelId = null
        this.applyFilter()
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
      syncQuery() {
        const query = {}
        if (this.activeSortId !== null) {
          query.sortId = String(this.activeSortId)
        }
        if (this.activeLabelId !== null) {
          query.labelId = String(this.activeLabelId)
        }
        this.$router.replace({path: '/sort', query}).catch(() => {})
      },
      selectSort(sort) {
        this.activeSortId = Number(sort.id)
        this.activeLabelId = null
        this.applyFilter()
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
