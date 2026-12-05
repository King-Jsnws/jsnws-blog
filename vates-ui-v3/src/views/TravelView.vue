<template>
  <div class="gallery-page">
    <!-- 仅相册索引展示：标题、引文与分类筛选；详情页不保留 -->
    <header class="gallery-hero my-animation-slide-bottom" v-if="!activeAlbum">
      <div class="gallery-hero-heading">
        <span class="gallery-hero-icon" aria-hidden="true">
          <svg viewBox="0 0 24 24" fill="none">
            <circle cx="8.4" cy="8" r="1.7" fill="currentColor"/>
            <path d="M3.2 18.6l5.6-6.5 3.7 4.3 2.7-3 4.6 5.2z" fill="currentColor"/>
          </svg>
        </span>
        <h1 class="gallery-hero-title ui-page-title">相册</h1>
      </div>
      <p class="gallery-quote ui-page-subtitle">“ 快门落下的那一瞬，时间才第一次有了形状。”</p>
    </header>

    <!-- 相册索引 -->
    <div class="gallery-body" v-if="!activeAlbum">
      <main class="gallery-card my-animation-slide-bottom">
        <p class="gallery-state" v-if="loading">相册加载中…</p>
        <p class="gallery-state" v-else-if="error">{{ error }}</p>
        <p class="gallery-state" v-else-if="albums.length === 0">还没有相册。</p>

        <!-- 相册索引：每个分类一张扇形堆叠卡 -->
        <ul class="album-grid" v-else>
          <li class="album-item" v-for="album in albums" :key="'album-' + album.classify">
            <button type="button" class="album-card" @click="openAlbum(album)">
              <div class="album-stack">
                <img v-for="(cover, coverIndex) in album.covers"
                     :key="'cover-' + coverIndex"
                     :class="'stack-' + (coverIndex + 1)"
                     :src="cover"
                     alt=""
                     loading="lazy"
                     decoding="async"/>
              </div>
              <div class="album-caption">
                <div class="album-title">{{ albumName(album) }}</div>
                <div class="album-desc" v-if="album.introduction">{{ album.introduction }}</div>
              </div>
            </button>
          </li>
        </ul>
      </main>
    </div>

    <!-- 相册详情：固定背景、标题区与照片墙 -->
    <article class="gallery-detail" :class="{ 'is-private': activeAlbum.isPrivate }" data-gallery-detail data-gallery-page v-else>
      <div class="gallery-detail__backdrop" aria-hidden="true">
        <img v-if="albumBackdrop" :src="albumBackdrop" alt=""/>
      </div>

      <div class="gallery-detail__content">
      <header class="post-hero gallery-detail__hero">
        <div class="post-hero__content">
          <nav class="post-nav gallery-detail__breadcrumb" aria-label="面包屑">
            <a href="/travel" class="post-nav__back" @click.prevent="closeAlbum">
              <svg width="1em" height="1em" viewBox="0 0 24 24" class="post-nav__icon" aria-hidden="true">
                <path fill="currentColor" d="m7.825 13l5.6 5.6L12 20l-8-8l8-8l1.425 1.4l-5.6 5.6H20v2z"/>
              </svg>
              <span>返回相册列表</span>
            </a>
            <span class="gallery-detail__breadcrumb-separator" v-if="!albumLocked" aria-hidden="true">/</span>
            <span class="gallery-detail__breadcrumb-current" v-if="!albumLocked" aria-current="page">{{ albumTitle }}</span>
          </nav>
          <h1 class="post-hero__title" v-if="!albumLocked">{{ albumTitle }}</h1>
        </div>

        <div class="post-accordion gallery-detail__info" v-if="!albumLocked">
          <div class="gallery-detail__info-content">
            <div class="post-accordion__stats">
              <span class="post-accordion__stat" v-if="albumDate">
                <svg width="1em" height="1em" viewBox="0 0 24 24" aria-hidden="true">
                  <path fill="currentColor" d="M5 22q-.825 0-1.412-.587T3 20V6q0-.825.588-1.412T5 4h1V2h2v2h8V2h2v2h1q.825 0 1.413.588T21 6v14q0 .825-.587 1.413T19 22zm0-2h14V10H5z"/>
                </svg>
                <time :datetime="albumDate">{{ albumDate }}</time>
              </span>
              <span class="post-accordion__stat" v-if="albumLocation">
                <svg width="1em" height="1em" viewBox="0 0 24 24" aria-hidden="true">
                  <path fill="currentColor" d="M13.413 11.413Q14 10.825 14 10t-.587-1.412T12 8t-1.412.588T10 10t.588 1.413T12 12t1.413-.587M12 22q-4.025-3.425-6.012-6.362T4 10.2q0-3.75 2.413-5.975T12 2t5.588 2.225T20 10.2q0 2.5-1.987 5.438T12 22"/>
                </svg>
                <span>{{ albumLocation }}</span>
              </span>
              <span class="post-accordion__stat">
                <svg width="1em" height="1em" viewBox="0 0 24 24" aria-hidden="true">
                  <path fill="currentColor" d="M9 14h10l-3.45-4.5l-2.3 3l-1.55-2zm-1 4q-.825 0-1.412-.587T6 16V4q0-.825.588-1.412T8 2h12q.825 0 1.413.588T22 4v12q0 .825-.587 1.413T20 18zm-4 4q-.825 0-1.412-.587T2 20V6h2v14h14v2z"/>
                </svg>
                <span>{{ photoCount }} 张照片</span>
              </span>
            </div>
            <div class="post-accordion__terms" v-if="albumTags.length">
              <span class="post-accordion__term-link" v-for="tag in albumTags" :key="'tag-' + tag">{{ tag }}</span>
            </div>
            <p class="post-accordion__desc" v-if="activeAlbum.introduction">{{ activeAlbum.introduction }}</p>
          </div>
        </div>
      </header>

      <div class="gallery-detail__stage">
        <!-- 私密相册：只保留密码输入与验证按钮，验证通过后才加载照片 -->
        <div class="album-locked" v-if="albumLocked">
          <div class="album-locked-form">
            <!-- 直接复用登录框那套 FloatInput + el-input 浮动标签 -->
            <FloatInput class="album-password-field"
                        v-model="passwordInput"
                        label="密码"
                        input-id="album-password-input"
                        placeholder="请输入密码"
                        type="password"
                        maxlength="50"
                        fill
                        @keyup.enter="unlockAlbum"/>
            <button type="button" :disabled="unlocking" @click="unlockAlbum">
              {{ unlocking ? '验证中…' : '进入相册' }}
            </button>
          </div>
        </div>

        <template v-else>
          <p class="gallery-state" v-if="detailLoading">照片加载中…</p>

          <div class="gallery-detail__photos" ref="photosGrid" v-else-if="albumPhotos.length">
            <div class="gallery-photo"
                 v-for="(photo, index) in albumPhotos"
                 :key="'photo-' + photo.id"
                 data-gallery-photo
                 :class="{ 'has-ratio': photo.width && photo.height }"
                 :style="photo.width && photo.height ? { aspectRatio: photo.width + ' / ' + photo.height } : null">
              <a class="gallery-photo__link"
                 :href="photo.cover"
                 :data-fancybox="'gallery-' + albumTitle"
                 :data-src="photo.cover"
                 data-type="image"
                 :aria-label="photoLabel(photo, index)"
                 :data-gallery-image-state="photo.imageState || 'loading'"
                 @click.prevent="openLightbox(photo)">
                <span class="gallery-photo__placeholder" aria-hidden="true">
                  <svg width="1em" height="1em" viewBox="0 0 24 24">
                    <path fill="currentColor" d="M9 14h10l-3.45-4.5l-2.3 3l-1.55-2zm-1 4q-.825 0-1.412-.587T6 16V4q0-.825.588-1.412T8 2h12q.825 0 1.413.588T22 4v12q0 .825-.587 1.413T20 18zm-4 4q-.825 0-1.412-.587T2 20V6h2v14h14v2z"/>
                  </svg>
                </span>
                <img class="gallery-photo__image"
                     :src="photo.cover"
                     :alt="photoLabel(photo, index)"
                     loading="lazy"
                     decoding="async"
                     @load="setPhotoState(photo, 'ready')"
                     @error="setPhotoState(photo, 'error')"/>
                <span class="gallery-photo__error" role="status">图片加载失败</span>
                <span class="gallery-photo__zoom" aria-hidden="true">
                  <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"
                       stroke-linecap="round" stroke-linejoin="round">
                    <circle cx="11" cy="11" r="8"></circle>
                    <path d="m21 21-4.35-4.35M11 8v6M8 11h6"></path>
                  </svg>
                </span>
              </a>
            </div>
          </div>

          <p class="gallery-detail__empty" v-else>这个相册还没有照片。</p>
        </template>
      </div>
      </div>
    </article>

    <!-- 看图灯箱：深色蒙层 + 居中卡片 + 两侧邻图窄边 + 底部缩略图 -->
    <transition name="lb-fade">
      <div class="gallery-lightbox" v-if="lightbox.open" @click.self="closeLightbox">
        <div class="lb-count">{{ lightbox.index + 1 }} / {{ albumPhotos.length }}</div>

        <button type="button" class="lb-close" aria-label="关闭" @click="closeLightbox">
          <svg viewBox="0 0 24 24" width="22" height="22" aria-hidden="true">
            <path fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"
                  d="M6 6l12 12M18 6L6 18"/>
          </svg>
        </button>

        <div class="lb-main" @click.self="closeLightbox">
          <button type="button" class="lb-nav lb-prev" aria-label="上一张"
                  v-if="albumPhotos.length > 1" @click.stop="prevPhoto">
            <svg viewBox="0 0 24 24" width="24" height="24" aria-hidden="true">
              <path fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"
                    stroke-linejoin="round" d="M15 5l-7 7 7 7"/>
            </svg>
          </button>
          <button type="button" class="lb-nav lb-next" aria-label="下一张"
                  v-if="albumPhotos.length > 1" @click.stop="nextPhoto">
            <svg viewBox="0 0 24 24" width="24" height="24" aria-hidden="true">
              <path fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"
                    stroke-linejoin="round" d="M9 5l7 7-7 7"/>
            </svg>
          </button>

          <div class="lb-stage"
               @click.self="closeLightbox"
               @touchstart.passive="onTouchStart"
               @touchend="onTouchEnd">
            <button type="button"
                    class="lb-card"
                    v-for="(photo, index) in albumPhotos"
                    :key="'lb-card-' + photo.id"
                    :class="{ 'is-active': index === lightbox.index }"
                    :style="cardStyle(index)"
                    :aria-label="photoLabel(photo, index)"
                    @click.stop="onCardClick(index)">
              <img :src="photo.cover" :alt="photoLabel(photo, index)" decoding="async"
                   @load="onCardImageLoad(photo, $event)"/>
            </button>
          </div>
        </div>

        <div class="lb-thumbs">
          <div class="lb-thumbs-indicator"></div>
          <div class="lb-track" :style="thumbTrackStyle">
            <button type="button"
                    class="lb-thumb"
                    v-for="(photo, index) in albumPhotos"
                    :key="'thumb-' + photo.id"
                    :aria-current="index === lightbox.index"
                    @click="jumpTo(index)">
              <img :src="photo.cover" alt="" loading="lazy" decoding="async"/>
            </button>
          </div>
        </div>
      </div>
    </transition>

    <MyFooter></MyFooter>
  </div>
</template>

<script>
  import MyFooter from '../components/common/MyFooter.vue'
  import FloatInput from '../components/common/FloatInput.vue'

  export default {
    name: 'TravelView',
    components: {
      MyFooter,
      FloatInput
    },
    data() {
      return {
        loading: true,
        detailLoading: false,
        unlocking: false,
        passwordInput: '',
        error: '',
        albums: [],
        activeClassify: null,
        lightbox: {
          open: false,
          index: 0
        },
        // 灯箱卡片尺寸随视口变化，按窗口宽高实时计算
        viewport: {
          width: window.innerWidth,
          height: window.innerHeight
        },
        touchStartX: 0,
        touchStartY: 0,
        // coverflow 用指数弹簧动画驱动，不依赖 CSS transition
        coverflow: {
          position: 0,
          target: 0,
          frame: 0,
          lastTime: 0
        },
        // 图片原始宽高，加载后按原始比例计算卡片尺寸
        photoRatios: {},
        // 图片墙滚动浮现：用 IntersectionObserver 触发，参数见下方动画配置
        photoReveal: null,
        revealMedia: []
      }
    },
    computed: {
      activeAlbum() {
        if (this.activeClassify === null) {
          return null
        }
        return this.albums.find((album) => album.classify === this.activeClassify) || null
      },
      albumPhotos() {
        return this.activeAlbum ? this.activeAlbum.photos : []
      },
      albumTitle() {
        const album = this.activeAlbum
        if (!album) {
          return ''
        }
        return album.title || album.classify || '未分类'
      },
      // 私密相册未解锁：信息卡与照片都隐藏，只留标题和密码输入
      albumLocked() {
        const album = this.activeAlbum
        return !!(album && album.isPrivate && !album.token)
      },
      albumBackdrop() {
        const album = this.activeAlbum
        if (!album) {
          return ''
        }
        if (album.covers && album.covers.length) {
          return album.covers[0]
        }
        return album.photos.length ? album.photos[0].cover : ''
      },
      // 优先用相册填写的拍摄日期，未填时回退到最新一张照片的创建时间
      albumDate() {
        const album = this.activeAlbum
        if (!album) {
          return ''
        }
        if (album.shootDate) {
          return album.shootDate
        }
        return album.photos.length ? this.formatDate(album.photos[0].createTime) : ''
      },
      albumLocation() {
        return this.activeAlbum ? this.activeAlbum.location : ''
      },
      albumTags() {
        const tags = this.activeAlbum ? this.activeAlbum.tags : ''
        return tags
          ? tags.split(/[,，]/).map((tag) => tag.trim()).filter((tag) => tag)
          : []
      },
      photoCount() {
        const album = this.activeAlbum
        if (!album) {
          return 0
        }
        return album.photos.length || album.count || 0
      },
      // 灯箱尺寸：桌面主图最大 960×720，两侧露出缩小卡片；移动端收窄
      lightboxLayout() {
        const width = this.viewport.width || window.innerWidth
        const height = this.viewport.height || window.innerHeight
        if (width < 640) {
          return {
            activeW: Math.min(width - 48, 360),
            activeH: Math.min(Math.round(height * 0.62), 520),
            restW: 52,
            restH: 70,
            gap: 12
          }
        }
        return {
          activeW: Math.min(Math.round(width * 0.78), 960),
          activeH: Math.min(Math.round(height * 0.72), 720),
          restW: 200,
          restH: 270,
          gap: 30
        }
      },
      // 缩略图条跟随当前项居中（移动端 60×45，桌面 72×54，间距 10）
      thumbTrackStyle() {
        const thumbWidth = this.viewport.width <= 640 ? 60 : 72
        const offset = this.lightbox.index * (thumbWidth + 10) + thumbWidth / 2
        return {
          transform: 'translateX(calc(50vw - ' + offset + 'px))'
        }
      }
    },
    created() {
      this.loadGallery().then(() => {
        if (this.$route.params.slug) {
          this.openBySlug(this.$route.params.slug)
        }
      })
    },
    watch: {
      '$route.params.slug'(slug) {
        if (slug) {
          this.openBySlug(slug)
        } else {
          this.activeClassify = null
          this.closeLightbox()
          this.teardownPhotoReveal()
        }
      },
      detailLoading(value) {
        if (!value) {
          this.$nextTick(() => this.setupPhotoReveal())
        }
      }
    },
    mounted() {
      window.addEventListener('keydown', this.onKeydown)
      window.addEventListener('resize', this.onResize)
    },
    beforeUnmount() {
      window.removeEventListener('keydown', this.onKeydown)
      window.removeEventListener('resize', this.onResize)
      this.stopCoverflow()
      this.teardownPhotoReveal()
      document.body.style.overflow = ''
    },
    methods: {
      loadGallery() {
        this.loading = true
        this.error = ''
        return this.$http.get(this.$constant.baseURL + '/webInfo/listAdminLovePhoto')
          .then((res) => {
            const meta = Array.isArray(res.data) ? res.data : []
            // 索引只拿相册元信息与公开封面；私密相册不返回封面，照片要验密码后再取
            this.albums = meta.map((item) => ({
              classify: item.classify || '',
              slug: item.slug || '',
              count: Number(item.count) || 0,
              introduction: item.introduction || '',
              title: item.title || '',
              shootDate: item.shootDate || '',
              location: item.location || '',
              tags: item.tags || '',
              isPrivate: !!item.isPrivate,
              covers: Array.isArray(item.covers) ? item.covers.filter((cover) => cover) : [],
              token: '',
              photos: []
            }))
          })
          .catch((error) => {
            this.error = '相册加载失败：' + error.message
          })
          .finally(() => {
            this.loading = false
          })
      },
      albumName(album) {
        return album.title || album.classify || '未分类'
      },
      // 直接访问 /travel/{slug}：找不到时请求后台解析，仍失败则回到相册索引
      openBySlug(slug) {
        const album = this.albums.find((item) => item.slug === slug)
        if (album) {
          this.activateAlbum(album)
          return
        }
        this.$http.get(this.$constant.baseURL + '/webInfo/getLoveAlbumBySlug', { slug: slug })
          .then((res) => {
            if (this.$common.isEmpty(res.data)) {
              throw new Error('相册不存在！')
            }
            const data = res.data
            const target = {
              classify: data.classify || '',
              slug: data.slug || slug,
              count: 0,
              introduction: data.introduction || '',
              title: data.title || '',
              shootDate: data.shootDate || '',
              location: data.location || '',
              tags: data.tags || '',
              isPrivate: !!data.isPrivate,
              covers: data.cover ? [data.cover] : [],
              token: '',
              photos: []
            }
            this.albums.push(target)
            this.activateAlbum(target)
          })
          .catch((error) => {
            this.$message({
              message: error.message || '相册不存在！',
              type: 'warning'
            })
            this.$router.replace('/travel')
          })
      },
      openAlbum(album) {
        if (album.slug && this.$route.params.slug !== album.slug) {
          this.$router.push('/travel/' + album.slug)
          return
        }
        this.activateAlbum(album)
      },
      activateAlbum(album) {
        this.passwordInput = ''
        this.enterAlbum(album)
      },
      enterAlbum(album) {
        this.activeClassify = album.classify
        this.closeLightbox()
        window.scrollTo({ top: 0, behavior: 'auto' })
        this.$nextTick(() => this.setupPhotoReveal())
        // 私密相册未解锁时停在密码面板，照片接口不会返回数据
        if (album.isPrivate && !album.token) {
          this.detailLoading = false
          return
        }
        // 已加载过的相册直接复用缓存
        if (album.photos.length > 0) {
          return
        }
        this.loadPhotos(album)
      },
      loadPhotos(album) {
        this.detailLoading = true
        this.$http.post(this.$constant.baseURL + '/webInfo/listResourcePath', {
          current: 1,
          size: 2000,
          resourceType: 'lovePhoto',
          classify: album.classify,
          albumToken: album.token
        }).then((res) => {
          const records = (res.data && res.data.records) || []
          // 记录每张图的加载状态，供占位 / 失败 / 放大镜三种状态切换
          album.photos = records.map((photo) => Object.assign({}, photo, { imageState: 'loading' }))
        }).catch((error) => {
          this.$message({
            message: error.message,
            type: 'error'
          })
        }).finally(() => {
          this.detailLoading = false
        })
      },
      unlockAlbum() {
        const album = this.activeAlbum
        if (!album || this.unlocking) {
          return
        }
        if (this.$common.isEmpty(this.passwordInput)) {
          this.$message({
            message: '请输入访问密码！',
            type: 'warning'
          })
          return
        }
        this.unlocking = true
        this.$http.post(this.$constant.baseURL + '/webInfo/openLoveAlbum', {
          classify: album.classify,
          password: this.passwordInput
        }).then((res) => {
          album.token = (res.data && res.data.token) || ''
          this.passwordInput = ''
          this.loadPhotos(album)
        }).catch((error) => {
          this.$message({
            message: error.message,
            type: 'error'
          })
        }).finally(() => {
          this.unlocking = false
        })
      },
      closeAlbum() {
        if (this.$route.params.slug) {
          this.$router.push('/travel')
          return
        }
        this.activeClassify = null
        this.closeLightbox()
        this.teardownPhotoReveal()
      },
      formatDate(time) {
        const date = new Date(time)
        if (!time || isNaN(date.getTime())) {
          return ''
        }
        const pad = (num) => (num < 10 ? '0' + num : String(num))
        return date.getFullYear() + '-' + pad(date.getMonth() + 1) + '-' + pad(date.getDate())
      },
      photoLabel(photo, index) {
        return (photo.title || this.albumTitle) + ' · ' + (index + 1) + ' / ' + this.albumPhotos.length
      },
      setPhotoState(photo, state) {
        photo.imageState = state
      },
      // 相册滚动浮现：入场位移、旋转、缩放与时长参数
      // 桌面：x=±20% 卡宽、y=120px、rotate ±4°（中列 ±2.5° 交替）、scale=.92、opacity .25→1，700ms power2.out
      // 移动：x=±6% 卡宽、y=40px、rotate ±1.5°（中列 ±1° 交替）、scale=.97、opacity .25→1，450ms power2.out
      // 观察器底边缩进 30%：照片从下方进入时正放，向上滚回底部时倒放；顶部离场保持终态
      // 用 Web Animations API 替代 GSAP：transform/opacity 由合成线程执行，滚动中不再逐帧写样式或读取布局
      setupPhotoReveal() {
        this.teardownPhotoReveal()
        const grid = this.$refs.photosGrid
        if (!grid || window.matchMedia('(prefers-reduced-motion: reduce)').matches) {
          return
        }
        const photos = Array.from(grid.querySelectorAll('[data-gallery-photo]'))
        if (!photos.length) {
          return
        }
        const desktop = window.innerWidth >= 768
        const duration = desktop ? 700 : 450
        // 与 GSAP power2.out 等价的缓动曲线
        const easing = 'cubic-bezier(0.215, 0.61, 0.355, 1)'
        const state = { alive: true }
        const animations = new Map()
        photos.forEach((photo, index) => {
          const link = photo.querySelector('.gallery-photo__link')
          const parent = photo.parentElement
          if (!link || !parent) {
            return
          }
          const rect = photo.getBoundingClientRect()
          const parentRect = parent.getBoundingClientRect()
          const centerDelta = rect.left + rect.width / 2 - (parentRect.left + parentRect.width / 2)
          // 离容器中线不足四分之一卡宽视为中列：只轻微交替旋转；左右两列向各自外侧滑入
          const centered = Math.abs(centerDelta) < rect.width / 4
          const direction = centered ? 0 : Math.sign(centerDelta)
          const rotation = centered
            ? (index % 2 === 0 ? 1 : -1) * (desktop ? 2.5 : 1)
            : direction * (desktop ? 4 : 1.5)
          const fromX = direction * rect.width * (desktop ? 0.2 : 0.06)
          const fromY = desktop ? 120 : 40
          const fromScale = desktop ? 0.92 : 0.97
          const animation = link.animate([
            {
              transform: 'translate(' + fromX + 'px, ' + fromY + 'px) rotate(' + rotation + 'deg) scale(' + fromScale + ')',
              opacity: 0.25
            },
            {
              transform: 'translate(0px, 0px) rotate(0deg) scale(1)',
              opacity: 1
            }
          ], {
            duration: duration,
            easing: easing,
            fill: 'both'
          })
          animation.pause()
          // 首屏内或已在视口上方的照片直接呈现终态
          if (rect.top < window.innerHeight) {
            animation.currentTime = duration
            animation.pause()
          }
          animations.set(photo, animation)
        })
        if (!animations.size) {
          return
        }
        const observer = new IntersectionObserver((entries) => {
          if (!state.alive) {
            return
          }
          entries.forEach((entry) => {
            const animation = animations.get(entry.target)
            if (!animation) {
              return
            }
            if (entry.isIntersecting) {
              const time = Number(animation.currentTime) || 0
              if (time >= duration - 0.5) {
                return
              }
              if (animation.playbackRate < 0) {
                animation.playbackRate = 1
              }
              animation.play()
              return
            }
            const rootBottom = entry.rootBounds ? entry.rootBounds.bottom : window.innerHeight
            const time = Number(animation.currentTime) || 0
            if (entry.boundingClientRect.top >= rootBottom && time > 0.5) {
              if (animation.playbackRate > 0) {
                animation.playbackRate = -1
              }
              animation.play()
            }
          })
        }, { rootMargin: '0px 0px -30% 0px' })
        photos.forEach((photo) => observer.observe(photo))
        this.photoReveal = {
          observer: observer,
          animations: animations,
          state: state
        }
        // 断点或「减少动态效果」变化时按 matchMedia 监听重建
        const desktopMedia = window.matchMedia('(min-width: 768px)')
        const motionMedia = window.matchMedia('(prefers-reduced-motion: reduce)')
        const rebuild = () => this.setupPhotoReveal()
        desktopMedia.addEventListener('change', rebuild)
        motionMedia.addEventListener('change', rebuild)
        this.revealMedia = [
          { media: desktopMedia, handler: rebuild },
          { media: motionMedia, handler: rebuild }
        ]
      },
      teardownPhotoReveal() {
        this.revealMedia.forEach((item) => item.media.removeEventListener('change', item.handler))
        this.revealMedia = []
        if (!this.photoReveal) {
          return
        }
        this.photoReveal.state.alive = false
        this.photoReveal.observer.disconnect()
        this.photoReveal.animations.forEach((animation, photo) => {
          animation.cancel()
          const link = photo.querySelector('.gallery-photo__link')
          if (link) {
            link.style.transform = ''
            link.style.opacity = ''
          }
        })
        this.photoReveal = null
      },
      openLightbox(photo) {
        const index = this.albumPhotos.findIndex((item) => item.id === photo.id)
        const start = index < 0 ? 0 : index
        this.lightbox = {
          open: true,
          index: start
        }
        this.coverflow.position = start
        this.coverflow.target = start
        this.coverflow.lastTime = 0
        document.body.style.overflow = 'hidden'
      },
      closeLightbox() {
        this.stopCoverflow()
        this.lightbox.open = false
        document.body.style.overflow = ''
      },
      prevPhoto() {
        const total = this.albumPhotos.length
        if (!total) {
          return
        }
        const index = (this.lightbox.index - 1 + total) % total
        this.lightbox.index = index
        this.animateCoverflowTo(index)
      },
      nextPhoto() {
        const total = this.albumPhotos.length
        if (!total) {
          return
        }
        const index = (this.lightbox.index + 1) % total
        this.lightbox.index = index
        this.animateCoverflowTo(index)
      },
      jumpTo(index) {
        this.lightbox.index = index
        this.animateCoverflowTo(index)
      },
      onResize() {
        this.viewport = {
          width: window.innerWidth,
          height: window.innerHeight
        }
      },
      // 环绕取距：始终走最短方向
      wrapRelative(index, position, total) {
        let offset = ((index - position) % total + total) % total
        if (offset > total / 2) {
          offset -= total
        }
        return offset
      },
      coverflowShift(offset, layout) {
        const distance = Math.abs(offset)
        const firstStep = layout.activeW / 2 + layout.gap + layout.restW / 2
        const nextStep = layout.restW + layout.gap
        const shift = distance <= 1
          ? distance * firstStep
          : firstStep + (distance - 1) * nextStep
        return (offset < 0 ? -1 : 1) * shift
      },
      fitRatio(ratio, maxWidth, maxHeight) {
        if (!ratio || !ratio.width || !ratio.height) {
          return { width: maxWidth, height: maxHeight }
        }
        const scale = Math.min(maxWidth / ratio.width, maxHeight / ratio.height)
        return {
          width: Math.max(1, Math.round(ratio.width * scale)),
          height: Math.max(1, Math.round(ratio.height * scale))
        }
      },
      // coverflow 布局：主图按原比例居中，左右露出相邻卡片窄边
      cardStyle(index) {
        const layout = this.lightboxLayout
        const total = this.albumPhotos.length
        if (!total) {
          return {}
        }
        const offset = this.wrapRelative(index, this.coverflow.position, total)
        const distance = Math.abs(offset)
        const progress = Math.min(distance, 1)
        const activeSize = this.fitRatio(this.photoRatios[this.albumPhotos[index].id], layout.activeW, layout.activeH)
        const restSize = this.fitRatio(this.photoRatios[this.albumPhotos[index].id], layout.restW, layout.restH)
        const width = activeSize.width + (restSize.width - activeSize.width) * progress
        const height = activeSize.height + (restSize.height - activeSize.height) * progress
        const shift = this.coverflowShift(offset, layout)
        const visibleRange = Math.max(1, Math.min(6, Math.floor(total / 2) - 1 || 1))
        const opacity = distance <= visibleRange
          ? 1
          : distance >= visibleRange + 1
            ? 0
            : 1 - (distance - visibleRange)
        const radius = Math.min(10, Math.min(20, 6) / 20 * (Math.min(width, height) / 2))
        const active = distance < 0.5
        return {
          width: width + 'px',
          height: height + 'px',
          zIndex: String(Math.round(1000 - distance * 100)),
          opacity: String(opacity),
          borderRadius: radius + 'px',
          boxShadow: active
            ? '0 24px 70px rgba(0, 0, 0, 0.55), inset 0 0 0 1px rgba(255, 255, 255, 0.06)'
            : '0 14px 40px rgba(0, 0, 0, 0.45), inset 0 0 0 1px rgba(255, 255, 255, 0.05)',
          transform: 'translate(-50%, -50%) translate3d(' + shift + 'px, 0, 0)'
        }
      },
      animateCoverflowTo(target) {
        const total = this.albumPhotos.length
        if (!total) {
          return
        }
        let delta = target - this.coverflow.position
        delta = ((delta % total) + total) % total
        if (delta > total / 2) {
          delta -= total
        }
        this.coverflow.target = this.coverflow.position + delta
        if (!this.coverflow.frame) {
          this.coverflow.lastTime = 0
          this.coverflow.frame = requestAnimationFrame(this.stepCoverflow)
        }
      },
      // 指数弹簧：时间常数 0.18~0.26s，收敛阈值 0.0012
      stepCoverflow(time) {
        const state = this.coverflow
        const last = state.lastTime || time - 16
        const deltaTime = Math.min((time - last) / 1000, 1 / 30)
        state.lastTime = time
        const diff = state.target - state.position
        if (Math.abs(diff) <= 0.0012) {
          state.position = state.target
          state.frame = 0
          state.lastTime = 0
          return
        }
        const tau = 0.18 + Math.min(0.08, Math.abs(diff) * 0.03)
        state.position += diff * (1 - Math.exp(-deltaTime / tau))
        state.frame = requestAnimationFrame(this.stepCoverflow)
      },
      stopCoverflow() {
        if (this.coverflow.frame) {
          cancelAnimationFrame(this.coverflow.frame)
        }
        this.coverflow.frame = 0
        this.coverflow.lastTime = 0
      },
      onCardImageLoad(photo, event) {
        const image = event.target
        if (image && image.naturalWidth && image.naturalHeight) {
          this.photoRatios[photo.id] = {
            width: image.naturalWidth,
            height: image.naturalHeight
          }
        }
      },
      onCardClick(index) {
        if (index === this.lightbox.index) {
          return
        }
        this.lightbox.index = index
        this.animateCoverflowTo(index)
      },
      onTouchStart(event) {
        const touch = event.touches[0]
        this.touchStartX = touch.clientX
        this.touchStartY = touch.clientY
      },
      onTouchEnd(event) {
        const touch = event.changedTouches[0]
        const deltaX = touch.clientX - this.touchStartX
        const deltaY = touch.clientY - this.touchStartY
        if (Math.abs(deltaX) > 48 && Math.abs(deltaX) > Math.abs(deltaY)) {
          if (deltaX < 0) {
            this.nextPhoto()
          } else {
            this.prevPhoto()
          }
        }
      },
      onKeydown(event) {
        if (!this.lightbox.open) {
          return
        }
        if (event.key === 'Escape') {
          this.closeLightbox()
        } else if (event.key === 'ArrowLeft') {
          event.preventDefault()
          this.prevPhoto()
        } else if (event.key === 'ArrowRight') {
          event.preventDefault()
          this.nextPhoto()
        }
      }
    }
  }
</script>

<style scoped>

  .gallery-page {
    min-height: 100vh;
    background: var(--favoriteBg);
    /* 标题区与相册卡列表共用同一栅格起始位置 */
    --album-grid-max: 920px;
    --album-item-pad-x: 16px;
  }

  /* 顶部标题区：与站内页面标题同一套尺寸与缩进 */
  .gallery-hero {
    width: var(--ui-page-inline);
    max-width: var(--album-grid-max);
    margin: 0 auto;
    padding: var(--ui-page-top) var(--album-item-pad-x) 0;
  }

  .gallery-hero-heading {
    display: flex;
    align-items: center;
    gap: 10px;
    margin-bottom: 8px;
  }

  /* 标题图标：站内主色圆角方块 + 反白图片符号，随标题字号缩放 */
  .gallery-hero-icon {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    flex: none;
    width: 1em;
    height: 1em;
    border-radius: 0.28em;
    background: var(--themeBackground);
    color: var(--ui-accent-contrast);
    font-size: var(--ui-title-size);
  }

  .gallery-hero-icon svg {
    width: 64%;
    height: 64%;
  }

  .gallery-hero-title {
    margin: 0;
  }

  .gallery-quote {
    margin: 0 0 24px;
    font-style: italic;
    letter-spacing: 0.5px;
  }

  .gallery-body {
    width: var(--ui-page-inline);
    max-width: var(--ui-page-width);
    margin: 0 auto;
    padding: 0 var(--ui-page-gutter);
  }

  /* ===== 相册详情：结构与间距 ===== */
  .gallery-detail {
    --gallery-gap: clamp(var(--space-5), 3vw, calc(var(--space-6) * 1.5));
    --gallery-control: 40px;
    position: relative;
    isolation: isolate;
    width: var(--ui-page-inline);
    max-width: 88rem;
    margin: 0 auto;
    padding-top: var(--ui-page-top);
  }

  .gallery-detail__backdrop {
    position: fixed;
    inset: 0;
    z-index: -1;
    pointer-events: none;
    overflow: hidden;
    background: var(--favoriteBg);
    /* 固定背景独立成包含块，滚动时不再参与页面重排/重绘 */
    contain: strict;
  }

  .gallery-detail__backdrop img {
    width: 100%;
    height: 100%;
    object-fit: cover;
    opacity: 0.35;
    filter: blur(20px);
    transform: scale(1.06);
  }

  /* 私密相册：纯白背景，不显示照片轮廓（深色主题用页面底色保持文字可读） */
  .gallery-detail.is-private .gallery-detail__backdrop {
    background: #ffffff;
  }

  .gallery-detail.is-private .gallery-detail__backdrop img,
  .gallery-detail.is-private .gallery-detail__backdrop::after {
    display: none;
  }

  html.dark .gallery-detail.is-private .gallery-detail__backdrop {
    background: var(--favoriteBg);
  }

  .gallery-detail__backdrop::after {
    content: "";
    position: absolute;
    inset: 0;
    background: linear-gradient(to bottom,
      color-mix(in oklab, var(--favoriteBg) 45%, transparent),
      color-mix(in oklab, var(--favoriteBg) 80%, transparent));
  }

  .gallery-detail__hero {
    width: min(55rem, 100%);
    margin-inline: auto;
    padding-bottom: var(--space-6);
  }

  .post-hero__content {
    --post-hero-inline-pad: 1.25rem;
    display: flex;
    flex-direction: column;
    align-items: flex-start;
    padding: 2.5rem var(--post-hero-inline-pad) 0.5rem;
    text-align: start;
  }

  .post-hero__title {
    width: 100%;
    margin: 0 0 0.75rem;
    padding-inline: 0.5rem;
    color: var(--fontColor);
    font-size: 1.5rem;
    font-weight: 700;
    line-height: 1.3;
    text-align: center;
    word-break: break-word;
  }

  .post-nav {
    display: flex;
    align-items: center;
    margin-bottom: 1.25rem;
    font-size: 0.8125rem;
    line-height: 1.25;
    text-align: start;
  }

  .post-nav__back {
    display: inline-flex;
    align-items: center;
    gap: 0.375rem;
    max-width: 100%;
    min-width: 0;
    padding: 0;
    border: none;
    background: transparent;
    color: var(--fontColor);
    font-weight: 600;
    text-decoration: none;
    cursor: pointer;
    transition: color 0.16s ease-out;
  }

  .post-nav__back span {
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  .post-nav__back:hover,
  .post-nav__back:focus-visible {
    color: var(--textBlue);
  }

  .post-nav__icon {
    flex: none;
    width: 1rem;
    height: 1rem;
    fill: currentColor;
  }

  .gallery-detail__breadcrumb {
    gap: var(--space-3);
    width: 100%;
    min-height: var(--gallery-control);
    margin-bottom: var(--space-6);
  }

  .gallery-detail__breadcrumb .post-nav__back {
    flex-shrink: 0;
    min-height: var(--gallery-control);
  }

  .gallery-detail__breadcrumb-separator,
  .gallery-detail__breadcrumb-current {
    color: var(--greyFont);
  }

  .gallery-detail__breadcrumb-current {
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  .gallery-detail__info {
    position: relative;
    width: min(100%, 42rem);
    margin-inline: auto;
    border-radius: var(--radius-lg);
    background: var(--cardBg);
    box-shadow: var(--shadow-card);
  }

  .gallery-detail__info-content {
    display: grid;
    gap: var(--space-4);
    padding: var(--space-5) 1.125rem;
    text-align: center;
  }

  .gallery-detail__info .post-accordion__stats,
  .gallery-detail__info .post-accordion__terms {
    justify-content: center;
    gap: var(--space-3);
  }

  .post-accordion__stats {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    min-width: 0;
    gap: 0.35rem 0.5rem;
  }

  .post-accordion__stat {
    display: inline-flex;
    align-items: center;
    gap: 0.35rem;
    color: var(--greyFont);
    font-size: 0.8125rem;
    line-height: 1.4;
    white-space: nowrap;
  }

  .post-accordion__stat svg {
    flex: 0 0 auto;
    width: 1rem;
    height: 1rem;
  }

  .post-accordion__terms {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: 0.5rem;
  }

  .post-accordion__term-link {
    display: inline-flex;
    align-items: center;
    gap: 0.35rem;
    padding: 0.25rem 0.625rem;
    border: 1px solid var(--cardBorder);
    border-radius: var(--radius-pill);
    background: var(--cardBg);
    color: var(--greyFont);
    font-size: 0.8125rem;
    line-height: 1.4;
  }

  .post-accordion__desc {
    margin: 0;
    color: var(--greyFont);
    font-size: 0.875rem;
    line-height: 1.7;
  }

  .gallery-detail__stage {
    overflow-x: clip;
    overflow-y: visible;
    padding: var(--space-6) var(--space-5) calc(var(--space-6) * 3);
  }

  .gallery-detail__photos {
    column-count: 3;
    column-gap: var(--gallery-gap);
  }

  .gallery-photo {
    width: 100%;
    margin-bottom: var(--gallery-gap);
    break-inside: avoid;
  }

  .gallery-photo__link {
    position: relative;
    display: block;
    width: 100%;
    height: 100%;
    overflow: hidden;
    border: 1px solid var(--cardBorder);
    border-radius: var(--radius-md);
    background: var(--cardBg);
    box-shadow: 0 var(--space-2) var(--space-6) color-mix(in oklab, var(--fontColor) 8%, transparent);
    color: var(--fontColor);
  }

  .gallery-photo__link:focus-visible {
    outline: 2px solid var(--themeBackground);
    outline-offset: var(--space-1);
  }

  .gallery-photo__image {
    display: block;
    width: 100%;
    height: auto;
    object-fit: cover;
    transition: opacity 0.24s ease;
  }

  /* 有原始宽高时绝对定位铺满，避免加载时跳动 */
  .gallery-photo.has-ratio .gallery-photo__image {
    position: absolute;
    inset: 0;
    height: 100%;
  }

  .gallery-photo__link[data-gallery-image-state="loading"] .gallery-photo__image,
  .gallery-photo__link[data-gallery-image-state="error"] .gallery-photo__image {
    opacity: 0;
  }

  .gallery-photo__placeholder,
  .gallery-photo__error,
  .gallery-photo__zoom {
    position: absolute;
    inset: 0;
    display: grid;
    place-content: center;
    pointer-events: none;
  }

  .gallery-photo__placeholder {
    color: var(--greyFont);
  }

  .gallery-photo__placeholder svg,
  .gallery-photo__zoom svg {
    width: var(--space-6);
    height: var(--space-6);
  }

  .gallery-photo__error {
    display: none;
    padding: var(--space-4);
    color: var(--greyFont);
    font-size: 0.875rem;
    text-align: center;
  }

  .gallery-photo__link[data-gallery-image-state="error"] .gallery-photo__error {
    display: grid;
  }

  .gallery-photo__link[data-gallery-image-state="ready"] .gallery-photo__placeholder,
  .gallery-photo__link[data-gallery-image-state="error"] .gallery-photo__placeholder {
    display: none;
  }

  .gallery-photo__zoom {
    background: color-mix(in oklab, var(--fontColor) 30%, transparent);
    color: var(--favoriteBg);
    opacity: 0;
    transition: opacity 0.18s ease;
  }

  .gallery-photo__link:hover .gallery-photo__zoom,
  .gallery-photo__link:focus-visible .gallery-photo__zoom {
    opacity: 1;
  }

  .gallery-photo__link[data-gallery-image-state="error"] .gallery-photo__zoom {
    display: none;
  }

  .gallery-detail__empty {
    display: grid;
    justify-items: center;
    gap: var(--space-4);
    padding-block: calc(var(--space-6) * 2);
    color: var(--greyFont);
  }

  /* 相册直接铺在页面上，不再包一层面板底色 */
  .gallery-card {
    margin: 24px 0 48px;
    padding: 0;
    background: transparent;
    min-height: 200px;
  }

  .gallery-state {
    margin: 40px 0;
    text-align: center;
    color: var(--greyFontColor);
    font-size: var(--text-md);
    line-height: var(--leading-md);
  }

  /* 相册索引 */
  .album-grid {
    display: grid;
    grid-template-columns: repeat(auto-fill, minmax(180px, 200px));
    justify-content: center;
    gap: 42px 36px;
    max-width: var(--album-grid-max);
    margin: 0 auto;
    padding: 0;
    list-style: none;
  }

  .album-item {
    padding: 18px var(--album-item-pad-x);
  }

  .album-card {
    display: flex;
    flex-direction: column;
    gap: 16px;
    width: 100%;
    padding: 0;
    border: none;
    background: none;
    cursor: pointer;
    text-align: center;
  }

  /* 扇形堆叠：三张封面 + 悬停展开 */
  .album-stack {
    position: relative;
    width: 100%;
    aspect-ratio: 1 / 1;
    border-radius: 14px;
    background: var(--favoriteBg);
    transition: transform 0.2s ease;
  }

  .album-stack img {
    position: absolute;
    inset: 0;
    display: block;
    width: 100%;
    height: 100%;
    object-fit: cover;
    border-radius: 14px;
    border: 1px solid rgba(255, 255, 255, 0.8);
    box-shadow: 0 10px 24px rgba(0, 0, 0, 0.14);
    transition: transform 0.22s ease, box-shadow 0.22s ease, opacity 0.45s ease;
  }

  .album-stack .stack-1 {
    z-index: 3;
    box-shadow: 0 12px 28px rgba(0, 0, 0, 0.24);
  }

  .album-stack .stack-2 {
    z-index: 2;
    transform: translate(-12px, 9px) rotate(-6deg);
  }

  .album-stack .stack-3 {
    z-index: 1;
    transform: translate(12px, 10px) rotate(6deg);
  }

  .album-card:hover .album-stack {
    transform: translateY(-3px);
  }

  .album-card:hover .stack-2 {
    transform: translate(-18px, 14px) rotate(-9deg);
    box-shadow: 0 16px 30px rgba(0, 0, 0, 0.15);
  }

  .album-card:hover .stack-3 {
    transform: translate(18px, 15px) rotate(9deg);
    box-shadow: 0 16px 30px rgba(0, 0, 0, 0.15);
  }

  .album-title {
    font-size: 16px;
    font-weight: 600;
    line-height: 1.4;
    color: var(--fontColor);
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
  }

  .album-desc {
    margin-top: 4px;
    font-size: 13px;
    line-height: 1.4;
    color: var(--greyFontColor);
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
  }

  /* 相册详情 */
  /* 私密相册解锁面板 */
  .album-locked {
    display: flex;
    flex-direction: column;
    align-items: center;
    padding: 56px 20px 72px;
  }

  .album-locked-form {
    display: flex;
    align-items: center;
    justify-content: center;
    gap: 10px;
    width: 100%;
    margin-inline: auto;
  }

  .album-locked-form button {
    height: 40px;
    padding: 0 22px;
    border: none;
    border-radius: 999px;
    background: var(--themeBackground);
    color: var(--ui-accent-contrast);
    font-size: 14px;
    cursor: pointer;
  }

  .album-locked-form button:disabled {
    opacity: 0.6;
    cursor: default;
  }

  /* 灯箱：深色蒙层 + 主图居中 + 两侧邻图窄边 + 底部缩略图 */
  .gallery-lightbox {
    position: fixed;
    inset: 0;
    z-index: 10001;
    display: flex;
    flex-direction: column;
    box-sizing: border-box;
    /* 卡片中心下移半个缩略图栏高度，视觉上在整屏居中 */
    --lb-thumbs-bias: 40px;
    background: rgba(0, 0, 0, 0.9);
    -webkit-backdrop-filter: blur(8px);
    backdrop-filter: blur(8px);
  }

  .lb-main {
    position: relative;
    display: flex;
    flex: 1;
    align-items: center;
    justify-content: center;
    min-height: 0;
    width: 100%;
    padding: 48px 0;
    box-sizing: border-box;
  }

  .lb-stage {
    position: relative;
    width: 100%;
    height: 100%;
    max-width: 100%;
    min-height: 280px;
    overflow: hidden;
    touch-action: pan-y;
    user-select: none;
  }

  /* 每张图一张卡片：尺寸与位移由 rAF 弹簧计算，卡片本身不做 CSS 过渡 */
  .lb-card {
    position: absolute;
    left: 50%;
    top: calc(50% + var(--lb-thumbs-bias, 0px));
    margin: 0;
    padding: 0;
    border: none;
    overflow: hidden;
    background: transparent;
    cursor: pointer;
    appearance: none;
    will-change: transform, width, height, opacity;
    transition: none;
    backface-visibility: hidden;
  }

  .lb-card.is-active {
    cursor: default;
  }

  .lb-card img {
    display: block;
    width: 100%;
    height: 100%;
    object-fit: contain;
    object-position: center;
    pointer-events: none;
    user-select: none;
    -webkit-user-drag: none;
  }

  .lb-close {
    position: absolute;
    top: 16px;
    right: 16px;
    z-index: 1200;
    display: inline-flex;
    align-items: center;
    justify-content: center;
    width: 44px;
    height: 44px;
    padding: 0;
    border: none;
    border-radius: 50%;
    background: transparent;
    color: #fff;
    cursor: pointer;
    transition: opacity 0.2s ease;
  }

  .lb-close:hover {
    opacity: 0.85;
  }

  .lb-nav {
    position: absolute;
    top: 50%;
    z-index: 1100;
    display: inline-flex;
    align-items: center;
    justify-content: center;
    width: 56px;
    height: 56px;
    padding: 0;
    border: none;
    border-radius: 50%;
    background: rgba(255, 255, 255, 0.82);
    -webkit-backdrop-filter: blur(6px);
    backdrop-filter: blur(6px);
    color: #111;
    box-shadow: 0 6px 18px rgba(0, 0, 0, 0.35);
    cursor: pointer;
    transform: translateY(-50%);
    transition: transform 0.2s ease, box-shadow 0.2s ease, background 0.2s ease;
  }

  .lb-nav:hover {
    background: rgba(255, 255, 255, 0.92);
    transform: translateY(calc(-50% - 1px));
    box-shadow: 0 10px 24px rgba(0, 0, 0, 0.42);
  }

  .lb-prev {
    left: calc((50% - 56px) * 0.05 + 12px);
  }

  .lb-next {
    right: calc((50% - 56px) * 0.05 + 12px);
  }

  .lb-count {
    position: absolute;
    top: 20px;
    left: 50%;
    z-index: 1200;
    min-width: 4.5em;
    padding: 6px 14px;
    border-radius: 999px;
    background: rgba(0, 0, 0, 0.42);
    -webkit-backdrop-filter: blur(6px);
    backdrop-filter: blur(6px);
    color: rgba(255, 255, 255, 0.88);
    font-size: 0.82rem;
    font-variant-numeric: tabular-nums;
    line-height: 1.4;
    text-align: center;
    white-space: nowrap;
    pointer-events: none;
    transform: translateX(-50%);
  }

  .lb-thumbs {
    position: relative;
    flex: none;
    width: 100%;
    padding: 12px 0 14px;
    box-sizing: border-box;
    overflow: hidden;
    border-top: 1px solid rgba(255, 255, 255, 0.1);
    background: linear-gradient(to top, rgba(0, 0, 0, 0.55), rgba(0, 0, 0, 0.18));
  }

  .lb-thumbs-indicator {
    position: absolute;
    top: 12px;
    left: 50%;
    z-index: 2;
    width: 72px;
    height: 54px;
    border: 2px solid var(--themeBackground);
    border-radius: 8px;
    box-shadow: 0 0 0 1px rgba(223, 145, 147, 0.35);
    transform: translateX(-50%);
    pointer-events: none;
  }

  .lb-track {
    display: flex;
    gap: 10px;
    align-items: center;
    width: max-content;
    will-change: transform;
    transition: transform 0.48s cubic-bezier(0.22, 1, 0.36, 1);
  }

  .lb-thumb {
    position: relative;
    flex: none;
    width: 72px;
    height: 54px;
    padding: 0;
    border: none;
    border-radius: 8px;
    overflow: hidden;
    background: rgba(255, 255, 255, 0.08);
    cursor: pointer;
    opacity: 0.72;
    transition: opacity 0.2s ease, transform 0.2s ease;
  }

  .lb-thumb img {
    display: block;
    width: 100%;
    height: 100%;
    object-fit: cover;
    object-position: center;
    pointer-events: none;
    user-select: none;
  }

  .lb-thumb:hover {
    opacity: 0.95;
    transform: translateY(-2px);
  }

  .lb-thumb[aria-current="true"] {
    opacity: 1;
  }

  /* 打开：蒙层 260ms out(3)，主图与缩略图 320ms 从 scale(.96) 进入；关闭：220ms/200ms in(2) */
  .lb-fade-enter-active {
    transition: opacity 0.26s cubic-bezier(0.215, 0.61, 0.355, 1);
  }

  .lb-fade-enter-active .lb-main,
  .lb-fade-enter-active .lb-thumbs {
    transition: opacity 0.32s cubic-bezier(0.215, 0.61, 0.355, 1),
      transform 0.32s cubic-bezier(0.215, 0.61, 0.355, 1);
  }

  .lb-fade-enter-from {
    opacity: 0;
  }

  .lb-fade-enter-from .lb-main,
  .lb-fade-enter-from .lb-thumbs {
    opacity: 0;
    transform: scale(0.96);
  }

  .lb-fade-leave-active {
    transition: opacity 0.22s cubic-bezier(0.55, 0.085, 0.68, 0.53);
  }

  .lb-fade-leave-active .lb-main,
  .lb-fade-leave-active .lb-thumbs {
    transition: opacity 0.2s cubic-bezier(0.55, 0.085, 0.68, 0.53),
      transform 0.2s cubic-bezier(0.55, 0.085, 0.68, 0.53);
  }

  .lb-fade-leave-to {
    opacity: 0;
  }

  .lb-fade-leave-to .lb-main,
  .lb-fade-leave-to .lb-thumbs {
    opacity: 0;
    transform: scale(0.98);
  }

  @media screen and (prefers-reduced-motion: reduce) {
    .lb-fade-enter-active,
    .lb-fade-leave-active,
    .lb-fade-enter-active .lb-main,
    .lb-fade-enter-active .lb-thumbs,
    .lb-fade-leave-active .lb-main,
    .lb-fade-leave-active .lb-thumbs,
    .lb-track,
    /* 减少动态效果时去掉图片与放大镜的过渡 */
    .gallery-photo__image,
    .gallery-photo__zoom {
      transition: none;
    }
  }

  @media screen and (min-width: 768px) {
    .post-hero__content {
      --post-hero-inline-pad: 2rem;
      padding: 4rem var(--post-hero-inline-pad) 0.75rem;
    }

    .post-hero__title {
      padding-inline: 2.5rem;
      font-size: 2.25rem;
      line-height: 2.75rem;
    }
  }

  @media screen and (max-width: 768px) {
    .gallery-card {
      margin: 12px 0 32px;
      padding: 0;
    }

    .gallery-page {
      --album-grid-max: 330px;
      --album-item-pad-x: 9px;
    }

    .album-grid {
      grid-template-columns: repeat(2, minmax(0, 1fr));
      gap: 30px 18px;
      max-width: var(--album-grid-max);
    }

    .album-item {
      padding: 10px var(--album-item-pad-x) 12px;
    }

    .album-stack {
      border-radius: 10px;
    }

    .album-stack img {
      border-radius: 10px;
    }

    .album-locked {
      padding: 44px 12px 56px;
    }

    .album-locked-form {
      flex-direction: column;
      width: 100%;
    }

    .album-password-field,
    .album-locked-form button {
      width: 100%;
      max-width: 260px;
    }

    .gallery-detail__photos {
      column-count: 2;
    }

    .gallery-detail__stage {
      padding-inline: var(--space-1);
    }

    .gallery-detail__breadcrumb {
      gap: var(--space-2);
      font-size: 0.75rem;
    }
  }

  @media screen and (max-width: 640px) {
    .gallery-lightbox {
      --lb-thumbs-bias: 36px;
    }

    .lb-main {
      padding: 48px 0 16px;
    }

    .lb-close {
      top: 12px;
      right: 12px;
      width: 40px;
      height: 40px;
    }

    .lb-nav {
      width: 44px;
      height: 44px;
    }

    .lb-prev {
      left: 8px;
    }

    .lb-next {
      right: 8px;
    }

    .lb-count {
      top: 14px;
      font-size: 0.76rem;
    }

    .lb-thumb,
    .lb-thumbs-indicator {
      width: 60px;
      height: 45px;
    }
  }

  @media screen and (max-width: 479px) {
    .gallery-detail__photos {
      column-count: 1;
    }
  }

  @media screen and (max-width: 360px) {
    .album-grid {
      max-width: 300px;
      gap: 28px 12px;
    }
  }

</style>

<!-- 相册密码框：以面板为作用域覆盖，确保胶囊边框与 40px 高度稳定生效 -->
<style>
  .album-locked-form .float-field {
    width: 220px;
    margin-bottom: 0;
    --el-input-height: 40px;
    --float-radius: 999px;
    --float-border-color: var(--ui-btn-border);
    --float-label-bg: var(--ui-btn-bg);
    --float-accent-color: var(--themeBackground);
  }

  .album-locked-form .float-field .float-border {
    border-radius: 999px;
  }

  .album-locked-form .float-field .el-input__wrapper {
    height: 40px;
    padding: 0 14px;
    border-radius: 999px;
    background: var(--ui-btn-bg);
  }

  /* 深色主题：相册详情背景图降低不透明度，避免压过正文 */
  html.dark .gallery-detail__backdrop img {
    opacity: 0.5;
  }

  @media screen and (max-width: 768px) {
    .album-locked-form .float-field {
      width: 100%;
      max-width: 260px;
    }
  }
</style>
