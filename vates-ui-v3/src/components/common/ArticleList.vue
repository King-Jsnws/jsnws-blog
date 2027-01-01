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
        <!-- 封面区 7fr -->
        <div class="feature-card__media">
          <img v-if="coverOf(article, index)"
               class="feature-card__cover"
               :src="coverOf(article, index)"
               :alt="titleOf(article)"
               :loading="index === 0 ? 'eager' : 'lazy'"
               decoding="async"
               :fetchpriority="index === 0 ? 'high' : 'auto'"
               :class="{ 'reveal-once': index === 0 && !revealDone }"
               @error="onCoverError(index)"
               @animationend="onRevealEnd" />
          <!-- 无封面：渐变底 + 标题首字母，永不出现空 src / 破图 -->
          <div v-else class="feature-card__placeholder" aria-hidden="true">
            <span class="placeholder-glyph">{{ initialOf(article) }}</span>
          </div>

          <div class="feature-card__scrim" aria-hidden="true"></div>

          <div class="feature-card__pills">
            <span v-if="sortOf(article)" class="pill">{{ sortOf(article) }}</span>
            <span class="pill pill--featured">FEATURED</span>
          </div>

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

        <!-- 文字区 5fr -->
        <div class="feature-card__body">
          <div>
            <div class="feature-card__meta">
              <span>{{ dateOf(article) }}</span>
              <span class="sep" aria-hidden="true">/</span>
              <span>{{ readMinutes(article) }} MIN READ</span>
              <template v-if="sortOf(article)">
                <span class="sep" aria-hidden="true">·</span>
                <span class="cat">{{ sortOf(article) }}</span>
              </template>
            </div>

            <h3 class="feature-card__title">{{ titleOf(article) }}</h3>

            <p v-if="summaryOf(article)" class="feature-card__desc">{{ summaryOf(article) }}</p>
          </div>

          <div class="feature-card__foot">
            <div class="feature-card__tags">
              <span v-for="(label, i) in labelsOf(article)" :key="'label-' + i">{{ label }}</span>
            </div>
            <div class="feature-card__cta">
              <span v-if="article.viewCount != null" class="view-count" :title="article.viewCount + ' 次阅读'">
                <svg viewBox="0 0 24 24" width="13" height="13" fill="none" stroke="currentColor"
                     stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                  <path d="M2 12s3.6-7 10-7 10 7 10 7-3.6 7-10 7-10-7-10-7z"></path>
                  <circle cx="12" cy="12" r="3"></circle>
                </svg>
                <span>{{ article.viewCount }}</span>
              </span>
              <span class="read-more">
                <span>阅读全文</span>
                <svg viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="currentColor"
                     stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                  <path d="M7 17L17 7M8 7h9v9"></path>
                </svg>
              </span>
            </div>
          </div>
        </div>
      </article>
    </div>
  </div>
</template>

<script>
  export default {
    name: "ArticleList",
    props: {
      articleList: {
        type: Array
      }
    },
    data() {
      return {
        // 封面入场只播一次：动画结束后移除类，避免 forwards 的 transform 挡住 hover 缩放
        revealDone: false,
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
          .filter((name) => Boolean(name))
          .map((name) => "#" + name);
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
      onRevealEnd(event) {
        // scoped 样式会给 keyframes 名加哈希后缀，这里按前缀判断
        const name = (event && event.animationName) || "";
        if (name.indexOf("coverMistReveal") === 0) {
          this.revealDone = true;
        }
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
    max-width: 1104px;
    margin: 0 auto;
    /* 容器查询：以卡片实际可用宽度而非视口宽度决定堆叠，父容器不足 768 才上下排 */
    container-type: inline-size;
  }

  .feature-card-tilt {
    border-radius: 24px;
    transition: transform 0.14s ease-out;
  }

  .feature-card-tilt:not(:last-child) {
    margin-bottom: 20px;
  }

  /* ---------- 卡片盒 ---------- */
  .feature-card {
    --fg-primary: #0c2340;
    --fg-secondary: #35587c;
    --fg-muted: #5a7fa3;
    --glass-bg-editorial: #ffffffc2;
    --glass-border: #fffc;
    --glass-shadow-editorial: 0 24px 60px -20px #0c4a6e33, 0 2px 10px -2px #0e74c614,
      inset 0 1px 0 #fffffffa, inset 0 -1px 0 #bae6fd57;
    position: relative;
    display: grid;
    grid-template-columns: 7fr 5fr;
    min-height: 342px;
    border-radius: 24px;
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
  }

  html.dark .feature-card {
    --fg-primary: #ecf7ff;
    --fg-secondary: #b6d6f2;
    --fg-muted: #7da3c8;
    --glass-bg-editorial: #0a1730b3;
    --glass-border: #93d7ff33;
    --glass-shadow-editorial: 0 28px 68px -18px #020817bd, inset 0 1px 0 #e0f2fe4d,
      inset 0 -1px 0 #38bdf81f;
  }

  /* 斜向冰面高光 */
  .feature-card::after {
    content: "";
    position: absolute;
    inset: 0;
    border-radius: inherit;
    pointer-events: none;
    background: linear-gradient(135deg, #ffffff6b, #ffffff0f 28%, #0000 55%, #7dd3fc17);
  }

  html.dark .feature-card::after {
    background: linear-gradient(135deg, #e0f2fe24, #38bdf808 30%, #0000 58%, #f472b60f);
  }

  .feature-card:hover {
    translate: 0 -4px;
    border-color: rgba(125, 211, 252, 0.8);
  }

  html.dark .feature-card:hover {
    border-color: rgba(125, 211, 252, 0.45);
  }

  /* ---------- 图片区 ---------- */
  .feature-card__media {
    position: relative;
    overflow: hidden;
    min-height: 340px;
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

  .pill--featured {
    font-family: ui-monospace, "JetBrains Mono", "SFMono-Regular", Menlo, Consolas, monospace;
    font-size: 10px;
    font-weight: 700;
    line-height: 15px;
    letter-spacing: 1.4px;
    padding: 4px 10px;
    background: rgba(14, 165, 233, 0.72);
    border-color: rgba(186, 230, 253, 0.45);
    color: #fff;
    flex: none;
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

  /* 触屏 / 无悬停设备：圆钮默认显形可点（原站缺口，必须补） */
  @media (hover: none) {
    .icon-btn {
      opacity: 1;
    }
  }

  /* ---------- 文字区 ---------- */
  .feature-card__body {
    position: relative;
    z-index: 10;
    display: flex;
    flex-direction: column;
    justify-content: space-between;
    padding: 36px;
    min-width: 0;
  }

  .feature-card__meta {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: 8px;
    font-family: ui-monospace, "JetBrains Mono", "SFMono-Regular", Menlo, Consolas, monospace;
    font-size: 11px;
    font-weight: 400;
    line-height: 16.5px;
    letter-spacing: 0.66px;
    color: var(--fg-muted);
  }

  .feature-card__meta .sep {
    opacity: 0.4;
  }

  .feature-card__meta .cat {
    font-family: inherit;
    font-size: 11px;
    color: rgba(3, 105, 161, 0.85);
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  html.dark .feature-card__meta .cat {
    color: rgba(125, 211, 252, 0.85);
  }

  .feature-card__title {
    margin: 12px 0 0;
    font-size: 26px;
    line-height: 1.3;
    font-weight: 700;
    letter-spacing: -0.02em;
    color: var(--fg-primary);
    display: -webkit-box;
    -webkit-line-clamp: 3;
    -webkit-box-orient: vertical;
    overflow: hidden;
    word-break: break-word;
    transition: color 0.3s;
  }

  .feature-card:hover .feature-card__title {
    color: oklch(0.588 0.158 241.966);
  }

  html.dark .feature-card:hover .feature-card__title {
    color: oklch(0.828 0.111 230.318);
  }

  .feature-card__desc {
    margin: 12px 0 0;
    font-size: 14px;
    font-weight: 400;
    line-height: 1.75;
    color: var(--fg-secondary);
    display: -webkit-box;
    -webkit-line-clamp: 4;
    -webkit-box-orient: vertical;
    overflow: hidden;
    word-break: break-word;
  }

  .feature-card__foot {
    margin-top: 20px;
    padding-top: 14px;
    border-top: 1px solid rgba(56, 89, 124, 0.08);
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 12px;
    min-width: 0;
  }

  html.dark .feature-card__foot {
    border-top-color: rgba(186, 230, 253, 0.1);
  }

  .feature-card__tags {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    column-gap: 10px;
    row-gap: 4px;
    min-width: 0;
  }

  .feature-card__tags span {
    font-size: 11px;
    font-weight: 500;
    line-height: 16.5px;
    color: var(--fg-muted);
    transition: color 0.15s;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
    max-width: 140px;
  }

  .feature-card:hover .feature-card__tags span {
    color: oklch(0.5 0.134 242.749);
  }

  html.dark .feature-card:hover .feature-card__tags span {
    color: oklch(0.828 0.111 230.318);
  }

  .feature-card__cta {
    display: flex;
    flex-shrink: 0;
    align-items: center;
    gap: 12px;
  }

  .view-count {
    display: inline-flex;
    align-items: center;
    gap: 4px;
    padding: 2px 8px;
    border-radius: 9999px;
    font-size: 11px;
    font-weight: 600;
    line-height: 16.5px;
    color: var(--fg-muted);
    white-space: nowrap;
    transition: color 0.15s, background-color 0.15s;
  }

  .feature-card:hover .view-count {
    background: rgba(14, 165, 233, 0.12);
    color: oklch(0.5 0.134 242.749);
  }

  .read-more {
    display: inline-flex;
    align-items: center;
    gap: 4px;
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
    width: 14px;
    height: 14px;
    transition: transform 0.3s;
  }

  .feature-card:hover .read-more svg {
    transform: translate(2px, -2px);
  }

  /* ---------- 单封面入场（方案 A，全页只播一次） ---------- */
  @keyframes coverMistReveal {
    0% {
      opacity: 0;
      filter: blur(6px) brightness(1.14);
      transform: scale(1.055);
    }
    55% {
      opacity: 0.88;
      filter: blur(1.5px) brightness(1.04);
    }
    to {
      opacity: 1;
      filter: blur() brightness();
      transform: scale(1);
    }
  }

  .feature-card__cover.reveal-once {
    animation: coverMistReveal 1.95s cubic-bezier(0.22, 1, 0.36, 1) forwards;
  }

  /* ---------- 响应式：唯一断点 768（按卡片可用宽度判断） ---------- */
  @container (max-width: 767px) {
    .feature-card {
      grid-template-columns: 1fr;
      min-height: 0;
    }

    .feature-card__media {
      aspect-ratio: 16 / 10;
      min-height: 0;
    }

    .feature-card__body {
      padding: 24px;
    }

    .feature-card__title {
      font-size: 20px;
      line-height: 1.3;
    }

    .pill {
      max-width: 120px;
    }
  }

  /* 不支持容器查询的浏览器：退回视口断点，保证移动端仍是上下堆叠 */
  @media (max-width: 767px) {
    .feature-card {
      grid-template-columns: 1fr;
      min-height: 0;
    }

    .feature-card__media {
      aspect-ratio: 16 / 10;
      min-height: 0;
    }

    .feature-card__body {
      padding: 24px;
    }

    .feature-card__title {
      font-size: 20px;
      line-height: 1.3;
    }

    .pill {
      max-width: 120px;
    }
  }

  /* ---------- 降级：原站缺口，我们补上 ---------- */
  @media (prefers-reduced-motion: reduce) {
    .feature-card-tilt,
    .feature-card,
    .feature-card__cover,
    .feature-card__title,
    .feature-card__tags span,
    .view-count,
    .read-more,
    .read-more svg,
    .icon-btn {
      transition: none !important;
    }

    .feature-card:hover {
      translate: none;
    }

    .feature-card:hover .feature-card__cover {
      transform: none;
    }

    .feature-card__cover.reveal-once {
      animation: none;
    }
  }
</style>
