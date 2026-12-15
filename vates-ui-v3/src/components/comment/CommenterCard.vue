<template>
  <teleport to="body">
    <transition name="cc-pop">
      <div v-if="open"
           ref="card"
           class="cc-card"
           :style="positionStyle"
           role="dialog"
           aria-label="评论者卡片"
           @mouseenter="$emit('keep')"
           @mouseleave="$emit('release')"
           @click.stop>
        <!-- 加载骨架 -->
        <div v-if="loading" class="cc-skeleton">
          <div class="cc-sk-avatar"></div>
          <div class="cc-sk-lines">
            <span class="cc-sk-line cc-sk-line-lg"></span>
            <span class="cc-sk-line"></span>
          </div>
        </div>

        <!-- 加载失败 -->
        <div v-else-if="error" class="cc-error">
          <svg viewBox="0 0 24 24" width="20" height="20" aria-hidden="true">
            <circle cx="12" cy="12" r="9" fill="none" stroke="currentColor" stroke-width="1.8"/>
            <path d="M12 7.5v5.2M12 16.2v.3" stroke="currentColor" stroke-width="2"
                  stroke-linecap="round"/>
          </svg>
          <span>{{ error }}</span>
        </div>

        <template v-else-if="card">
          <!-- 头部：头像 + 昵称 + 徽章 -->
          <div class="cc-head">
            <div class="cc-avatar" :class="{ 'cc-avatar-boss': card.isBoss }">
              <img v-if="showAvatar" :src="card.avatar" :srcset="$avatar.srcSet(card.avatar, 48)"
                   alt="" @error="avatarError = true"/>
              <span v-else>{{ initial }}</span>
            </div>
            <div class="cc-head-main">
              <div class="cc-name-row">
                <span class="cc-name">{{ card.nickname }}</span>
                <span v-if="card.isBoss" class="cc-badge cc-badge-boss" title="本站主理人">
                  <svg viewBox="0 0 24 24" width="11" height="11" aria-hidden="true">
                    <path fill="currentColor" d="M5 16 3 5l5.5 5L12 4l3.5 6L21 5l-2 11H5zm0 2h14v2H5z"/>
                  </svg>
                  主理人
                </span>
                <span v-else class="cc-badge" :class="'cc-badge-' + card.role">{{ card.roleLabel }}</span>
              </div>
              <div class="cc-sub-row" v-if="showLevel">
                <span class="cc-level" :class="'cc-level-' + card.levelIndex" :title="'全站评论 ' + card.commentCount + ' 条'">
                  <svg viewBox="0 0 24 24" width="11" height="11" aria-hidden="true">
                    <path fill="currentColor" d="M12 2.6 14.9 9l6.9.6-5.2 4.6 1.5 6.8L12 17.5 5.9 21l1.5-6.8L2.2 9.6 9.1 9z"/>
                  </svg>
                  {{ card.level }}
                </span>
                <span class="cc-count">评论 {{ card.commentCount }}</span>
              </div>
            </div>
          </div>

          <!-- 简介 -->
          <p v-if="card.introduction" class="cc-intro">{{ card.introduction }}</p>

          <!-- 基础信息 -->
          <div class="cc-meta">
            <span v-if="card.location" class="cc-meta-item">
              <svg viewBox="0 0 24 24" width="12" height="12" aria-hidden="true">
                <path fill="currentColor" d="M12 2a7 7 0 0 0-7 7c0 5.1 7 13 7 13s7-7.9 7-13a7 7 0 0 0-7-7zm0 9.6A2.6 2.6 0 1 1 12 6.4a2.6 2.6 0 0 1 0 5.2z"/>
              </svg>
              {{ card.location }}
            </span>
            <span class="cc-meta-item" v-if="card.registerTime">
              <svg viewBox="0 0 24 24" width="12" height="12" aria-hidden="true">
                <path fill="currentColor" d="M12 3a9 9 0 1 0 0 18 9 9 0 0 0 0-18zm.9 4.2v4.5l3.4 2-1 1.6-4.2-2.5V7.2z"/>
              </svg>
              注册于 {{ formatDate(card.registerTime) }}
            </span>
            <span class="cc-meta-item" v-if="card.lastActiveTime">
              <svg viewBox="0 0 24 24" width="12" height="12" aria-hidden="true">
                <path fill="currentColor" d="M3.5 12a8.5 8.5 0 1 1 8.5 8.5H7l-3.5 2 1-4.1A8.4 8.4 0 0 1 3.5 12z"/>
              </svg>
              {{ lastActiveLabel }} {{ formatDate(card.lastActiveTime) }}
            </span>
            <span v-if="browserText" class="cc-meta-item">
              <svg viewBox="0 0 24 24" width="12" height="12" aria-hidden="true">
                <path fill="currentColor" d="M4 5h16a1 1 0 0 1 1 1v9a1 1 0 0 1-1 1h-6v2h3v2H7v-2h3v-2H4a1 1 0 0 1-1-1V6a1 1 0 0 1 1-1zm1 2v7h14V7z"/>
              </svg>
              {{ browserText }}
            </span>
          </div>

          <!-- 最近评论摘要：纯文本渲染，不使用 v-html -->
          <div v-if="card.recentComments && card.recentComments.length" class="cc-section">
            <div class="cc-section-title">
              <svg viewBox="0 0 24 24" width="13" height="13" aria-hidden="true">
                <path fill="currentColor" d="M4 4h16a1 1 0 0 1 1 1v11a1 1 0 0 1-1 1H9l-5 4V5a1 1 0 0 1 1-1z"/>
              </svg>
              最近评论
            </div>
            <ul class="cc-comments">
              <li v-for="(item, index) in card.recentComments" :key="index">{{ item }}</li>
            </ul>
          </div>

          <!-- 个人网站：在线状态 + RSS 最近文章 + 一键访问 -->
          <div class="cc-section cc-site">
            <div class="cc-section-title">
              <svg viewBox="0 0 24 24" width="13" height="13" aria-hidden="true">
                <path fill="none" stroke="currentColor" stroke-width="1.8"
                      d="M12 3a9 9 0 1 0 0 18 9 9 0 0 0 0-18zm0 0c2.5 2.4 4 5.6 4 9s-1.5 6.6-4 9m0-18c-2.5 2.4-4 5.6-4 9s1.5 6.6 4 9M3.5 9h17M3.5 15h17"/>
              </svg>
              个人网站
            </div>

            <template v-if="card.website">
              <div class="cc-site-status">
                <span class="cc-dot" :class="'cc-dot-' + onlineState"></span>
                <a class="cc-site-domain" :href="card.website" target="_blank" rel="noopener noreferrer">
                  {{ card.websiteDomain || card.website }}
                </a>
                <span class="cc-site-text" :class="'cc-site-text-' + onlineState">{{ onlineText }}</span>
              </div>

              <ul v-if="card.latestArticles && card.latestArticles.length" class="cc-articles">
                <li v-for="(article, index) in card.latestArticles" :key="index">
                  <a :href="article.link" target="_blank" rel="noopener noreferrer" :title="article.title">
                    <span class="cc-article-title">{{ article.title }}</span>
                    <span class="cc-article-date">{{ formatDate(article.publishedAt) }}</span>
                  </a>
                </li>
              </ul>
              <div v-else class="cc-articles-empty">暂未获取到网站文章</div>

              <a class="cc-visit" :href="card.website" target="_blank" rel="noopener noreferrer">
                访问主页
                <svg viewBox="0 0 24 24" width="12" height="12" aria-hidden="true">
                  <path fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"
                        stroke-linejoin="round" d="M14 4h6v6M20 4 10 14M10 5H5v14h14v-5"/>
                </svg>
              </a>
            </template>
            <div v-else class="cc-nosite">
              <svg viewBox="0 0 24 24" width="14" height="14" aria-hidden="true">
                <path fill="none" stroke="currentColor" stroke-width="1.8"
                      d="M12 3a9 9 0 1 0 0 18 9 9 0 0 0 0-18zM4 4l16 16"/>
              </svg>
              这位朋友还没有填写个人网站
            </div>
          </div>
        </template>
      </div>
    </transition>
  </teleport>
</template>

<script>
  // 前端内存缓存：同一 userId 5 分钟内不重复请求，hover 不再打接口
  const CACHE_TTL = 5 * 60 * 1000
  const cache = new Map()

  export default {
    name: "CommenterCard",
    props: {
      open: {
        type: Boolean,
        default: false
      },
      userId: {
        type: Number,
        default: 0
      },
      // 游客留言 id：userId=0 时按 commentId 取游客卡片（有邮箱聚合，无邮箱回落单条）
      commentId: {
        type: Number,
        default: 0
      },
      // 头像元素：用于相对定位与翻转避让
      anchorEl: {
        type: Object,
        default: null
      }
    },
    emits: ["close", "keep", "release"],
    data() {
      return {
        card: null,
        loading: false,
        error: "",
        avatarError: false,
        positionStyle: {},
        requestToken: 0
      }
    },
    computed: {
      showAvatar() {
        return !this.avatarError && this.card && this.card.avatar
      },
      initial() {
        const name = this.card && this.card.nickname ? this.card.nickname.trim() : ""
        return name ? name.charAt(0).toUpperCase() : "?"
      },
      onlineState() {
        if (!this.card || this.card.websiteOnline === true) {
          return "online"
        }
        return this.card.websiteOnline === false ? "offline" : "unknown"
      },
      onlineText() {
        if (this.onlineState === "online") {
          return "在线"
        }
        return this.onlineState === "offline" ? "离线" : "状态未知"
      },
      showLevel() {
        return !!(this.card && this.card.level && this.card.aggregated !== false)
      },
      lastActiveLabel() {
        return this.card && this.card.guest && this.card.aggregated === false ? "留言于" : "最近活跃"
      },
      browserText() {
        if (!this.card) {
          return ""
        }
        return [this.card.browser, this.card.os].filter(item => !this.$common.isEmpty(item)).join(" · ")
      }
    },
    watch: {
      open(value) {
        if (value) {
          this.load()
          this.$nextTick(() => {
            this.reposition()
            this.bindGlobal()
          })
        } else {
          this.unbindGlobal()
        }
      },
      userId() {
        if (this.open) {
          this.load()
          this.$nextTick(this.reposition)
        }
      },
      commentId() {
        if (this.open) {
          this.load()
          this.$nextTick(this.reposition)
        }
      }
    },
    mounted() {
      if (this.open) {
        this.load()
        this.$nextTick(() => {
          this.reposition()
          this.bindGlobal()
        })
      }
    },
    beforeUnmount() {
      this.unbindGlobal()
    },
    methods: {
      load() {
        const userId = Number(this.userId) || 0
        const commentId = Number(this.commentId) || 0
        const isGuest = userId <= 0
        if (isGuest && commentId <= 0) {
          return
        }
        const cacheKey = isGuest ? "c:" + commentId : "u:" + userId
        this.avatarError = false
        const cached = cache.get(cacheKey)
        if (cached && Date.now() - cached.at < CACHE_TTL) {
          this.card = cached.data
          this.error = ""
          this.loading = false
          this.$nextTick(this.reposition)
          return
        }
        const token = ++this.requestToken
        this.loading = true
        this.error = ""
        this.card = null
        const url = isGuest ? "/comment/card/guest" : "/comment/card"
        const params = isGuest ? {commentId} : {userId}
        this.$http.get(this.$constant.baseURL + url, params)
          .then((res) => {
            if (token !== this.requestToken) {
              return
            }
            if (!this.$common.isEmpty(res.data)) {
              cache.set(cacheKey, {data: res.data, at: Date.now()})
              this.card = res.data
            } else {
              this.error = "暂无卡片信息"
            }
          })
          .catch((err) => {
            if (token === this.requestToken) {
              this.error = err && err.message ? err.message : "加载失败"
            }
          })
          .finally(() => {
            if (token === this.requestToken) {
              this.loading = false
              this.$nextTick(this.reposition)
            }
          })
      },
      // 固定定位 + 上下左右翻转避让：上方空间不足时翻到下方，左右夹取在视口内
      reposition() {
        const el = this.$refs.card
        if (!el) {
          return
        }
        if (window.innerWidth <= 640) {
          this.positionStyle = {
            left: "12px",
            right: "12px",
            bottom: "12px",
            top: "auto",
            width: "auto"
          }
          return
        }
        const anchor = this.anchorEl
        if (!anchor || !anchor.getBoundingClientRect) {
          this.positionStyle = {}
          return
        }
        const rect = anchor.getBoundingClientRect()
        if (rect.width === 0 && rect.height === 0) {
          this.$emit("close")
          return
        }
        const width = el.offsetWidth || 336
        const height = el.offsetHeight || 360
        const gap = 12
        const viewportW = window.innerWidth
        const viewportH = window.innerHeight
        const spaceAbove = rect.top
        const spaceBelow = viewportH - rect.bottom
        const placeAbove = spaceAbove >= height + gap || spaceAbove >= spaceBelow
        let top = placeAbove ? rect.top - height - gap : rect.bottom + gap
        top = Math.max(8, Math.min(top, viewportH - height - 8))
        let left = rect.left + rect.width / 2 - width / 2
        left = Math.max(8, Math.min(left, viewportW - width - 8))
        this.positionStyle = {
          top: top + "px",
          left: left + "px",
          width: width + "px"
        }
      },
      onScroll() {
        if (!this.anchorEl || !document.body.contains(this.anchorEl)) {
          this.$emit("close")
          return
        }
        this.reposition()
      },
      onResize() {
        this.reposition()
      },
      onDocumentClick(event) {
        const el = this.$refs.card
        if (!el) {
          return
        }
        const target = event.target
        if (el.contains(target)) {
          return
        }
        if (this.anchorEl && this.anchorEl.contains(target)) {
          return
        }
        this.$emit("close")
      },
      onKeydown(event) {
        if (event.key === "Escape") {
          this.$emit("close")
        }
      },
      bindGlobal() {
        this.unbindGlobal()
        window.addEventListener("scroll", this.onScroll, true)
        window.addEventListener("resize", this.onResize)
        document.addEventListener("click", this.onDocumentClick, true)
        document.addEventListener("keydown", this.onKeydown)
      },
      unbindGlobal() {
        window.removeEventListener("scroll", this.onScroll, true)
        window.removeEventListener("resize", this.onResize)
        document.removeEventListener("click", this.onDocumentClick, true)
        document.removeEventListener("keydown", this.onKeydown)
      },
      formatDate(value) {
        if (this.$common.isEmpty(value)) {
          return "—"
        }
        return String(value).slice(0, 10)
      }
    }
  }
</script>

<style scoped>
  .cc-card {
    position: fixed;
    z-index: 3000;
    box-sizing: border-box;
    width: 336px;
    max-height: min(72vh, 520px);
    overflow-y: auto;
    padding: 16px;
    border: 1px solid var(--cardBorder);
    border-radius: var(--radius-lg);
    background: var(--cardBg);
    color: var(--fontColor);
    box-shadow: 0 18px 48px rgba(15, 23, 42, 0.18), 0 2px 8px rgba(15, 23, 42, 0.08);
    backdrop-filter: blur(10px);
    -webkit-backdrop-filter: blur(10px);
    scrollbar-width: thin;
  }

  html.dark .cc-card {
    background: var(--cardBg);
    border-color: rgba(255, 255, 255, 0.12);
    box-shadow: 0 18px 48px rgba(0, 0, 0, 0.55), 0 2px 8px rgba(0, 0, 0, 0.35);
  }

  /* 进出场动画：淡入 + 轻微上浮缩放 */
  .cc-pop-enter-active,
  .cc-pop-leave-active {
    transition: opacity 0.18s ease, transform 0.18s ease;
  }

  .cc-pop-enter-from,
  .cc-pop-leave-to {
    opacity: 0;
    transform: translateY(6px) scale(0.97);
  }

  .cc-head {
    display: flex;
    align-items: center;
    gap: 12px;
  }

  .cc-avatar {
    flex: none;
    width: 48px;
    height: 48px;
    border-radius: 50%;
    overflow: hidden;
    background: linear-gradient(135deg, #34d399, #0ea5e9);
    color: #fff;
    font-size: 20px;
    font-weight: 600;
    line-height: 48px;
    text-align: center;
    user-select: none;
  }

  .cc-avatar-boss {
    box-shadow: 0 0 0 2px rgba(230, 0, 18, 0.35);
  }

  .cc-avatar img {
    display: block;
    width: 100%;
    height: 100%;
    object-fit: cover;
  }

  .cc-head-main {
    min-width: 0;
    flex: 1;
  }

  .cc-name-row {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: 6px;
  }

  .cc-name {
    max-width: 100%;
    overflow: hidden;
    font-size: var(--text-md);
    font-weight: 700;
    line-height: 22px;
    white-space: nowrap;
    text-overflow: ellipsis;
    color: var(--fontColor);
  }

  .cc-badge {
    display: inline-flex;
    align-items: center;
    gap: 2px;
    padding: 0 7px;
    border-radius: var(--radius-pill);
    border: 1px solid transparent;
    font-size: 11px;
    line-height: 18px;
    font-weight: 600;
    white-space: nowrap;
    user-select: none;
  }

  .cc-badge svg {
    flex: none;
  }

  .cc-badge-boss {
    border-color: rgba(230, 0, 18, 0.5);
    background: rgba(230, 0, 18, 0.12);
    color: rgb(230, 0, 18);
  }

  .cc-badge-admin {
    border-color: rgba(232, 173, 37, 0.5);
    background: rgba(232, 173, 37, 0.14);
    color: rgb(150, 112, 20);
  }

  .cc-badge-author {
    border-color: rgba(23, 139, 192, 0.5);
    background: rgba(23, 139, 192, 0.12);
    color: rgb(23, 139, 192);
  }

  .cc-badge-ai {
    border-color: #c3b9ff;
    background: #e5e2ff;
    color: #5c49c7;
  }

  .cc-badge-member {
    border-color: rgba(90, 106, 122, 0.42);
    background: rgba(90, 106, 122, 0.12);
    color: rgb(54, 72, 88);
  }

  .cc-badge-guest {
    border-color: rgba(120, 130, 140, 0.38);
    background: rgba(120, 130, 140, 0.1);
    color: var(--maxGreyFont);
  }

  html.dark .cc-badge-boss {
    border-color: rgba(255, 120, 130, 0.5);
    background: rgba(255, 120, 130, 0.16);
    color: rgb(255, 120, 130);
  }

  html.dark .cc-badge-admin {
    border-color: rgba(232, 173, 37, 0.5);
    background: rgba(232, 173, 37, 0.16);
    color: rgb(240, 210, 140);
  }

  html.dark .cc-badge-author {
    border-color: rgba(99, 179, 255, 0.5);
    background: rgba(99, 179, 255, 0.14);
    color: rgb(147, 205, 255);
  }

  html.dark .cc-badge-ai {
    border-color: #6e5fd0;
    background: #2b2456;
    color: #cfc7ff;
  }

  html.dark .cc-badge-member {
    border-color: rgba(170, 178, 186, 0.46);
    background: rgba(170, 178, 186, 0.14);
    color: rgb(230, 232, 234);
  }

  .cc-sub-row {
    display: flex;
    align-items: center;
    gap: 8px;
    margin-top: 5px;
  }

  .cc-level {
    display: inline-flex;
    align-items: center;
    gap: 3px;
    padding: 0 7px;
    border-radius: var(--radius-pill);
    font-size: 11px;
    line-height: 18px;
    font-weight: 600;
    color: #b45309;
    background: linear-gradient(120deg, rgba(251, 191, 36, 0.22), rgba(249, 115, 22, 0.16));
    border: 1px solid rgba(245, 158, 11, 0.4);
    user-select: none;
  }

  .cc-level svg {
    flex: none;
    color: #f59e0b;
  }

  html.dark .cc-level {
    color: #fcd34d;
    border-color: rgba(245, 158, 11, 0.4);
    background: linear-gradient(120deg, rgba(251, 191, 36, 0.16), rgba(249, 115, 22, 0.12));
  }

  .cc-count {
    font-size: var(--text-xs);
    color: var(--maxGreyFont);
    white-space: nowrap;
  }

  .cc-intro {
    margin: 12px 0 0;
    padding: 8px 10px;
    border-radius: var(--radius-sm);
    background: rgba(15, 159, 145, 0.07);
    color: var(--maxGreyFont);
    font-size: var(--text-xs);
    line-height: 1.6;
    word-break: break-word;
  }

  html.dark .cc-intro {
    background: rgba(127, 227, 216, 0.08);
  }

  .cc-meta {
    display: flex;
    flex-wrap: wrap;
    gap: 6px 12px;
    margin-top: 10px;
    font-size: var(--text-xs);
    line-height: 18px;
    color: var(--maxGreyFont);
  }

  .cc-meta-item {
    display: inline-flex;
    align-items: center;
    gap: 4px;
    white-space: nowrap;
  }

  .cc-meta-item svg {
    flex: none;
    opacity: 0.8;
  }

  .cc-section {
    margin-top: 12px;
    padding-top: 10px;
    border-top: 1px dashed var(--cardBorder);
  }

  .cc-section-title {
    display: flex;
    align-items: center;
    gap: 5px;
    margin-bottom: 7px;
    font-size: var(--text-xs);
    font-weight: 700;
    letter-spacing: 0.4px;
    color: var(--fontColor);
    opacity: 0.85;
  }

  .cc-section-title svg {
    flex: none;
    color: var(--textBlue);
  }

  .cc-comments {
    margin: 0;
    padding: 0;
    list-style: none;
    display: flex;
    flex-direction: column;
    gap: 5px;
  }

  .cc-comments li {
    position: relative;
    padding: 5px 8px 5px 18px;
    border-radius: var(--radius-sm);
    background: rgba(120, 120, 120, 0.07);
    color: var(--maxGreyFont);
    font-size: var(--text-xs);
    line-height: 1.5;
    word-break: break-all;
    display: -webkit-box;
    -webkit-box-orient: vertical;
    -webkit-line-clamp: 2;
    overflow: hidden;
  }

  .cc-comments li::before {
    content: "“";
    position: absolute;
    left: 6px;
    top: 1px;
    font-size: 15px;
    color: var(--textBlue);
    opacity: 0.7;
  }

  html.dark .cc-comments li {
    background: rgba(255, 255, 255, 0.05);
  }

  .cc-site-status {
    display: flex;
    align-items: center;
    gap: 7px;
    min-width: 0;
  }

  .cc-dot {
    flex: none;
    width: 8px;
    height: 8px;
    border-radius: 50%;
    background: #9ca3af;
  }

  .cc-dot-online {
    background: #22c55e;
    box-shadow: 0 0 0 3px rgba(34, 197, 94, 0.18);
    animation: cc-dot-pulse 2s ease-in-out infinite;
  }

  @keyframes cc-dot-pulse {
    0%, 100% {
      box-shadow: 0 0 0 3px rgba(34, 197, 94, 0.18);
    }
    50% {
      box-shadow: 0 0 0 5px rgba(34, 197, 94, 0.08);
    }
  }

  .cc-site-domain {
    min-width: 0;
    overflow: hidden;
    color: var(--textBlue);
    font-size: var(--text-sm);
    font-weight: 600;
    text-decoration: none;
    white-space: nowrap;
    text-overflow: ellipsis;
  }

  .cc-site-domain:hover {
    text-decoration: underline;
  }

  .cc-site-text {
    flex: none;
    font-size: 11px;
    color: var(--maxGreyFont);
  }

  .cc-site-text-online {
    color: #16a34a;
  }

  .cc-articles {
    margin: 8px 0 0;
    padding: 0;
    list-style: none;
    display: flex;
    flex-direction: column;
    gap: 4px;
  }

  .cc-articles a {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 8px;
    padding: 4px 7px;
    border-radius: var(--radius-sm);
    color: var(--fontColor);
    font-size: var(--text-xs);
    line-height: 18px;
    text-decoration: none;
    transition: background 0.18s ease;
  }

  .cc-articles a:hover {
    background: rgba(15, 159, 145, 0.08);
  }

  html.dark .cc-articles a:hover {
    background: rgba(127, 227, 216, 0.08);
  }

  .cc-article-title {
    min-width: 0;
    overflow: hidden;
    white-space: nowrap;
    text-overflow: ellipsis;
  }

  .cc-article-date {
    flex: none;
    color: var(--maxGreyFont);
    font-size: 11px;
    font-variant-numeric: tabular-nums;
  }

  .cc-articles-empty {
    margin-top: 7px;
    padding: 4px 7px;
    color: var(--maxGreyFont);
    font-size: var(--text-xs);
  }

  .cc-visit {
    display: inline-flex;
    align-items: center;
    gap: 5px;
    margin-top: 9px;
    padding: 5px 12px;
    border: 1px dashed rgba(15, 159, 145, 0.5);
    border-radius: var(--radius-pill);
    color: var(--textBlue);
    font-size: var(--text-xs);
    font-weight: 600;
    text-decoration: none;
    transition: background 0.18s ease, border-color 0.18s ease;
  }

  .cc-visit:hover {
    background: rgba(15, 159, 145, 0.09);
    border-color: var(--textBlue);
  }

  .cc-nosite {
    display: flex;
    align-items: center;
    gap: 6px;
    padding: 8px 10px;
    border-radius: var(--radius-sm);
    background: rgba(120, 120, 120, 0.07);
    color: var(--maxGreyFont);
    font-size: var(--text-xs);
    line-height: 18px;
  }

  html.dark .cc-nosite {
    background: rgba(255, 255, 255, 0.05);
  }

  .cc-skeleton {
    display: flex;
    align-items: center;
    gap: 12px;
  }

  .cc-sk-avatar {
    flex: none;
    width: 48px;
    height: 48px;
    border-radius: 50%;
    background: rgba(120, 120, 120, 0.16);
    animation: cc-sk 1.2s ease-in-out infinite;
  }

  .cc-sk-lines {
    flex: 1;
    display: flex;
    flex-direction: column;
    gap: 8px;
  }

  .cc-sk-line {
    display: block;
    height: 10px;
    border-radius: 5px;
    background: rgba(120, 120, 120, 0.16);
    animation: cc-sk 1.2s ease-in-out infinite;
  }

  .cc-sk-line-lg {
    width: 60%;
  }

  @keyframes cc-sk {
    0%, 100% {
      opacity: 0.55;
    }
    50% {
      opacity: 1;
    }
  }

  .cc-error {
    display: flex;
    align-items: center;
    gap: 8px;
    padding: 6px 2px;
    color: var(--maxGreyFont);
    font-size: var(--text-sm);
  }

  @media (max-width: 640px) {
    .cc-card {
      max-height: 70vh;
      padding: 14px;
      border-radius: var(--radius-lg);
      box-shadow: 0 -10px 40px rgba(15, 23, 42, 0.28);
    }

    html.dark .cc-card {
      box-shadow: 0 -10px 40px rgba(0, 0, 0, 0.6);
    }
  }

  @media (prefers-reduced-motion: reduce) {
    .cc-pop-enter-active,
    .cc-pop-leave-active {
      transition: none;
    }

    .cc-dot-online {
      animation: none;
    }
  }
</style>
