<template>
  <div v-if="!$common.isEmpty(articleList)" class="recent-post-container">
    <!-- 外层只负责 3D 倾斜，卡片本体用 translate 上浮，两层互不干扰 -->
    <div class="sa-tilt"
         v-for="(article, index) in articleList"
         :key="index"
         @mousemove="handleTilt"
         @mouseleave="resetTilt">
      <article class="recent-post-item"
               role="link"
               tabindex="0"
               @click="$router.push({path: `/article/${article.slug || article.id}`})"
               @keydown.enter.prevent="$router.push({path: `/article/${article.slug || article.id}`})">
        <!-- 文字区（堆叠在封面下方）：标题 / 摘要 / 数据行 / 标签行 / 底部信息行 -->
        <div class="recent-post-item-post">
          <div class="sa-text">
            <h3 class="post-title" :title="article.articleTitle">{{ article.articleTitle }}</h3>

            <p v-if="summaryOf(article)" class="recent-post-desc">
              <span class="sa-hash" aria-hidden="true">##</span>{{ summaryOf(article) }}
            </p>

            <!-- 数据行：阅读（眼睛）/ 评论 / 点赞，三枚线性图标统一 14px -->
            <div class="sa-metrics">
              <span class="sa-metric" :title="(article.viewCount || 0) + ' 阅读'">
                <svg viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="currentColor"
                     stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                  <path d="M2.2 12S6 5.6 12 5.6 21.8 12 21.8 12 18 18.4 12 18.4 2.2 12 2.2 12z"></path>
                  <circle cx="12" cy="12" r="3"></circle>
                </svg>
                <b>{{ article.viewCount || 0 }}</b>
                <em>阅读</em>
              </span>
              <span class="sa-metric" :title="(article.commentCount || 0) + ' 条评论'">
                <svg viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="currentColor"
                     stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                  <path d="M20.6 11.6a7.6 7.6 0 0 1-8 7.6H9l-4.4 2.6v-4.2a7.6 7.6 0 0 1-1.2-4.2 7.6 7.6 0 0 1 8-7.6 7.6 7.6 0 0 1 9.2 5.8z"></path>
                </svg>
                <b>{{ article.commentCount || 0 }}</b>
                <em>条评论</em>
              </span>
              <span class="sa-metric" :title="(article.likeCount || 0) + ' 点赞'">
                <svg viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="currentColor"
                     stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                  <path d="M12 20.2 4.9 13a4.5 4.5 0 0 1 6.3-6.4l.8.8.8-.8A4.5 4.5 0 0 1 19.1 13z"></path>
                </svg>
                <b>{{ article.likeCount || 0 }}</b>
                <em>点赞</em>
              </span>
            </div>

            <!-- 标签行：分类 chip（文件夹）+ 标签 chip（tag 图标） -->
            <div class="sa-chips">
              <span v-if="sortNameOf(article)" class="sa-chip sa-chip--sort" :title="sortNameOf(article)">
                <svg viewBox="0 0 24 24" width="12" height="12" fill="none" stroke="currentColor"
                     stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                  <path d="M3 7.2A2.2 2.2 0 0 1 5.2 5h3.4l1.8 2h8.4A2.2 2.2 0 0 1 21 9.2v7.6A2.2 2.2 0 0 1 18.8 19H5.2A2.2 2.2 0 0 1 3 16.8z"></path>
                </svg>
                {{ sortNameOf(article) }}
              </span>
              <span v-for="(tag, i) in tagsOf(article)"
                    :key="'sa-tag-' + i"
                    class="sa-chip"
                    :title="tagLabel(tag)"><TagIcon :size="12" />{{ tagLabel(tag) }}</span>
            </div>

            <!-- 底部信息行：日期 时间 | 字数 | 阅读时长 -->
            <div class="post-stats">
              <div class="sa-stats-left">
                <span class="stat-text">{{ article.createTime }}</span>
                <span class="stat-divider">|</span>
                <span class="stat-text">{{ wordCount(article) }} 字</span>
                <span class="stat-divider">|</span>
                <span class="stat-text">{{ readMinutes(article) }} 分钟</span>
              </div>
            </div>
          </div>
        </div>

        <!-- 封面区：堆叠在顶部、满卡宽；左上分类/置顶胶囊，右上两枚圆形按钮 -->
        <div class="recent-post-item-image">
          <img v-if="coverOf(article, index)"
               class="sa-cover"
               :src="coverOf(article, index)"
               :alt="article.articleTitle || '文章封面'"
               loading="lazy"
               decoding="async"
               @error="onCoverError(index)" />
          <!-- 无封面兜底：渐变底 + 标题首字，避免出现整块空白 -->
          <div v-else class="sa-cover-fallback myCenter" aria-hidden="true">
            <span class="sa-cover-glyph">{{ initialOf(article) }}</span>
          </div>

          <div class="sa-pills">
            <span v-if="article.isTop" class="pinned-btn">
              <svg viewBox="0 0 24 24" width="12" height="12" fill="currentColor" aria-hidden="true">
                <path d="m6.5 22l-1-1v-4H2v-2l1.5-2.65V10H2V8h9v2H9.5v2.35L11 15v2H7.5v4zm5.5-2v-2h8V6H2q0-.825.588-1.412T4 4h16q.825 0 1.413.588T22 6v12q0 .825-.587 1.413T20 20z"></path>
              </svg>
              <span>置顶</span>
            </span>
          </div>

          <div class="sa-actions">
            <button type="button" class="sa-icon-btn" title="收藏" aria-label="收藏" @click.stop>
              <svg viewBox="0 0 24 24" width="13" height="13" fill="none" stroke="currentColor"
                   stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                <path d="M6 3.8h12a1 1 0 0 1 1 1v15.4l-7-4-7 4V4.8a1 1 0 0 1 1-1z"></path>
              </svg>
            </button>
            <button type="button" class="sa-icon-btn" title="查看封面" aria-label="查看封面" @click.stop>
              <svg viewBox="0 0 24 24" width="13" height="13" fill="none" stroke="currentColor"
                   stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                <path d="M14 4h6v6M20 4l-7 7M10 20H4v-6M4 20l7-7"></path>
              </svg>
            </button>
          </div>

          <div class="transformCenter hasVideo" v-if="article.hasVideo">
            <svg viewBox="0 0 1024 1024" width="54" height="54">
              <path
                d="M514 114.3c-219.9 0-398.9 178.9-398.9 398.9 0.1 219.9 179 398.8 398.9 398.8 219.9 0 398.8-178.9 398.8-398.8S733.9 114.3 514 114.3z m173 421.9L437.1 680.5c-17.7 10.2-39.8-2.6-39.8-23V368.9c0-20.4 22.1-33.2 39.8-23L687 490.2c17.7 10.2 17.7 35.8 0 46z"
                fill="#0C0C0C"></path>
            </svg>
          </div>
        </div>
      </article>
    </div>
  </div>
</template>

<script>
  import MetaChips from "./MetaChips.vue";
  import TagIcon from "./TagIcon.vue";

  export default {
    components: {
      MetaChips,
      TagIcon
    },
    props: {
      articleList: {
        type: Array
      }
    },
    data() {
      return {
        // 触屏 / 降级动效设备不绑定 3D 倾斜
        tiltEnabled: false,
        // 封面加载失败的文章索引：失败后回落渐变色块
        brokenCovers: {}
      };
    },
    mounted() {
      if (typeof window === "undefined" || !window.matchMedia) {
        return;
      }
      const hover = window.matchMedia("(hover: hover)").matches;
      const reduce = window.matchMedia("(prefers-reduced-motion: reduce)").matches;
      this.tiltEnabled = hover && !reduce;
    },
    methods: {
      /** 文章标签列表：后端当前一篇文章一个标签，兼容将来多标签返回 */
      tagsOf(article) {
        if (Array.isArray(article.labels) && article.labels.length > 0) {
          return article.labels;
        }
        return article.label ? [article.label] : [];
      },
      /** 首页卡封面地址：空串或加载失败都回落占位 */
      coverOf(article, index) {
        if (!article || this.brokenCovers[index]) {
          return "";
        }
        const cover = article.articleCover || article.cover || "";
        return String(cover).trim();
      },
      onCoverError(index) {
        this.brokenCovers = {...this.brokenCovers, [index]: true};
      },
      /** 首页卡封面兜底用首字 */
      initialOf(article) {        const text = String((article && article.articleTitle) || "").trim();
        return text ? text.charAt(0) : "文";
      },
      /** 单个标签的文案：兼容 {labelName} 与纯字符串 */
      tagLabel(tag) {
        if (!tag) {
          return "";
        }
        return typeof tag === "string" ? tag : tag.labelName || "";
      },
      /** 分类名：sortName 优先，其次 sort.sortName */
      sortNameOf(article) {
        if (!article) {
          return "";
        }
        return article.sortName || (article.sort && article.sort.sortName) || "";
      },
      /** 摘要：优先 articleSummary，缺失时退回正文去掉 markdown 符号 */
      summaryOf(article) {
        const summary = String(article.articleSummary || '').trim();
        if (summary) {
          return summary;
        }
        return String(article.articleContent || '')
          .replace(/```[\s\S]*?```/g, ' ')
          .replace(/!\[[^\]]*\]\([^)]*\)/g, ' ')
          .replace(/\[([^\]]*)\]\([^)]*\)/g, '$1')
          .replace(/[#>*`_~|]/g, ' ')
          .replace(/\s+/g, ' ')
          .trim();
      },
      /** 粗略统计正文字数（去掉 markdown 符号与空白） */
      wordCount(article) {
        const text = (article.articleContent || '')
          .replace(/```[\s\S]*?```/g, '')
          .replace(/!\[[^\]]*\]\([^)]*\)/g, '')
          .replace(/\[[^\]]*\]\([^)]*\)/g, '')
          .replace(/[#>*`\-_~|]/g, '')
          .replace(/\s+/g, '');
        return text.length;
      },
      /** 按每分钟 400 字估算阅读时长，最少 1 分钟 */
      readMinutes(article) {
        return Math.max(1, Math.ceil(this.wordCount(article) / 400));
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

  .recent-post-container {
    display: flex;
    flex-direction: column;
    gap: 20px;
    /* 容器查询：按卡片实际可用宽度决定是否上下堆叠 */
    container-type: inline-size;
  }

  .sa-tilt {
    width: 100%;
    border-radius: 24px;
    transition: transform 0.14s ease-out;
  }

  /* ---------- 卡片盒：一条一整行，宽度 = 内容栏宽 ---------- */
  .recent-post-item {
    --sa-ink: #0c2340;
    --sa-ink-2: #35587c;
    --sa-muted: #5a7fa3;
    --sa-bg: rgba(255, 255, 255, 0.76);
    --sa-border: rgba(255, 255, 255, 0.8);
    /* 四层阴影：外投影 + 外近景 + 内上高光 + 内下描边 */
    --sa-shadow: 0 24px 60px -20px rgba(12, 74, 110, 0.2), 0 2px 10px -2px rgba(14, 116, 198, 0.08),
      inset 0 1px 0 rgba(255, 255, 255, 0.98), inset 0 -1px 0 rgba(186, 230, 253, 0.34);
    position: relative;
    display: flex;
    flex-direction: column;
    box-sizing: border-box;
    width: 100%;
    /* 卡宽锁定 701；高度回到 min-height:342（内容多时自然变高） */
    max-width: 701px;
    min-height: 342px;
    border-radius: 24px;
    overflow: hidden;
    border: 1px solid var(--sa-border);
    background: var(--sa-bg);
    -webkit-backdrop-filter: blur(14px) saturate(150%);
    backdrop-filter: blur(14px) saturate(150%);
    box-shadow: var(--sa-shadow);
    color: var(--sa-ink);
    cursor: pointer;
    user-select: none;
    transition: translate 0.3s cubic-bezier(0.22, 1, 0.36, 1),
      border-color 0.3s cubic-bezier(0.22, 1, 0.36, 1);
    /* 入场：挂载时掀开一次，1.85s，forwards；DOM 不重建就不会重播 */
    animation: saUnfold 1.85s cubic-bezier(0.22, 1, 0.36, 1) forwards;
  }

  html.dark .recent-post-item {
    --sa-ink: #ecf7ff;
    --sa-ink-2: #b6d6f2;
    --sa-muted: #7da3c8;
    --sa-bg: rgba(10, 23, 48, 0.7);
    --sa-border: rgba(147, 215, 255, 0.2);
    --sa-shadow: 0 28px 68px -18px rgba(2, 8, 23, 0.74), 0 2px 10px -2px rgba(2, 8, 23, 0.4),
      inset 0 1px 0 rgba(224, 242, 254, 0.3), inset 0 -1px 0 rgba(56, 189, 248, 0.12);
  }

  /* 右上斜向高光 */
  .recent-post-item::after {
    content: "";
    position: absolute;
    inset: 0;
    border-radius: inherit;
    pointer-events: none;
    background: linear-gradient(225deg, rgba(255, 255, 255, 0.44), rgba(255, 255, 255, 0.07) 26%, transparent 54%, rgba(125, 211, 252, 0.08));
  }

  html.dark .recent-post-item::after {
    background: linear-gradient(225deg, rgba(224, 242, 254, 0.15), rgba(56, 189, 248, 0.04) 28%, transparent 56%, rgba(244, 114, 182, 0.05));
  }

  .recent-post-item:hover {
    translate: 0 -4px;
    border-color: rgba(125, 211, 252, 0.8);
  }

  html.dark .recent-post-item:hover {
    border-color: rgba(125, 211, 252, 0.45);
  }

  /* ---------- 封面区：堆叠在顶部、满卡宽、固定 130px（342 的 38%） ---------- */
  .recent-post-item-image {
    position: relative;
    order: -1;
    flex: 0 0 130px;
    width: 100%;
    height: 130px;
    overflow: hidden;
    min-height: 0;
    background: #0a1220;
  }

  /* 封面用原生 img 铺满容器并按比例裁切（不再依赖 el-image 懒加载与内联尺寸） */
  .sa-cover {
    position: absolute;
    inset: 0;
    display: block;
    width: 100%;
    height: 100%;
    object-fit: cover;
    object-position: center;
    will-change: transform;
    transition: transform 0.7s cubic-bezier(0, 0, 0.2, 1);
  }

  .recent-post-item:hover .sa-cover {
    transform: scale(1.04);
  }

  /* 无封面兜底：整块渐变 + 首字，保证封面区不会出现纯空白 */
  .sa-cover-fallback {
    position: absolute;
    inset: 0;
    display: flex;
    align-items: center;
    justify-content: center;
    background: linear-gradient(135deg, #0b1a2e 0%, #123a5c 48%, #1c6d93 100%);
  }

  .sa-cover-glyph {
    font-size: 34px;
    font-weight: 700;
    color: rgba(255, 255, 255, 0.72);
    letter-spacing: 2px;
  }

  /* ---------- 文字区（堆叠在封面下方） ---------- */
  .recent-post-item-post {
    position: relative;
    z-index: 10;
    flex: 1 1 auto;
    display: flex;
    flex-direction: column;
    justify-content: space-between;
    gap: 10px;
    padding: 36px;
    min-width: 0;
    min-height: 0;
  }

  .sa-text {
    min-width: 0;
  }

  /* 元信息：分类 + 标签，11 等宽 */
  .post-meta {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: 6px 16px;
    font-family: ui-monospace, "JetBrains Mono", "SFMono-Regular", Menlo, Consolas, monospace;
    font-size: 11px;
    line-height: 16.5px;
    letter-spacing: 0.66px;
    color: var(--sa-muted);
  }

  /* 置顶徽标 */
  .pinned-btn {
    display: inline-flex;
    align-items: center;
    gap: 4px;
    padding: 2px 8px;
    border-radius: 9999px;
    font-size: 11px;
    line-height: 16.5px;
    font-weight: 700;
    background: rgba(14, 165, 233, 0.12);
    color: #0b74b8;
  }

  html.dark .pinned-btn {
    background: rgba(34, 211, 238, 0.16);
    color: #a5f3fc;
  }

  /* 标题：纯文字 2 行封顶（无竖条装饰） */
  .post-title {
    position: relative;
    margin: 0;
    font-size: 26px;
    font-weight: 700;
    line-height: 1.3;
    letter-spacing: -0.02em;
    color: var(--sa-ink);
    overflow: hidden;
    display: -webkit-box;
    -webkit-line-clamp: 2;
    -webkit-box-orient: vertical;
    word-break: break-word;
    transition: color 0.3s;
  }

  .recent-post-item:hover .post-title {
    color: oklch(0.588 0.158 241.966);
  }

  html.dark .recent-post-item:hover .post-title {
    color: oklch(0.828 0.111 230.318);
  }

  /* 摘要：14/1.75，最多 4 行 */
  .recent-post-desc {
    margin: 0;
    font-size: 14px;
    line-height: 1.75;
    color: var(--sa-ink-2);
    overflow: hidden;
    display: -webkit-box;
    -webkit-line-clamp: 2;
    -webkit-box-orient: vertical;
    word-break: break-word;
  }

  .sa-hash {
    margin-right: 3px;
    color: var(--sa-muted);
  }

  /* 封面上的胶囊与圆形按钮 */
  .sa-pills {
    position: absolute;
    top: 12px;
    left: 12px;
    display: flex;
    align-items: center;
    gap: 6px;
  }

  .sa-pill {
    display: inline-flex;
    align-items: center;
    height: 22px;
    padding: 0 9px;
    border-radius: 9999px;
    background: rgba(255, 255, 255, 0.82);
    color: #0b3f61;
    font-size: 11px;
    font-weight: 600;
    line-height: 1;
    backdrop-filter: blur(6px);
  }

  html.dark .sa-pill {
    background: rgba(8, 20, 36, 0.72);
    color: #d7ecff;
  }

  .sa-actions {
    position: absolute;
    top: 12px;
    right: 12px;
    display: flex;
    align-items: center;
    gap: 8px;
  }

  .sa-icon-btn {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    width: 26px;
    height: 26px;
    padding: 0;
    border-radius: 9999px;
    border: 0;
    background: rgba(255, 255, 255, 0.86);
    color: #0b3f61;
    cursor: pointer;
    transition: background-color 0.2s ease, transform 0.2s ease;
  }

  .sa-icon-btn:hover {
    background: #fff;
    transform: translateY(-1px);
  }

  html.dark .sa-icon-btn {
    background: rgba(8, 20, 36, 0.72);
    color: #d7ecff;
  }

  /* 数据行：阅读 / 评论 / 点赞，三枚线性图标统一 14px、同线宽、同色 */
  .sa-metrics {
    display: flex;
    align-items: center;
    gap: 12px;
    margin-top: 2px;
    font-size: 11px;
    line-height: 15px;
    color: var(--sa-muted);
    min-width: 0;
    overflow: hidden;
  }

  .sa-metric {
    display: inline-flex;
    align-items: center;
    gap: 3px;
    white-space: nowrap;
  }

  .sa-metric svg {
    flex: 0 0 auto;
    color: var(--sa-muted);
  }

  .sa-metric b {
    font-weight: 600;
    color: var(--sa-ink-2);
  }

  .sa-metric em {
    font-style: normal;
  }

  /* 标签行：分类 chip + 标签 chip */
  .sa-chips {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: 6px;
    margin-top: 2px;
    min-width: 0;
  }

  .sa-chips .sa-chip {
    display: inline-flex;
    align-items: center;
    height: 20px;
    padding: 0 8px;
    border-radius: 7px;
    border: 1px solid rgba(56, 89, 124, 0.12);
    background: rgba(255, 255, 255, 0.55);
    font-size: 11px;
    font-weight: 500;
    line-height: 1;
    color: var(--sa-ink-2);
    white-space: nowrap;
    max-width: 160px;
    overflow: hidden;
    text-overflow: ellipsis;
  }

  .sa-chips .sa-chip--sort {
    color: oklch(0.5 0.134 242.749);
    background: rgba(14, 165, 233, 0.1);
    border-color: rgba(14, 165, 233, 0.22);
  }

  html.dark .sa-chips .sa-chip {
    border-color: rgba(186, 230, 253, 0.14);
    background: rgba(148, 197, 255, 0.1);
  }

  html.dark .sa-chips .sa-chip--sort {
    color: oklch(0.828 0.111 230.318);
    background: rgba(56, 189, 248, 0.14);
    border-color: rgba(56, 189, 248, 0.24);
  }

  /* 底部元信息：日期 / 字数 / 时长 + 阅读全文箭头 */
  .post-stats {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 12px;
    margin-top: 2px;
    padding-top: 0;
    border-top: 0;
    font-family: ui-monospace, "JetBrains Mono", "SFMono-Regular", Menlo, Consolas, monospace;
    font-size: 10.5px;
    line-height: 14px;
    color: var(--sa-muted);
    min-width: 0;
  }

  html.dark .post-stats {
    border-top-color: rgba(186, 230, 253, 0.1);
  }

  .sa-stats-left {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: 8px;
    min-width: 0;
  }

  .stat-item {
    display: inline-flex;
    align-items: center;
    gap: 6px;
    min-width: 0;
  }

  .stat-icon {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    width: 16px;
    height: 16px;
    color: var(--sa-muted);
  }

  .stat-divider {
    opacity: 0.4;
  }

  .stat-text {
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  .sa-readmore {
    display: inline-flex;
    align-items: center;
    gap: 4px;
    flex-shrink: 0;
    font-family: var(--font-sans, system-ui);
    font-size: 12px;
    font-weight: 600;
    line-height: 16px;
    color: oklch(0.5 0.134 242.749);
    white-space: nowrap;
    transition: transform 0.3s;
  }

  html.dark .sa-readmore {
    color: oklch(0.828 0.111 230.318);
  }

  .recent-post-item:hover .sa-readmore {
    transform: translateX(2px);
  }

  .sa-readmore svg {
    transition: transform 0.3s;
  }

  .recent-post-item:hover .sa-readmore svg {
    transform: translate(2px, -2px);
  }

  .error-text {
    font-size: var(--text-lg);
    line-height: var(--leading-lg);
    letter-spacing: 4px;
    color: var(--white);
  }

  .hasVideo {
    padding: 0 20px;
    background: var(--maxMaxWhiteMask);
    border-radius: var(--radius-lg);
  }

  /* ---------- 入场：掀开一次（1.85s，forwards，不重播） ---------- */
  @keyframes saUnfold {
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
    .recent-post-item {
      grid-template-columns: 1fr;
      min-height: 0;
    }

    .recent-post-item-image {
      order: -1;
      aspect-ratio: 16 / 10;
      min-height: 0;
    }

    .recent-post-item-post {
      padding: 24px;
    }

    .post-title {
      font-size: 20px;
      line-height: 1.3;
    }
  }

  /* 不支持容器查询的浏览器：退回视口断点 */
  @media (max-width: 767px) {
    .recent-post-item {
      grid-template-columns: 1fr;
      min-height: 0;
    }

    .recent-post-item-image {
      order: -1;
      aspect-ratio: 16 / 10;
      min-height: 0;
    }

    .recent-post-item-post {
      padding: 24px;
    }

    .post-title {
      font-size: 20px;
      line-height: 1.3;
    }
  }

  /* ---------- 降级 ---------- */
  @media (prefers-reduced-motion: reduce) {
    .recent-post-item,
    .sa-tilt,
    .post-title,
    .sa-readmore,
    .sa-readmore svg,
    .recent-post-item-image :deep(.el-image__inner) {
      transition: none !important;
    }

    .recent-post-item {
      animation: none;
    }

    .recent-post-item:hover {
      translate: none;
    }

    .recent-post-item:hover .recent-post-item-image :deep(.el-image__inner) {
      transform: none;
    }
  }

</style>
