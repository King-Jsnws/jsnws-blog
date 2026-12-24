<template>
  <!-- 留言墙：结构与样式逐项对齐参考站 /wall/all（基准见 ref/ref-wall.html、ref/ref-wall.css） -->
  <div class="wall-page">
    <!-- 背景网格：参考页 64px 细线网格 -->
    <div class="wall-grid" aria-hidden="true"></div>

    <header class="wall-head">
      <div class="wall-dots" aria-hidden="true">
        <span class="wall-dot wall-dot-1"></span>
        <span class="wall-dot wall-dot-2"></span>
        <span class="wall-dot wall-dot-3"></span>
        <span class="wall-dot wall-dot-4"></span>
        <span class="wall-dot wall-dot-5"></span>
      </div>
      <h1 class="wall-title"><span>留言墙</span></h1>
      <p class="wall-subtitle">想对我说些什么？来吧</p>
      <div class="wall-divider" aria-hidden="true">
        <i></i><b></b><i></i>
      </div>
    </header>

    <!-- 筛选标签：文案与顺序照参考页，选中态主题蓝实心 -->
    <div class="wall-tabs" role="tablist">
      <button v-for="tab in tabs"
              :key="tab.key"
              type="button"
              role="tab"
              class="wall-tab"
              :class="{ 'is-active': activeTab === tab.key }"
              :aria-selected="activeTab === tab.key"
              @click="activeTab = tab.key">{{ tab.label }}</button>
    </div>

    <main class="wall-main">
      <div class="wall-inner">
        <div v-if="filtered.length" class="wall-columns">
          <div v-for="(column, index) in columns" :key="index" class="wall-column">
            <article v-for="item in column"
                     :key="item.id"
                     class="wall-card wall-paper-texture"
                     :style="cardStyle(item)">
              <span class="wall-pin" aria-hidden="true" :style="pinStyle()"></span>
              <span class="wall-tag">{{ categoryOf(item) }}</span>
              <div class="wall-body">
                <div class="wall-text wall-hide-sliding">{{ item.message }}</div>
              </div>
              <div class="wall-meta">
                <span class="wall-name">{{ displayName(item) }}</span>
                <span class="wall-time">{{ timeAgo(item.createTime) }}</span>
              </div>
            </article>
          </div>
        </div>

        <div v-else-if="!loading" class="wall-empty">
          <p>这里还没有留言</p>
        </div>

        <!-- 分页：后端带 pageNum/pageSize 返回 Page，这里按 20 条一页追加，不打断当前筛选 -->
        <div v-if="hasMore" class="wall-more">
          <button type="button" class="wall-more-btn" :disabled="loadingMore" @click="loadMore">
            {{ loadingMore ? '加载中…' : '加载更多留言' }}
          </button>
        </div>
      </div>
    </main>

    <!-- 写留言：对应参考页右下角 + 按钮 -->
    <button type="button" class="wall-fab" aria-label="写留言" @click="openCompose">
      <span aria-hidden="true">+</span>
    </button>

    <footer class="wall-foot">
      <p>— 每一条留言，都是一颗发光的心 —</p>
    </footer>

    <!-- 页脚：不再套一层带底色的容器，动物装饰直接压在留言墙背景上 -->
    <MyFooter></MyFooter>

    <!-- 写留言弹窗：字段与参考页一致（内容 / 名称 / 邮箱 / 分类 / 配色 / 提交），
         弹窗内容区自身滚动、提交按钮固定在底部，分类下拉为固定定位浮层不会超出弹窗 -->
    <transition name="wall-fade">
      <div v-if="composeOpen" class="wall-compose-mask" role="dialog" aria-modal="true" aria-label="留言">
        <button type="button" class="wall-compose-close-area" aria-label="关闭" @click="closeCompose"></button>
        <div class="wall-compose">
          <div class="wall-compose-head">
            <h2>留言</h2>
            <button type="button" class="wall-compose-x" aria-label="关闭" @click="closeCompose">
              <svg viewBox="0 0 24 24" width="16" height="16" aria-hidden="true">
                <path fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" d="M6 6l12 12M18 6L6 18"/>
              </svg>
            </button>
          </div>

          <div class="wall-compose-body">
            <label class="wall-compose-label" for="wall-compose-input">留言内容</label>
            <textarea id="wall-compose-input"
                      ref="composeInput"
                      v-model="composeText"
                      class="wall-compose-input"
                      maxlength="200"
                      placeholder="示例: 你好呀！"></textarea>

            <label class="wall-compose-label" for="wall-compose-name">你的名称（选填）</label>
            <input id="wall-compose-name"
                   v-model="composeName"
                   class="wall-compose-input wall-compose-input--single"
                   type="text"
                   maxlength="32"
                   placeholder="King">

            <label class="wall-compose-label" for="wall-compose-email">你的邮箱（选填）</label>
            <input id="wall-compose-email"
                   v-model="composeEmail"
                   class="wall-compose-input wall-compose-input--single"
                   type="email"
                   maxlength="128"
                   placeholder="king@jsnws.com">

            <span class="wall-compose-label">留言分类</span>
            <div ref="selectTrigger" class="wall-select">
              <button type="button"
                      class="wall-select-btn"
                      :class="{ 'is-open': dropdownOpen }"
                      aria-haspopup="listbox"
                      :aria-expanded="dropdownOpen ? 'true' : 'false'"
                      @click="toggleDropdown">
                <span :class="{ 'is-placeholder': !composeCategory }">{{ categoryLabel(composeCategory) || "示例: 想对我说的话" }}</span>
                <svg class="wall-select-arrow" :class="{ 'is-open': dropdownOpen }" viewBox="0 0 24 24" width="16" height="16" aria-hidden="true">
                  <path fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" d="M6 9l6 6 6-6"/>
                </svg>
              </button>
            </div>

            <span class="wall-compose-label">留言墙颜色</span>
            <div class="wall-colors">
              <button v-for="palette in palettes"
                      :key="palette.key"
                      type="button"
                      class="wall-color"
                      :class="{ 'is-on': composeColor === palette.key }"
                      :style="{ background: 'linear-gradient(145deg,' + palette.from + ',' + palette.to + ')' }"
                      :aria-label="'配色 ' + palette.key"
                      :aria-pressed="composeColor === palette.key ? 'true' : 'false'"
                      @click="composeColor = palette.key">
              </button>
            </div>
          </div>

          <div class="wall-compose-foot">
            <button type="button" class="wall-compose-submit" :disabled="composing" @click="submitCompose">提交</button>
          </div>
        </div>
      </div>
    </transition>

    <!-- 分类下拉浮层：teleport 到 body + fixed 定位，限制最大高度并自动向上展开，避免被弹窗裁切 -->
    <Teleport to="body">
      <div v-if="dropdownOpen" class="wall-select-panel" :style="panelStyle" role="listbox">
        <button v-for="option in categories"
                :key="option.key"
                type="button"
                class="wall-select-opt"
                :class="{ 'is-on': composeCategory === option.key }"
                role="option"
                :aria-selected="composeCategory === option.key ? 'true' : 'false'"
                @click="pickCategory(option.key)">{{ option.label }}</button>
      </div>
    </Teleport>
  </div>
</template>

<script>
  import MyFooter from "../components/common/MyFooter.vue";

  // 便签配色：五档浅色（淡黄 / 淡粉 / 淡绿 / 淡紫 / 淡蓝），与参考页五套便签底色一致，
  // 档位之间色调不同、肉眼可区分；字段值仍是 blue1~blue5，与后端 color 取值一一对应
  const PALETTES = [
    {key: "blue1", from: "#FEF3C7", to: "#FDE68A"},
    {key: "blue2", from: "#FFE4E6", to: "#FECDD3"},
    {key: "blue3", from: "#DCFCE7", to: "#BBF7D0"},
    {key: "blue4", from: "#EDE9FE", to: "#DDD6FE"},
    {key: "blue5", from: "#DBEAFE", to: "#BFDBFE"}
  ];

  // 留言分类：与后端 tree_hole.category 取值、卡片胶囊文案一一对应
  const CATEGORIES = [
    {key: "info", label: "想对我说的话"},
    {key: "suggest", label: "对我的建议"},
    {key: "bug", label: "反馈Bug"},
    {key: "features", label: "提个需求"},
    {key: "other", label: "其他"}
  ];

  // 倾斜角：参考页实测在 -3.5deg ~ 4deg 之间随机，这里固定序列保证刷新后不错乱
  const ROTATIONS = [-3, 2.5, -1.8, 4, -3.5, 1.5, -2.8, 3, -3.2, 1.8];

  export default {
    name: "WallView",
    components: {MyFooter},
    data() {
      return {
        loading: true,
        messages: [],
        // 留言墙分页：每页 20 条，追加式加载；后端返回 Page（records/total/pages）或数组都兼容
        pagination: {pageNum: 1, pageSize: 20, total: 0, pages: 0},
        loadingMore: false,
        activeTab: "all",
        viewportWidth: window.innerWidth,
        palettes: PALETTES,
        categories: CATEGORIES,
        composeOpen: false,
        composeText: "",
        composeName: "",
        composeEmail: "",
        composeCategory: "info",
        composeColor: "blue3",
        composing: false,
        dropdownOpen: false,
        panelStyle: {},
        resizeHandler: null,
        documentMousedownHandler: null
      };
    },
    created() {
      this.getMessages();
    },
    mounted() {
      this.resizeHandler = () => {
        this.viewportWidth = window.innerWidth;
        if (this.dropdownOpen) {
          this.positionPanel();
        }
      };
      this.documentMousedownHandler = (event) => {
        if (!this.dropdownOpen) {
          return;
        }
        const trigger = this.$refs.selectTrigger;
        const panel = document.querySelector(".wall-select-panel");
        if ((trigger && trigger.contains(event.target)) || (panel && panel.contains(event.target))) {
          return;
        }
        this.dropdownOpen = false;
      };
      window.addEventListener("resize", this.resizeHandler);
      document.addEventListener("mousedown", this.documentMousedownHandler);
    },
    beforeUnmount() {
      window.removeEventListener("resize", this.resizeHandler);
      document.removeEventListener("mousedown", this.documentMousedownHandler);
    },
    computed: {
      // 标签文案与顺序照参考页：精选为参考页的运营位，站内分类无对应值，恒为空
      tabs() {
        return [
          {key: "all", label: "全部"},
          {key: "choice", label: "精选"},
          {key: "info", label: "想对我说的话"},
          {key: "suggest", label: "对我的建议"},
          {key: "bug", label: "反馈Bug"},
          {key: "features", label: "提个需求"},
          {key: "other", label: "其他"}
        ];
      },
      filtered() {
        if (this.activeTab === "all") {
          return this.messages;
        }
        if (this.activeTab === "choice") {
          return [];
        }
        return this.messages.filter((item) => this.categoryKey(item) === this.activeTab);
      },
      columnCount() {
        const width = this.viewportWidth;
        if (width >= 1024) {
          return 4;
        }
        if (width >= 768) {
          return 3;
        }
        if (width >= 640) {
          return 2;
        }
        return 1;
      },
      columns() {
        const total = this.columnCount;
        const list = Array.from({length: total}, () => []);
        this.filtered.forEach((item, index) => {
          list[index % total].push(item);
        });
        return list;
      },
      // 还有下一页时才显示「加载更多」
      hasMore() {
        return this.pagination.pageNum < this.pagination.pages;
      }
    },
    methods: {
      // 留言墙数据：站内留言墙接口（树洞留言），与留言页留言板的 comment 接口不共用
      getMessages(pageNum = 1) {
        const append = pageNum > 1;
        if (append) {
          this.loadingMore = true;
        } else {
          this.loading = true;
        }
        this.$http.get("/webInfo/listTreeHole", {pageNum: pageNum, pageSize: this.pagination.pageSize})
          .then((res) => {
            const payload = res ? res.data : null;
            const list = this.pickRecords(payload);
            this.pagination.pageNum = pageNum;
            this.applyPagination(payload, list.length);
            this.messages = append ? this.messages.concat(list) : list;
          })
          .catch((error) => {
            this.$message({
              message: error.message,
              type: "error"
            });
          })
          .finally(() => {
            this.loading = false;
            this.loadingMore = false;
          });
      },
      // 兼容 Page 与数组两种返回：Page 取 records
      pickRecords(payload) {
        if (Array.isArray(payload)) {
          return payload;
        }
        return payload && Array.isArray(payload.records) ? payload.records : [];
      },
      // 老接口（数组）没有分页字段，按一次性全量处理，不显示加载更多
      applyPagination(payload, size) {
        if (Array.isArray(payload) || !payload) {
          this.pagination.pages = 1;
          this.pagination.total = size;
          return;
        }
        this.pagination.total = Number(payload.total) || 0;
        const sizePerPage = Number(payload.size) || this.pagination.pageSize;
        this.pagination.pages = Number(payload.pages) || (this.pagination.total ? Math.ceil(this.pagination.total / sizePerPage) : 1);
      },
      loadMore() {
        if (this.loadingMore || !this.hasMore) {
          return;
        }
        this.getMessages(this.pagination.pageNum + 1);
      },
      categoryKey(item) {
        const keys = CATEGORIES.map((category) => category.key);
        return item && keys.indexOf(item.category) > -1 ? item.category : "other";
      },
      categoryLabel(key) {
        const found = CATEGORIES.filter((category) => category.key === key)[0];
        return found ? found.label : "";
      },
      // 便签配色：优先用留言人选的 color，未选/非法时按序号轮换参考页五套配色
      palette(item) {
        const index = Math.max(this.messages.indexOf(item), 0);
        const picked = PALETTES.filter((palette) => palette.key === (item && item.color))[0];
        return picked || PALETTES[index % PALETTES.length];
      },
      cardStyle(item) {
        const index = Math.max(this.messages.indexOf(item), 0);
        const palette = this.palette(item);
        return {
          rotate: ROTATIONS[index % ROTATIONS.length] + "deg",
          animationDelay: 300 + index * 180 + "ms",
          background: "linear-gradient(145deg," + palette.from + "," + palette.to + ")"
        };
      },
      pinStyle() {
        // 图钉统一用站内主题蓝
        return {
          background: "linear-gradient(135deg, #9CCBFF, var(--themeBackground))"
        };
      },
      categoryOf(item) {
        return this.categoryLabel(this.categoryKey(item));
      },
      // 昵称口径：访客自填名称优先，其次关联用户展示名，都没有时匿名网友
      displayName(item) {
        if (item == null) {
          return "匿名网友";
        }
        return item.nickname || "匿名网友";
      },
      // 相对时间：参考页格式（刚刚 / N分钟前 / N小时前 / N天前 / N月前 / N年前）
      timeAgo(value) {
        if (this.$common.isEmpty(value)) {
          return "";
        }
        const date = new Date(String(value).replace(/-/g, "/"));
        if (isNaN(date.getTime())) {
          return String(value).slice(0, 10);
        }
        const diff = Date.now() - date.getTime();
        const minute = 60 * 1000;
        const hour = 60 * minute;
        const day = 24 * hour;
        const cn = ["零", "一", "两", "三", "四", "五", "六", "七", "八", "九", "十", "十一", "十二"];
        if (diff < minute) {
          return "刚刚";
        }
        if (diff < hour) {
          return Math.floor(diff / minute) + "分钟前";
        }
        if (diff < day) {
          return Math.floor(diff / hour) + "小时前";
        }
        if (diff < 30 * day) {
          return Math.floor(diff / day) + "天前";
        }
        if (diff < 365 * day) {
          const months = Math.max(1, Math.min(12, Math.floor(diff / (30 * day))));
          if (months === 6) {
            return "半年前";
          }
          return cn[months] + "月前";
        }
        const years = Math.max(1, Math.floor(diff / (365 * day)));
        return (years <= 2 ? cn[years] : years) + "年前";
      },
      openCompose() {
        this.composeText = "";
        this.composeName = "";
        this.composeEmail = "";
        this.composeCategory = "info";
        this.composeColor = "blue3";
        this.dropdownOpen = false;
        this.composeOpen = true;
        this.$nextTick(() => {
          if (this.$refs.composeInput) {
            this.$refs.composeInput.focus();
          }
        });
      },
      closeCompose() {
        if (this.composing) {
          return;
        }
        this.dropdownOpen = false;
        this.composeOpen = false;
      },
      toggleDropdown() {
        if (this.dropdownOpen) {
          this.dropdownOpen = false;
          return;
        }
        this.dropdownOpen = true;
        this.$nextTick(() => {
          this.positionPanel();
        });
      },
      // 下拉浮层定位：优先贴住输入框下方，弹窗内下方放不下时向上展开，整体不越出弹窗与视口
      positionPanel() {
        const trigger = this.$refs.selectTrigger;
        if (!trigger) {
          return;
        }
        const modal = document.querySelector(".wall-compose");
        const rect = trigger.getBoundingClientRect();
        const modalRect = modal ? modal.getBoundingClientRect() : {top: 0, bottom: window.innerHeight};
        const gap = 8;
        const optionHeight = 40;
        const padding = 12;
        const desired = this.categories.length * optionHeight + padding;
        const limitBottom = Math.min(window.innerHeight, modalRect.bottom) - 8;
        const limitTop = Math.max(0, modalRect.top) + 8;
        const spaceBelow = limitBottom - rect.bottom - gap;
        const spaceAbove = rect.top - limitTop - gap;
        const openUp = desired > spaceBelow && spaceAbove > spaceBelow;
        const maxHeight = Math.max(optionHeight + padding, Math.min(desired, openUp ? spaceAbove : spaceBelow));
        const style = {
          left: rect.left + "px",
          width: rect.width + "px",
          maxHeight: maxHeight + "px"
        };
        if (openUp) {
          style.top = rect.top - gap - maxHeight + "px";
        } else {
          style.top = rect.bottom + gap + "px";
        }
        this.panelStyle = style;
      },
      pickCategory(key) {
        this.composeCategory = key;
        this.dropdownOpen = false;
      },
      submitCompose() {
        const content = this.composeText.trim();
        if (content === "") {
          this.$message({
            message: "你还没写呢~",
            type: "warning"
          });
          return;
        }
        const payload = {
          message: content,
          nickname: this.composeName.trim(),
          category: this.composeCategory,
          color: this.composeColor
        };
        if (this.composeEmail.trim() !== "") {
          payload.email = this.composeEmail.trim();
        }
        this.composing = true;
        this.$http.post("/webInfo/saveTreeHole", payload)
          .then(() => {
            this.composing = false;
            this.composeOpen = false;
            this.$message({
              message: "发送成功",
              type: "success"
            });
            this.getMessages();
          })
          .catch((error) => {
            this.composing = false;
            this.$message({
              message: error.message,
              type: "error"
            });
          });
      }
    }
  };
</script>

<style scoped>
  .wall-page {
    position: relative;
    min-height: 100vh;
    overflow-x: hidden;
    background: #f9fafb;
    color: #111827;
    -webkit-font-smoothing: antialiased;
    /* 页脚表面跟随留言墙自身背景：动物装饰区不再铺页脚底色，避免多出一块色块 */
    --footerSurface: transparent;
  }

  html.dark .wall-page {
    background: #0f172a;
    color: #ffffff;
  }

  /* ===== 背景网格：64px 细线，颜色照参考页 ===== */
  .wall-grid {
    position: fixed;
    inset: 0;
    pointer-events: none;
    background-image: linear-gradient(rgba(148, 163, 184, 0.06) 1px, transparent 1px),
                      linear-gradient(90deg, rgba(148, 163, 184, 0.06) 1px, transparent 1px);
    background-size: 64px 64px;
  }

  /* ===== 标题区 ===== */
  .wall-head {
    position: relative;
    z-index: 10;
    margin-top: 40px;
    padding: 80px 0 16px;
    text-align: center;
  }

  .wall-dots {
    display: flex;
    justify-content: center;
    gap: 12px;
    margin-bottom: 24px;
  }

  .wall-dot {
    display: block;
    border-radius: 50%;
    animation: wallFloatDot 3s ease-in-out infinite;
  }

  .wall-dot-1 {
    width: 8px;
    height: 8px;
    background: rgba(147, 197, 253, 0.7);
  }

  .wall-dot-2 {
    width: 6px;
    height: 6px;
    background: rgba(96, 165, 250, 0.7);
    animation-delay: 0.5s;
  }

  .wall-dot-3 {
    width: 10px;
    height: 10px;
    background: rgba(59, 130, 246, 0.7);
    animation-delay: 1s;
  }

  .wall-dot-4 {
    width: 6px;
    height: 6px;
    background: rgba(125, 186, 253, 0.7);
    animation-delay: 1.5s;
  }

  .wall-dot-5 {
    width: 8px;
    height: 8px;
    background: rgba(37, 99, 235, 0.7);
    animation-delay: 2s;
  }

  .wall-title {
    margin: 0 0 20px;
    font-family: var(--font-display);
    font-size: 72px;
    font-weight: 700;
    line-height: 1;
    letter-spacing: -1.8px;
  }

  .wall-title span {
    background-image: linear-gradient(to right, #9CCBFF, var(--themeBackground), #3F8FE0);
    background-size: 200% auto;
    -webkit-background-clip: text;
    background-clip: text;
    color: transparent;
    animation: wallShimmer 5s ease infinite;
  }

  html.dark .wall-title span {
    background-image: linear-gradient(to right, #C7E2FF, var(--themeBackground), #5AA6F5);
  }

  .wall-subtitle {
    margin: 0;
    color: #737373;
    font-size: 18px;
    font-weight: 300;
    line-height: 28px;
    letter-spacing: 3.6px;
  }

  html.dark .wall-subtitle {
    color: #a3a3a3;
  }

  .wall-divider {
    display: flex;
    align-items: center;
    justify-content: center;
    gap: 12px;
    margin-top: 32px;
  }

  .wall-divider i {
    width: 80px;
    height: 1px;
    background: linear-gradient(to right, transparent, #d4d4d4);
  }

  .wall-divider i:last-child {
    background: linear-gradient(to left, transparent, #d4d4d4);
  }

  html.dark .wall-divider i {
    background: linear-gradient(to right, transparent, #404040);
  }

  html.dark .wall-divider i:last-child {
    background: linear-gradient(to left, transparent, #404040);
  }

  .wall-divider b {
    width: 8px;
    height: 8px;
    border-radius: 50%;
    background: var(--themeBackground);
    box-shadow: 0 10px 15px -3px rgba(83, 163, 242, 0.2);
  }

  /* ===== 筛选标签 ===== */
  .wall-tabs {
    position: relative;
    z-index: 10;
    display: flex;
    flex-wrap: wrap;
    justify-content: center;
    gap: 12px;
    padding: 0 16px;
    margin-bottom: 32px;
  }

  .wall-tab {
    padding: 10px 20px;
    border: 1px solid #eeeeee;
    border-radius: 999px;
    background: rgba(255, 255, 255, 0.8);
    color: #374151;
    font-size: 14px;
    font-weight: 500;
    line-height: 20px;
    cursor: pointer;
    backdrop-filter: blur(4px);
    -webkit-backdrop-filter: blur(4px);
    transition: scale 0.3s ease-out, color 0.3s ease, background-color 0.3s ease;
  }

  .wall-tab:hover {
    color: var(--themeBackground);
    scale: 1.05;
  }

  .wall-tab.is-active {
    border-color: transparent;
    background: var(--themeBackground);
    color: #ffffff;
    scale: 1.05;
  }

  html.dark .wall-tab {
    border-color: rgba(55, 65, 81, 0.5);
    background: rgba(55, 65, 81, 0.8);
    color: #d1d5db;
  }

  /* ===== 主体栅格 ===== */
  .wall-main {
    position: relative;
    z-index: 10;
    max-width: 1280px;
    margin: 0 auto;
    padding: 0 40px 96px;
  }

  .wall-inner {
    padding: 24px 0;
  }

  .wall-columns {
    display: flex;
    align-items: flex-start;
    gap: 28px;
  }

  .wall-column {
    display: flex;
    flex: 1 1 0;
    flex-direction: column;
    gap: 32px;
    min-width: 0;
  }

  /* ===== 便签卡片 ===== */
  .wall-card {
    position: relative;
    padding: 24px;
    border-radius: 16px;
    box-shadow: 0 2px 8px -2px rgba(0, 0, 0, 0.06);
    opacity: 0;
    animation: wallCardEnter 0.65s ease forwards;
    transition: rotate 0.5s cubic-bezier(0.34, 1.56, 0.64, 1),
                scale 0.5s cubic-bezier(0.34, 1.56, 0.64, 1),
                translate 0.5s cubic-bezier(0.34, 1.56, 0.64, 1),
                box-shadow 0.5s cubic-bezier(0.34, 1.56, 0.64, 1),
                opacity 0.5s cubic-bezier(0.34, 1.56, 0.64, 1);
  }

  html.dark .wall-card {
    box-shadow: 0 2px 8px -2px rgba(0, 0, 0, 0.18);
  }

  /* 纸纹：参考页同一张 feTurbulence 噪点，透明度 0.035 */
  .wall-paper-texture::before {
    content: "";
    position: absolute;
    inset: 0;
    border-radius: inherit;
    opacity: 0.035;
    pointer-events: none;
    background-image: url("data:image/svg+xml,%3Csvg width='200' height='200' xmlns='http://www.w3.org/2000/svg'%3E%3Cfilter id='p'%3E%3CfeTurbulence type='fractalNoise' baseFrequency='0.85' numOctaves='4'/%3E%3C/filter%3E%3Crect width='100%25' height='100%25' filter='url(%23p)' opacity='0.5'/%3E%3C/svg%3E");
  }

  .wall-card:hover {
    rotate: 0deg;
    scale: 1.07;
    translate: 0 -10px;
    z-index: 30;
    box-shadow: 0 10px 24px -6px rgba(0, 0, 0, 0.12);
  }

  html.dark .wall-card:hover {
    box-shadow: 0 10px 24px -6px rgba(0, 0, 0, 0.28);
  }

  /* 图钉 */
  .wall-pin {
    position: absolute;
    top: -8px;
    left: 50%;
    z-index: 5;
    width: 16px;
    height: 16px;
    border-radius: 50%;
    translate: -50% 0;
    box-shadow: 0 2px 6px rgba(0, 0, 0, 0.35),
                inset 0 -3px 6px rgba(0, 0, 0, 0.15),
                inset 0 3px 6px rgba(255, 255, 255, 0.4);
  }

  .wall-pin::after {
    content: "";
    position: absolute;
    top: 3px;
    left: 4px;
    width: 5px;
    height: 5px;
    border-radius: 50%;
    background: rgba(255, 255, 255, 0.45);
  }

  /* 分类胶囊：统一主题蓝底纹 + 主题蓝字 */
  .wall-tag {
    position: relative;
    z-index: 10;
    display: inline-block;
    margin-bottom: 12px;
    padding: 2px 10px;
    border-radius: 999px;
    background: rgba(83, 163, 242, 0.18);
    color: #2c6baf;
    font-size: 12px;
    font-weight: 500;
    line-height: 16px;
  }

  .wall-body {
    position: relative;
    z-index: 10;
    margin-bottom: 16px;
  }

  .wall-text {
    max-height: 160px;
    overflow-y: auto;
    overscroll-behavior-y: contain;
    touch-action: pan-y;
    color: #292524;
    font-size: 14px;
    line-height: 1.75;
    word-break: break-word;
  }

  .wall-hide-sliding {
    scrollbar-width: none;
  }

  .wall-hide-sliding::-webkit-scrollbar {
    width: 0;
    height: 0;
  }

  .wall-meta {
    position: relative;
    z-index: 10;
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 12px;
    font-size: 12px;
    line-height: 16px;
  }

  .wall-name {
    overflow: hidden;
    color: #57534e;
    font-weight: 500;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  .wall-time {
    flex-shrink: 0;
    color: #a8a29e;
  }

  html.dark .wall-name {
    color: #000000;
  }

  html.dark .wall-time {
    color: #57534e;
  }

  .wall-empty {
    padding: 40px 0 60px;
    text-align: center;
  }

  .wall-empty p {
    margin: 0;
    color: #a3a3a3;
    font-size: 14px;
    letter-spacing: 2px;
  }

  /* ===== 写留言按钮：尺寸 / 配色照参考页，位置上移避开站内右下角工具组 ===== */
  .wall-fab {
    position: fixed;
    right: 32px;
    bottom: 96px;
    z-index: 50;
    display: flex;
    align-items: center;
    justify-content: center;
    width: 56px;
    height: 56px;
    border: none;
    border-radius: 50%;
    background: linear-gradient(to bottom right, #8FC5FF, var(--themeBackground));
    box-shadow: 0 20px 25px -5px rgba(83, 163, 242, 0.28),
                0 8px 10px -6px rgba(83, 163, 242, 0.28);
    color: #ffffff;
    font-size: 30px;
    line-height: 1;
    cursor: pointer;
    transition: scale 0.3s ease, box-shadow 0.3s ease;
  }

  .wall-fab span {
    translate: 0 -2px;
  }

  .wall-fab:hover {
    scale: 1.1;
    box-shadow: 0 25px 30px -5px rgba(83, 163, 242, 0.42),
                0 10px 14px -6px rgba(83, 163, 242, 0.42);
  }

  /* ===== 页脚文案 ===== */
  .wall-foot {
    position: relative;
    z-index: 10;
    padding: 16px 0 64px;
    text-align: center;
  }

  .wall-foot p {
    margin: 0;
    color: #a3a3a3;
    font-size: 14px;
    font-weight: 300;
    letter-spacing: 4.2px;
  }

  html.dark .wall-foot p {
    color: #525252;
  }

  /* ===== 留言弹窗（参考页 + 按钮打开的面板） ===== */
  .wall-compose-mask {
    position: fixed;
    inset: 0;
    z-index: 1200;
    display: flex;
    align-items: center;
    justify-content: center;
  }

  .wall-compose-close-area {
    position: absolute;
    inset: 0;
    padding: 0;
    border: none;
    background: rgba(0, 0, 0, 0.42);
    backdrop-filter: blur(12px);
    -webkit-backdrop-filter: blur(12px);
    cursor: pointer;
  }

  .wall-compose {
    position: relative;
    z-index: 1;
    display: flex;
    flex-direction: column;
    box-sizing: border-box;
    width: 100%;
    max-width: 672px;
    max-height: min(760px, calc(100vh - 64px));
    margin: 0 16px;
    border-radius: 24px;
    background: #ffffff;
    box-shadow: 0 4px 14px rgba(0, 0, 0, 0.08);
    overflow: hidden;
  }

  html.dark .wall-compose {
    background: #1f2937;
  }

  .wall-compose-head {
    display: flex;
    flex: 0 0 auto;
    align-items: flex-start;
    justify-content: space-between;
    gap: 16px;
    padding: 24px 24px 12px;
  }

  .wall-compose-head h2 {
    margin: 0;
    color: #111827;
    font-size: 18px;
    font-weight: 600;
  }

  html.dark .wall-compose-head h2 {
    color: #ffffff;
  }

  .wall-compose-x {
    flex-shrink: 0;
    display: flex;
    align-items: center;
    justify-content: center;
    width: 28px;
    height: 28px;
    border: none;
    border-radius: 50%;
    background: transparent;
    color: #a3a3a3;
    cursor: pointer;
  }

  /* 内容区自身滚动：字段再多也不会把提交按钮推出弹窗 */
  .wall-compose-body {
    flex: 1 1 auto;
    min-height: 0;
    padding: 0 24px 8px;
    overflow-y: auto;
    overscroll-behavior: contain;
  }

  .wall-compose-label {
    display: block;
    margin-bottom: 6px;
    color: #111827;
    font-size: 14px;
    font-weight: 500;
  }

  .wall-compose-label + .wall-compose-input,
  .wall-compose-label + .wall-select,
  .wall-compose-label + .wall-colors {
    margin-bottom: 16px;
  }

  html.dark .wall-compose-label {
    color: #ffffff;
  }

  .wall-compose-input {
    box-sizing: border-box;
    width: 100%;
    min-height: 96px;
    padding: 10px 12px;
    border: 1px solid #e5e5e5;
    border-radius: 8px;
    background: #ffffff;
    color: #111827;
    font-family: inherit;
    font-size: 14px;
    line-height: 1.7;
    outline: none;
    resize: none;
  }

  .wall-compose-input--single {
    height: 44px;
    min-height: 44px;
    padding: 0 12px;
    line-height: normal;
  }

  html.dark .wall-compose-input {
    border-color: #4b5563;
    background: rgba(31, 41, 55, 0.6);
    color: #ffffff;
  }

  .wall-compose-input::placeholder {
    color: #9ca3af;
  }

  .wall-compose-input:focus {
    border-color: var(--themeBackground);
    box-shadow: inset 0 0 0 1px var(--themeBackground);
  }

  /* 分类下拉：按钮 + teleport 浮层，浮层限制最大高度并自动向上展开 */
  .wall-select {
    position: relative;
  }

  .wall-select-btn {
    box-sizing: border-box;
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 8px;
    width: 100%;
    height: 44px;
    padding: 0 12px;
    border: 1px solid #e5e5e5;
    border-radius: 8px;
    background: #ffffff;
    color: #111827;
    font-family: inherit;
    font-size: 14px;
    text-align: left;
    cursor: pointer;
  }

  .wall-select-btn .is-placeholder {
    color: #9ca3af;
  }

  .wall-select-btn.is-open,
  .wall-select-btn:focus-visible {
    border-color: var(--themeBackground);
    box-shadow: inset 0 0 0 1px var(--themeBackground);
    outline: none;
  }

  html.dark .wall-select-btn {
    border-color: #4b5563;
    background: rgba(31, 41, 55, 0.6);
    color: #ffffff;
  }

  .wall-select-arrow {
    flex-shrink: 0;
    color: #9ca3af;
    transition: rotate 0.2s ease;
  }

  .wall-select-arrow.is-open {
    rotate: 180deg;
  }

  .wall-select-panel {
    position: fixed;
    z-index: 1300;
    box-sizing: border-box;
    padding: 6px;
    border: 1px solid #e5e5e5;
    border-radius: 12px;
    background: #ffffff;
    box-shadow: 0 12px 32px rgba(0, 0, 0, 0.12);
    overflow-y: auto;
    overscroll-behavior: contain;
  }

  html.dark .wall-select-panel {
    border-color: #374151;
    background: #1f2937;
  }

  .wall-select-opt {
    display: block;
    box-sizing: border-box;
    width: 100%;
    height: 40px;
    padding: 0 12px;
    border: none;
    border-radius: 8px;
    background: transparent;
    color: #111827;
    font-family: inherit;
    font-size: 14px;
    text-align: left;
    cursor: pointer;
  }

  .wall-select-opt:hover {
    background: #f3f4f6;
  }

  .wall-select-opt.is-on {
    background: rgba(83, 157, 253, 0.12);
    color: var(--themeBackground);
    font-weight: 500;
  }

  html.dark .wall-select-opt {
    color: #e5e7eb;
  }

  html.dark .wall-select-opt:hover {
    background: #374151;
  }

  /* 留言墙颜色：5 色单选，选中态带描边与勾选 */
  .wall-colors {
    display: flex;
    align-items: center;
    gap: 14px;
    padding-bottom: 4px;
  }

  .wall-color {
    display: flex;
    align-items: center;
    justify-content: center;
    box-sizing: border-box;
    width: 34px;
    height: 34px;
    padding: 0;
    border: 1px solid rgba(0, 0, 0, 0.06);
    border-radius: 10px;
    cursor: pointer;
    transition: scale 0.2s ease, box-shadow 0.2s ease;
  }

  .wall-color:hover {
    scale: 1.06;
  }

  .wall-color.is-on {
    border-color: transparent;
    box-shadow: 0 0 0 2px var(--themeBackground);
  }

  /* 选中指示：中心实心主题蓝圆点（浅色便签上也清晰可见） */
  .wall-color.is-on::after {
    content: "";
    width: 12px;
    height: 12px;
    border-radius: 50%;
    background: var(--themeBackground);
    box-shadow: 0 0 0 2px rgba(255, 255, 255, 0.9);
  }

  .wall-compose-foot {
    flex: 0 0 auto;
    padding: 16px 24px 24px;
    border-top: 1px solid #e5e5e5;
  }

  html.dark .wall-compose-foot {
    border-top-color: #374151;
  }

  .wall-compose-submit {
    width: 100%;
    height: 44px;
    border: none;
    border-radius: 12px;
    background: linear-gradient(to bottom right, var(--themeBackground), var(--themeBackgroundDeep));
    color: #ffffff;
    font-family: inherit;
    font-size: 14px;
    font-weight: 500;
    cursor: pointer;
  }

  .wall-compose-submit:disabled {
    opacity: 0.6;
    cursor: not-allowed;
  }

  .wall-fade-enter-active,
  .wall-fade-leave-active {
    transition: opacity 0.25s ease;
  }

  .wall-fade-enter-from,
  .wall-fade-leave-to {
    opacity: 0;
  }

  @keyframes wallFloatDot {
    0%, 100% {
      opacity: 0.6;
      transform: translateY(0);
    }
    50% {
      opacity: 1;
      transform: translateY(-14px);
    }
  }

  @keyframes wallShimmer {
    0%, 100% {
      background-position: 0% center;
    }
    50% {
      background-position: 100% center;
    }
  }

  @keyframes wallCardEnter {
    0% {
      opacity: 0;
      translate: 0 55px;
    }
    100% {
      opacity: 1;
      translate: 0;
    }
  }

  /* ===== 断点：列数 / 间距 / 字号照参考页 ===== */
  @media screen and (max-width: 1023px) {
    .wall-columns {
      gap: 24px;
    }
  }

  @media screen and (max-width: 767px) {
    .wall-tabs {
      gap: 8px;
    }
  }

  @media screen and (max-width: 639px) {
    .wall-main {
      padding: 0 24px 96px;
    }

    .wall-columns {
      gap: 20px;
    }

    .wall-title {
      font-size: 60px;
    }

    .wall-subtitle {
      font-size: 16px;
      line-height: 24px;
    }

    .wall-fab {
      right: 24px;
    }

    /* 移动端弹窗近全屏，内部滚动 */
    .wall-compose {
      max-height: calc(100vh - 32px);
      margin: 0 12px;
      border-radius: 20px;
    }

    .wall-compose-head {
      padding: 20px 16px 10px;
    }

    .wall-compose-body {
      padding: 0 16px 8px;
    }

    .wall-compose-foot {
      padding: 14px 16px 18px;
    }
  }

  /* 分页：加载更多按钮，居中在卡片墙下方 */
  .wall-more {
    display: flex;
    justify-content: center;
    padding: 8px 0 4px;
  }

  .wall-more-btn {
    min-height: 40px;
    padding: 0 22px;
    border: 1px dashed var(--cardBorder, #d7d7d7);
    border-radius: var(--radius-pill, 999px);
    background: color-mix(in oklab, var(--cardBg, #fff) 70%, transparent);
    color: var(--fontColor, #333);
    cursor: pointer;
    font: inherit;
    font-size: 14px;
    font-weight: 700;
    transition: border-color .2s, color .2s, background .2s;
  }

  .wall-more-btn:hover:not(:disabled) {
    border-color: var(--themeBackground, #409eff);
    color: var(--themeBackground, #409eff);
  }

  .wall-more-btn:disabled {
    opacity: .55;
    cursor: default;
  }
</style>
