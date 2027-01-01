<template>
  <!-- 分类 / 标签索引卡：各页面侧栏共用，数据直接取全站共享的 sortInfo -->
  <div v-if="categories.length || tags.length" class="sidebar-index">
    <!-- 分类卡：折叠高度 7.5rem，底部就地展开/收起 -->
    <section v-if="categories.length"
             class="index-card onload-animation card-categories"
             data-id="categories"
             :style="{ animationDelay: '200ms', '--collapsedHeight': '7.5rem' }">
      <div class="widget-title">
        <span class="widget-name">
          <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="1.6"
               stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
            <path d="M3 7.5A1.5 1.5 0 0 1 4.5 6h4.2l2 2.4h8.8A1.5 1.5 0 0 1 21 9.9v8.6a1.5 1.5 0 0 1-1.5 1.5h-15A1.5 1.5 0 0 1 3 18.5z"/>
          </svg>
          <span>分类</span>
        </span>
      </div>
      <div ref="categoriesWrapper"
           class="collapse-wrapper"
           :class="{ 'is-expanded': categoriesExpanded }"
           :style="categoriesExpanded ? { maxHeight: categoriesMaxHeight } : null"
           @transitionend="onCategoriesTransitionEnd">
        <a v-for="sort in categories"
           :key="'side-sort-' + sort.id"
           class="index-link"
           :href="categoryHref(sort)"
           :aria-label="'查看分类 ' + sort.sortName"
           @click.prevent="openSort(sort)">
          <button type="button" class="index-row">
            <span class="index-row-inner">
              <span class="index-name">{{ sort.sortName }}</span>
              <span class="index-count">{{ sort.countOfSort }}</span>
            </span>
          </button>
        </a>
      </div>
      <!-- 只有内容超出折叠高度时才显示「更多 / 收起」，避免出现点了没反应的按钮 -->
      <div v-if="categoriesOverflow || categoriesExpanded" class="expand-btn">
        <button type="button"
                class="widget-more-btn"
                :title="categoriesExpanded ? '收起' : '更多'"
                :aria-label="categoriesExpanded ? '收起' : '更多'"
                :aria-expanded="categoriesExpanded ? 'true' : 'false'"
                :data-expanded="categoriesExpanded"
                @click="toggleCategories">
          <span class="expand-inner">
            <svg v-if="!categoriesExpanded" class="toggle-icon" viewBox="0 0 24 24" fill="currentColor"
                 aria-hidden="true">
              <circle cx="6" cy="12" r="2"/>
              <circle cx="12" cy="12" r="2"/>
              <circle cx="18" cy="12" r="2"/>
            </svg>
            <svg v-else class="toggle-icon" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true">
              <path d="m12 10.8-3.9 3.9q-.275.275-.7.275t-.7-.275-.275-.7.275-.7l4.6-4.6q.3-.3.7-.3t.7.3l4.6 4.6q.275.275.275.7t-.275.7-.7.275-.7-.275z"/>
            </svg>
            <span>{{ categoriesExpanded ? '收起' : '更多' }}</span>
          </span>
        </button>
      </div>
    </section>

    <!-- 标签卡：折叠高度 7.5rem，胶囊跳 /archive?tag=标签名（与全站统一），
         「更多」是跳转 /tags 的链接，没有就地展开/收起 -->
    <section v-if="tags.length"
             class="index-card onload-animation card-tags"
             data-id="tags"
             :style="{ animationDelay: '250ms', '--collapsedHeight': '7.5rem' }">
      <div class="widget-title">
        <span class="widget-name">
          <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="1.6"
               stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
            <path d="M20.6 13.3 13.3 20.6a2 2 0 0 1-2.8 0l-7.1-7.1a2 2 0 0 1-.6-1.5l.3-6a2 2 0 0 1 1.9-1.9l6-.3a2 2 0 0 1 1.5.6l7.1 7.1a2 2 0 0 1 0 2.8z"/>
            <circle cx="8.2" cy="8.2" r="1.4"/>
          </svg>
          <span>标签</span>
        </span>
      </div>
      <div class="collapse-wrapper">
        <div class="tag-chip-row">
          <button v-for="label in tags"
                  :key="'side-label-' + label.sortId + '-' + label.id"
                  type="button"
                  class="tag-chip"
                  @click="openLabel(label)">
            <MetaChips :labels="[label.labelName]"
                       :show-sort="false"
                       :navigate="false"
                       size="sm"
                       tag-glyph="tag" />
          </button>
        </div>
      </div>
      <div class="expand-btn">
        <router-link to="/tags" class="widget-more-btn widget-more-link" title="更多" aria-label="更多">
          <span class="expand-inner">
            <svg class="toggle-icon" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true">
              <circle cx="6" cy="12" r="2"/>
              <circle cx="12" cy="12" r="2"/>
              <circle cx="18" cy="12" r="2"/>
            </svg>
            <span>更多</span>
          </span>
        </router-link>
      </div>
    </section>
  </div>
</template>

<script>
  import MetaChips from "./MetaChips.vue";

  export default {
    name: "SidebarIndexCards",
    components: {
      MetaChips
    },
    data() {
      return {
        categoriesExpanded: false,
        categoriesMaxHeight: "",
        categoriesOverflow: false
      };
    },
    computed: {
      sortInfo() {
        return this.$store.state.sortInfo || [];
      },
      categories() {
        return this.sortInfo;
      },
      tags() {
        const list = [];
        this.sortInfo.forEach((sort) => {
          (sort.labels || []).forEach((label) => {
            list.push({
              id: label.id,
              sortId: sort.id,
              slug: label.slug || '',
              labelName: label.labelName
            });
          });
        });
        return list.sort((a, b) => String(a.labelName).localeCompare(String(b.labelName), "zh-Hans-CN"));
      }
    },
    watch: {
      // 分类数据异步到达后重新判断是否需要「更多 / 收起」
      categories() {
        this.$nextTick(this.measureCategoriesOverflow);
      }
    },
    mounted() {
      this.$nextTick(this.measureCategoriesOverflow);
      window.addEventListener("resize", this.measureCategoriesOverflow);
    },
    beforeUnmount() {
      window.removeEventListener("resize", this.measureCategoriesOverflow);
    },
    methods: {
      // 折叠高度（--collapsedHeight）换算为像素，用于判断内容是否超出
      collapsedHeightPx() {
        const wrapper = this.$refs.categoriesWrapper;
        if (!wrapper) return 120;
        const raw = (getComputedStyle(wrapper).getPropertyValue("--collapsedHeight") || "").trim();
        const value = parseFloat(raw);
        if (Number.isNaN(value)) return 120;
        if (raw.endsWith("rem")) {
          const rootFontSize = parseFloat(getComputedStyle(document.documentElement).fontSize) || 16;
          return value * rootFontSize;
        }
        return value;
      },
      measureCategoriesOverflow() {
        const wrapper = this.$refs.categoriesWrapper;
        if (!wrapper) {
          this.categoriesOverflow = false;
          return;
        }
        this.categoriesOverflow = wrapper.scrollHeight > this.collapsedHeightPx() + 1;
      },
      // 收起动画结束后再测一次，避免过渡中把 clientHeight 当成内容高度
      onCategoriesTransitionEnd(event) {
        if (event.propertyName !== "max-height" || this.categoriesExpanded) return;
        this.measureCategoriesOverflow();
      },
      // 折叠高度由 CSS 的 --collapsedHeight 控制；展开时按内容实际高度过渡
      toggleCategories() {
        const wrapper = this.$refs.categoriesWrapper;
        if (!wrapper) return;
        if (this.categoriesExpanded) {
          this.categoriesExpanded = false;
          this.categoriesMaxHeight = "";
          return;
        }
        // 直接用内容真实高度，不再抬高到 120px：否则内容不足三行时「展开」与折叠高度相同，看起来点了没反应
        this.categoriesMaxHeight = wrapper.scrollHeight + "px";
        this.categoriesExpanded = true;
      },
      // 分类行跳分类 slug 地址
      categoryHref(sort) {
        return "/categories/" + (sort.slug || sort.id);
      },
      openSort(sort) {
        this.$router.push({name: "category", params: {slug: sort.slug || String(sort.id)}});
      },
      openLabel(label) {
        this.$router.push({name: "tag", params: {slug: label.slug || String(label.id)}});
      }
    }
  };
</script>

<style scoped>
  .sidebar-index {
    display: grid;
    grid-template-columns: minmax(0, 1fr);
    gap: 16px;
  }

  /* 卡片层：底色 + 16px 圆角 + 1px 描边 + 1px 阴影 */
  .index-card {
    min-width: 0;
    padding: 0 0 16px;
    border: var(--ui-card-border);
    border-radius: var(--ui-card-radius);
    background: var(--ui-card-bg);
    box-shadow: var(--ui-card-shadow);
    --collapsedHeight: 7.5rem;
  }

  /* 入场动画：淡入上移，延迟由卡片的 animation-delay 决定 */
  .onload-animation {
    opacity: 0;
    animation: fade-in-up 0.12s ease-out forwards;
  }

  @keyframes fade-in-up {
    from {
      opacity: 0;
      transform: translateY(10px);
    }
    to {
      opacity: 1;
      transform: translateY(0);
    }
  }

  /* 标题：18px/700，上 16px、下 8px、左右 16px；标题前为 18×18 线性图标 */
  .widget-title {
    position: relative;
    display: flex;
    align-items: center;
    justify-content: space-between;
    margin: 16px 16px 8px;
    font-size: var(--text-lg);
    font-weight: 700;
    line-height: var(--leading-lg);
    color: var(--fontColor);
  }

  .widget-name {
    display: inline-flex;
    align-items: center;
    gap: 6px;
    min-width: 0;
  }

  .widget-name svg {
    flex: 0 0 auto;
    color: #8bb9e6;
  }

  /* 列表容器：左右 16px，折叠高度 7.5rem（三行），超出隐藏 */
  .collapse-wrapper {
    overflow: hidden;
    padding: 0 16px;
    max-height: var(--collapsedHeight);
    transition: max-height 0.3s ease;
  }

  .index-link {
    display: block;
    color: inherit;
    text-decoration: none;
  }

  /* 行：40px 高、8px 圆角、左侧 8px，hover 与深色 hover 均变主题色 */
  .index-row {
    display: block;
    width: 100%;
    height: 40px;
    padding: 0 0 0 8px;
    border: 0;
    border-radius: var(--radius-sm);
    background: none;
    color: var(--fontColor);
    font-family: inherit;
    text-align: left;
    cursor: pointer;
    transition: color 0.15s ease;
  }

  .index-row:hover {
    color: var(--textBlue);
  }

  .index-row-inner {
    display: flex;
    align-items: center;
    justify-content: space-between;
    position: relative;
    margin-right: 8px;
  }

  .index-name {
    min-width: 0;
    overflow: hidden;
    font-size: var(--text-md);
    line-height: var(--leading-md);
    text-align: left;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  /* 数量徽章：最小 32×28、8px 圆角、主题色加粗、无底色无描边 */
  .index-count {
    display: flex;
    flex: none;
    align-items: center;
    justify-content: center;
    min-width: 32px;
    height: 28px;
    margin-left: 16px;
    padding: 0 8px;
    border: 0;
    border-radius: var(--radius-sm);
    background: none;
    font-size: var(--text-sm);
    line-height: var(--leading-sm);
    font-weight: 700;
    font-variant-numeric: tabular-nums;
    color: var(--textBlue);
  }

  /* 标签胶囊：32px 高、12px 内边距、8px 圆角，浅描边 + 卡片底色 + 主题色文字（按截图） */
  .tag-chip-row {
    display: flex;
    flex-wrap: wrap;
    gap: 8px;
  }

  .tag-chip {
    display: inline-flex;
    align-items: center;
    height: 32px;
    padding: 0 4px;
    border: none;
    border-radius: 8px;
    background: transparent;
    color: var(--textBlue);
    font-family: inherit;
    font-size: var(--text-sm);
    line-height: var(--leading-sm);
    cursor: pointer;
    transition: background-color 0.2s ease;
  }

  .tag-chip:hover {
    background: color-mix(in srgb, var(--themeBackground) 8%, transparent);
  }

  .tag-chip:hover :deep(.meta-chip__text) {
    color: var(--textBlue);
  }

  /* 底部按钮：左右 16px、底部 -8px；按钮 36px 高、8px 圆角，内容居中并左移 8px */
  .expand-btn {
    padding: 0 16px;
    margin-bottom: -8px;
  }

  .widget-more-btn {
    display: flex;
    align-items: center;
    justify-content: center;
    width: 100%;
    height: 36px;
    padding: 0;
    border: 1px solid var(--cardBorder);
    border-radius: var(--radius-sm);
    background: none;
    color: var(--textBlue);
    font-family: inherit;
    font-size: var(--text-sm);
    line-height: var(--leading-sm);
    cursor: pointer;
    transition: border-color 0.15s ease, background-color 0.15s ease;
  }

  .widget-more-btn:hover {
    border-color: var(--ui-accent);
    background: color-mix(in srgb, var(--ui-accent) 8%, transparent);
  }

  /* 标签卡的「更多」是跳转链接（router-link 渲染为 a），去掉下划线 */
  .widget-more-link {
    text-decoration: none;
  }

  .expand-inner {
    display: flex;
    align-items: center;
    justify-content: center;
    gap: 8px;
    transform: translateX(-8px);
  }

  .toggle-icon {
    width: 28px;
    height: 28px;
    flex: none;
  }
</style>
