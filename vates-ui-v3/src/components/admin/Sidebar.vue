<template>
  <aside class="admin-sidebar">
    <component :is="brandUrl ? 'a' : 'router-link'"
               class="admin-brand"
               v-bind="brandAttrs"
               @click="$emit('navigate')">
      <span class="admin-brand-mark" :class="{ 'is-logo': showAvatarImage }">
        <img v-if="showAvatarImage" :src="siteAvatar" :alt="siteName" @error="avatarError = true">
        <span v-else>{{ siteInitial }}</span>
      </span>
      <span class="admin-brand-text">
        <strong>{{ siteName }}</strong>
        <small>ADMIN CONSOLE</small>
      </span>
    </component>

    <!-- 菜单筛选：仅桌面展开态显示，纯前端过滤，不改变菜单结构 -->
    <div v-if="!collapsed" class="admin-nav-filter">
      <el-input v-model="keyword"
                size="small"
                clearable
                placeholder="筛选菜单"
                aria-label="筛选菜单">
        <template #prefix>
          <el-icon><Search/></el-icon>
        </template>
      </el-input>
    </div>

    <nav class="admin-nav">
      <template v-for="group in visibleGroups" :key="group.title">
        <div class="admin-nav-group">{{ group.title }}</div>
        <router-link v-for="item in group.items"
                     :key="item.path"
                     :to="item.path"
                     class="admin-nav-item"
                     :class="{ active: isActive(item.path) }"
                     :title="collapsed ? item.title : ''"
                     @click="$emit('navigate')">
          <el-icon class="admin-nav-icon">
            <component :is="item.icon"/>
          </el-icon>
          <span class="admin-nav-label">{{ item.title }}</span>
        </router-link>
      </template>
      <div v-if="visibleGroups.length === 0" class="admin-nav-empty">
        没有匹配「{{ keyword }}」的菜单
      </div>
    </nav>

    <div class="admin-sidebar-footer">
      <span>© {{ year }} {{ siteName }}</span>
      <span>Admin Console v3</span>
    </div>
  </aside>
</template>

<script>
  import {
    resolveSiteAvatar,
    resolveSiteHomeUrl,
    resolveSiteInitial,
    resolveSiteName
  } from "../../utils/siteBrand";
  import { ADMIN_NAV_GROUPS, normalizeNavPath } from "../../assets/data/admin-nav";

  export default {
    name: "AppSidebar",
    props: {
      collapsed: {
        type: Boolean,
        default: false
      }
    },
    emits: ["navigate"],

    data() {
      return {
        year: new Date().getFullYear(),
        // 菜单筛选关键字
        keyword: "",
        // 品牌头像加载失败时回退首字母，避免出现空白块
        avatarError: false,
        // roles：可访问该菜单的角色等级（1 主理人 2 管理员 3 作者 4 普通用户 5 AI 站长）
        groups: ADMIN_NAV_GROUPS
      }
    },

    computed: {
      // 当前后台登录者的角色等级：站长固定 1 级，其余按 userType 归一化
      roleLevel() {
        const admin = this.$store.state.currentAdmin || {};
        if (admin.isBoss) {
          return 1;
        }
        // 与后端 resolveRole 兜底一致：站长固定 id=1 且 user_type=1 时按主理人处理，
        // 避免线上 boss-username 与用户名不一致时后台看不到「网站设置」
        const bossId = this.$constant && Number(this.$constant.userId);
        if (Number(admin.id) === bossId && Number(admin.userType) === 1) {
          return 1;
        }
        const type = Number(admin.userType);
        if (type === 5) {
          // AI 站长：独立等级，不走 1-4 的兼容归一化
          return 5;
        }
        if (type === 1) {
          return 2; // 兼容未迁移的旧管理员数据
        }
        return type >= 2 && type <= 4 ? type : 4;
      },

      // 品牌区全部取自后台站点配置，保存后 store 更新即可实时同步
      siteName() {
        return resolveSiteName(this.$store.state.webInfo);
      },

      // 品牌头像：与前台导航同源（后台「网站设置 → 头像」），不再读站点 LOGO
      siteAvatar() {
        return resolveSiteAvatar(this.$store.state.webInfo);
      },

      siteInitial() {
        return resolveSiteInitial(this.$store.state.webInfo);
      },

      showAvatarImage() {
        return Boolean(this.siteAvatar) && !this.avatarError;
      },

      // 站点链接配置了公网地址时，LOGO 作为外链在新标签打开；否则进后台仪表盘
      brandUrl() {
        return resolveSiteHomeUrl(this.$store.state.sysConfig);
      },

      brandAttrs() {
        if (this.brandUrl) {
          return {href: this.brandUrl, target: "_blank", rel: "noopener"};
        }
        return {to: "/welcome"};
      },

      // 当前激活的菜单路径（编辑页等子页面归一后归属到菜单）
      activePath() {
        return normalizeNavPath(this.$route.path);
      },

      visibleGroups() {
        const word = (this.keyword || "").trim();
        return this.groups
          .map(group => ({
            title: group.title,
            items: group.items.filter(item => {
              if (!item.roles.includes(this.roleLevel)) {
                return false;
              }
              return !word || item.title.indexOf(word) > -1 || group.title.indexOf(word) > -1;
            })
          }))
          .filter(group => group.items.length > 0);
      }
    },

    watch: {
      // 后台修改头像后重新尝试加载图片
      siteAvatar() {
        this.avatarError = false;
      },
      // 路由变化后清空筛选，避免从筛选态进入页面后菜单仍是过滤结果
      "$route.path"() {
        if (this.keyword) {
          this.keyword = "";
        }
      }
    },

    methods: {
      isActive(path) {
        return this.activePath === path;
      }
    }
  }
</script>
