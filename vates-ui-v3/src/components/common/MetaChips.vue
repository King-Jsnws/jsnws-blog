<template>
  <span v-if="sortName || tagItems.length" class="meta-chips" :class="'meta-chips--' + size">
    <!-- 分类：圆角方块图标容器 + 文字直接排在背景上 -->
    <span v-if="showSort && sortName"
          class="meta-chip"
          :class="[{ 'meta-chip--link': navigate }, 'meta-chip--' + variant]"
          :title="sortName"
          @click.stop.prevent="goCategory">
      <span v-if="variant !== 'outline'" class="meta-chip__box" aria-hidden="true">
        <svg viewBox="0 0 24 24" fill="currentColor">
          <path d="M6 15.325q.35-.175.725-.25T7.5 15H8V4h-.5q-.625 0-1.062.438T6 5.5zM10 15h8V4h-8zm-4 .325V4zM7.5 22q-1.45 0-2.475-1.025T4 18.5v-13q0-1.45 1.025-2.475T7.5 2H18q.825 0 1.413.587T20 4v12.525q0 .2-.162.363t-.588.362q-.35.175-.55.5t-.2.75t.2.763t.55.487t.55.413t.2.562v.25q0 .425-.288.725T19 22zm0-2h9.325q-.15-.35-.237-.712T16.5 18.5q0-.4.075-.775t.25-.725H7.5q-.65 0-1.075.438T6 18.5q0 .65.425 1.075T7.5 20"></path>
        </svg>
      </span>
      <span class="meta-chip__text">{{ sortName }}</span>
    </span>

    <!-- 标签：每个标签一个 # 图标方块，多标签之间才用 / 分隔 -->
    <span v-if="showTags && tagItems.length" class="meta-chip-list">
      <template v-for="(tag, i) in tagItems" :key="tagKey(tag, i)">
        <!-- 换行占位：由脚本显式断行，避免斜杠被留在行尾 -->
        <span v-if="i > 0" class="meta-chip-break" aria-hidden="true"></span>
        <span class="meta-chip-item">
          <span class="meta-chip"
                :class="{ 'meta-chip--link': navigate }"
                :title="tagName(tag)"
                @click.stop.prevent="goTag(tag)">
            <!-- 一组标签只在最前面保留一个图标方块：# 号，或侧栏标签卡用的标签图标 -->
            <span v-if="i === 0" class="meta-chip__box" aria-hidden="true">
              <svg v-if="tagGlyph === 'tag'" viewBox="0 0 24 24" fill="none" stroke="currentColor"
                   stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">
                <path d="M20.6 13.3 13.3 20.6a2 2 0 0 1-2.8 0l-7.1-7.1a2 2 0 0 1-.6-1.5l.3-6a2 2 0 0 1 1.9-1.9l6-.3a2 2 0 0 1 1.5.6l7.1 7.1a2 2 0 0 1 0 2.8z"/>
                <circle cx="8.2" cy="8.2" r="1.4"/>
              </svg>
              <svg v-else viewBox="0 0 24 24" fill="currentColor">
                <path d="m9 16l-.825 3.275q-.075.325-.325.525t-.6.2q-.475 0-.775-.375T6.3 18.8L7 16H4.275q-.5 0-.8-.387T3.3 14.75q.075-.35.35-.55t.625-.2H7.5l1-4H5.775q-.5 0-.8-.387T4.8 8.75q.075-.35.35-.55t.625-.2H9l.825-3.275Q9.9 4.4 10.15 4.2t.6-.2q.475 0 .775.375t.175.825L11 8h4l.825-3.275q.075-.325.325-.525t.6-.2q.475 0 .775.375t.175.825L17 8h2.725q.5 0 .8.387t.175.863q-.075.35-.35.55t-.625.2H16.5l-1 4h2.725q.5 0 .8.388t.175.862q-.075.35-.35.55t-.625.2H15l-.825 3.275q-.075.325-.325.525t-.6.2q-.475 0-.775-.375T12.3 18.8L13 16zm.5-2h4l1-4h-4z"></path>
              </svg>
            </span>
            <span class="meta-chip__text">{{ tagName(tag) }}</span>
          </span>
          <span v-if="i < tagItems.length - 1" class="meta-chip-sep" aria-hidden="true">/</span>
        </span>
      </template>
    </span>
  </span>
</template>

<script>
  export default {
    name: 'MetaChips',
    props: {
      /** 分类：可传 { sortName } 或分类名字符串 */
      sort: {
        type: [Object, String],
        default: null
      },
      /** 标签：{ labelName } 数组或字符串数组 */
      labels: {
        type: Array,
        default: () => []
      },
      /** md：卡片内 28px 方块；sm：归档行 / 正文元信息 22px 方块 */
      size: {
        type: String,
        default: 'md'
      },
      showSort: {
        type: Boolean,
        default: true
      },
      showTags: {
        type: Boolean,
        default: true
      },
      /** 是否可点击跳转到归档页对应筛选 */
      navigate: {
        type: Boolean,
        default: true
      },
      /** default：图标方块 + 文字；outline：描边胶囊（分类仅文字，用于归档行） */
      variant: {
        type: String,
        default: 'default'
      },
      /** 标签前缀图标：hash（# 号，默认）/ tag（标签线性图标，侧栏标签卡使用） */
      tagGlyph: {
        type: String,
        default: 'hash'
      }
    },
    computed: {
      sortName() {
        if (typeof this.sort === 'string') {
          return this.sort;
        }
        return (this.sort && this.sort.sortName) || '';
      },
      sortSlug() {
        return typeof this.sort === 'object' && this.sort ? (this.sort.slug || '') : '';
      },
      tagItems() {
        return (this.labels || []).filter((item) => {
          return typeof item === 'string' ? Boolean(item) : Boolean(item && item.labelName);
        });
      }
    },
    mounted() {
      this.refreshLayout();
      this.$nextTick(this.refreshLayout);
      // 字体加载完成后文字宽度会变，可能改变换行位置
      if (document.fonts && document.fonts.ready) {
        document.fonts.ready.then(this.refreshLayout);
      }
      this.layoutTimers = [200, 600, 1200, 2400].map((delay) => setTimeout(this.refreshLayout, delay));
      window.addEventListener('resize', this.handleResize);
      window.addEventListener('load', this.refreshLayout);
      // 卡片宽度变化（栅格 / 侧栏开合）同样会触发换行，需重新排布
      if (typeof ResizeObserver !== 'undefined' && this.$el instanceof Element) {
        this.resizeObserver = new ResizeObserver(this.handleResize);
        this.resizeObserver.observe(this.$el);
        // 字体晚加载会改变单个 chip 宽度，进而改变换行点，逐个观察
        this.chipObserver = new ResizeObserver(this.handleResize);
        this.observeChips();
      }
    },
    updated() {
      // 文章数据晚到会重建标签节点，重建后需要重新排布
      this.observeChips();
      this.refreshLayout();
    },
    beforeUnmount() {
      window.removeEventListener('resize', this.handleResize);
      window.removeEventListener('load', this.refreshLayout);
      clearTimeout(this.resizeTimer);
      (this.layoutTimers || []).forEach(clearTimeout);
      if (this.resizeObserver) {
        this.resizeObserver.disconnect();
        this.resizeObserver = null;
      }
      if (this.chipObserver) {
        this.chipObserver.disconnect();
        this.chipObserver = null;
      }
    },
    methods: {
      observeChips() {
        if (!this.chipObserver || !this.$el || !this.$el.querySelectorAll) {
          return;
        }
        this.chipObserver.disconnect();
        this.$el.querySelectorAll('.meta-chip').forEach((el) => this.chipObserver.observe(el));
      },
      tagName(tag) {
        return typeof tag === 'string' ? tag : ((tag && tag.labelName) || '');
      },
      tagKey(tag, index) {
        const base = tag && tag.id ? 'id-' + tag.id : this.tagName(tag);
        return base + '-' + index;
      },
      goCategory() {
        if (!this.navigate || !this.sortName) {
          return;
        }
        // 有 slug 用 slug；只有分类名时交给 SortView 解析后替换成 slug 地址
        this.$router.push({name: 'category', params: {slug: this.sortSlug || this.sortName}});
      },
      goTag(tag) {
        const name = this.tagName(tag);
        if (!this.navigate || !name) {
          return;
        }
        this.$router.push({name: 'tag', params: {slug: (tag && tag.slug) || name}});
      },
      handleResize() {
        clearTimeout(this.resizeTimer);
        this.resizeTimer = setTimeout(this.refreshLayout, 120);
      },
      refreshLayout() {
        if (!this.$el || !this.$el.querySelectorAll) {
          return;
        }
        this.$el.querySelectorAll('.meta-chip-list').forEach((list) => this.layoutList(list));
      },
      /**
       * 标签换行：先按真实宽度算出换行点，再用占位元素显式断行。
       * 不再依赖「先按浏览器换行结果隐藏斜杠、回流后再判断」的试探法，
       * 那种做法在「隐藏斜杠刚好能挤回上一行」时会来回翻转，最后留下行尾孤斜杠。
       */
      layoutList(list) {
        const allItems = [...list.querySelectorAll('.meta-chip-item')];
        const breaks = [...list.querySelectorAll('.meta-chip-break')];
        if (!allItems.length) {
          return;
        }
        // 基准态：斜杠全显示、断行全隐藏，才能量到真实宽度
        breaks.forEach((el) => {
          el.style.display = 'none';
        });
        allItems.forEach((item) => {
          const sep = item.querySelector('.meta-chip-sep');
          if (sep) sep.style.display = '';
        });
        // 被父级 CSS 隐藏的标签（如归档行只显示首个）不参与排布
        const items = [];
        allItems.forEach((item, index) => {
          const chip = item.querySelector('.meta-chip');
          if (!chip || item.getClientRects().length === 0) return;
          items.push({item, chip, index});
        });
        const width = list.getBoundingClientRect().width;
        if (!items.length || !width) {
          return;
        }
        const sepOuter = (() => {
          const sep = items[0].item.querySelector('.meta-chip-sep');
          if (!sep) return 0;
          const style = getComputedStyle(sep);
          return sep.getBoundingClientRect().width +
            (parseFloat(style.marginLeft) || 0) +
            (parseFloat(style.marginRight) || 0);
        })();
        // 与 flex 相同的贪心排布：放不下就在该标签前断行
        const breakBefore = new Array(items.length).fill(false);
        let lineWidth = 0;
        items.forEach(({chip}, i) => {
          const chipWidth = chip.getBoundingClientRect().width;
          const itemWidth = chipWidth + (i < items.length - 1 ? sepOuter : 0);
          if (i === 0) {
            lineWidth = itemWidth;
            return;
          }
          if (lineWidth + itemWidth <= width + 0.5) {
            lineWidth += itemWidth;
          } else {
            breakBefore[i] = true;
            lineWidth = itemWidth;
          }
        });
        // 应用：行尾斜杠隐藏，行首插入断行
        items.forEach(({item, index}, i) => {
          const sep = item.querySelector('.meta-chip-sep');
          if (sep) {
            // 没有下一个可见标签，或下一个标签换了行，都不显示斜杠
            const trailing = i + 1 >= items.length || breakBefore[i + 1];
            sep.style.display = trailing ? 'none' : '';
          }
          if (index > 0 && breaks[index - 1]) {
            breaks[index - 1].style.display = breakBefore[i] ? 'block' : 'none';
          }
        });
      }
    }
  };
</script>

<style scoped>
  .meta-chips {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: 8px 14px;
    min-width: 0;
    max-width: 100%;
  }

  .meta-chip-list {
    display: inline-flex;
    flex-wrap: wrap;
    align-items: center;
    min-width: 0;
    max-width: 100%;
  }

  .meta-chip-item {
    display: inline-flex;
    align-items: center;
    min-width: 0;
  }

  /* 图标方块 + 文字，整体无底色，文字直接落在背景上 */
  .meta-chip {
    display: inline-flex;
    align-items: center;
    gap: 8px;
    min-width: 0;
    max-width: 100%;
  }

  .meta-chip--link {
    cursor: pointer;
  }

  .meta-chip__box {
    flex: none;
    display: inline-flex;
    align-items: center;
    justify-content: center;
    width: 28px;
    height: 28px;
    border-radius: 8px;
    background: var(--maxLightGray);
    color: var(--textBlue);
    transition: background-color 0.2s ease, color 0.2s ease;
  }

  .meta-chip__box svg {
    display: block;
    width: 18px;
    height: 18px;
  }

  .meta-chip__text {
    min-width: 0;
    overflow: hidden;
    font-size: var(--text-sm);
    line-height: var(--leading-sm);
    color: var(--greyFont);
    text-overflow: ellipsis;
    white-space: nowrap;
    transition: color 0.2s ease;
  }

  .meta-chip--link:hover .meta-chip__text {
    color: var(--textBlue);
  }

  .meta-chip--link:hover .meta-chip__box {
    background: color-mix(in srgb, var(--themeBackground) 14%, var(--maxLightGray));
  }

  /* 描边胶囊变体：无图标方块，仅文字 + 细边框，文字用主题色 */
  .meta-chip--outline {
    gap: 0;
    padding: 1px 6px;
    border: 1px solid var(--lightGray);
    border-radius: 5px;
    transition: border-color 0.2s ease, background-color 0.2s ease;
  }

  .meta-chip--outline .meta-chip__text {
    color: var(--textBlue);
    font-weight: 500;
  }

  .meta-chip--link.meta-chip--outline:hover {
    border-color: var(--themeBackground);
    background: color-mix(in srgb, var(--themeBackground) 8%, transparent);
  }

  .meta-chip--link.meta-chip--outline:hover .meta-chip__text {
    color: var(--textBlue);
  }

  .meta-chips--sm .meta-chip--outline {
    padding: 1px 6px;
  }

  /* 仅多标签之间出现的斜杠，与标签绑定以便换行时整体收起 */
  .meta-chip-sep {
    flex: none;
    margin: 0 6px;
    font-size: var(--text-sm);
    line-height: 1;
    color: var(--lightGray);
    user-select: none;
  }

  /* 显式换行占位：脚本按换行点占满一整行，行尾就不会留下孤斜杠 */
  .meta-chip-break {
    display: none;
    flex: 0 0 100%;
    width: 100%;
    height: 0;
    margin: 0;
  }

  /* 小号：归档行、正文元信息 */
  .meta-chips--sm {
    gap: 6px 10px;
  }

  .meta-chips--sm .meta-chip {
    gap: 6px;
  }

  .meta-chips--sm .meta-chip__box {
    width: 22px;
    height: 22px;
    border-radius: 6px;
  }

  .meta-chips--sm .meta-chip__box svg {
    width: 14px;
    height: 14px;
  }

  .meta-chips--sm .meta-chip__text {
    font-size: var(--text-xs);
    line-height: var(--leading-xs);
  }

  .meta-chips--sm .meta-chip-sep {
    margin: 0 4px;
    font-size: var(--text-xs);
  }
</style>
