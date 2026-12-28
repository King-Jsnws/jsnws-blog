<template>
  <button type="button"
          class="bgm-top"
          :class="{ 'is-visible': visible }"
          aria-label="返回页面顶部"
          title="返回顶部"
          @click="scrollToTop">
    <svg class="bgm-top__ring" viewBox="0 0 44 44" aria-hidden="true">
      <defs>
        <linearGradient id="bgmTopRing" x1="0%" y1="0%" x2="100%" y2="100%">
          <stop offset="0%" stop-color="#38bdf8"></stop>
          <stop offset="55%" stop-color="#22d3ee"></stop>
          <stop offset="100%" stop-color="#818cf8"></stop>
        </linearGradient>
      </defs>
      <circle cx="22" cy="22" r="18" fill="none"
              stroke="rgba(125, 211, 252, 0.25)" stroke-width="2.5"></circle>
      <circle cx="22" cy="22" r="18" fill="none"
              stroke="url(#bgmTopRing)" stroke-width="2.5" stroke-linecap="round"
              :stroke-dasharray="circumference"
              :stroke-dashoffset="dashOffset"></circle>
    </svg>
    <svg class="bgm-top__arrow"
         xmlns="http://www.w3.org/2000/svg" width="16" height="16" viewBox="0 0 24 24"
         fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"
         stroke-linejoin="round" aria-hidden="true">
      <path d="m5 12 7-7 7 7"></path>
      <path d="M12 19V5"></path>
    </svg>
  </button>
</template>

<script>
  // 外圈 r=18 的周长，与参考站 DOM 的 dasharray 一致
  const CIRCUMFERENCE = 2 * Math.PI * 18

  export default {
    name: 'BackToTop',

    data() {
      return {
        visible: false,
        progress: 0,
        circumference: CIRCUMFERENCE
      }
    },

    computed: {
      dashOffset() {
        return this.circumference * (1 - this.progress)
      }
    },

    mounted() {
      this.raf = null
      this.onScroll = () => this.scheduleUpdate()
      window.addEventListener('scroll', this.onScroll, { passive: true })
      window.addEventListener('resize', this.onScroll, { passive: true })
      this.scheduleUpdate()
    },

    beforeUnmount() {
      window.removeEventListener('scroll', this.onScroll)
      window.removeEventListener('resize', this.onScroll)
      if (this.raf) {
        cancelAnimationFrame(this.raf)
        this.raf = null
      }
    },

    watch: {
      // 路由切换后页面回顶，滚动事件不一定触发，补一次同步
      '$route.path'() {
        this.$nextTick(() => this.scheduleUpdate())
      }
    },

    methods: {
      scheduleUpdate() {
        if (this.raf) {
          return
        }
        this.raf = requestAnimationFrame(() => {
          this.raf = null
          this.update()
        })
      },

      update() {
        const doc = document.documentElement
        const scrollTop = window.scrollY || doc.scrollTop || document.body.scrollTop || 0
        // 每次滚动 / resize / 路由切换都重新取可滚动距离
        const max = Math.max(1, (doc.scrollHeight || 0) - window.innerHeight)
        this.progress = Math.min(1, Math.max(0, scrollTop / max))
        // 默认滚过一屏多一点出现；页面可滚动距离不足一屏时按 60% 折算，保证按钮能出现
        const threshold = Math.min(window.innerHeight + 30, max * 0.6)
        // 滚到底（距底 ≤2px）始终显示
        this.visible = scrollTop > threshold || max - scrollTop <= 2
      },

      scrollToTop() {
        const reduce = window.matchMedia && window.matchMedia('(prefers-reduced-motion: reduce)').matches
        window.scrollTo({ top: 0, behavior: reduce ? 'auto' : 'smooth' })
      }
    }
  }
</script>

<style scoped>
  .bgm-top {
    position: fixed;
    right: 24px;
    /* 桌面：胶囊（高 54）+ 12px，落在悬浮播放器上方 */
    bottom: 152px;
    /* 低于播放器层级：展开面板时被面板盖住，不会浮在面板上 */
    z-index: 39;
    display: flex;
    align-items: center;
    justify-content: center;
    width: 44px;
    height: 44px;
    padding: 0;
    border: 1px solid rgba(255, 255, 255, .7);
    border-radius: 9999px;
    background: rgba(255, 255, 255, .86);
    -webkit-backdrop-filter: blur(12px) saturate(150%);
    backdrop-filter: blur(12px) saturate(150%);
    box-shadow: 0 12px 28px -14px rgba(15, 23, 42, .22), inset 0 1px 0 rgba(255, 255, 255, .94);
    color: #0284c7;
    cursor: pointer;
    opacity: 0;
    transform: translateY(16px) scale(.75);
    pointer-events: none;
    transition: opacity .3s, transform .3s cubic-bezier(.22, 1, .36, 1), border-color .3s;
  }

  /* 窄屏：播放器贴在底部 12px、胶囊高 50 → 74px 正好在它上方 */
  @media (max-width: 639px) {
    .bgm-top {
      right: 12px;
      bottom: 74px;
    }
  }

  @media (min-width: 1024px) {
    .bgm-top {
      bottom: 142px;
    }
  }

  .bgm-top.is-visible {
    opacity: 1;
    transform: translateY(0) scale(1);
    pointer-events: auto;
  }

  .bgm-top:hover {
    transform: scale(1.1);
    border-color: rgba(56, 189, 248, .75);
  }

  .bgm-top__ring {
    position: absolute;
    inset: 0;
    width: 100%;
    height: 100%;
    transform: rotate(-90deg);
    pointer-events: none;
  }

  .bgm-top__ring circle:last-child {
    transition: stroke-dashoffset .15s linear;
  }

  .bgm-top__arrow {
    position: relative;
    width: 16px;
    height: 16px;
    transition: transform .3s;
  }

  .bgm-top:hover .bgm-top__arrow {
    transform: translateY(-2px);
  }

  :global(html.dark .bgm-top) {
    border-color: rgba(147, 215, 255, .2);
    background: rgba(10, 22, 46, .84);
    color: #67e8f9;
    box-shadow: 0 12px 28px -14px rgba(2, 8, 23, .7), inset 0 1px 0 rgba(186, 230, 253, .25);
  }

  @media (prefers-reduced-motion: reduce) {
    .bgm-top,
    .bgm-top__arrow,
    .bgm-top__ring circle:last-child {
      transition: none;
    }
  }
</style>

<style>
  /* 非 scoped：/music 窄屏隐藏悬浮播放器后，返回顶部自己留在右下（不压传输条） */
  @media (max-width: 720px) {
    body.music-page-active .bgm-top {
      right: 12px;
      bottom: 76px;
    }
  }
</style>
