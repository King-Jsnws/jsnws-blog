<template>
  <div :style="{ '--home-bg-zoom': backgroundZoom }">
    <Loader :loading="loading">
      <!-- 加载页面 -->
      <template #loader>
        <div>
          <Zombie></Zombie>
        </div>
      </template>
      <!-- 内容页面 -->
      <template #body>
        <!-- 首页图片：固定使用本地默认背景图，不再参与随机背景 -->
        <el-image class="background-image-index my-animation-hero-fade"
                  v-once
                  loading="eager"
                  fetchpriority="high"
                  decoding="async"
                  :src="indexBackground"
                  fit="cover">
          <template #error>
            <div class="image-slot background-image-index-error"></div>
          </template>
        </el-image>
        <!-- 首页文字 -->
        <div class="signature-wall myCenter my-animation-slide-top">
          <h1 class="playful" v-if="titleEnabled">
            <span v-for="(a, index) in $store.state.webInfo.webTitle" :key="index">{{a}}</span>
          </h1>
          <div class="printer" v-if="printerEnabled" @click="getGuShi()">
            <Printer :printerInfo="printerInfo">
              <template #paper="scope">
                <h3>
                  {{ scope.content }}<span class="cursor">|</span>
                </h3>
              </template>
            </Printer>
          </div>
          <!-- 首屏底部水波：1:1 复刻 poetize.cn（两层 PNG + 120s background-position 动画），底部保留渐隐收口 -->
          <div class="banner-waves" aria-hidden="true">
            <div class="banner-wave banner-wave-2"></div>
            <div class="banner-wave banner-wave-1"></div>
            <div class="banner-wave-fade"></div>
          </div>
          <el-icon class="el-icon-arrow-down" @click="navigation('.page-container-wrap')">
            <ArrowDown />
          </el-icon>
        </div>
        <!-- 首页内容 -->
        <div class="page-container-wrap my-animation-slide-bottom">
          <div class="page-container">
            <div class="aside-content" v-if="showAside">
              <!-- 日历在右栏，左栏关闭日历卡 -->
              <MyAside hide-calendar @selectSort="selectSort" @selectArticle="selectArticle"></MyAside>
            </div>
            <div class="recent-posts">
              <div class="announcement background-opacity">
                <i class="fa fa-volume-up" aria-hidden="true"></i>
                <div>
                  <div v-for="(notice, index) in $common.pushNotification($store.state.webInfo.notices, true)" :key="index">
                    {{ notice }}
                  </div>
                </div>
              </div>

              <div v-show="indexType === 1">
                <!-- 首页文章流：线上所有已发布文章，不按分类或条数截断 -->
                <SortArticle :articleList="homeArticles"></SortArticle>
              </div>

              <div v-show="indexType === 2">
                <ArticleList :articleList="articles"></ArticleList>
                <div class="pagination-wrap">
                  <div @click="pageArticles()" class="pagination" v-if="pagination.total !== articles.length">
                    下一页
                  </div>
                  <div v-else style="user-select: none">
                    ~~到底啦~~
                  </div>
                </div>
              </div>
            </div>

            <!-- 右栏：与归档页同一套模块，含日历卡 -->
            <aside v-if="showAside" class="index-side">
              <ArchiveSidebar :articles="articles"></ArchiveSidebar>
            </aside>
          </div>
        </div>
        <!-- 页脚 -->
        <div style="background: var(--background)">
          <MyFooter></MyFooter>
        </div>
      </template>
    </Loader>

    <el-dialog title="每日推荐"
               v-model="pushDialogVisible"
               width="60%"
               :append-to-body="true"
               :close-on-click-modal="false"
               modal-class="index-push"
               center>
      <div style="display: flex;align-items: center;flex-direction: column">
        <div class="push-title">
          {{ push['标题'] }}
        </div>

        <el-image class="push-el-image"
                  lazy
                  :src="push['封面']"
                  fit="cover">
        </el-image>

        <div class="push-button" @click="pushUrl(push['链接'])">
          <span class="push-button-title">立即前往</span>
          <span class="push-button-car">
            <svg viewBox="0 0 1024 1024" width="40" height="40">
                <path
                  d="M399.502 655.103c0 7.902-6.665 14.311-14.88 14.311H72.188c-8.215 0-14.875-6.407-14.875-14.311v-28.634c0-7.913 6.66-14.315 14.875-14.315h312.435c8.217 0 14.88 6.402 14.88 14.315l-0.001 28.634zM968.167 655.103c0 7.902-6.664 14.311-14.882 14.311H640.851c-8.216 0-14.877-6.407-14.877-14.311v-28.634c0-7.913 6.661-14.315 14.877-14.315h312.436c8.218 0 14.882 6.402 14.882 14.315l-0.002 28.634z"
                  fill="#EA0606"></path><path
              d="M968.097 624.008c0 11.563-17.723 20.937-39.583 20.937H97.263c-21.858 0-39.579-9.372-39.579-20.937v-41.876c0-11.562 17.72-20.935 39.579-20.935h831.25c21.86 0 39.583 9.373 39.583 20.935v41.876zM855.003 526.553h-12c0-161.793-151.025-293.421-336.66-293.421-185.633 0-336.656 131.628-336.656 293.421h-12c0-41.334 9.261-81.425 27.527-119.161 17.612-36.384 42.807-69.046 74.886-97.079 65.813-57.509 153.264-89.181 246.243-89.181 92.981 0 180.434 31.672 246.247 89.181 32.079 28.032 57.274 60.693 74.887 97.079 18.264 37.734 27.526 77.826 27.526 119.161z"
              fill="#EA0606"></path><path
              d="M1001.996 588.091c-121.146 13.91-980.875 0-980.875 0s-30.62-203.887 241.944-144.555c171.281-1.178 273.436 0 489.644 0 193.07-59.332 283.186 108.642 249.287 144.555z"
              fill="#EA0606"></path><path
              d="M500.343 214.379h12v330.342h-12z"
              fill="#EA0606"></path><path
              d="M333.217 657.192c0 46.174-38.961 83.602-87.029 83.602-48.056 0-87.021-37.428-87.021-83.602 0-46.172 38.963-83.588 87.021-83.588 48.067 0 87.029 37.417 87.029 83.588z"
              fill="#FFFFFF"></path><path
              d="M246.188 743.794c-49.638 0-90.021-38.85-90.021-86.602 0-47.745 40.383-86.588 90.021-86.588 49.642 0 90.029 38.843 90.029 86.588 0 47.752-40.387 86.602-90.029 86.602z m0-167.19c-46.329 0-84.021 36.151-84.021 80.588 0 44.444 37.692 80.602 84.021 80.602 46.333 0 84.029-36.157 84.029-80.602 0-44.436-37.696-80.588-84.029-80.588z"
              fill="#440A0A"></path><path
              d="M309.872 656.757c0 33.159-27.986 60.035-62.491 60.035-34.51 0-62.487-26.876-62.487-60.035 0-33.16 27.977-60.022 62.487-60.022 34.505 0.001 62.491 26.862 62.491 60.022z"
              fill="#440A0A"></path><path
              d="M271.322 657.558c0 11.747-9.918 21.282-22.151 21.282-12.237 0-22.152-9.535-22.152-21.282 0-11.758 9.916-21.277 22.152-21.277 12.233-0.002 22.151 9.519 22.151 21.277z"
              fill="#FFFFFF"></path><path
              d="M875.521 642.811c0 46.175-38.963 83.603-87.027 83.603-48.061 0-87.021-37.428-87.021-83.603 0-46.173 38.962-83.587 87.021-83.587 48.066 0 87.027 37.414 87.027 83.587z"
              fill="#FFFFFF"></path><path
              d="M788.494 729.413c-49.638 0-90.021-38.85-90.021-86.603 0-47.744 40.384-86.587 90.021-86.587 49.642 0 90.027 38.843 90.027 86.587 0 47.753-40.385 86.603-90.027 86.603z m0-167.189c-46.33 0-84.021 36.151-84.021 80.587 0 44.444 37.691 80.603 84.021 80.603 46.333 0 84.027-36.158 84.027-80.603 0-44.436-37.694-80.587-84.027-80.587z"
              fill="#440A0A"></path><path
              d="M852.174 642.374c0 33.159-27.979 60.037-62.486 60.037-34.512 0-62.487-26.878-62.487-60.037 0-33.161 27.977-60.023 62.487-60.023 34.506-0.001 62.486 26.862 62.486 60.023z"
              fill="#440A0A"></path><path
              d="M813.628 643.173c0 11.75-9.919 21.278-22.153 21.278-12.233 0-22.151-9.528-22.151-21.278 0-11.759 9.919-21.275 22.151-21.275 12.235-0.002 22.153 9.516 22.153 21.275z"
              fill="#FFFFFF"></path><path
              d="M518.135 469.838h56.847v12.556h-56.847z"
              fill="#FFFFFF"></path><path
              d="M522.818 468.694c0 7.902-0.648 14.309-1.445 14.309h-30.37c-0.799 0-1.446-6.406-1.446-14.309V440.06c0-7.912 0.647-14.315 1.446-14.315h30.37c0.797 0 1.445 6.403 1.445 14.315v28.634z"
              fill="#EA0606">
                </path>
            </svg>
          </span>
        </div>
      </div>
    </el-dialog>
  </div>
</template>
<script>
  // Vue 3 中组件必须同步可用（或显式 defineAsyncComponent），此处统一静态导入
  import Loader from "../components/common/Loader.vue";
  import Zombie from "../components/common/Zombie.vue";
  import Printer from "../components/common/Printer.vue";
  import ArticleList from "../components/common/ArticleList.vue";
  import SortArticle from "../components/common/SortArticle.vue";
  import MyFooter from "../components/common/MyFooter.vue";
  import MyAside from "../components/common/MyAside.vue";
  import ArchiveSidebar from "../components/common/ArchiveSidebar.vue";
  import { afterFirstPaint } from "../utils/afterPaint";
  import { DEFAULT_BACKGROUND } from "../utils/siteBackground";

  export default {
    components: {
      Loader,
      Zombie,
      Printer,
      ArticleList,
      SortArticle,
      MyFooter,
      MyAside,
      ArchiveSidebar
    },

    data() {
      return {
        pushDialogVisible: false,
        push: {},
        loading: false,
        showAside: true,
        indexType: 1,
        printerInfo: "你看对面的青山多漂亮",
        pagination: {
          current: 1,
          size: 10,
          total: 0,
          searchKey: "",
          sortId: null,
          articleSearch: ""
        },
        guShi: {
          "content": "",
          "origin": "",
          "author": "",
          "category": ""
        },
        // 首屏背景：固定用本地默认图，后台「随机背景」配置不再影响首页
        indexBackground: DEFAULT_BACKGROUND,
        articles: [],
        homeArticles: []
      };
    },

    watch: {},

    created() {
      // 首屏是背景与标题：诗句保留（直接决定首屏文字），文章流等首帧后再取
      // 背景固定为本地默认图（data 里已定稿，不依赖站点信息接口），首帧即为最终图
      this.getGuShi();
      afterFirstPaint(() => {
        this.getHomeArticles();
      });
    },

    computed: {
      // 首页打字机诗句开关，默认开启
      printerEnabled() {
        return this.$store.state.sysConfig.printerEnabled !== '0';
      },
      // 首页首屏标题开关，默认开启
      titleEnabled() {
        return this.$store.state.sysConfig.titleEnabled !== '0';
      },
      // 首页背景图尺寸：公开配置 homeBackgroundSize 为整数百分比（50-200），空值/格式错误/超范围按默认 100% 处理
      backgroundZoom() {
        const value = Number(this.$store.state.sysConfig.homeBackgroundSize);
        if (!Number.isFinite(value) || value < 50 || value > 200) {
          return 1;
        }
        return value / 100;
      }
    },

    mounted() {
      setTimeout(() => {
        this.push = this.$common.pushNotification(this.$store.state.webInfo.notices, false);
        if(!this.$common.isEmpty(this.push)) {
          if("0" !== localStorage.getItem("showPushNotification_" + this.push['链接'])) {
            this.pushDialogVisible = true;
            localStorage.setItem("showPushNotification_" + this.push['链接'], "0");
          }
        }
      }, 2000);
    },

    methods: {
      async selectSort(sort) {
        this.pagination = {
          current: 1,
          size: 10,
          total: 0,
          searchKey: "",
          sortId: sort.id,
          articleSearch: ""
        };
        this.articles = [];
        await this.getArticles();
        this.$nextTick(() => {
          this.indexType = 2;
          $(".announcement").css("max-width", "780px");
          document.querySelector('.recent-posts').scrollIntoView({
            behavior: "smooth",
            block: "start",
            inline: "nearest"
          });
        });
      },
      async selectArticle(articleSearch) {
        this.pagination = {
          current: 1,
          size: 10,
          total: 0,
          searchKey: "",
          sortId: null,
          articleSearch: articleSearch
        };
        this.articles = [];
        await this.getArticles();
        this.$nextTick(() => {
          this.indexType = 2;
          $(".announcement").css("max-width", "780px");
          document.querySelector('.recent-posts').scrollIntoView({
            behavior: "smooth",
            block: "start",
            inline: "nearest"
          });
        });
      },
      pageArticles() {
        this.pagination.current = this.pagination.current + 1;
        this.getArticles();
      },

      async getArticles() {
        await this.$http.post("/article/listArticle", this.pagination)
          .then((res) => {
            if (!this.$common.isEmpty(res.data)) {
              this.articles = this.articles.concat(res.data.records);
              this.pagination.total = res.data.total;
            }
          })
          .catch((error) => {
            this.$message({
              message: error.message,
              type: "error"
            });
          });
      },
      // 首页展示线上全部已发布文章：先取总数，再按总数一次性取回，不受分类或条数限制
      async getHomeArticles() {
        const url = "/article/listArticle";
        try {
          const first = await this.$http.post(url, { current: 1, size: 1, searchKey: "" });
          const total = Number(first.data && first.data.total) || 0;
          if (total === 0) {
            this.homeArticles = [];
            return;
          }
          const res = await this.$http.post(url, { current: 1, size: total, searchKey: "" });
          this.homeArticles = (res.data && res.data.records) || [];
        } catch (error) {
          this.$message({
            message: error.message,
            type: "error"
          });
        }
      },
      navigation(selector) {
        let pageId = document.querySelector(selector);
        window.scrollTo({
          top: pageId.offsetTop,
          behavior: "smooth"
        });
      },
      pushUrl(url) {
        window.open(url);
      },
      getGuShi() {
        let that = this;
        let xhr = new XMLHttpRequest();
        xhr.open('get', this.$constant.jinrishici);
        xhr.onreadystatechange = function () {
          if (xhr.readyState === 4) {
            that.guShi = JSON.parse(xhr.responseText);
            that.printerInfo = that.guShi.content;
          }
        };
        xhr.send();
      }
    }
  }
</script>

<style scoped>

  .background-image-index {
    width: 100vw;
    /* 首屏铺满：dvh 兜底移动端地址栏吃掉的高度，不支持的浏览器回落到 vh */
    height: 100vh;
    height: 100dvh;
    position: fixed;
    z-index: -1;
  }

  /* 人像头部靠近画面上方，居中裁切容易切头，整体略微下移 */
  .background-image-index :deep(img) {
    object-position: center 40%;
    /* 后台可调背景图尺寸：缩放聚焦点与裁切聚焦点保持一致，默认 100% 时为 1，不影响现有观感 */
    transform: scale(var(--home-bg-zoom, 1));
    transform-origin: center 40%;
  }

  /* 首屏遮罩：顶部渐变保证导航与标题可读，底部压暗托住水波与下箭头。
     ::after 排在图片之后，避免被 img 覆盖。 */
  .background-image-index::after {
    position: absolute;
    inset: 0;
    z-index: 1;
    pointer-events: none;
    background:
      linear-gradient(180deg, rgba(0, 0, 0, .62) 0%, rgba(0, 0, 0, .28) 28%, rgba(0, 0, 0, 0) 55%),
      linear-gradient(0deg, rgba(0, 0, 0, .45) 0%, rgba(0, 0, 0, 0) 30%),
      rgba(0, 0, 0, .18);
    content: '';
  }

  .background-image-index-error {
    background-color: var(--lightGreen);
    width: 100vw;
    height: 100vh;
    height: 100dvh;
    position: fixed;
    z-index: -1;
  }

  .signature-wall {
    /* 向下排列 */
    display: flex;
    flex-direction: column;
    position: relative;
    user-select: none;
    height: 100vh;
    height: 100dvh;
    overflow: hidden;
  }

  .playful {
    color: var(--white);
    font-size: 40px;
    font-family: var(--font-display);
  }

  .printer {
    cursor: pointer;
    color: var(--white);
    background: var(--translucent);
    border-radius: var(--radius-md);
    padding-left: 10px;
    padding-right: 10px;
  }

  /* 首屏底部水波：1:1 复刻 poetize.cn 的两层 PNG（84px / 100px，贴底） */
  .banner-waves {
    position: absolute;
    left: 0;
    bottom: 0;
    width: 100%;
    height: 100px;
    z-index: 10;
    overflow: hidden;
    pointer-events: none;
    line-height: 0;
    transform: translateZ(0);
  }

  /* 与参考站一致：repeat-x 平铺 + 120s linear 的 background-position 往返 */
  .banner-wave {
    position: absolute;
    bottom: 0;
    background-repeat: repeat-x;
    background-position: 0 50%;
    animation: banner-wave-move 120s linear infinite;
  }

  .banner-wave-1 {
    left: calc(50% - 100%);
    width: 200%;
    height: 84px;
    z-index: 10;
    background-image: url('/images/banner-wave-1.png');
  }

  .banner-wave-2 {
    left: calc(50% - 200%);
    width: 400%;
    height: 100px;
    z-index: 5;
    background-image: url('/images/banner-wave-2.png');
  }

  /* 保留原底部收口：最下方渐隐到页面底色，深色主题自动跟随 */
  .banner-wave-fade {
    position: absolute;
    left: 0;
    right: 0;
    bottom: 0;
    height: 34px;
    z-index: 11;
    background: linear-gradient(to bottom, rgba(255, 255, 255, 0), var(--ui-page-bg));
  }

  @keyframes banner-wave-move {
    0% {
      background-position: 0 50%;
    }
    50% {
      background-position: 100% 50%;
    }
    100% {
      background-position: 0 50%;
    }
  }

  /* 深色主题：仅前层 wave1 转为近黑实心波形（#0a0a0a），后层 wave2 保持原样 */
  html.dark .banner-wave-1 {
    filter: brightness(0.04);
  }

  /* 关闭动效偏好下水波保持静止，高度、层级与叠层关系不变 */
  @media (prefers-reduced-motion: reduce) {
    .banner-wave {
      animation: none;
    }
  }

  /* 光标 */
  .cursor {
    margin-left: 1px;
    animation: hideToShow 0.7s infinite;
    font-weight: 200;
  }

  /* 下箭头：白色线条配半透明深色圆底，避免压在亮色画面上“消失” */
  .el-icon-arrow-down {
    width: 46px;
    height: 46px;
    padding: 9px;
    box-sizing: border-box;
    border-radius: 50%;
    background: rgba(0, 0, 0, .42);
    border: 1px solid rgba(255, 255, 255, .55);
    box-shadow: 0 4px 14px rgba(0, 0, 0, .35);
    font-size: 26px;
    font-weight: bold;
    color: var(--white);
    position: absolute;
    bottom: 60px;
    animation: my-shake 1.5s ease-out infinite;
    z-index: 15;
    cursor: pointer;
  }

  .page-container-wrap {
    background: var(--ui-page-bg);
    position: relative;
  }

  .page-container {
    display: flex;
    justify-content: center;
    gap: var(--ui-page-gap);
    width: var(--ui-page-inline);
    max-width: var(--ui-page-width);
    padding: 0 var(--ui-page-gutter) var(--ui-page-bottom);
    margin: 0 auto;
    flex-direction: row;
  }

  .recent-posts {
    width: 70%;
    /* 中列允许收缩，避免长标题/标签把整行撑出视口 */
    min-width: 0;
  }

  .announcement {
    padding: 22px;
    border: 1px dashed var(--lightGray);
    color: var(--greyFont);
    border-radius: var(--radius-md);
    display: flex;
    margin: 40px auto 40px;
  }

  .announcement i {
    color: var(--iconColor);
    font-size: var(--text-lg);
    line-height: var(--leading-lg);
    margin: auto 0;
    animation: scale 0.8s ease-in-out infinite;
  }

  .announcement div div {
    margin-left: 20px;
    line-height: 30px;
  }

  .aside-content {
    width: calc(30% - 40px);
    user-select: none;
    margin-top: 40px;
    margin-right: 40px;
    max-width: 300px;
    float: right;
  }

  /* 右栏与归档页同一断点：≥1280 作为第三列并排；窄屏改为正文下方整宽堆叠，
     与 PC 复用同一批组件，只是宽度响应式变化 */
  .index-side {
    display: block;
    clear: both;
    min-width: 0;
    margin-top: 24px;
  }

  @media screen and (min-width: 1280px) {
    .page-container {
      display: grid;
      grid-template-columns: var(--ui-aside-width) minmax(0, 1fr) var(--ui-aside-width);
      gap: var(--ui-page-gap);
      align-items: start;
    }

    .aside-content {
      width: auto;
      max-width: none;
      margin-right: 0;
      float: none;
    }

    .recent-posts {
      width: auto;
      min-width: 0;
    }

    .index-side {
      display: block;
      margin-top: 40px;
    }
  }

  .pagination-wrap {
    display: flex;
    justify-content: center;
    margin-top: 40px;
  }

  .pagination {
    padding: 8px 14px;
    min-height: 36px;
    display: flex;
    align-items: center;
    justify-content: center;
    border: 1px dashed var(--ui-btn-border);
    border-radius: var(--ui-btn-radius);
    background: var(--ui-btn-bg);
    box-shadow: var(--ui-btn-shadow);
    color: var(--greyFont);
    font-size: var(--text-sm);
    line-height: var(--leading-sm);
    font-weight: 500;
    line-height: 20px;
    width: 100px;
    user-select: none;
    cursor: pointer;
    text-align: center;
    transition: var(--ui-btn-transition);
  }

  .pagination:hover {
    border-style: dashed;
    border-color: var(--ui-btn-border-hover);
    box-shadow: var(--ui-btn-shadow-hover);
    color: var(--textBlue);
  }

  /* 按压瞬时缩放反馈 */
  .pagination:active {
    border-style: dashed;
    border-color: var(--ui-btn-border-hover);
    box-shadow: var(--ui-btn-shadow-hover);
    scale: 0.95;
  }

  .push-title {
    font-weight: bold;
    font-size: var(--text-lg);
    line-height: var(--leading-lg);
  }

  .push-el-image {
    width: 80%;
    min-height: 100px;
    max-height: 400px;
    border-radius: var(--radius-lg);
    margin-top: 20px;
    margin-bottom: 30px;
  }

  .push-button {
    position: relative;
    background: var(--ui-accent-strong);
    cursor: pointer;
    width: 230px;
    min-height: 36px;
    padding: 8px 14px;
    border: 1px solid transparent;
    border-radius: var(--ui-btn-radius);
    box-shadow: var(--ui-btn-shadow);
    line-height: 20px;
    color: var(--ui-accent-contrast);
    font-size: var(--text-sm);
    line-height: var(--leading-sm);
    font-weight: 500;
    transition: var(--ui-btn-transition);
  }

  .push-button:hover {
    background: var(--ui-accent-strong-hover);
    border-style: dashed;
    border-color: var(--ui-accent-contrast-border);
    box-shadow: var(--ui-btn-shadow-hover);
  }

  /* 按压瞬时缩放反馈 */
  .push-button:active {
    border-style: dashed;
    border-color: var(--ui-accent-contrast-border);
    box-shadow: var(--ui-btn-shadow-hover);
    scale: 0.95;
  }

  .push-button-title {
    margin-left: 20px;
    font-weight: bold;
  }

  .push-button-car {
    position: absolute;
    margin-left: 55px;
    animation: passing 4s linear infinite;
  }

  @media screen and (max-width: 1100px) {
    .recent-posts {
      width: 100%;
    }

    .page-container {
      width: var(--ui-page-inline);
    }
  }

  @media screen and (max-width: 1000px) {

    .page-container {
      /* 文章栏与侧标栏垂直排列 */
      flex-direction: column;
    }

    .aside-content {
      width: 100%;
      max-width: unset;
      float: unset;
      margin: 40px auto 0;
    }
  }

  @media screen and (max-width: 767px) {
    /* 移动端首屏只占 78% 屏高：露出下一屏内容，减少“必须滚动才有信息”的压迫感 */
    .background-image-index,
    .background-image-index-error {
      height: 78vh;
      height: 78dvh;
    }

    .signature-wall {
      height: 78vh;
      height: 78dvh;
    }

    /* 首页右栏卡片与 PC 保持同一圆角：只在首页作用域内覆盖窄屏的 14px 令牌，
       不影响站内其它页面的卡片 */
    .page-container {
      --ui-card-radius: 16px;
    }

    /* 窄屏堆叠顺序：文章 → 左侧栏（资料卡在最前）→ 右栏（站点统计 / 站点信息 / 日历）
       问候卡已在窄屏隐藏，资料卡落在这个位置 */
    .page-container .recent-posts {
      order: 1;
    }

    .page-container .aside-content {
      order: 2;
    }

    .page-container .index-side {
      order: 3;
    }
  }

  @media screen and (max-width: 768px) {

    h1 {
      font-size: 35px;
    }
  }
</style>

<style>
/* 暗色首页：body 的深色实底会盖住 z-index:-1 的固定背景图（亮色白底不盖，所以只有暗色丢图）。
   这里仅在存在首屏 hero 时把 body 底色让开，画布由 html 底色接手，照片正常可见。 */
html.dark body:has(.background-image-index) {
  background: transparent;
}
</style>
