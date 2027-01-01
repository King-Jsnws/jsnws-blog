<template>
  <div>
    <!-- 两句诗：与关于页、友链页共用同一组件 -->
    <div class="my-animation-slide-top">
      <TwoPoem :isHitokoto="false"></TwoPoem>
    </div>

    <div class="tag-page-container my-animation-slide-bottom">
      <!-- 左侧：与其它带侧栏页面同一套卡片栏；日历在右栏 -->
      <aside class="tag-page-aside">
        <MyAside hide-calendar @selectSort="selectSort" @selectArticle="selectArticle"></MyAside>
      </aside>

      <main class="tag-page-main">
        <!-- 标题卡：仅标题 + 一行数量说明 -->
        <header class="tag-head-card">
          <div class="page-head-row">
            <span class="page-head-icon" aria-hidden="true"><TagIcon :size="20" /></span>
            <h1 class="tag-head-title">标签</h1>
          </div>
          <p class="tag-head-sub">全部标签 · {{ tags.length }} 个标签</p>
        </header>

        <!-- 标签面板：卡片内标签流 -->
        <section class="tag-panel card-base">
          <div v-if="tags.length" class="tag-flex">
            <a v-for="tag in tags"
               :key="'tag-' + tag.sortId + '-' + tag.id"
               class="tag-item group inline-flex items-center gap-1.5 rounded-lg h-8 text-sm px-3 transition-all duration-200 hover:scale-105 hover:shadow-md"
               :href="archiveHref(tag)"
               :style="{ '--tag-depth': 0 }"
               @click.prevent="openTag(tag)">
              <span class="font-medium"><TagIcon :size="12" />{{ tag.labelName }}</span>
              <span class="tag-count-badge text-xs font-bold px-1.5 rounded-md min-w-[1.5rem] text-center">{{ tag.countOfLabel || 0 }}</span>
            </a>
          </div>

          <p v-else-if="!loaded" class="tag-empty">标签加载中…</p>
          <p v-else-if="loadError" class="tag-empty">标签加载失败，请稍后刷新重试。</p>
          <p v-else class="tag-empty">还没有标签。</p>
        </section>

        <!-- Top 10：按文章数降序，进度条按第一名占比 -->
        <div class="tag-top card-base" v-if="topTags.length">
          <h2 class="tag-top-title">Top 10</h2>
          <div class="tag-top-list">
            <a v-for="(tag, index) in topTags"
               :key="'top-' + tag.sortId + '-' + tag.id"
               class="tag-top-item"
               :href="archiveHref(tag)"
               @click.prevent="openTag(tag)">
              <span class="tag-top-rank">{{ index + 1 }}</span>
              <div class="tag-top-main">
                <div class="tag-top-line">
                  <span class="tag-top-name"><TagIcon :size="12" />{{ tag.labelName }}</span>
                  <span class="tag-top-count">{{ tag.countOfLabel || 0 }} 篇文章</span>
                </div>
                <div class="tag-top-track">
                  <div class="tag-top-fill" :style="{ width: barWidth(tag) }"></div>
                </div>
              </div>
            </a>
          </div>
        </div>
      </main>

      <!-- 右栏：与归档页同一套，含日历卡 -->
      <aside class="tag-page-side">
        <ArchiveSidebar></ArchiveSidebar>
      </aside>
    </div>

    <div style="background: var(--favoriteBg)">
      <MyFooter></MyFooter>
    </div>
  </div>
</template>

<script>
  import TwoPoem from "../components/common/TwoPoem.vue";
  import MyFooter from "../components/common/MyFooter.vue";
  import MyAside from "../components/common/MyAside.vue";
  import ArchiveSidebar from "../components/common/ArchiveSidebar.vue";
  import TagIcon from "../components/common/TagIcon.vue";
  import { HashSolidIcon } from "../components/common/articleMenuIcons";

  export default {
    components: {
      TwoPoem,
      MyFooter,
      MyAside,
      ArchiveSidebar,
      TagIcon,
      HashSolidIcon
    },
    data() {
      return {
        loaded: false,
        loadError: false
      };
    },
    computed: {
      sortInfo() {
        return this.$store.state.sortInfo || [];
      },
      // 扁平化真实标签，按标签名升序
      tags() {
        const list = [];
        this.sortInfo.forEach((sort) => {
          (sort.labels || []).forEach((label) => {
            list.push({
              ...label,
              sortId: sort.id,
              sortName: sort.sortName
            });
          });
        });
        return list.sort((a, b) => String(a.labelName)
          .localeCompare(String(b.labelName), "zh-CN", {sensitivity: "base"}));
      },
      // 按文章数降序取前 10
      topTags() {
        return [...this.tags]
          .sort((a, b) => (Number(b.countOfLabel) || 0) - (Number(a.countOfLabel) || 0))
          .slice(0, 10);
      }
    },
    created() {
      this.loadSortInfo();
    },
    methods: {
      loadSortInfo() {
        if (this.sortInfo.length) {
          this.loaded = true;
          return;
        }
        this.$http.get("/webInfo/getSortInfo")
          .then((res) => {
            if (!this.$common.isEmpty(res.data)) {
              this.$store.commit("loadSortInfo", res.data);
            }
            this.loaded = true;
          })
          .catch(() => {
            this.loadError = true;
            this.loaded = true;
          });
      },
      // 标签详情使用英文 slug 地址
      openTag(tag) {
        this.$router.push({
          name: "tag",
          params: {slug: tag.slug || String(tag.id)}
        });
      },
      archiveHref(tag) {
        return "/tags/" + (tag.slug || tag.id);
      },
      // 进度条宽度：以第一名为 100% 按比例缩放
      barWidth(tag) {
        const max = Number(this.topTags[0] && this.topTags[0].countOfLabel) || 0;
        const count = Number(tag.countOfLabel) || 0;
        if (!max || !count) {
          return "0%";
        }
        return Math.round((count / max) * 100) + "%";
      },
      selectSort(sort) {
        this.$router.push({name: "category", params: {slug: sort.slug || String(sort.id)}});
      },
      selectArticle(articleSearch) {
        if (!this.$common.isEmpty(articleSearch)) {
          this.$router.push({path: "/"});
        }
      }
    }
  };
</script>

<style scoped>
  /* 栅格：280px 侧栏 + 自适应主栏，16px 间距，最大 112rem */
  .tag-page-container {
    display: grid;
    grid-template-columns: var(--ui-aside-width) minmax(0, 1fr);
    gap: var(--ui-page-gap);
    align-items: start;
    width: var(--ui-page-inline);
    max-width: var(--ui-page-width);
    margin: 0 auto;
    padding: var(--ui-page-top-banner) var(--ui-page-gutter) var(--ui-page-bottom);
    background: var(--ui-page-bg);
  }

  .tag-page-aside {
    display: grid;
    grid-template-columns: minmax(0, 1fr);
    gap: 16px;
    align-content: start;
    min-width: 0;
  }

  .tag-page-main {
    min-width: 0;
  }

  /* 右栏默认隐藏，与归档页同一断点：≥1280 才出现第三列 */
  .tag-page-side {
    display: none;
    min-width: 0;
  }

  @media (min-width: 1280px) {
    .tag-page-container {
      grid-template-columns: var(--ui-aside-width) minmax(0, 1fr) var(--ui-aside-width);
    }

    .tag-page-side {
      display: block;
    }
  }

  /* 标题卡：24px 标题 + 14px 数量说明，8px 下间距，卡片间距 16px */
  .tag-head-card {
    padding: var(--ui-card-padding-y) var(--ui-card-padding-x);
    margin-bottom: var(--ui-page-gap);
    border: var(--ui-card-border);
    border-radius: var(--ui-card-radius);
    background: var(--ui-card-bg);
    box-shadow: var(--ui-card-shadow);
  }

  .tag-head-title {
    margin: 0 0 8px;
    font-size: var(--text-xl);
    font-weight: 700;
    line-height: var(--leading-xl);
    color: var(--ui-title-color);
  }

  .tag-head-sub {
    margin: 0;
    font-size: var(--text-sm);
    line-height: var(--leading-sm);
    line-height: 20px;
    color: rgba(0, 0, 0, 0.3);
  }

  html.dark .tag-head-sub {
    color: rgba(255, 255, 255, 0.3);
  }

  /* 标签面板卡片：上下 24、左右 36 */
  .tag-panel.card-base,
  .tag-top.card-base {
    border: var(--ui-card-border);
    border-radius: var(--ui-card-radius);
    background: var(--ui-card-bg);
    box-shadow: var(--ui-card-shadow);
  }

  .tag-panel.card-base {
    padding: 24px 36px;
  }

  /* 标签流：10px 间距 */
  .tag-flex {
    display: flex;
    flex-wrap: wrap;
    gap: 10px;
  }

  /* 标签项：按归档页实测值逐项还原 */
  .tag-item {
    display: inline-flex;
    align-items: center;
    gap: 6px;
    height: 32px;
    padding: 0 12px;
    border: 0.8px solid rgba(120, 120, 120, 0.17);
    border-radius: 8px;
    background: transparent;
    color: var(--textBlue);
    font-size: 14px;
    font-weight: 400;
    line-height: 20px;
    text-decoration: none;
    transition: all 0.2s cubic-bezier(0.4, 0, 0.2, 1);
  }

  /* 悬停类名对应的实际效果 */
  .tag-item[class~="hover:scale-105"]:hover {
    transform: scale(1.05);
  }

  .tag-item[class~="hover:shadow-md"]:hover {
    box-shadow: 0 4px 6px -1px rgba(0, 0, 0, 0.1), 0 2px 4px -2px rgba(0, 0, 0, 0.1);
  }

  .tag-item .font-medium {
    font-weight: 500;
  }

  .tag-item .opacity-50 {
    opacity: 0.5;
  }

  /* 数量徽标：12px 粗体、左右 6、圆角 6、最小宽 24、行高 16、居中 */
  .tag-count-badge {
    min-width: 24px;
    padding: 0 6px;
    border: 0;
    border-radius: 6px;
    background: transparent;
    color: inherit;
    font-size: 12px;
    font-weight: 700;
    line-height: 16px;
    text-align: center;
  }

  /* Top 10 卡片 */
  .tag-top.card-base {
    margin-top: 16px;
    padding: 24px 32px;
  }

  .tag-top-title {
    margin: 0 0 16px;
    font-size: 18px;
    font-weight: 700;
    line-height: 1.4;
    color: var(--fontColor);
    opacity: 0.75;
  }

  .tag-top-list {
    display: flex;
    flex-direction: column;
    gap: 12px;
  }

  .tag-top-item {
    display: flex;
    align-items: center;
    gap: 12px;
    margin: 0 -12px;
    padding: 8px 12px;
    border-radius: 8px;
    text-decoration: none;
    transition: background-color 0.2s ease;
  }

  .tag-top-item:hover {
    background: var(--hoverBg);
  }

  .tag-top-rank {
    width: 20px;
    flex: none;
    text-align: right;
    font-size: 14px;
    font-weight: 700;
    color: var(--textBlue);
  }

  .tag-top-main {
    flex: 1;
    min-width: 0;
  }

  .tag-top-line {
    display: flex;
    align-items: center;
    justify-content: space-between;
    margin-bottom: 4px;
  }

  .tag-top-name {
    overflow: hidden;
    color: var(--fontColor);
    font-size: 14px;
    font-weight: 500;
    white-space: nowrap;
    text-overflow: ellipsis;
    opacity: 0.5;
    transition: color 0.2s ease, opacity 0.2s ease;
  }

  .tag-top-item:hover .tag-top-name {
    color: var(--textBlue);
    opacity: 1;
  }

  .tag-top-count {
    flex: none;
    margin-left: 8px;
    color: var(--textBlue);
    font-size: 12px;
  }

  .tag-top-track {
    height: 8px;
    border-radius: 999px;
    overflow: hidden;
    background: color-mix(in srgb, var(--themeBackground) 10%, transparent);
  }

  .tag-top-fill {
    height: 100%;
    border-radius: 999px;
    background: var(--themeBackground);
    transition: width 0.5s ease;
  }

  .tag-empty {
    margin: 0;
    padding: 16px 0;
    font-size: var(--text-sm);
    line-height: var(--leading-sm);
    line-height: 20px;
    color: rgba(0, 0, 0, 0.3);
  }

  html.dark .tag-empty {
    color: rgba(255, 255, 255, 0.3);
  }

  @media screen and (max-width: 767px) {
    .tag-page-container {
      grid-template-columns: minmax(0, 1fr);
    }

    /* 窄屏主内容在前，卡片栏落到下方 */
    .tag-page-aside {
      order: 2;
    }

    .tag-page-main {
      order: 1;
    }

    .tag-head-card,
    .tag-panel {
      padding: 18px 16px;
    }
  }
</style>
