<template>
  <div>
    <!-- 两句诗：与归档 / 分类 / 文章列表页共用同一组件 -->
    <div class="my-animation-slide-top">
      <TwoPoem :isHitokoto="false"></TwoPoem>
    </div>
    <div class="graph-page my-animation-slide-bottom">
      <!-- 左栏：与归档页共用站点侧栏；日历在右栏，这里关闭日历卡 -->
      <aside class="graph-aside">
        <MyAside hide-calendar
                 @selectSort="selectSort"
                 @selectArticle="selectArticle"></MyAside>
      </aside>

      <main class="graph-main">
        <!-- 页头卡：与归档页 head-card 同一套外壳与字号 -->
        <section class="graph-head-card">
          <div class="page-head-row">
            <span class="page-head-icon" aria-hidden="true"><GraphSolidIcon /></span>
            <div class="graph-head-title">图谱</div>
          </div>
          <p class="graph-head-sub">{{ graphSubtitle }}</p>
        </section>

        <!-- 图谱卡：画布与浮动工具都收进卡片，外壳与归档内容卡一致 -->
        <section class="graph-card">
          <div ref="canvasWrap" class="graph-stage">
            <canvas ref="canvas"
                    class="graph-canvas"
                    role="img"
                    aria-label="分类与文章关系图谱，可拖动平移、滚轮缩放，点击分类查看文章"
                    @pointerdown="onPointerDown"
                    @pointermove="onPointerMove"
                    @pointerup="onPointerUp"
                    @pointercancel="onPointerCancel"
                    @pointerleave="onPointerLeave"
                    @wheel.prevent="onWheel"
                    @dblclick="fitView"></canvas>

            <div class="graph-status" v-if="loading">
              <p>正在加载图谱数据…</p>
            </div>

            <div class="graph-status" v-else-if="error">
              <p>{{ error }}</p>
              <button type="button" class="graph-status__action" @click="loadData">重新加载</button>
            </div>

            <div class="graph-status" v-else-if="visibleCategories.length === 0">
              <p>{{ emptyText }}</p>
              <button v-if="hasFilters" type="button" class="graph-status__action" @click="resetFilters">清除筛选</button>
            </div>

            <transition name="graph-fade">
              <aside v-if="detail"
                     class="graph-detail"
                     :style="{ '--detail-x': detailPos.x + 'px', '--detail-y': detailPos.y + 'px' }"
                     @pointerdown.stop
                     @wheel.stop>
                <div class="graph-detail__top">
                  <div class="graph-detail__head">
                    <span class="graph-detail__tier">分类</span>
                    <button type="button" class="graph-detail__close" aria-label="关闭详情" @click="closeDetail">
                      <el-icon><Close /></el-icon>
                    </button>
                  </div>
                  <a class="graph-detail__title"
                     :href="'/categories/' + (detail.slug || detail.id)"
                     @click.prevent="goCategory(detail)">
                    <strong>{{ detail.name }}</strong>
                  </a>
                  <p class="graph-detail__meta">
                    {{ detail.articles.length }} 篇文章
                    <span v-if="detail.description"> · {{ detail.description }}</span>
                  </p>
                </div>
                <div class="graph-detail__body">
                  <ul class="graph-detail__list">
                    <li v-for="article in detail.articles" :key="article.id">
                      <a :href="'/article/' + (article.slug || article.id)" @click.prevent="openArticle(article)">
                        <span class="graph-detail__item-date">{{ formatMonthDay(article.date) }}</span>
                        <span class="graph-detail__item-axis"><span class="graph-detail__item-dot"></span></span>
                        <span class="graph-detail__item-title">{{ article.title }}</span>
                      </a>
                    </li>
                  </ul>
                </div>
                <button type="button" class="graph-detail__more" @click="goCategory(detail)">
                  在文章列表中查看全部
                </button>
              </aside>
            </transition>

            <nav class="graph-dock" aria-label="图谱工具">
              <button type="button"
                      class="graph-dock__btn"
                      :class="{ 'is-active': filterOpen }"
                      data-tip="筛选"
                      aria-label="筛选"
                      :aria-pressed="filterOpen ? 'true' : 'false'"
                      @click="toggleFilter">
                <el-icon><Filter /></el-icon>
              </button>
              <button type="button" class="graph-dock__btn" data-tip="适应画布" aria-label="适应画布" @click="fitView">
                <el-icon><FullScreen /></el-icon>
              </button>
              <button type="button"
                      class="graph-dock__btn"
                      :data-tip="running ? '暂停布局' : '继续布局'"
                      :aria-label="running ? '暂停布局' : '继续布局'"
                      :aria-pressed="running ? 'false' : 'true'"
                      @click="toggleRunning">
                <el-icon v-if="running"><VideoPause /></el-icon>
                <el-icon v-else><VideoPlay /></el-icon>
              </button>
              <button type="button" class="graph-dock__btn" data-tip="重置视图" aria-label="重置视图" @click="resetView">
                <el-icon><Refresh /></el-icon>
              </button>
            </nav>

            <transition name="graph-pop">
              <div v-if="filterOpen" class="graph-panel" role="dialog" aria-label="图谱筛选" @pointerdown.stop @wheel.stop>
                <span class="graph-panel__arrow" aria-hidden="true"></span>
                <div class="graph-panel__body">
                  <section class="graph-panel__section">
                    <h2 class="graph-panel__section-title">筛选</h2>
                    <div class="graph-panel__fields">
                      <label class="graph-panel__search">
                        <input v-model.trim="keyword" type="search" placeholder="搜索分类或文章…" />
                      </label>
                      <label class="graph-panel__range">
                        <span>最少文章数</span>
                        <input v-model.number="minPosts" type="range" :min="1" :max="maxPosts" step="1" />
                        <output>{{ minPosts }}</output>
                      </label>
                      <div class="graph-panel__grid">
                        <label class="graph-panel__check">
                          <input v-model="showCategories" type="checkbox" />
                          <span class="graph-panel__box" aria-hidden="true"></span>
                          <span class="graph-panel__check-label">分类</span>
                          <span class="graph-panel__count">{{ visibleCategoryCount }}</span>
                        </label>
                        <label class="graph-panel__check">
                          <input v-model="showArticles" type="checkbox" />
                          <span class="graph-panel__box" aria-hidden="true"></span>
                          <span class="graph-panel__check-label">文章</span>
                          <span class="graph-panel__count">{{ visibleArticleCount }}</span>
                        </label>
                      </div>
                    </div>
                  </section>

                  <section class="graph-panel__section">
                    <h2 class="graph-panel__section-title">分类选择</h2>
                    <div class="graph-panel__fields">
                      <div class="graph-panel__grid graph-panel__grid--categories">
                        <label v-for="cat in categories"
                               :key="cat.id"
                               class="graph-panel__check"
                               :data-color-index="cat.colorIndex">
                          <input type="checkbox"
                                 :checked="!hiddenSorts.includes(cat.id)"
                                 @change="toggleSort(cat.id)" />
                          <span class="graph-panel__box" aria-hidden="true"></span>
                          <span class="graph-panel__dot" aria-hidden="true"></span>
                          <span class="graph-panel__check-label">{{ cat.name }}</span>
                          <span class="graph-panel__count">{{ cat.articles.length }}</span>
                        </label>
                      </div>
                    </div>
                  </section>
                </div>
                <div class="graph-panel__foot">
                  <button type="button" @click="resetFilters">重置筛选</button>
                </div>
              </div>
            </transition>

            <div v-if="tooltip" class="graph-tooltip" :style="{ left: tooltip.x + 'px', top: tooltip.y + 'px' }">
              <strong>{{ tooltip.title }}</strong>
              <span>{{ tooltip.meta }}</span>
            </div>
          </div>
        </section>
      </main>

      <!-- 右栏：与归档页同一套模块，含日历卡 -->
      <aside class="graph-side">
        <ArchiveSidebar :articles="articles"></ArchiveSidebar>
      </aside>
    </div>

    <MyFooter></MyFooter>
  </div>
</template>

<script>
  import { Close, Filter, FullScreen, Refresh, VideoPause, VideoPlay } from '@element-plus/icons-vue'
  import { fetchAllArticles } from '../utils/article'
  import MyAside from '../components/common/MyAside.vue'
  import ArchiveSidebar from '../components/common/ArchiveSidebar.vue'
  import MyFooter from '../components/common/MyFooter.vue'
  import TwoPoem from '../components/common/TwoPoem.vue'
  import { GraphSolidIcon } from '../components/common/articleMenuIcons'

  // 分类配色：浅色 / 深色两套，按分类顺序循环取用
  const COLORS_LIGHT = ['#d84f4b', '#3f7cac', '#4f9d8f', '#d39b2a', '#8a68a6', '#b86b43', '#668f3f', '#8a7470']
  const COLORS_DARK = ['#e25552', '#5c91c2', '#59aaa0', '#e0ae3a', '#a57abc', '#d17a4e', '#7bac54', '#ad9189']
  const GRID_SPACING = 56
  const GOLDEN_ANGLE = Math.PI * (3 - Math.sqrt(5))

  export default {
    name: 'GraphView',
    components: {
      Close,
      Filter,
      FullScreen,
      Refresh,
      VideoPause,
      VideoPlay,
      MyAside,
      ArchiveSidebar,
      MyFooter,
      TwoPoem,
      GraphSolidIcon
    },
    data() {
      return {
        loading: true,
        error: '',
        sorts: [],
        articles: [],
        keyword: '',
        minPosts: 1,
        showCategories: true,
        showArticles: true,
        hiddenSorts: [],
        filterOpen: false,
        running: false,
        selectedSortId: null,
        hoveredId: null,
        tooltip: null,
        // 详情卡在舞台内的落点：点击分类后就近展开，并限制在当前可见区域内
        detailPos: { x: 16, y: 76 },
        camera: { x: 0, y: 0, k: 1 },
        canvasWidth: 0,
        canvasHeight: 0,
        graphNodes: [],
        graphLinks: [],
        nodeMap: new Map(),
        simAlpha: 0,
        frameId: 0
      }
    },
    computed: {
      isDark() {
        return this.$store.state.theme === 'dark'
      },
      palette() {
        return this.isDark ? COLORS_DARK : COLORS_LIGHT
      },
      categories() {
        return this.sorts
          .map((sort, index) => {
            const list = this.articles
              .filter((article) => Number(article.sortId) === Number(sort.id))
              .map((article) => ({
                id: Number(article.id),
                slug: article.slug || '',
                title: article.articleTitle || '未命名文章',
                date: this.formatDate(article.createTime),
                categoryId: Number(sort.id),
                categoryName: sort.sortName,
                colorIndex: index % this.palette.length
              }))
            return {
              id: Number(sort.id),
              slug: sort.slug || '',
              name: sort.sortName,
              description: sort.sortDescription || '',
              colorIndex: index % this.palette.length,
              color: this.palette[index % this.palette.length],
              articles: list
            }
          })
          .filter((category) => category.articles.length > 0)
      },
      maxPosts() {
        const counts = this.categories.map((category) => category.articles.length)
        return Math.max(1, ...counts)
      },
      keywordText() {
        return this.keyword.trim().toLowerCase()
      },
      visibleCategories() {
        const keyword = this.keywordText
        return this.categories.filter((category) => {
          if (this.hiddenSorts.includes(category.id)) {
            return false
          }
          if (category.articles.length < this.minPosts) {
            return false
          }
          if (!keyword) {
            return true
          }
          if (category.name.toLowerCase().includes(keyword)) {
            return true
          }
          return category.articles.some((article) => article.title.toLowerCase().includes(keyword))
        })
      },
      articlesByCategory() {
        const keyword = this.keywordText
        const map = {}
        this.visibleCategories.forEach((category) => {
          let list = category.articles
          if (keyword && !category.name.toLowerCase().includes(keyword)) {
            list = list.filter((article) => article.title.toLowerCase().includes(keyword))
          }
          map[category.id] = list
        })
        return map
      },
      visibleArticleCount() {
        return Object.keys(this.articlesByCategory)
          .reduce((total, id) => total + this.articlesByCategory[id].length, 0)
      },
      visibleCategoryCount() {
        return this.visibleCategories.length
      },
      detail() {
        if (this.selectedSortId === null) {
          return null
        }
        return this.categories.find((category) => category.id === this.selectedSortId) || null
      },
      hasFilters() {
        return Boolean(this.keywordText) ||
          this.minPosts > 1 ||
          this.hiddenSorts.length > 0 ||
          !this.showCategories ||
          !this.showArticles
      },
      emptyText() {
        if (this.categories.length === 0) {
          return '站点还没有可展示的文章与分类'
        }
        return '没有符合当前筛选条件的节点'
      },
      // 页头副标题：与归档页一致，按当前筛选范围统计分类与文章数量
      graphSubtitle() {
        const scope = this.hasFilters ? '当前筛选' : '全部'
        return scope + ' · ' + this.visibleCategories.length + ' 个分类 · ' + this.visibleArticleCount + ' 篇文章'
      },
      filterSignature() {
        return [this.keywordText, this.minPosts, this.showCategories, this.showArticles,
          this.hiddenSorts.slice().sort((a, b) => a - b).join(',')].join('|')
      }
    },
    watch: {
      filterSignature() {
        this.rebuildGraph()
      },
      maxPosts(value) {
        if (this.minPosts > value) {
          this.minPosts = value
        }
      },
      isDark() {
        this.draw()
      }
    },
    created() {
      this.loadData()
    },
    mounted() {
      this.canvas = this.$refs.canvas
      this.ctx = this.canvas.getContext('2d')
      this.fontFamily = getComputedStyle(this.canvas).fontFamily || 'sans-serif'
      document.addEventListener('pointerdown', this.onDocumentPointerDown)
      window.addEventListener('keydown', this.onKeydown)
      // 画布高度由卡片内的 .graph-stage 决定，页面本身仍按文档流滚动
      this.resizeObserver = new ResizeObserver(() => this.onResize())
      this.resizeObserver.observe(this.$refs.canvasWrap || this.$el)
      this.$nextTick(() => this.onResize())
    },
    beforeUnmount() {
      this.stopAnimation()
      if (this.resizeObserver) {
        this.resizeObserver.disconnect()
      }
      document.removeEventListener('pointerdown', this.onDocumentPointerDown)
      window.removeEventListener('keydown', this.onKeydown)
    },
    methods: {
      loadData() {
        this.loading = true
        this.error = ''
        Promise.all([this.loadSorts(), fetchAllArticles(this.$http, this.$constant)])
          .then(([sorts, articles]) => {
            this.sorts = sorts
            this.articles = articles
            this.$nextTick(() => {
              this.onResize()
              this.rebuildGraph()
            })
          })
          .catch((error) => {
            this.error = error.message || '图谱数据加载失败'
          })
          .finally(() => {
            this.loading = false
          })
      },
      loadSorts() {
        const sortInfo = this.$store.state.sortInfo
        if (!this.$common.isEmpty(sortInfo)) {
          return Promise.resolve(sortInfo)
        }
        return this.$http.get(this.$constant.baseURL + '/webInfo/getSortInfo')
          .then((res) => {
            if (!this.$common.isEmpty(res.data)) {
              this.$store.commit('loadSortInfo', res.data)
              return this.$store.state.sortInfo
            }
            return []
          })
      },
      formatDate(value) {
        if (!value) {
          return ''
        }
        return String(value).slice(0, 10)
      },
      onResize() {
        if (!this.canvas) {
          return
        }
        const stage = this.$refs.canvasWrap || this.canvas.parentElement
        const rect = stage.getBoundingClientRect()
        const width = Math.max(1, Math.round(rect.width))
        const height = Math.max(1, Math.round(rect.height))
        const dpr = window.devicePixelRatio || 1
        this.canvasWidth = width
        this.canvasHeight = height
        this.canvas.width = Math.round(width * dpr)
        this.canvas.height = Math.round(height * dpr)
        this.canvas.style.width = width + 'px'
        this.canvas.style.height = height + 'px'
        this.dpr = dpr
        if (this.graphNodes.length) {
          this.rebuildGraph()
        } else {
          this.draw()
        }
      },
      rebuildGraph() {
        if (this.error) {
          return
        }
        if (this.canvasWidth === 0) {
          this.onResize()
        }
        const previous = new Map(this.graphNodes.map((node) => [node.id, node]))
        const nodes = []
        const links = []
        const categories = this.visibleCategories
        const anchors = this.buildAnchors(categories.length)

        categories.forEach((category, categoryIndex) => {
          const anchor = anchors[categoryIndex]
          const count = this.articlesByCategory[category.id].length
          const radius = 16 + 1.4 * Math.sqrt(count)
          const categoryNode = previous.get('c' + category.id) || {
            id: 'c' + category.id,
            kind: 'category',
            sortId: category.id,
            x: anchor.x,
            y: anchor.y,
            vx: 0,
            vy: 0
          }
          categoryNode.ax = anchor.x
          categoryNode.ay = anchor.y
          categoryNode.label = category.name
          categoryNode.count = category.articles.length
          categoryNode.color = category.color
          categoryNode.radius = radius
          nodes.push(categoryNode)

          this.articlesByCategory[category.id].forEach((article, index) => {
            const nodeId = 'a' + article.id
            const startAngle = (index + 1) * GOLDEN_ANGLE + categoryIndex * 0.6
            const orbit = 44 + 9 * Math.sqrt(index + 1)
            const articleNode = previous.get(nodeId) || {
              id: nodeId,
              kind: 'article',
              articleId: article.id,
              sortId: category.id,
              x: anchor.x + Math.cos(startAngle) * orbit,
              y: anchor.y + Math.sin(startAngle) * orbit,
              vx: 0,
              vy: 0
            }
            articleNode.article = article
            articleNode.label = article.title
            articleNode.color = category.color
            articleNode.orbit = orbit
            nodes.push(articleNode)

            if (this.showArticles) {
              links.push({
                id: 'l' + article.id,
                source: categoryNode,
                target: articleNode,
                color: category.color
              })
            }
          })
        })

        this.graphNodes = nodes
        this.graphLinks = links
        this.nodeMap = new Map(nodes.map((node) => [node.id, node]))
        if (this.selectedSortId !== null && !categories.some((category) => category.id === this.selectedSortId)) {
          this.selectedSortId = null
        }
        this.simAlpha = 1
        for (let i = 0; i < 90; i += 1) {
          this.stepSimulation(0.6)
        }
        this.fitView()
        this.startAnimation()
      },
      buildAnchors(count) {
        const width = this.canvasWidth || 1200
        const height = this.canvasHeight || 800
        const anchors = []
        if (count === 0) {
          return anchors
        }
        if (count === 1) {
          anchors.push({ x: 0, y: 0 })
          return anchors
        }
        if (width < 620) {
          const columns = count > 4 ? 2 : 1
          const rows = Math.ceil(count / columns)
          const columnGap = Math.min(width * 0.42, 172)
          const rowGap = Math.min(height * 0.32, 216)
          for (let i = 0; i < count; i += 1) {
            const column = i % columns
            const row = Math.floor(i / columns)
            const x = (column - (columns - 1) / 2) * columnGap
            const y = (row - (rows - 1) / 2) * rowGap
            anchors.push({ x, y })
          }
          return anchors
        }
        const ringX = Math.min(width * 0.3, 440)
        const ringY = Math.min(height * 0.27, 252)
        for (let i = 0; i < count; i += 1) {
          const angle = -Math.PI / 2 + (2 * Math.PI * i) / count
          anchors.push({ x: Math.cos(angle) * ringX, y: Math.sin(angle) * ringY })
        }
        return anchors
      },
      stepSimulation(alpha) {
        const categories = this.graphNodes.filter((node) => node.kind === 'category')
        const articles = this.graphNodes.filter((node) => node.kind === 'article')

        categories.forEach((category) => {
          category.vx += (category.ax - category.x) * 0.07 * alpha
          category.vy += (category.ay - category.y) * 0.07 * alpha
        })

        for (let i = 0; i < categories.length; i += 1) {
          for (let j = i + 1; j < categories.length; j += 1) {
            const a = categories[i]
            const b = categories[j]
            const dx = b.x - a.x
            const dy = b.y - a.y
            const distance = Math.hypot(dx, dy) || 0.1
            const minDistance = a.radius + b.radius + 92
            if (distance < minDistance) {
              const force = ((minDistance - distance) / distance) * 0.9 * alpha
              a.vx -= dx * force
              a.vy -= dy * force
              b.vx += dx * force
              b.vy += dy * force
            }
          }
        }

        articles.forEach((article) => {
          const category = this.nodeMap.get('c' + article.sortId)
          if (!category) {
            return
          }
          const dx = category.x - article.x
          const dy = category.y - article.y
          const distance = Math.hypot(dx, dy) || 0.1
          const target = article.orbit + category.radius * 0.55
          const force = (distance - target) * 0.02 * alpha
          article.vx += (dx / distance) * force
          article.vy += (dy / distance) * force
          article.vx += (-dy / distance) * 0.09 * alpha
          article.vy += (dx / distance) * 0.09 * alpha
        })

        for (let i = 0; i < articles.length; i += 1) {
          for (let j = i + 1; j < articles.length; j += 1) {
            const a = articles[i]
            const b = articles[j]
            const dx = b.x - a.x
            const dy = b.y - a.y
            const distance = Math.hypot(dx, dy) || 0.1
            const minDistance = 26
            if (distance < minDistance) {
              const force = ((minDistance - distance) / distance) * 0.7 * alpha
              a.vx -= dx * force
              a.vy -= dy * force
              b.vx += dx * force
              b.vy += dy * force
            }
          }
        }

        this.graphNodes.forEach((node) => {
          node.vx *= 0.82
          node.vy *= 0.82
          node.x += node.vx
          node.y += node.vy
        })
      },
      startAnimation() {
        this.stopAnimation()
        this.running = true
        const loop = () => {
          this.stepSimulation(this.simAlpha)
          this.simAlpha *= 0.988
          this.draw()
          if (this.simAlpha > 0.02) {
            this.frameId = requestAnimationFrame(loop)
          } else {
            this.running = false
            this.frameId = 0
          }
        }
        this.frameId = requestAnimationFrame(loop)
      },
      stopAnimation() {
        if (this.frameId) {
          cancelAnimationFrame(this.frameId)
          this.frameId = 0
        }
        this.running = false
      },
      toggleRunning() {
        if (this.running) {
          this.stopAnimation()
          this.draw()
          return
        }
        if (this.simAlpha < 0.08) {
          this.simAlpha = 0.35
        }
        this.startAnimation()
      },
      fitView() {
        if (!this.graphNodes.length || !this.canvasWidth) {
          return
        }
        let minX = Infinity
        let minY = Infinity
        let maxX = -Infinity
        let maxY = -Infinity
        this.graphNodes.forEach((node) => {
          const extra = node.kind === 'category' ? this.categoryLabelWidth(node) / 2 : 58
          minX = Math.min(minX, node.x - extra)
          maxX = Math.max(maxX, node.x + extra)
          minY = Math.min(minY, node.y - (node.kind === 'category' ? 34 : 20))
          maxY = Math.max(maxY, node.y + (node.kind === 'category' ? 34 : 34))
        })
        const width = this.canvasWidth
        const height = this.canvasHeight
        const compact = width < 620
        const padLeft = compact ? 24 : 64
        const padRight = compact ? 24 : 132
        const padTop = compact ? 36 : 48
        const padBottom = compact ? 112 : 56
        const availableWidth = Math.max(120, width - padLeft - padRight)
        const availableHeight = Math.max(120, height - padTop - padBottom)
        const boundsWidth = Math.max(80, maxX - minX)
        const boundsHeight = Math.max(80, maxY - minY)
        const scale = Math.min(availableWidth / boundsWidth, availableHeight / boundsHeight)
        const k = Math.max(0.32, Math.min(1.9, scale))
        const centerX = (minX + maxX) / 2
        const centerY = (minY + maxY) / 2
        this.camera = {
          x: padLeft + availableWidth / 2 - centerX * k,
          y: padTop + availableHeight / 2 - centerY * k,
          k
        }
        this.draw()
      },
      categoryLabelWidth(node) {
        return this.categoryFontSize(node) * Math.max(2, node.label.length) * 1.05
      },
      categoryFontSize(node) {
        const base = Math.min(44, 26 + 4 * Math.sqrt(node.count || 1))
        return this.canvasWidth < 620 ? base * 0.78 : base
      },
      draw() {
        if (!this.ctx || !this.canvasWidth) {
          return
        }
        const ctx = this.ctx
        const styles = getComputedStyle(this.$refs.canvasWrap || this.canvas)
        const background = styles.getPropertyValue('--graph-canvas-bg').trim() || '#ffffff'
        const gridColor = styles.getPropertyValue('--graph-grid').trim() || '#52525b'
        const metaColor = styles.getPropertyValue('--graph-meta').trim() || '#737373'
        const panelColor = styles.getPropertyValue('--graph-panel').trim() || '#ffffff'
        const canvasBg = styles.getPropertyValue('--graph-canvas-bg').trim() || '#ffffff'

        ctx.setTransform(this.dpr, 0, 0, this.dpr, 0, 0)
        ctx.clearRect(0, 0, this.canvasWidth, this.canvasHeight)
        ctx.fillStyle = background
        ctx.fillRect(0, 0, this.canvasWidth, this.canvasHeight)

        ctx.save()
        ctx.globalAlpha = 0.09
        ctx.strokeStyle = gridColor
        ctx.lineWidth = 1
        const offsetX = ((this.camera.x % GRID_SPACING) + GRID_SPACING) % GRID_SPACING
        const offsetY = ((this.camera.y % GRID_SPACING) + GRID_SPACING) % GRID_SPACING
        ctx.beginPath()
        for (let x = offsetX; x <= this.canvasWidth; x += GRID_SPACING) {
          ctx.moveTo(x, 0)
          ctx.lineTo(x, this.canvasHeight)
        }
        for (let y = offsetY; y <= this.canvasHeight; y += GRID_SPACING) {
          ctx.moveTo(0, y)
          ctx.lineTo(this.canvasWidth, y)
        }
        ctx.stroke()
        ctx.restore()

        ctx.save()
        ctx.translate(this.camera.x, this.camera.y)
        ctx.scale(this.camera.k, this.camera.k)

        const focusId = this.hoveredId ||
          (this.selectedSortId !== null ? 'c' + this.selectedSortId : null)
        const focusNodes = this.focusNodeSet(focusId)

        if (this.showArticles && this.showCategories) {
          this.graphLinks.forEach((link) => {
            const related = !focusId || focusNodes.has(link.source.id) || focusNodes.has(link.target.id)
            ctx.globalAlpha = focusId ? (related ? 0.72 : 0.05) : 0.2
            ctx.strokeStyle = link.color
            ctx.lineWidth = 1 / this.camera.k
            const midX = (link.source.x + link.target.x) / 2 + (link.target.y - link.source.y) * 0.07
            const midY = (link.source.y + link.target.y) / 2 - (link.target.x - link.source.x) * 0.07
            ctx.beginPath()
            ctx.moveTo(link.source.x, link.source.y)
            ctx.quadraticCurveTo(midX, midY, link.target.x, link.target.y)
            ctx.stroke()
          })
        }

        if (this.showCategories) {
          this.graphNodes
            .filter((node) => node.kind === 'category')
            .forEach((node) => {
              const dimmed = focusId && !focusNodes.has(node.id)
              ctx.globalAlpha = dimmed ? 0.06 : 0.1
              ctx.fillStyle = node.color
              ctx.beginPath()
              ctx.arc(node.x, node.y, node.radius, 0, Math.PI * 2)
              ctx.fill()

              ctx.globalAlpha = dimmed ? 0.2 : 0.55
              ctx.strokeStyle = panelColor
              ctx.lineWidth = 2.5 / this.camera.k
              ctx.beginPath()
              ctx.arc(node.x, node.y, node.radius, 0, Math.PI * 2)
              ctx.stroke()

              if (this.selectedSortId === node.sortId) {
                ctx.globalAlpha = 0.5
                ctx.strokeStyle = node.color
                ctx.lineWidth = 2 / this.camera.k
                ctx.beginPath()
                ctx.arc(node.x, node.y, node.radius + 7 / this.camera.k, 0, Math.PI * 2)
                ctx.stroke()
              }
            })

          this.graphNodes
            .filter((node) => node.kind === 'category')
            .forEach((node) => {
              const dimmed = focusId && !focusNodes.has(node.id)
              const size = this.categoryFontSize(node) / Math.pow(this.camera.k, 0.72)
              ctx.font = '800 ' + size + 'px ' + this.fontFamily
              ctx.textAlign = 'center'
              ctx.textBaseline = 'middle'
              ctx.lineJoin = 'round'
              ctx.globalAlpha = dimmed ? 0.12 : 0.3
              ctx.strokeStyle = canvasBg
              ctx.lineWidth = 5 / this.camera.k
              ctx.strokeText(node.label, node.x, node.y)
              ctx.globalAlpha = dimmed ? 0.16 : (this.hoveredId === node.id ? 0.95 : 0.4)
              ctx.fillStyle = node.color
              ctx.fillText(node.label, node.x, node.y)
            })
        }

        if (this.showArticles) {
          this.graphNodes
            .filter((node) => node.kind === 'article')
            .forEach((node) => {
              const dimmed = focusId && !focusNodes.has(node.id)
              ctx.globalAlpha = dimmed ? 0.1 : 0.6
              ctx.fillStyle = node.color
              ctx.beginPath()
              ctx.arc(node.x, node.y, 4.6, 0, Math.PI * 2)
              ctx.fill()
            })

          if (this.camera.k > 0.55 && this.canvasWidth >= 620) {
            this.graphNodes
              .filter((node) => node.kind === 'article')
              .forEach((node) => {
                const dimmed = focusId && !focusNodes.has(node.id)
                const size = 12 / Math.pow(this.camera.k, 0.72)
                ctx.font = '500 ' + size + 'px ' + this.fontFamily
                ctx.textAlign = 'center'
                ctx.textBaseline = 'top'
                ctx.globalAlpha = dimmed ? 0.08 : (this.hoveredId === node.id ? 0.95 : 0.82)
                ctx.fillStyle = metaColor
                const maxWidth = 132 / this.camera.k
                const label = this.truncateText(node.label, maxWidth)
                ctx.fillText(label, node.x, node.y + 9 / this.camera.k)
              })
          }
        }

        ctx.restore()
        ctx.globalAlpha = 1
      },
      focusNodeSet(focusId) {
        const set = new Set()
        if (!focusId) {
          return set
        }
        set.add(focusId)
        this.graphLinks.forEach((link) => {
          if (link.source.id === focusId) {
            set.add(link.target.id)
          }
          if (link.target.id === focusId) {
            set.add(link.source.id)
          }
        })
        return set
      },
      truncateText(text, maxWidth) {
        const ctx = this.ctx
        if (!ctx || ctx.measureText(text).width <= maxWidth) {
          return text
        }
        let low = 0
        let high = text.length
        while (low < high) {
          const mid = Math.ceil((low + high) / 2)
          if (ctx.measureText(text.slice(0, mid) + '…').width <= maxWidth) {
            low = mid
          } else {
            high = mid - 1
          }
        }
        return text.slice(0, low) + '…'
      },
      pickNode(clientX, clientY) {
        const rect = this.canvas.getBoundingClientRect()
        const x = (clientX - rect.left - this.camera.x) / this.camera.k
        const y = (clientY - rect.top - this.camera.y) / this.camera.k
        let picked = null
        let pickedDistance = Infinity
        this.graphNodes.forEach((node) => {
          if (node.kind === 'category' && !this.showCategories) {
            return
          }
          if (node.kind === 'article' && !this.showArticles) {
            return
          }
          const hitRadius = node.kind === 'category'
            ? Math.max(node.radius + 10, 22 / this.camera.k)
            : Math.max(11, 9 / this.camera.k)
          const distance = Math.hypot(node.x - x, node.y - y)
          if (distance <= hitRadius && distance < pickedDistance) {
            picked = node
            pickedDistance = distance
          }
        })
        return picked
      },
      onPointerDown(event) {
        if (event.button !== undefined && event.button !== 0) {
          return
        }
        this.pointer = {
          id: event.pointerId,
          x: event.clientX,
          y: event.clientY,
          moved: false
        }
        if (this.canvas && this.canvas.setPointerCapture) {
          this.canvas.setPointerCapture(event.pointerId)
        }
      },
      onPointerMove(event) {
        if (this.pointer && this.pointer.id === event.pointerId) {
          const dx = event.clientX - this.pointer.x
          const dy = event.clientY - this.pointer.y
          if (!this.pointer.moved && Math.abs(dx) + Math.abs(dy) > 3) {
            this.pointer.moved = true
            this.tooltip = null
            this.hoveredId = null
          }
          if (this.pointer.moved) {
            this.camera.x += dx
            this.camera.y += dy
            this.pointer.x = event.clientX
            this.pointer.y = event.clientY
            this.draw()
          }
          return
        }
        if (event.pointerType === 'touch') {
          return
        }
        this.hoverAt(event)
      },
      hoverAt(event) {
        const node = this.pickNode(event.clientX, event.clientY)
        if (!node) {
          if (this.hoveredId !== null) {
            this.hoveredId = null
            this.tooltip = null
            this.canvas.style.cursor = 'grab'
            this.draw()
          }
          return
        }
        const rect = this.canvas.getBoundingClientRect()
        const x = Math.min(event.clientX - rect.left + 16, this.canvasWidth - 210)
        const y = Math.min(event.clientY - rect.top + 16, this.canvasHeight - 64)
        if (this.hoveredId !== node.id) {
          this.hoveredId = node.id
          this.canvas.style.cursor = 'pointer'
          this.draw()
        }
        this.tooltip = {
          title: node.label,
          meta: node.kind === 'category'
            ? node.count + ' 篇文章 · 点击查看'
            : node.article.categoryName + (node.article.date ? ' · ' + node.article.date : ''),
          x,
          y
        }
      },
      onPointerUp(event) {
        if (!this.pointer) {
          return
        }
        const pointer = this.pointer
        this.pointer = null
        if (this.canvas && this.canvas.releasePointerCapture) {
          try {
            this.canvas.releasePointerCapture(event.pointerId)
          } catch (e) {
            // 指针已释放时忽略
          }
        }
        if (pointer.moved) {
          return
        }
        const node = this.pickNode(event.clientX, event.clientY)
        if (!node) {
          this.closeDetail()
          return
        }
        if (node.kind === 'category') {
          this.placeDetail(event)
          this.selectedSortId = node.sortId
          this.filterOpen = false
          this.draw()
        } else {
          this.openArticle(node.article)
        }
      },
      onPointerCancel() {
        this.pointer = null
      },
      onPointerLeave() {
        if (this.pointer) {
          return
        }
        this.hoveredId = null
        this.tooltip = null
        this.canvas.style.cursor = 'grab'
        this.draw()
      },
      onWheel(event) {
        if (!this.graphNodes.length) {
          return
        }
        const rect = this.canvas.getBoundingClientRect()
        const pointerX = event.clientX - rect.left
        const pointerY = event.clientY - rect.top
        const worldX = (pointerX - this.camera.x) / this.camera.k
        const worldY = (pointerY - this.camera.y) / this.camera.k
        const nextScale = Math.max(0.32, Math.min(2.4, this.camera.k * Math.exp(-event.deltaY * 0.0012)))
        this.camera = {
          x: pointerX - worldX * nextScale,
          y: pointerY - worldY * nextScale,
          k: nextScale
        }
        this.tooltip = null
        this.draw()
      },
      // 详情卡就近弹出：纵向跟随点击点，并夹在当前可见区域内；横向固定左侧，避开右侧工具条
      placeDetail(event) {
        const stage = this.$refs.canvasWrap
        if (!stage || !event) {
          return
        }
        const rect = stage.getBoundingClientRect()
        const panelHeight = 360
        const pad = 16
        const visibleTop = Math.max(0, -rect.top) + pad
        const visibleBottom = Math.min(rect.height, window.innerHeight - rect.top) - pad
        let y = event.clientY - rect.top + 16
        y = Math.min(Math.max(y, visibleTop), Math.max(visibleTop, visibleBottom - panelHeight))
        this.detailPos = { x: pad, y }
      },
      toggleFilter() {
        this.filterOpen = !this.filterOpen
      },
      toggleSort(sortId) {
        const index = this.hiddenSorts.indexOf(sortId)
        if (index >= 0) {
          this.hiddenSorts.splice(index, 1)
        } else {
          this.hiddenSorts.push(sortId)
        }
      },
      resetFilters() {
        this.keyword = ''
        this.minPosts = 1
        this.showCategories = true
        this.showArticles = true
        this.hiddenSorts = []
      },
      resetView() {
        this.closeDetail()
        this.filterOpen = false
        this.$nextTick(() => {
          this.rebuildGraph()
        })
      },
      closeDetail() {
        if (this.selectedSortId !== null) {
          this.selectedSortId = null
          this.draw()
        }
      },
      openArticle(article) {
        this.$router.push({ path: '/article/' + (article.slug || article.id) })
      },
      goCategory(detail) {
        if (!detail) {
          return
        }
        this.$router.push({ name: 'category', params: { slug: detail.slug || String(detail.id) } })
      },
      // 详情行日期只显示 MM-DD，与归档页文章行一致
      formatMonthDay(createTime) {
        const date = String(createTime || '').split(' ')[0]
        const parts = date.split('-')
        return parts.length >= 3 ? `${parts[1]}-${parts[2]}` : date
      },
      // 左栏分类 / 搜索：沿用归档页的跳转口径
      selectSort(sort) {
        this.$router.push({name: 'category', params: {slug: sort.slug || String(sort.id)}})
      },
      selectArticle(articleSearch) {
        if (!this.$common.isEmpty(articleSearch)) {
          this.$router.push({path: '/'})
        }
      },
      onDocumentPointerDown(event) {
        if (!this.filterOpen) {
          return
        }
        const page = this.$el
        const panel = page.querySelector('.graph-panel')
        const dock = page.querySelector('.graph-dock')
        if (panel && panel.contains(event.target)) {
          return
        }
        if (dock && dock.contains(event.target)) {
          return
        }
        this.filterOpen = false
      },
      onKeydown(event) {
        if (event.key !== 'Escape') {
          return
        }
        if (this.filterOpen) {
          this.filterOpen = false
          return
        }
        this.closeDetail()
      }
    }
  }
</script>

<style scoped>
  .graph-page {
    /* 栅格：<768 单栏；768–1279 左 280 + 主栏；≥1280 三栏 280/1fr/280 */
    display: grid;
    grid-template-columns: minmax(0, 1fr);
    gap: var(--ui-page-gap);
    align-items: start;
    width: var(--ui-page-inline);
    max-width: var(--ui-page-width);
    margin: 0 auto;
    padding: var(--ui-page-top-banner) var(--ui-page-gutter) var(--ui-page-bottom);
    background: var(--ui-page-bg);
    /* 文字层级：75% / 50% / 30%，与归档页一致 */
    --graph-75: rgba(0, 0, 0, 0.75);
    --graph-50: rgba(0, 0, 0, 0.5);
    --graph-30: rgba(0, 0, 0, 0.3);
    --graph-line: rgba(0, 0, 0, 0.1);
    --graph-canvas-bg: var(--ui-card-bg);
    --graph-grid: #52525b;
    --graph-meta: #737373;
    --graph-text: #1a1a1a;
    --graph-panel: #ffffff;
    --graph-panel-soft: rgba(255, 255, 255, 0.94);
    --graph-dock: #ebebeb;
    --graph-border: #d9d9d9;
    --graph-chip: var(--ui-accent);
    --graph-tooltip-bg: rgba(24, 24, 27, 0.94);
    --graph-tooltip-border: rgba(255, 255, 255, 0.16);
    --graph-tooltip-text: #fafafa;
    --graph-shadow: 0 8px 28px rgba(0, 0, 0, 0.12);
    color: var(--graph-text);
    font-family: var(--font-sans);
    -webkit-tap-highlight-color: transparent;
  }

  html.dark .graph-page {
    --graph-75: rgba(255, 255, 255, 0.75);
    --graph-50: rgba(255, 255, 255, 0.5);
    --graph-30: rgba(255, 255, 255, 0.3);
    --graph-line: rgba(255, 255, 255, 0.12);
    --graph-canvas-bg: var(--ui-card-bg);
    --graph-grid: #d4d4d8;
    --graph-meta: #a6a6a6;
    --graph-text: #e5e5e5;
    --graph-panel: #1a1a1a;
    --graph-panel-soft: rgba(26, 26, 26, 0.94);
    --graph-dock: #303030;
    --graph-border: #404040;
    --graph-chip: var(--ui-accent);
    --graph-tooltip-bg: rgba(24, 24, 27, 0.94);
    --graph-tooltip-border: rgba(255, 255, 255, 0.16);
    --graph-tooltip-text: #fafafa;
    --graph-shadow: 0 8px 28px rgba(0, 0, 0, 0.45);
  }

  .graph-aside {
    display: none;
    /* 与归档页 aside 一致：显式单列 1fr，避免子项按 max-content 撑破 280px 栏宽压到主栏 */
    grid-template-columns: minmax(0, 1fr);
    gap: 16px;
    align-content: start;
    min-width: 0;
  }

  .graph-side {
    display: none;
    min-width: 0;
  }

  .graph-main {
    min-width: 0;
  }

  /* 页头卡：与归档页 archive-head-card 同一套外壳与字号 */
  .graph-head-card {
    margin-bottom: var(--ui-page-gap);
    padding: var(--ui-card-padding-y) var(--ui-card-padding-x);
    border: var(--ui-card-border);
    border-radius: var(--ui-card-radius);
    background: var(--ui-card-bg);
    box-shadow: var(--ui-card-shadow);
  }

  .graph-head-title {
    margin-bottom: 8px;
    font-size: var(--text-xl);
    line-height: 32px;
    font-weight: 700;
    color: var(--ui-title-color);
  }

  .graph-head-sub {
    margin: 0;
    font-size: var(--text-sm);
    line-height: 20px;
    color: var(--graph-50);
  }

  /* 内容卡：内边距与外壳照归档 archive-card */
  .graph-card {
    padding: 24px 32px;
    border: var(--ui-card-border);
    border-radius: var(--ui-card-radius);
    background: var(--ui-card-bg);
    box-shadow: var(--ui-card-shadow);
  }

  /* 画布舞台：承载画布与所有浮动控件，高度固定，页面正常滚动 */
  .graph-stage {
    position: relative;
    height: clamp(440px, 62vh, 720px);
    overflow: hidden;
    border-radius: var(--radius-md);
    background: var(--graph-canvas-bg);
  }

  .graph-canvas {
    display: block;
    width: 100%;
    height: 100%;
    cursor: grab;
    touch-action: none;
  }

  .graph-canvas:active {
    cursor: grabbing;
  }

  .graph-status {
    position: absolute;
    top: 50%;
    left: 50%;
    max-width: calc(100% - 32px);
    transform: translate(-50%, -50%);
    text-align: center;
    color: var(--graph-meta);
    font-size: var(--text-sm);
    line-height: var(--leading-sm);
    pointer-events: none;
  }

  .graph-status p {
    margin: 0;
  }

  .graph-status__action {
    margin-top: var(--space-3);
    padding: 6px 14px;
    border: 1px solid var(--graph-border);
    border-radius: var(--radius-sm);
    background: var(--graph-panel);
    color: var(--graph-text);
    font-size: var(--text-sm);
    cursor: pointer;
    pointer-events: auto;
  }

  .graph-status__action:hover {
    border-color: var(--graph-chip);
    color: var(--graph-chip);
  }

  .graph-detail {
    position: absolute;
    top: var(--detail-y, 76px);
    left: var(--detail-x, 16px);
    z-index: 28;
    display: flex;
    flex-direction: column;
    width: min(352px, calc(100% - 32px));
    max-height: min(420px, calc(100dvh - 180px));
    border: 1px solid var(--graph-border);
    border-radius: var(--radius-md);
    background: var(--graph-panel-soft);
    backdrop-filter: blur(10px);
    box-shadow: var(--graph-shadow);
  }

  .graph-detail__top {
    flex: none;
    padding: 8px 14px 10px;
    border-bottom: 1px solid var(--graph-border);
  }

  .graph-detail__head {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 8px;
  }

  .graph-detail__tier {
    color: var(--graph-meta);
    font-size: 11px;
    font-weight: 700;
    letter-spacing: 0.04em;
  }

  .graph-detail__close {
    display: grid;
    place-items: center;
    width: 24px;
    height: 24px;
    padding: 0;
    border: 0;
    border-radius: var(--radius-sm);
    background: transparent;
    color: var(--graph-meta);
    font-size: 15px;
    cursor: pointer;
  }

  .graph-detail__close:hover {
    background: var(--graph-dock);
    color: var(--graph-text);
  }

  .graph-detail__title {
    display: block;
    margin-top: 2px;
    color: var(--graph-text);
    text-decoration: none;
  }

  .graph-detail__title strong {
    font-size: 15px;
    font-weight: 800;
    line-height: 1.4;
    overflow-wrap: anywhere;
  }

  .graph-detail__title:hover strong {
    text-decoration: underline;
  }

  .graph-detail__meta {
    margin: 4px 0 0;
    color: var(--graph-meta);
    font-size: 12px;
    line-height: 1.5;
  }

  .graph-detail__body {
    min-height: 0;
    padding: 2px 14px 8px;
    overflow-y: auto;
    overscroll-behavior: contain;
  }

  .graph-detail__list {
    margin: 0;
    padding: 0;
    list-style: none;
  }

  /* 文章行：40px 高，日期 | 虚线轴 + 圆点 | 标题，与归档页 archive-row 一致 */
  .graph-detail__list a {
    display: flex;
    align-items: center;
    height: 40px;
    border-radius: var(--radius-sm);
    color: var(--graph-75);
    text-decoration: none;
  }

  .graph-detail__item-date {
    flex: 0 0 52px;
    padding-right: 8px;
    color: var(--graph-50);
    font-size: var(--text-sm);
    line-height: var(--leading-sm);
    font-variant-numeric: tabular-nums;
    text-align: right;
    transition: color 0.2s ease;
  }

  .graph-detail__list a:hover .graph-detail__item-date {
    color: var(--textBlue);
  }

  /* 时间轴虚线：2px dashed，贯穿整行 */
  .graph-detail__item-axis {
    position: relative;
    display: flex;
    align-items: center;
    justify-content: center;
    align-self: stretch;
    flex: 0 0 20px;
  }

  .graph-detail__item-axis::before {
    content: "";
    position: absolute;
    top: 0;
    bottom: 0;
    left: 50%;
    border-left: 2px dashed var(--graph-line);
    transform: translateX(-1px);
  }

  /* 文章节点：4px 主色圆点，外圈垫出留白，悬停拉长成胶囊 */
  .graph-detail__item-dot {
    position: relative;
    z-index: 1;
    width: 4px;
    height: 4px;
    border-radius: 2px;
    background: var(--ui-accent);
    box-shadow: 0 0 0 4px var(--graph-panel);
    transition: height 0.2s ease, border-radius 0.2s ease;
  }

  .graph-detail__list a:hover .graph-detail__item-dot {
    height: 18px;
  }

  .graph-detail__item-title {
    flex: 1 1 auto;
    min-width: 0;
    margin-left: 8px;
    overflow: hidden;
    color: var(--graph-75);
    font-size: var(--text-md);
    font-weight: 700;
    line-height: 24px;
    text-overflow: ellipsis;
    white-space: nowrap;
    transition: color 0.2s ease, transform 0.2s ease;
  }

  .graph-detail__list a:hover .graph-detail__item-title {
    color: var(--textBlue);
    transform: translateX(4px);
  }

  .graph-detail__more {
    flex: none;
    margin: 0 14px 10px;
    padding: 6px 0 0;
    border: 0;
    border-top: 1px solid var(--graph-border);
    background: transparent;
    color: var(--graph-chip);
    font-size: 12px;
    text-align: left;
    cursor: pointer;
  }

  .graph-detail__more:hover {
    text-decoration: underline;
  }

  .graph-dock {
    position: absolute;
    top: 16px;
    right: 16px;
    z-index: 30;
    display: flex;
    flex-direction: column;
    gap: 2px;
    padding: 6px;
    border-radius: var(--radius-pill);
    background: var(--graph-dock);
    box-shadow: 0 5.6px 20px rgba(0, 0, 0, 0.16);
  }

  .graph-dock__btn {
    position: relative;
    display: grid;
    place-items: center;
    width: 46px;
    height: 46px;
    padding: 0;
    border: 0;
    border-radius: 50%;
    background: transparent;
    color: var(--graph-text);
    font-size: 22px;
    cursor: pointer;
    transition: background-color 0.2s ease, color 0.2s ease;
  }

  .graph-dock__btn:hover {
    background: color-mix(in srgb, var(--graph-text) 8%, transparent);
    color: var(--graph-chip);
  }

  .graph-dock__btn.is-active {
    color: var(--graph-chip);
  }

  .graph-dock__btn:focus-visible {
    outline: 2px solid var(--graph-text);
    outline-offset: 2px;
  }

  .graph-dock__btn::after {
    content: attr(data-tip);
    position: absolute;
    top: 50%;
    right: calc(100% + 14px);
    visibility: hidden;
    padding: 4px 8px;
    border: 1.5px solid var(--graph-text);
    border-radius: var(--radius-sm);
    background: var(--graph-panel);
    color: var(--graph-text);
    font-size: 12px;
    font-weight: 600;
    line-height: 1.3;
    white-space: nowrap;
    opacity: 0;
    transform: translateY(-50%);
    transition: opacity 0.16s ease, visibility 0.16s ease;
    pointer-events: none;
  }

  .graph-dock__btn:hover::after,
  .graph-dock__btn:focus-visible::after {
    visibility: visible;
    opacity: 1;
  }

  .graph-panel {
    position: absolute;
    top: 32px;
    right: 82px;
    z-index: 30;
    display: flex;
    flex-direction: column;
    width: 304px;
    max-height: calc(100% - 108px);
    border: 1.5px solid var(--graph-text);
    border-radius: var(--radius-md);
    background: var(--graph-panel);
    box-shadow: var(--graph-shadow);
  }

  .graph-panel__arrow {
    position: absolute;
    top: 20px;
    right: -7px;
    width: 12px;
    height: 12px;
    border-top: 1.5px solid var(--graph-text);
    border-right: 1.5px solid var(--graph-text);
    background: var(--graph-panel);
    transform: rotate(45deg);
  }

  .graph-panel__body {
    min-height: 0;
    padding: 0 12px 4px;
    overflow-y: auto;
    overscroll-behavior: contain;
  }

  .graph-panel__section + .graph-panel__section {
    border-top: 1px solid var(--graph-border);
  }

  .graph-panel__section-title {
    display: flex;
    align-items: center;
    gap: 8px;
    margin: 0;
    padding: 10px 0 2px;
    color: var(--graph-text);
    font-size: 13px;
    font-weight: 700;
  }

  .graph-panel__section-title::before {
    content: "";
    flex: none;
    align-self: stretch;
    width: 4px;
    border-radius: var(--radius-pill);
    background: var(--graph-text);
  }

  .graph-panel__fields {
    display: flex;
    flex-direction: column;
    gap: 8px;
    padding: 2px 0 12px;
  }

  .graph-panel__search {
    display: block;
  }

  .graph-panel__search input {
    width: 100%;
    padding: 6px 8px;
    border: 1px solid var(--graph-border);
    border-radius: var(--radius-sm);
    background: transparent;
    color: var(--graph-text);
    font-family: inherit;
    font-size: 13px;
    line-height: 1.5;
    outline: none;
  }

  .graph-panel__search input::placeholder {
    color: var(--graph-meta);
  }

  .graph-panel__search input:focus {
    border-color: var(--graph-chip);
  }

  .graph-panel__range {
    display: flex;
    align-items: center;
    gap: 7px;
    color: var(--graph-text);
    font-size: 13px;
    cursor: pointer;
  }

  .graph-panel__range input {
    flex: 1;
    min-width: 0;
    accent-color: var(--graph-text);
  }

  .graph-panel__range output {
    min-width: 20px;
    color: var(--graph-meta);
    font-size: 12px;
    font-variant-numeric: tabular-nums;
    text-align: right;
  }

  .graph-panel__grid {
    display: grid;
    grid-template-columns: 1fr;
    gap: 1px;
    max-height: 200px;
    padding-bottom: 2px;
    overflow-y: auto;
    overscroll-behavior: contain;
    scrollbar-width: thin;
  }

  .graph-panel__check {
    position: relative;
    display: flex;
    align-items: center;
    gap: 8px;
    padding: 5px 6px;
    border-radius: var(--radius-sm);
    color: var(--graph-text);
    font-size: 13px;
    cursor: pointer;
    transition: background-color 0.16s ease;
  }

  .graph-panel__check:hover {
    background: color-mix(in srgb, var(--graph-text) 6%, transparent);
  }

  .graph-panel__check input {
    position: absolute;
    width: 1px;
    height: 1px;
    opacity: 0;
    pointer-events: none;
  }

  .graph-panel__box {
    position: relative;
    flex: none;
    width: 15px;
    height: 15px;
    border: 1.5px solid var(--graph-border);
    border-radius: 50%;
    transition: border-color 0.16s ease, background-color 0.16s ease;
  }

  .graph-panel__box::after {
    content: "";
    position: absolute;
    top: 42%;
    left: 50%;
    width: 4px;
    height: 7px;
    border: solid var(--graph-panel);
    border-width: 0 1.5px 1.5px 0;
    opacity: 0;
    transform: translate(-50%, -50%) rotate(45deg);
    transition: opacity 0.12s ease;
  }

  .graph-panel__check input:checked + .graph-panel__box {
    border-color: var(--graph-chip);
    background: var(--graph-chip);
  }

  .graph-panel__check input:checked + .graph-panel__box::after {
    opacity: 1;
  }

  .graph-panel__check input:focus-visible + .graph-panel__box {
    box-shadow: inset 0 0 0 2px color-mix(in srgb, var(--graph-chip) 55%, transparent);
  }

  .graph-panel__dot {
    flex: none;
    width: 8px;
    height: 8px;
    border-radius: 50%;
    background: var(--graph-meta);
  }

  .graph-panel__check[data-color-index="0"] .graph-panel__dot { background: #d84f4b; }
  .graph-panel__check[data-color-index="1"] .graph-panel__dot { background: #3f7cac; }
  .graph-panel__check[data-color-index="2"] .graph-panel__dot { background: #4f9d8f; }
  .graph-panel__check[data-color-index="3"] .graph-panel__dot { background: #d39b2a; }
  .graph-panel__check[data-color-index="4"] .graph-panel__dot { background: #8a68a6; }
  .graph-panel__check[data-color-index="5"] .graph-panel__dot { background: #b86b43; }
  .graph-panel__check[data-color-index="6"] .graph-panel__dot { background: #668f3f; }
  .graph-panel__check[data-color-index="7"] .graph-panel__dot { background: #8a7470; }

  html.dark .graph-panel__check[data-color-index="0"] .graph-panel__dot { background: #e25552; }
  html.dark .graph-panel__check[data-color-index="1"] .graph-panel__dot { background: #5c91c2; }
  html.dark .graph-panel__check[data-color-index="2"] .graph-panel__dot { background: #59aaa0; }
  html.dark .graph-panel__check[data-color-index="3"] .graph-panel__dot { background: #e0ae3a; }
  html.dark .graph-panel__check[data-color-index="4"] .graph-panel__dot { background: #a57abc; }
  html.dark .graph-panel__check[data-color-index="5"] .graph-panel__dot { background: #d17a4e; }
  html.dark .graph-panel__check[data-color-index="6"] .graph-panel__dot { background: #7bac54; }
  html.dark .graph-panel__check[data-color-index="7"] .graph-panel__dot { background: #ad9189; }

  .graph-panel__check-label {
    flex: 1;
    min-width: 0;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  .graph-panel__count {
    flex: none;
    color: var(--graph-meta);
    font-size: 11px;
    font-variant-numeric: tabular-nums;
  }

  .graph-panel__foot {
    flex: none;
    padding: 0 12px 8px;
  }

  .graph-panel__foot button {
    padding: 4px 0;
    border: 0;
    background: transparent;
    color: var(--graph-meta);
    font-size: 12px;
    cursor: pointer;
  }

  .graph-panel__foot button:hover {
    color: var(--graph-chip);
  }

  .graph-tooltip {
    position: absolute;
    z-index: 40;
    display: flex;
    flex-direction: column;
    gap: 2px;
    max-width: 200px;
    padding: 10px 12px;
    border: 1px solid var(--graph-tooltip-border);
    border-radius: 8px;
    background: var(--graph-tooltip-bg);
    color: var(--graph-tooltip-text);
    pointer-events: none;
  }

  .graph-tooltip strong {
    font-size: 14px;
    font-weight: 800;
    line-height: 1.35;
    overflow-wrap: anywhere;
  }

  .graph-tooltip span {
    color: rgba(250, 250, 250, 0.72);
    font-size: 12px;
    line-height: 1.4;
  }

  .graph-fade-enter-active,
  .graph-fade-leave-active {
    transition: opacity 0.18s ease;
  }

  .graph-fade-enter-from,
  .graph-fade-leave-to {
    opacity: 0;
  }

  .graph-pop-enter-active,
  .graph-pop-leave-active {
    transition: opacity 0.18s ease-out, transform 0.2s cubic-bezier(0.22, 1, 0.36, 1);
  }

  .graph-pop-enter-from,
  .graph-pop-leave-to {
    opacity: 0;
    transform: translateX(8px);
  }

  /* 768 起：左栏 + 主栏；画布保持固定高度，不随侧栏高度拉伸 */
  @media (min-width: 768px) {
    .graph-page {
      grid-template-columns: var(--ui-aside-width) minmax(0, 1fr);
    }

    .graph-aside {
      display: grid;
    }
  }

  /* 1280 起：左 280 / 主栏自适应 / 右 280 */
  @media (min-width: 1280px) {
    .graph-page {
      grid-template-columns: var(--ui-aside-width) minmax(0, 1fr) var(--ui-aside-width);
    }

    .graph-side {
      display: grid;
    }
  }

  /* 767 以下：卡片收紧内边距，画布高度随视口收缩 */
  @media (max-width: 767px) {
    .graph-card {
      padding: 18px 16px;
    }

    .graph-stage {
      height: clamp(380px, 58vh, 560px);
    }
  }

  @media (max-width: 1100px) {
    .graph-dock {
      width: 52px;
      padding: 4px;
    }

    .graph-dock__btn {
      width: 44px;
      height: 44px;
      font-size: 20px;
    }

    .graph-panel {
      right: 78px;
    }
  }

  @media (max-width: 620px) {
    .graph-dock {
      top: auto;
      right: 12px;
      bottom: 16px;
      left: 12px;
      width: auto;
      flex-direction: row;
      justify-content: space-around;
      gap: 0;
      padding: 4px;
      background: #e7e7e7;
      transform: none;
    }

    html.dark .graph-dock {
      background: #181818;
    }

    .graph-dock__btn {
      flex: 1;
      width: auto;
      height: 38px;
      border-radius: var(--radius-md);
    }

    .graph-dock__btn::after {
      display: none;
    }

    .graph-panel {
      top: auto;
      right: 12px;
      bottom: 74px;
      left: 12px;
      width: auto;
      max-height: 62dvh;
      border-width: 1px;
    }

    .graph-panel__arrow {
      display: none;
    }

    .graph-detail {
      top: auto;
      right: 12px;
      bottom: 74px;
      left: 12px;
      width: auto;
      max-height: 45dvh;
    }

    .graph-detail__more {
      margin-bottom: 8px;
    }

    .graph-panel__grid {
      max-height: 150px;
    }

    .graph-tooltip {
      display: none;
    }
  }

  @media (max-width: 390px) {
    .graph-detail {
      max-height: 42dvh;
    }

    .graph-panel {
      max-height: 58dvh;
    }
  }

  @media (prefers-reduced-motion: reduce) {
    .graph-dock__btn,
    .graph-panel__check,
    .graph-panel__box,
    .graph-panel__box::after,
    .graph-fade-enter-active,
    .graph-fade-leave-active,
    .graph-pop-enter-active,
    .graph-pop-leave-active {
      transition: none;
    }
  }
</style>
