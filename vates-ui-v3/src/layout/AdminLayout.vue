<template>
  <div class="admin-shell"
       :class="{ 'is-collapsed': collapsed, 'is-mobile-open': mobileOpen }">
    <div class="admin-overlay" @click="mobileOpen = false"></div>
    <AppSidebar :collapsed="collapsed" @navigate="mobileOpen = false"/>
    <div class="admin-body">
      <MyHeader :title="pageTitle" :collapsed="collapsed" @toggle="toggleSidebar"/>
      <main class="admin-content">
        <router-view v-slot="{ Component }">
          <transition name="admin-fade" mode="out-in">
            <component :is="Component"/>
          </transition>
        </router-view>
      </main>
    </div>
    <!-- 轻量图片预览：与前台 #outerImg 同一套结构，仅居中展示大图，点击关闭 -->
    <div id="outerImg">
      <div id="innerImg" style="position:absolute">
        <img id="bigImg" src=""/>
      </div>
    </div>
  </div>
</template>

<script>
  // 后台布局样式只在进入后台路由时加载，不进入前台首屏 CSS
  // 顺序：先设计系统（token 与通用组件），再布局样式，保证布局可覆写 token 默认值
  import "../assets/css/admin-ds.css";
  import "../assets/css/admin.css";
  import MyHeader from "../components/admin/MyHeader.vue";
  import AdminPageHead from "../components/admin/AdminPageHead.vue";
  import AdminEmpty from "../components/admin/AdminEmpty.vue";
  import AdminStatCard from "../components/admin/AdminStatCard.vue";
  // Sidebar 与 Element Plus 内置组件重名，重命名后注册
  import AppSidebar from "../components/admin/Sidebar.vue";
  import { fetchWebInfo } from "../utils/siteInfo";
  import { resolveSiteName, resolveSiteTabTitle } from "../utils/siteBrand";
  import { applyDocumentMeta, applyFavicon } from "../utils/pageMeta";
  import pageMeta from "../assets/data/page-meta.json";
  import { getCurrentInstance } from "vue";
  import {
    ArrowLeft,
    Box,
    ChatDotRound,
    ChatLineRound,
    Collection,
    Connection,
    CreditCard,
    DataBoard,
    Delete,
    Document,
    Edit,
    Expand,
    Fold,
    FolderOpened,
    Headset,
    Histogram,
    HomeFilled,
    Link,
    Menu,
    Message,
    Monitor,
    Notebook,
    Paperclip,
    Picture,
    Plus,
    PriceTag,
    Refresh,
    Search,
    Setting,
    Sugar,
    Tickets,
    UserFilled
  } from "@element-plus/icons-vue";
  import {
    ElDatePicker,
    ElDropdownItem,
    ElDropdownMenu,
    ElForm,
    ElFormItem,
    ElInputNumber,
    ElLoading,
    ElOption,
    ElPagination,
    ElRadioButton,
    ElSelect,
    ElSwitch,
    ElTable,
    ElTableColumn,
    ElTag
  } from "element-plus";

  // 后台专用组件样式：随 AdminLayout 异步加载，公共站点首屏不再包含这份 CSS
  import "element-plus/es/components/date-picker/style/css.mjs";
  import "element-plus/es/components/dropdown-item/style/css.mjs";
  import "element-plus/es/components/dropdown-menu/style/css.mjs";
  import "element-plus/es/components/form/style/css.mjs";
  import "element-plus/es/components/form-item/style/css.mjs";
  import "element-plus/es/components/input-number/style/css.mjs";
  import "element-plus/es/components/loading/style/css.mjs";
  import "element-plus/es/components/option/style/css.mjs";
  import "element-plus/es/components/pagination/style/css.mjs";
  import "element-plus/es/components/radio-button/style/css.mjs";
  import "element-plus/es/components/select/style/css.mjs";
  import "element-plus/es/components/switch/style/css.mjs";
  import "element-plus/es/components/table/style/css.mjs";
  import "element-plus/es/components/tag/style/css.mjs";

  // 只在后台布局用到的 Element Plus 组件：进入后台时注册到应用实例，
  // 这些组件及其依赖（lodash、date-picker 等）就不会被打进首屏 vendors
  const ADMIN_COMPONENTS = [
    ElDatePicker,
    ElDropdownItem,
    ElDropdownMenu,
    ElForm,
    ElFormItem,
    ElInputNumber,
    ElOption,
    ElPagination,
    ElRadioButton,
    ElSelect,
    ElSwitch,
    ElTable,
    ElTableColumn,
    ElTag
  ];

  // 侧栏/后台列表用到的图标（含按字符串动态取用的），随后台 chunk 一起加载
  const ADMIN_ICONS = {
    ArrowLeft,
    Box,
    ChatDotRound,
    ChatLineRound,
    Collection,
    Connection,
    CreditCard,
    DataBoard,
    Delete,
    Document,
    Edit,
    Expand,
    Fold,
    FolderOpened,
    Headset,
    Histogram,
    HomeFilled,
    Link,
    Menu,
    Message,
    Monitor,
    Notebook,
    Paperclip,
    Picture,
    Plus,
    PriceTag,
    Refresh,
    Search,
    Setting,
    Sugar,
    Tickets,
    UserFilled
  };

  // 顶栏面包屑标题：与页面元信息（page-meta.json）同源，避免两处维护同一份标题
  const PAGE_TITLES = Object.keys(pageMeta.pages).reduce((acc, path) => {
    acc[path] = pageMeta.pages[path].title;
    return acc;
  }, {});

  export default {
    name: "AdminLayout",
    components: {
      MyHeader,
      AppSidebar
    },

    data() {
      return {
        collapsed: localStorage.getItem("adminSidebarCollapsed") === "1",
        mobileOpen: false,
        mediaQuery: null
      }
    },

    computed: {
      siteName() {
        return resolveSiteName(this.$store.state.webInfo);
      },

      pageTitle() {
        return PAGE_TITLES[this.$route.path] || this.siteName + " 后台管理";
      },

      // 浏览器标题与前台同源：标签页标题 → 站点名称
      documentTitle() {
        return resolveSiteTabTitle(this.$store.state.webInfo);
      }
    },

    watch: {
      // 路由切换后按当前路由重写标题，保证后台每个页签也是「页面名 · 站点名」
      "$route.path"() {
        applyDocumentMeta(this.$route, this.$store.state.webInfo);
      },
      // 浏览器标题与前台同源：标签页标题 → 站点名称；变化时按当前路由重新拼一次
      documentTitle: {
        immediate: true,
        handler(title) {
          if (!this.$common.isEmpty(title)) {
            applyDocumentMeta(this.$route, this.$store.state.webInfo);
          }
        }
      }
    },

    created() {
      // 进入后台先同步一次站点信息，避免 localStorage 里的旧站名/LOGO 一直占着侧栏与头部
      fetchWebInfo()
        .then((data) => {
          if (!this.$common.isEmpty(data)) {
            this.$store.commit("loadWebInfo", data);
            // 头像可能刚从上一次缓存值换成新值，标签页图标同步一次
            applyFavicon(data);
          }
        })
        .catch(() => {
        });

      const app = getCurrentInstance().appContext.app;
      ADMIN_COMPONENTS.forEach(component => {
        app.component(component.name, component);
      });
      // 设计系统公共组件：页面里可直接写 <admin-page-head> / <admin-empty> / <admin-stat-card>
      [AdminPageHead, AdminEmpty, AdminStatCard].forEach(component => {
        app.component(component.name, component);
      });
      Object.keys(ADMIN_ICONS).forEach(name => {
        app.component(name, ADMIN_ICONS[name]);
      });
      // v-loading 指令：此前页面里写了 v-loading 但没有注册，实际不生效，这里补上
      if (!app.directive("loading")) {
        app.directive("loading", ElLoading.directive);
      }

      let sysConfig = this.$store.state.sysConfig;
      if (!this.$common.isEmpty(sysConfig) && !this.$common.isEmpty(sysConfig['webStaticResourcePrefix'])) {
        let root = document.querySelector(":root");
        let webStaticResourcePrefix = sysConfig['webStaticResourcePrefix'];
        root.style.setProperty("--backgroundPicture", "url(" + webStaticResourcePrefix + "assets/backgroundPicture.jpg)");
        // 全站字体已改为自托管的 LXGW WenKai Screen（见 public/index.html 与 index.css 的 --font-sans），
        // 后台不再加载旧的 King-font
      }

      this.mediaQuery = window.matchMedia("(max-width: 991px)");
      this.mediaQuery.addEventListener("change", this.handleMediaChange);
    },

    beforeUnmount() {
      if (this.mediaQuery) {
        this.mediaQuery.removeEventListener("change", this.handleMediaChange);
      }
    },

    methods: {
      handleMediaChange(event) {
        if (!event.matches) {
          this.mobileOpen = false;
        }
      },

      toggleSidebar() {
        if (this.mediaQuery && this.mediaQuery.matches) {
          this.mobileOpen = !this.mobileOpen;
          return;
        }
        this.collapsed = !this.collapsed;
        localStorage.setItem("adminSidebarCollapsed", this.collapsed ? "1" : "0");
      }
    }
  }
</script>
