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
  import "../assets/css/admin.css";
  import MyHeader from "../components/admin/MyHeader.vue";
  // Sidebar 与 Element Plus 内置组件重名，重命名后注册
  import AppSidebar from "../components/admin/Sidebar.vue";
  import { fetchWebInfo } from "../utils/siteInfo";
  import { resolveSiteName, resolveSiteTabTitle } from "../utils/siteBrand";
  import { getCurrentInstance } from "vue";
  import {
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
    PriceTag,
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
    PriceTag,
    Search,
    Setting,
    Sugar,
    Tickets,
    UserFilled
  };

  // 顶栏面包屑标题
  const PAGE_TITLES = {
    "/welcome": "仪表盘",
    "/main": "数据统计",
    "/postList": "文章管理",
    "/postEdit": "文章编辑",
    "/sortList": "分类管理",
    "/resourceList": "资源管理",
    "/animeList": "哔哩哔哩",
    "/musicList": "音乐管理",
    "/deviceList": "我的设备",
    "/friendList": "友链管理",
    "/sponsorList": "赞助记录",
    "/photoList": "相片管理",
    "/interaction": "互动管理",
    "/commentList": "互动管理",
    "/treeHoleList": "互动管理",
    "/barrageList": "互动管理",
    "/labelList": "分类管理",
    "/userList": "用户管理",
    "/webEdit": "网站设置",
    "/configList": "配置管理",
    "/navManage": "导航管理",
    "/emailConfig": "邮箱配置"
  };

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
      documentTitle: {
        immediate: true,
        handler(title) {
          if (!this.$common.isEmpty(title)) {
            document.title = title;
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
          }
        })
        .catch(() => {
        });

      const app = getCurrentInstance().appContext.app;
      ADMIN_COMPONENTS.forEach(component => {
        app.component(component.name, component);
      });
      Object.keys(ADMIN_ICONS).forEach(name => {
        app.component(name, ADMIN_ICONS[name]);
      });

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
