<template>
  <div v-if="!$common.isEmpty(articleList)" class="feature-list">
    <!-- 外层只负责 3D 倾斜，卡片本体用 translate 上浮，两层互不干扰 -->
    <div class="feature-card-tilt"
         v-for="(article, index) in articleList"
         :key="articleKey(article, index)"
         @mousemove="handleTilt"
         @mouseleave="resetTilt">
      <article class="feature-card"
               role="link"
               tabindex="0"
               @click="openArticle(article)"
               @keydown.enter.prevent="openArticle(article)"
               @keydown.space.prevent="openArticle(article)">
        <!-- 文字区 52%（右）：标题 / 摘要 / 数据行 / 标签行 / 底部信息行，按线上原卡结构 -->
        <div class="feature-card__body">
          <!-- 1. 标题：纯文字，2 行封顶加粗（不加竖线/横线装饰） -->
          <h3 class="feature-card__title">
            <span class="feature-card__title-text">{{ titleOf(article) }}</span>
          </h3>

          <!-- 2. 摘要：保留原卡的 # 前缀，2 行封顶 -->
          <p v-if="summaryOf(article)" class="feature-card__desc">
            <span class="feature-card__hash" aria-hidden="true">#</span>{{ summaryOf(article) }}
          </p>

          <!-- 3. chip 行：分类 chip（文件夹图标）+ 标签 chip（统一 tag 图标），紧跟摘要 -->
          <div class="feature-card__chips">
            <span v-if="sortOf(article)" class="chip chip--sort" :title="sortOf(article)">
              <svg viewBox="0 0 24 24" width="12" height="12" fill="none" stroke="currentColor"
                   stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                <path d="M3 7.2A2.2 2.2 0 0 1 5.2 5h3.4l1.8 2h8.4A2.2 2.2 0 0 1 21 9.2v7.6A2.2 2.2 0 0 1 18.8 19H5.2A2.2 2.2 0 0 1 3 16.8z"></path>
              </svg>
              {{ sortOf(article) }}
            </span>
            <span v-for="(label, i) in labelsOf(article)"
                  :key="'label-' + i"
                  class="chip"
                  :title="label"><TagIcon :size="12" />{{ label }}</span>
          </div>

          <!-- 4. 底部一行：左「日期 时间 | 字数 | 时长」，右「阅读 · 评论 · 点赞」，两端对齐 -->
          <div class="feature-card__foot">
            <div class="feature-card__foot-left">
              <span>{{ dateOf(article) }} {{ timeOf(article) }}</span>
              <span class="sep" aria-hidden="true">|</span>
              <span>{{ wordCount(article) }} 字</span>
              <span class="sep" aria-hidden="true">|</span>
              <span>{{ readMinutes(article) }} 分钟</span>
            </div>

            <div class="feature-card__stats">
              <span class="stat" :title="(article.viewCount || 0) + ' 阅读'">                <svg viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="currentColor"
                     stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                  <path d="M2.2 12S6 5.6 12 5.6 21.8 12 21.8 12 18 18.4 12 18.4 2.2 12 2.2 12z"></path>
                  <circle cx="12" cy="12" r="3"></circle>
                </svg>
                <b>{{ article.viewCount || 0 }}</b>
                <em>阅读</em>
              </span>
              <span class="stat" :title="(article.commentCount || 0) + ' 条评论'">
                <svg viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="currentColor"
                     stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                  <path d="M20.6 11.6a7.6 7.6 0 0 1-8 7.6H9l-4.4 2.6v-4.2a7.6 7.6 0 0 1-1.2-4.2 7.6 7.6 0 0 1 8-7.6 7.6 7.6 0 0 1 9.2 5.8z"></path>
                </svg>
                <b>{{ article.commentCount || 0 }}</b>
                <em>条评论</em>
              </span>
              <span class="stat" :title="(article.likeCount || 0) + ' 点赞'">
                <svg viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="currentColor"
                     stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                  <path d="M12 20.2 4.9 13a4.5 4.5 0 0 1 6.3-6.4l.8.8.8-.8A4.5 4.5 0 0 1 19.1 13z"></path>
                </svg>
                <b>{{ article.likeCount || 0 }}</b>
                <em>点赞</em>
              </span>
            </div>

            <!-- 原版右下角的「阅读全文 ↗」，与数据行同一行 -->
            <span class="read-more">
              <span>阅读全文</span>
              <svg viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="currentColor"
                   stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                <path d="M7 17L17 7M8 7h9v9"></path>
              </svg>
            </span>
          </div>
        </div>

        <!-- 封面区 58.33%（右）：单张封面 -->
        <div class="feature-card__media">
          <img v-if="coverOf(article, index)"
               class="feature-card__cover"
               :src="coverOf(article, index)"
               :alt="titleOf(article)"
               :loading="index === 0 ? 'eager' : 'lazy'"
               decoding="async"
               :fetchpriority="index === 0 ? 'high' : 'auto'"
               @error="onCoverError(index)" />
          <!-- 无封面：渐变底 + 标题首字母 -->
          <div v-else class="feature-card__placeholder" aria-hidden="true">
            <span class="placeholder-glyph">{{ initialOf(article) }}</span>
          </div>

          <div class="feature-card__scrim" aria-hidden="true"></div>

          <div class="feature-card__actions">
            <button type="button"
                    class="icon-btn"
                    :class="{ 'is-on': !!saved[articleKey(article, index)] }"
                    :aria-pressed="!!saved[articleKey(article, index)]"
                    :aria-label="'收藏《' + titleOf(article) + '》'"
                    title="收藏"
                    @click.stop="toggleSave(article, index)">
              <svg viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="currentColor"
                   stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                <path d="M19 21l-7-4-7 4V5a2 2 0 0 1 2-2h10a2 2 0 0 1 2 2z"></path>
              </svg>
            </button>
            <button v-if="coverOf(article, index)"
                    type="button"
                    class="icon-btn"
                    :aria-label="'放大查看《' + titleOf(article) + '》封面图'"
                    title="点击缩放查看大图"
                    @click.stop="openCover(article, index)">
              <svg viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="currentColor"
                   stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                <circle cx="11" cy="11" r="7"></circle>
                <path d="M20.5 20.5L16 16M11 8v6M8 11h6"></path>
              </svg>
            </button>
          </div>
        </div>
      </article>
    </div>
  </div>
</template>

<script>
  import TagIcon from "./TagIcon.vue";

  export default {
    name: "ArticleList",
    components: {
      TagIcon
    },
    props: {
      articleList: {
        type: Array
      }
    },
    data() {
      return {
        brokenCovers: {},
        saved: {},
        tiltEnabled: false
      };
    },
    mounted() {
      // 触屏 / 降级动效设备不绑定 3D 倾斜
      if (typeof window === "undefined" || !window.matchMedia) {
        return;
      }
      const hover = window.matchMedia("(hover: hover)").matches;
      const reduce = window.matchMedia("(prefers-reduced-motion: reduce)").matches;
      this.tiltEnabled = hover && !reduce;
    },
    methods: {
      articleKey(article, index) {
        return (article && (article.slug || article.id)) || "article-" + index;
      },
      titleOf(article) {
        return (article && article.articleTitle) || "未命名文章";
      },
      sortOf(article) {
        if (!article) {
          return "";
        }
        return article.sortName || (article.sort && article.sort.sortName) || "";
      },
      /** 标签：labelList[{labelName}] 优先，兼容 labels / 单个 label */
      labelsOf(article) {
        if (!article) {
          return [];
        }
        const raw = article.labelList || article.labels || (article.label ? [article.label] : []);
        if (!Array.isArray(raw)) {
          return [];
        }
        return raw
          .map((item) => (typeof item === "string" ? item : (item && item.labelName) || ""))
          .filter((name) => Boolean(name));
      },
      /** 去 markdown 符号，正文兜底成纯文本摘要 */
      plainText(source) {
        return String(source || "")
          .replace(/```[\s\S]*?```/g, " ")
          .replace(/!\[[^\]]*\]\([^)]*\)/g, " ")
          .replace(/\[([^\]]*)\]\([^)]*\)/g, "$1")
          .replace(/[#>*`_~|]/g, " ")
          .replace(/\s+/g, " ")
          .trim();
      },
      summaryOf(article) {
        if (!article) {
          return "";
        }
        const summary = String(article.articleSummary || "").trim();
        if (summary) {
          return summary;
        }
        return this.plainText(article.articleContent);
      },
      /** 封面：接口可能给空串，加载失败后也回落到占位 */
      coverOf(article, index) {
        if (!article || this.brokenCovers[index]) {
          return "";
        }
        const cover = article.cover || article.articleCover || "";
        return String(cover).trim();
      },
      initialOf(article) {
        const text = this.titleOf(article).trim() || this.sortOf(article).trim();
        return text ? text.charAt(0).toUpperCase() : "文";
      },
      dateOf(article) {
        const raw = String((article && article.createTime) || "").trim();
        const matched = raw.match(/^(\d{4})[-/.](\d{1,2})[-/.](\d{1,2})/);
        if (matched) {
          return matched[1] + "." + matched[2].padStart(2, "0") + "." + matched[3].padStart(2, "0");
        }
        return raw.slice(0, 10);
      },
      /** 时间：createTime 里的 HH:mm（原卡底部就是「日期 时间」） */
      timeOf(article) {
        const raw = String((article && article.createTime) || "").trim();
        const matched = raw.match(/(\d{1,2}):(\d{2})/);
        return matched ? matched[1].padStart(2, "0") + ":" + matched[2] : "";
      },
      /** 粗略统计正文字数（去掉 markdown 符号与空白） */
      wordCount(article) {
        return this.plainText((article && (article.articleContent || article.articleSummary)) || "")
          .replace(/\s+/g, "").length;
      },
      /** 按每分钟 400 字估算阅读时长，最少 1 分钟 */
      readMinutes(article) {
        return Math.max(1, Math.ceil(this.wordCount(article) / 400));
      },
      openArticle(article) {
        this.$router.push({path: `/article/${article.slug || article.id}`});
      },
      toggleSave(article, index) {
        const key = this.articleKey(article, index);
        this.saved[key] = !this.saved[key];
      },
      openCover(article, index) {
        const cover = this.coverOf(article, index);
        if (cover) {
          window.open(cover, "_blank", "noopener");
        }
      },
      onCoverError(index) {
        this.brokenCovers[index] = true;
      },
      /** 鼠标跟随倾斜：perspective 1100px + ±2.4deg + 0.14s ease-out */
      handleTilt(event) {
        if (!this.tiltEnabled) {
          return;
        }
        const el = event.currentTarget;
        const rect = el.getBoundingClientRect();
        if (!rect.width || !rect.height) {
          return;
        }
        const px = (event.clientX - rect.left) / rect.width - 0.5;
        const py = (event.clientY - rect.top) / rect.height - 0.5;
        el.style.transform =
          "perspective(1100px) rotateX(" + (-py * 4.8).toFixed(2) + "deg) rotateY(" + (px * 4.8).toFixed(2) + "deg)";
      },
      resetTilt(event) {
        if (event && event.currentTarget) {
          event.currentTarget.style.transform = "";
        }
      }
    }
  }
</script>

<style scoped>
  .feature-list {
    width: 100%;
    /* 容器查询：按卡片实际可用宽度决定是否上下堆叠 */
    container-type: inline-size;
  }

  .feature-card-tilt {
    border-radius: 16px;
    transition: transform 0.14s ease-out;
  }

  .feature-card-tilt:not(:last-child) {
    margin-bottom: 20px;
  }

  /* ---------- 卡片盒：一条一整行，宽度 = 内容栏宽 ---------- */
  .feature-card {
    --fg-primary: #0c2340;
    --fg-secondary: #35587c;
    --fg-muted: #5a7fa3;
    --glass-bg-editorial: #ffffffc2;
    --glass-border: #fffc;
    /* 四层阴影：外投影 + 外近景 + 内上高光 + 内下描边 */
    --glass-shadow-editorial: 0 24px 60px -20px #0c4a6e33, 0 2px 10px -2px #0e74c614,
      inset 0 1px 0 #fffffffa, inset 0 -1px 0 #bae6fd57;
    position: relative;
    display: grid;
    /* 左图右文：图 48% / 文 52%；高度按原版比例由内容自然决定（不再 aspect-ratio 硬锁） */
    grid-template-columns: 48% 52%;
    width: 100%;
    min-height: 173px;
    border-radius: 16px;
    overflow: hidden;
    border: 1px solid var(--glass-border);
    background: var(--glass-bg-editorial);
    -webkit-backdrop-filter: blur(14px) saturate(150%);
    backdrop-filter: blur(14px) saturate(150%);
    box-shadow: var(--glass-shadow-editorial);
    contain: layout style;
    color: var(--fg-primary);
    text-decoration: none;
    cursor: pointer;
    user-select: none;
    transition: translate 0.3s cubic-bezier(0.22, 1, 0.36, 1),
      border-color 0.3s cubic-bezier(0.22, 1, 0.36, 1);
    /* 入场：挂载时掀开一次，1.85s，forwards；DOM 不重建就不会重播 */
    animation: cardUnfold 1.85s cubic-bezier(0.22, 1, 0.36, 1) forwards;
  }

  html.dark .feature-card {
    --fg-primary: #ecf7ff;
    --fg-secondary: #b6d6f2;
    --fg-muted: #7da3c8;
    --glass-bg-editorial: #0a1730b3;
    --glass-border: #93d7ff33;
    --glass-shadow-editorial: 0 28px 68px -18px #020817bd, 0 2px 10px -2px #02081766,
      inset 0 1px 0 #e0f2fe4d, inset 0 -1px 0 #38bdf81f;
  }

  /* 右上斜向高光 */
  .feature-card::after {
    content: "";
    position: absolute;
    inset: 0;
    border-radius: inherit;
    pointer-events: none;
    background: linear-gradient(225deg, #ffffff70, #ffffff12 26%, #0000 54%, #7dd3fc14);
  }

  html.dark .feature-card::after {
    background: linear-gradient(225deg, #e0f2fe26, #38bdf80a 28%, #0000 56%, #f472b60d);
  }

  .feature-card:hover {
    translate: 0 -4px;
    border-color: rgba(125, 211, 252, 0.8);
  }

  html.dark .feature-card:hover {
    border-color: rgba(125, 211, 252, 0.45);
  }

  /* ---------- 图片区（左，48%）：靠左放，圆角由卡片 overflow 裁切到左侧两角 ---------- */
  .feature-card__media {
    position: relative;
    order: -1;
    overflow: hidden;
    min-height: 0;
    background: #0a1220;
  }

  .feature-card__cover {
    position: absolute;
    inset: 0;
    display: block;
    width: 100%;
    height: 100%;
    object-fit: cover;
    will-change: transform;
    transition: transform 0.7s cubic-bezier(0, 0, 0.2, 1);
  }

  .feature-card:hover .feature-card__cover {
    transform: scale(1.04);
  }

  /* 无封面占位：中性渐变 + 标题首字母 */
  .feature-card__placeholder {
    position: absolute;
    inset: 0;
    display: flex;
    align-items: center;
    justify-content: center;
    background: linear-gradient(135deg, #0b1a2e 0%, #123a5c 48%, #1c6d93 100%);
  }

  .feature-card__placeholder::before {
    content: "";
    position: absolute;
    inset: -20%;
    background: radial-gradient(circle at 28% 22%, rgba(125, 211, 252, 0.34), transparent 56%),
      radial-gradient(circle at 76% 82%, rgba(249, 168, 212, 0.18), transparent 56%);
  }

  .placeholder-glyph {
    position: relative;
    font-size: 84px;
    font-weight: 700;
    line-height: 1;
    letter-spacing: -0.04em;
    color: rgba(236, 247, 255, 0.55);
    text-shadow: 0 8px 32px rgba(2, 8, 23, 0.45);
  }

  /* 底部压暗：保证图上白字对比度 */
  .feature-card__scrim {
    position: absolute;
    inset: 0;
    z-index: 5;
    pointer-events: none;
    background: linear-gradient(to top, rgba(2, 6, 23, 0.38), transparent, rgba(2, 6, 23, 0.12));
  }

  /* ---------- 图上胶囊 ---------- */
  .feature-card__pills {
    position: absolute;
    left: 16px;
    top: 16px;
    z-index: 10;
    display: flex;
    align-items: center;
    gap: 8px;
    /* 右侧给 32×2 圆钮 + 16 边距留位，避免与胶囊重叠 */
    max-width: calc(100% - 110px);
  }

  .pill {
    border-radius: 9999px;
    border: 1px solid rgba(255, 255, 255, 0.35);
    background: rgba(2, 6, 23, 0.48);
    -webkit-backdrop-filter: blur(12px);
    backdrop-filter: blur(12px);
    color: rgba(255, 255, 255, 0.95);
    font-size: 11px;
    font-weight: 600;
    line-height: 16.5px;
    letter-spacing: 0.275px;
    padding: 4px 12px;
    max-width: 156px;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  /* ---------- 右上圆钮 ---------- */
  .feature-card__actions {
    position: absolute;
    right: 16px;
    top: 16px;
    z-index: 10;
    display: flex;
    align-items: center;
    gap: 6px;
  }

  .icon-btn {
    width: 32px;
    height: 32px;
    display: flex;
    align-items: center;
    justify-content: center;
    padding: 0;
    border-radius: 9999px;
    border: 1px solid rgba(255, 255, 255, 0.4);
    background: rgba(2, 6, 23, 0.4);
    color: rgba(255, 255, 255, 0.9);
    box-shadow: 0 4px 6px -1px rgba(0, 0, 0, 0.1), 0 2px 4px -2px rgba(0, 0, 0, 0.1);
    -webkit-backdrop-filter: blur(12px);
    backdrop-filter: blur(12px);
    cursor: pointer;
    opacity: 0;
    transition: all 0.2s cubic-bezier(0.4, 0, 0.2, 1);
  }

  .feature-card:hover .icon-btn,
  .icon-btn:focus-visible {
    opacity: 1;
  }

  .icon-btn:hover,
  .icon-btn.is-on {
    transform: scale(1.1);
    border-color: #7dd3fc;
    background: rgba(14, 165, 233, 0.8);
    color: #fff;
  }

  /* 触屏 / 无悬停设备：圆钮默认显形可点 */
  @media (hover: none) {
    .icon-btn {
      opacity: 1;
    }
  }

  /* ---------- 文字区（右，52%）：标题 / 摘要 / 数据 / 标签 / 底部五行 ---------- */
  .feature-card__body {
    position: relative;
    z-index: 10;
    display: flex;
    flex-direction: column;
    justify-content: space-between;
    gap: 10px;
    padding: 36px;
    min-width: 0;
    min-height: 0;
  }

  /* 1. 标题：纯文字，2 行封顶 */
  .feature-card__title {
    position: relative;
    margin: 0;
    font-size: 26px;
    line-height: 1.3;
    font-weight: 700;
    letter-spacing: -0.02em;
    color: var(--fg-primary);
    transition: color 0.3s;
    min-width: 0;
  }

  .feature-card__title-text {
    display: -webkit-box;
    -webkit-line-clamp: 2;
    -webkit-box-orient: vertical;
    overflow: hidden;
    word-break: break-word;
  }

  .feature-card:hover .feature-card__title {
    color: oklch(0.588 0.158 241.966);
  }

  html.dark .feature-card:hover .feature-card__title {
    color: oklch(0.828 0.111 230.318);
  }

  /* 2. 摘要：保留 # 前缀，2 行封顶 */
  .feature-card__desc {
    margin: 0;
    font-size: 14px;
    font-weight: 400;
    line-height: 1.75;
    color: var(--fg-secondary);
    display: -webkit-box;
    -webkit-line-clamp: 2;
    -webkit-box-orient: vertical;
    overflow: hidden;
    word-break: break-word;
  }

  .feature-card__hash {
    margin-right: 3px;
    color: var(--fg-muted);
  }

  /* 3. 数据行：热度 / 评论 / 点赞 */
  .feature-card__stats {
    display: flex;
    align-items: center;
    gap: 12px;
    font-size: 11px;
    line-height: 16px;
    color: var(--fg-muted);
    min-width: 0;
    overflow: hidden;
  }

  .feature-card__stats .stat {
    display: inline-flex;
    align-items: center;
    gap: 3px;
    white-space: nowrap;
  }

  .feature-card__stats .stat svg {
    flex: 0 0 auto;
    color: var(--fg-muted);
  }

  .feature-card__stats b {
    font-weight: 600;
    color: var(--fg-secondary);
  }

  .feature-card__stats em {
    font-style: normal;
  }

  /* 4. 标签行：分类 chip + 标签 chip */
  .feature-card__chips {
    display: flex;
    align-items: center;
    gap: 8px;
    min-width: 0;
    overflow: hidden;
  }

  .feature-card__chips .chip {
    display: inline-flex;
    align-items: center;
    height: 22px;
    padding: 0 8px;
    border-radius: 7px;
    border: 1px solid rgba(56, 89, 124, 0.12);
    background: rgba(255, 255, 255, 0.55);
    font-size: 11px;
    font-weight: 500;
    line-height: 1;
    color: var(--fg-secondary);
    white-space: nowrap;
    max-width: 150px;
    overflow: hidden;
    text-overflow: ellipsis;
    flex: 0 1 auto;
  }

  .feature-card__chips .chip--sort {
    color: oklch(0.5 0.134 242.749);
    background: rgba(14, 165, 233, 0.1);
    border-color: rgba(14, 165, 233, 0.22);
  }

  html.dark .feature-card__chips .chip {
    border-color: rgba(186, 230, 253, 0.14);
    background: rgba(148, 197, 255, 0.1);
  }

  html.dark .feature-card__chips .chip--sort {
    color: oklch(0.828 0.111 230.318);
    background: rgba(56, 189, 248, 0.14);
    border-color: rgba(56, 189, 248, 0.24);
  }

  /* 5. 底部信息行：日期时间 | 字数 | 阅读时长 */
  .feature-card__foot {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 10px;
    font-size: 10.5px;
    line-height: 14px;
    color: var(--fg-muted);
    white-space: nowrap;
    overflow: hidden;
    min-width: 0;
  }

  /* 左半：日期 时间 | 字数 | 时长 */
  .feature-card__foot-left {
    display: inline-flex;
    align-items: center;
    gap: 6px;
    min-width: 0;
    overflow: hidden;
  }

  /* 右半：阅读 · 评论 · 点赞（同一行，右端对齐） */
  .feature-card__foot .feature-card__stats {
    flex: 0 0 auto;
    gap: 10px;
  }

  /* 原版右下角「阅读全文 ↗」：样式与 23a11bc 一致 */
  .read-more {
    display: inline-flex;
    align-items: center;
    gap: 4px;
    flex: 0 0 auto;
    font-size: 12px;
    font-weight: 600;
    line-height: 16px;
    color: oklch(0.5 0.134 242.749);
    white-space: nowrap;
    transition: transform 0.3s;
  }

  html.dark .read-more {
    color: oklch(0.828 0.111 230.318);
  }

  .feature-card:hover .read-more {
    transform: translateX(2px);
  }

  .read-more svg {
    transition: transform 0.3s;
  }

  .feature-card:hover .read-more svg {
    transform: translate(2px, -2px);
  }

  .feature-card__foot .sep {
    opacity: 0.35;
  }

  /* ---------- 入场：掀开一次（1.85s，forwards，不重播） ---------- */
  @keyframes cardUnfold {
    0% {
      clip-path: inset(0 0 100% 0);
      opacity: 0;
    }
    14% {
      opacity: 1;
    }
    100% {
      clip-path: inset(0 0 0 0);
      opacity: 1;
    }
  }

  /* ---------- 响应式：容器不足 560 才上下堆叠（图在上） ---------- */
  @container (max-width: 559px) {
    .feature-card {
      grid-template-columns: 1fr;
      /* 窄屏堆叠：高度交给内容，不受原卡比例约束，避免卡底被裁 */
      aspect-ratio: auto;
      min-height: 0;
    }

    .feature-card__media {
      order: -1;
      aspect-ratio: 16 / 10;
      min-height: 0;
    }

    .feature-card__body {
      padding: 14px 16px;
    }

    .feature-card__title {
      font-size: 20px;
      line-height: 1.3;
    }

    .pill {
      max-width: 120px;
    }
  }

  /* 不支持容器查询的浏览器：退回视口断点 */
  @media (max-width: 767px) {
    .feature-card {
      grid-template-columns: 1fr;
      aspect-ratio: auto;
      min-height: 0;
    }

    .feature-card__media {
      order: -1;
      aspect-ratio: 16 / 10;
      min-height: 0;
    }

    .feature-card__body {
      padding: 14px 16px;
    }

    .feature-card__title {
      font-size: 20px;
      line-height: 1.3;
    }

    .pill {
      max-width: 120px;
    }
  }

  /* ---------- 降级 ---------- */
  @media (prefers-reduced-motion: reduce) {
    .feature-card,
    .feature-card-tilt,
    .feature-card__cover,
    .feature-card__title,
    .feature-card__chips .chip,
    .icon-btn {
      transition: none !important;
    }

    .feature-card {
      animation: none;
    }

    .feature-card:hover {
      translate: none;
    }

    .feature-card:hover .feature-card__cover {
      transform: none;
    }
  }
</style>
