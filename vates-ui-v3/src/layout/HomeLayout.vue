<template>
  <div>
    <!-- 网站灰度：到设定时间后整体去色，后台页面不受影响 -->
    <div v-if="siteGrayActive" class="site-gray-overlay" aria-hidden="true"></div>
    <!-- ============ 顶部导航：居中悬浮胶囊条（规格见 nav-ref/SPEC.md） ============ -->
    <header class="sn-scope sn-header" :class="{ 'is-scrolled': navScrolled }">
      <div class="sn-header__inner">
        <nav ref="barRef"
             class="sn-bar"
             aria-label="站点导航"
             @pointermove="onBarPointerMove"
             @pointerleave="onBarPointerLeave">
          <!-- 装饰层：顶部高光线 / 四角刻度 / 鼠标聚光 / 阅读进度 -->
          <div class="sn-decor" aria-hidden="true">
            <span class="sn-spot" :style="navSpotStyle"></span>
            <span class="sn-hairline"></span>
            <span class="sn-progress" :class="{ 'is-on': navProgress > 0 }">
              <i :style="{ transform: 'scaleX(' + navProgress + ')' }"></i>
            </span>
          </div>

          <!-- 1) 品牌：站点 LOGO（未配置时回退首字母）+ 站名两行 + 在线 chip -->
          <div class="sn-brand">
            <a class="sn-brand__link" href="/" aria-label="返回博客首页" @click.prevent="goNav('/')">
              <span class="sn-brand__avatar">
                <img v-if="brandAvatar && !avatarError"
                     :src="brandAvatar"
                     :srcset="$avatar.srcSet(brandAvatar, 40)"
                     sizes="40px"
                     :alt="siteName"
                     @error="avatarError = true">
                <span v-else class="sn-brand__initial">{{ siteInitial }}</span>
              </span>
              <span class="sn-brand__text">
                <span class="sn-brand__title">{{ siteName }}</span>
                <span class="sn-brand__sub">{{ brandHost }}</span>
              </span>
            </a>
          </div>

          <!-- 2) 主菜单胶囊：顺序与显隐由后台「导航管理」控制 -->
          <div v-if="!navCompact" ref="menuRef" class="sn-menu" @mouseleave="resetPill">
            <span ref="pillRef" class="sn-pill" :style="pillStyle" aria-hidden="true"></span>

            <div v-for="item in navMenuItems"
                 :key="item.key"
                 class="sn-cell"
                 :data-nav-cell="item.key"
                 @pointerenter="onCellEnter(item, $event)"
                 @pointerleave="onCellLeave(item, $event)"
                 @focusout="onCellFocusOut(item, $event)">
              <!-- 直达项 -->
              <a v-if="!item.children"
                 class="sn-item"
                 :class="{ 'is-active': navActiveKey === item.key }"
                 :href="item.href"
                 :aria-current="navActiveKey === item.key ? 'page' : undefined"
                 @click.prevent="goNav(item.href)"
                 @focus="movePill(cellOf(item.key))">
                <span class="sn-icon" v-html="icons[item.icon]"></span>
                <span class="sn-item__label">{{ item.label }}</span>
                <span v-if="navActiveKey === item.key" class="sn-item__marker" aria-hidden="true"></span>
              </a>

              <!-- 下拉项 -->
              <template v-else>
                <button type="button"
                        class="sn-item"
                        :class="{ 'is-active': navActiveKey === item.key, 'is-open': openKey === item.key }"
                        aria-haspopup="menu"
                        :aria-expanded="openKey === item.key"
                        @click="toggleMenu(item.key)"
                        @keydown="onTriggerKeydown(item, $event)"
                        @focus="movePill(cellOf(item.key))">
                  <span class="sn-icon" v-html="icons[item.icon]"></span>
                  <span class="sn-item__label">{{ item.label }}</span>
                  <span class="sn-icon sn-icon--chevron" v-html="icons['chevron-down']"></span>
                  <span v-if="navActiveKey === item.key" class="sn-item__marker" aria-hidden="true"></span>
                </button>

                <transition name="sn-pop">
                  <div v-if="openKey === item.key"
                       class="sn-panel-wrap"
                       :class="{ 'is-right': item.align === 'right' }">
                    <div class="sn-panel" role="menu" :aria-label="item.label" @keydown="onPanelKeydown(item, $event)">
                      <div class="sn-panel__list">
                        <a v-for="child in item.children"
                           :key="child.href"
                           class="sn-card"
                           role="menuitem"
                           :href="child.href || undefined"
                           @click.prevent="goNav(child.href)">
                          <span class="sn-card__icon">
                            <span class="sn-icon sn-icon--card" v-html="icons[child.icon]"></span>
                          </span>
                          <span class="sn-card__text">
                            <span class="sn-card__title">{{ child.label }}</span>
                          </span>
                        </a>
                      </div>
                    </div>
                  </div>
                </transition>
              </template>
            </div>
          </div>

          <!-- 3) 右侧控件：搜索 / 主题 / 后台 / 登录态 / 汉堡 -->
          <div class="sn-actions">
            <button ref="searchBtnRef"
                    type="button"
                    class="sn-icon-btn"
                    :class="{ 'is-on': searchOpen }"
                    aria-label="搜索文章"
                    title="搜索文章"
                    @click="toggleSearch()">
              <span class="sn-icon sn-icon--btn" v-html="icons.search"></span>
            </button>

            <ThemeToggle class="sn-icon-btn sn-theme-toggle"/>

            <!-- 管理员入口：与旧版一致，头像左侧的「后台」导航项；
                 窄屏（<1024）导航只保留品牌 / 搜索 / 主题 / 头像 / 汉堡，这里直接不渲染 -->
            <div v-if="adminLoggedIn && !navCompact" class="admin-entry" @click="goAdmin()">
              <div class="nav-pill">
                <svg class="admin-nav-icon" viewBox="0 0 1024 1024" aria-hidden="true" focusable="false">
                  <path fill="currentColor" d="M544 768v128h192a32 32 0 1 1 0 64H288a32 32 0 1 1 0-64h192V768H192A128 128 0 0 1 64 640V256a128 128 0 0 1 128-128h640a128 128 0 0 1 128 128v384a128 128 0 0 1-128 128zM192 192a64 64 0 0 0-64 64v384a64 64 0 0 0 64 64h640a64 64 0 0 0 64-64V256a64 64 0 0 0-64-64z"/>
                </svg>
                <span>后台</span>
              </div>
            </div>

            <!-- 登录区沿用旧版：未登录 40×40 圆形按钮；已登录 40px 头像 + 用户下拉卡片 -->
            <button v-if="$common.isEmpty($store.state.currentUser)"
                    type="button"
                    class="login-circle"
                    @click="$router.push({path: '/user'})">登录</button>

            <el-dropdown v-else
                         placement="bottom-end"
                         popper-class="nav-user-popper"
                         :show-arrow="false"
                         :hide-timeout="280"
                         :popper-options="navUserPopperOptions"
                         @visible-change="onAvatarCardVisibleChange">
              <span class="identity-v-wrap">
                <el-avatar ref="navAvatar" class="nav-avatar" :size="40" :src="userAvatar"
                           :src-set="$avatar.srcSet(userAvatar, 40)" :alt="userName + '的头像'" fit="inherit"></el-avatar>
              </span>

              <template #dropdown>
                <div class="nav-user-card">
                  <div class="nav-user-head">
                    <span class="identity-v-wrap nav-user-avatar-wrap">
                      <el-avatar class="nav-user-avatar" :size="64" :src="userAvatar"
                                 :src-set="$avatar.srcSet(userAvatar, 64)"></el-avatar>
                    </span>
                    <div class="nav-user-name">{{ userDisplayName }}</div>
                  </div>

                  <div class="nav-user-item" @click="$router.push({path: '/user'})">
                    <el-icon class="nav-user-icon"><User /></el-icon>
                    <span>个人中心</span>
                    <el-icon class="nav-user-arrow"><ArrowRight /></el-icon>
                  </div>

                  <div class="nav-user-divider"></div>

                  <div class="nav-user-item" @click="logout()">
                    <el-icon class="nav-user-icon"><SwitchButton /></el-icon>
                    <span>退出登录</span>
                  </div>
                </div>
              </template>
            </el-dropdown>

            <button v-if="navCompact"
                    ref="burgerRef"
                    type="button"
                    class="sn-burger"
                    :class="{ 'is-open': drawerOpen }"
                    aria-label="展开站点导航"
                    aria-controls="sn-drawer"
                    :aria-expanded="drawerOpen"
                    @click="toggleDrawer">
              <span class="sn-burger__line"></span>
              <span class="sn-burger__line"></span>
            </button>
          </div>

          <!-- 4) 站内搜索面板：输入标题关键词，回车检索 -->
          <transition name="sn-pop">
            <div v-if="searchOpen" ref="searchRef" class="sn-search" role="dialog" aria-label="站内搜索">
              <div class="sn-search__head">
                <span class="sn-search__title">// SEARCH</span>
                <span class="sn-search__hint">ESC 关闭</span>
              </div>
              <div class="sn-search__field">
                <input ref="searchInput"
                       v-model="searchKey"
                       type="search"
                       maxlength="32"
                       placeholder="搜索文章标题"
                       aria-label="搜索文章标题"
                       @keydown.enter.prevent="submitSearch"
                       @keydown.down.prevent="moveSearch(1)"
                       @keydown.up.prevent="moveSearch(-1)"
                       @keydown.esc.prevent="closeSearch">
                <button type="button" class="sn-search__go" @click="runSearch()">搜索</button>
              </div>
              <div v-if="searchLoading" class="sn-search__empty">正在检索…</div>
              <div v-else-if="searchDone && !searchResults.length" class="sn-search__empty">没有匹配的文章</div>
              <div v-else-if="searchResults.length" class="sn-search__list scroll-thin">
                <a v-for="(item, index) in searchResults"
                   :key="item.href"
                   class="sn-search__item"
                   :class="{ 'is-active': index === searchIndex }"
                   :href="item.href"
                   @mouseenter="searchIndex = index"
                   @click.prevent="goNav(item.href)">
                  <span class="sn-search__item-title">{{ item.title }}</span>
                  <span class="sn-search__item-desc">{{ item.desc }}</span>
                </a>
              </div>
            </div>
          </transition>
        </nav>
      </div>
    </header>

    <div id="main-container" :class="{ 'page-stage--instant': pageOpenInstant }">
      <router-view></router-view>
    </div>

    <!-- 全站悬浮 BGM 播放器：挂在 router-view 之外，切页不重建、不断音 -->
    <FloatingMusicPlayer />

    <!-- 返回顶部：独立于播放器，窄屏 /music 隐藏播放器时仍然保留 -->
    <BackToTop />

    <!-- ?login=1&redirect=/chat/ 触发的登录框：登录成功后整页跳回站内 redirect -->
    <LoginDialog v-model="loginDialogVisible" @success="onLoginSuccess" />

    <!-- 图片预览 -->
    <div id="outerImg">
      <div id="innerImg" style="position:absolute">
        <img id="bigImg" src=""/>
      </div>
    </div>

    <!-- ============ 移动端底部 Dock（<1024） ============ -->
    <div v-if="navCompact" class="sn-scope sn-dock">
      <div class="sn-dock__inner">
        <a v-for="item in dockItems"
           :key="item.key"
           class="sn-dock__item"
           :class="{ 'is-active': navActiveKey === item.key }"
           :href="item.href"
           :aria-current="navActiveKey === item.key ? 'page' : undefined"
           @click.prevent="goNav(item.href)">
          <span class="sn-icon sn-icon--dock" v-html="icons[item.icon]"></span>
          <span class="sn-dock__label">{{ item.label }}</span>
          <span v-if="navActiveKey === item.key" class="sn-dock__marker" aria-hidden="true"></span>
        </a>
      </div>
    </div>

    <!-- ============ 移动端左侧抽屉（遮罩 + 贴左面板） ============ -->
    <transition name="sn-drawer">
      <div v-if="drawerOpen"
           id="sn-drawer"
           ref="drawerRef"
           class="sn-scope sn-drawer"
           role="dialog"
           aria-modal="true"
           aria-label="站点导航"
           @keydown="onDrawerKeydown"
           @click.self="closeDrawer">
        <div class="sn-drawer__panel">
        <div class="sn-drawer__head">
          <!-- 封面图：站内默认背景图（与首页 / 音乐页同一张），铺满头部顶端 -->
          <div class="sn-drawer__cover" aria-hidden="true"></div>
          <button ref="drawerCloseRef" type="button" class="sn-drawer__close" aria-label="关闭导航" @click="closeDrawer">
            <span class="sn-icon" v-html="icons.x"></span>
          </button>
          <div class="sn-drawer__profile">
            <span class="sn-brand__avatar sn-drawer__avatar user-avatar">
              <img v-if="brandAvatar && !avatarError"
                   :src="brandAvatar"
                   :srcset="$avatar.srcSet(brandAvatar, 86)"
                   sizes="86px"
                   :alt="siteName"
                   @error="avatarError = true">
              <span v-else class="sn-brand__initial">{{ siteInitial }}</span>
            </span>
            <span class="sn-drawer__name">{{ siteName }}</span>
            <span v-if="siteSignature" class="sn-drawer__sign">{{ siteSignature }}</span>
            <div class="sn-drawer__social">
              <a v-if="siteLinks.qq" :href="siteLinks.qq" target="_blank" rel="noopener" title="QQ" aria-label="QQ">
                <i class="fa fa-qq"></i>
              </a>
              <a v-if="siteLinks.github" :href="siteLinks.github" target="_blank" rel="noopener" title="GitHub" aria-label="GitHub">
                <svg viewBox="0 0 16 16" fill="currentColor" aria-hidden="true">
                  <path d="M8 0C3.58 0 0 3.58 0 8c0 3.54 2.29 6.53 5.47 7.59.4.07.55-.17.55-.38 0-.19-.01-.82-.01-1.49-2.01.37-2.53-.49-2.69-.94-.09-.23-.48-.94-.82-1.13-.28-.15-.68-.52-.01-.53.63-.01 1.08.58 1.23.82.72 1.21 1.87.87 2.33.66.07-.52.28-.87.51-1.07-1.78-.2-3.64-.89-3.64-3.95 0-.87.31-1.59.82-2.15-.08-.2-.36-1.02.08-2.12 0 0 .67-.21 2.2.82.64-.18 1.32-.27 2-.27.68 0 1.36.09 2 .27 1.53-1.04 2.2-.82 2.2-.82.44 1.1.16 1.92.08 2.12.51.56.82 1.27.82 2.15 0 3.07-1.87 3.75-3.65 3.95.29.25.54.73.54 1.48 0 1.07-.01 1.93-.01 2.2 0 .21.15.46.55.38A8.013 8.013 0 0 0 16 8c0-4.42-3.58-8-8-8z"/>
                </svg>
              </a>
              <a v-if="siteLinks.gitee" :href="siteLinks.gitee" target="_blank" rel="noopener" title="Gitee" aria-label="Gitee">
                <svg viewBox="0 0 16 16" fill="currentColor" aria-hidden="true">
                  <path fill-rule="evenodd" d="M0 8a8 8 0 1 0 16 0a8 8 0 1 0-16 0ZM3.82 2.82H12.18A1 1 0 0 1 13.18 3.82V4.21A0.5 0.5 0 0 1 12.68 4.71H5.21A0.5 0.5 0 0 0 4.71 5.21V10.79A0.5 0.5 0 0 0 5.21 11.29H10.79A0.5 0.5 0 0 0 11.29 10.79V9.91A0.5 0.5 0 0 0 10.79 9.41H8.03A0.5 0.5 0 0 1 7.53 8.91V8.03A0.5 0.5 0 0 1 8.03 7.53H12.68A0.5 0.5 0 0 1 13.18 8.03V12.18A1 1 0 0 1 12.18 13.18H3.82A1 1 0 0 1 2.82 12.18V3.82A1 1 0 0 1 3.82 2.82Z"/>
                </svg>
              </a>
              <a v-if="siteLinks.email" :href="'mailto:' + siteLinks.email" title="邮箱" aria-label="邮箱">
                <i class="fa fa-envelope-o"></i>
              </a>
              <a v-if="siteLinks.bilibili" :href="siteLinks.bilibili" target="_blank" rel="noopener" title="Bilibili" aria-label="Bilibili">
                <svg viewBox="3 3 18 17" fill="currentColor" aria-hidden="true">
                  <path d="M7.2 3.2 9 5h6l1.8-1.8 1.4 1.4L17 6h1.5A2.5 2.5 0 0 1 21 8.5v9A2.5 2.5 0 0 1 18.5 20h-13A2.5 2.5 0 0 1 3 17.5v-9A2.5 2.5 0 0 1 5.5 6H7L5.8 4.6l1.4-1.4zM5.5 8a.5.5 0 0 0-.5.5v9c0 .28.22.5.5.5h13a.5.5 0 0 0 .5-.5v-9a.5.5 0 0 0-.5-.5h-13z"/>
                  <circle cx="9" cy="12" r="1.2"/>
                  <circle cx="15" cy="12" r="1.2"/>
                </svg>
              </a>
            </div>
          </div>
        </div>

        <div class="sn-drawer__list scroll-thin">
          <div v-for="item in navMenuItems" :key="item.key" class="sn-drawer__group">
            <a v-if="!item.children"
               class="sn-drawer__item"
               :class="{ 'is-active': navActiveKey === item.key }"
               :href="item.href"
               :aria-current="navActiveKey === item.key ? 'page' : undefined"
               @click.prevent="goNav(item.href)">
              <span class="sn-icon sn-icon--drawer" v-html="icons[item.icon]"></span>
              <span class="sn-drawer__label">{{ item.label }}</span>
            </a>

            <template v-else>
              <button type="button"
                      class="sn-drawer__item"
                      :class="{ 'is-active': navActiveKey === item.key }"
                      :aria-expanded="drawerGroup === item.key"
                      @click="toggleDrawerGroup(item.key)">
                <span class="sn-icon sn-icon--drawer" v-html="icons[item.icon]"></span>
                <span class="sn-drawer__label">{{ item.label }}</span>
                <span class="sn-icon sn-icon--drawer-caret"
                      :class="{ 'is-open': drawerGroup === item.key }"
                      v-html="icons['chevron-down']"></span>
              </button>

              <div v-if="drawerGroup === item.key" class="sn-drawer__sub">
                <a v-for="child in drawerChildren(item)"
                   :key="child.href"
                   class="sn-drawer__sublink"
                   :href="child.href"
                   @click.prevent="goNav(child.href)">
                  <span class="sn-icon" v-html="icons[child.icon]"></span>
                  {{ child.label }}
                </a>
              </div>
            </template>
          </div>

          <!-- 后台入口：仅管理员登录后显示，与桌面「后台」导航项一致 -->
          <button v-if="adminLoggedIn" type="button" class="sn-drawer__item" @click="goAdmin()">
            <svg class="admin-nav-icon sn-icon--drawer" viewBox="0 0 1024 1024" aria-hidden="true" focusable="false">
              <path fill="currentColor" d="M544 768v128h192a32 32 0 1 1 0 64H288a32 32 0 1 1 0-64h192V768H192A128 128 0 0 1 64 640V256a128 128 0 0 1 128-128h640a128 128 0 0 1 128 128v384a128 128 0 0 1-128 128zM192 192a64 64 0 0 0-64 64v384a64 64 0 0 0 64 64h640a64 64 0 0 0 64-64V256a64 64 0 0 0-64-64z"/>
            </svg>
            <span class="sn-drawer__label">后台</span>
          </button>
        </div>

        <div class="sn-drawer__foot">
          <button type="button" class="sn-drawer__btn" @click="goNav('/')">
            <span class="sn-icon" v-html="icons.house"></span>
            回到首页
          </button>

          <!-- 登录区与桌面胶囊保持一致：未登录为 40×40 圆形按钮，已登录为 40px 头像 -->
          <button v-if="$common.isEmpty($store.state.currentUser)"
                  type="button"
                  class="sn-drawer__circle"
                  aria-label="登录"
                  @click="goNav('/user')">
            <span class="login-circle">登录</span>
          </button>
          <button v-else type="button" class="sn-drawer__btn" @click="goNav('/user')">
            <el-avatar class="nav-avatar sn-drawer__user-avatar" :size="40" :src="userAvatar"
                       :src-set="$avatar.srcSet(userAvatar, 40)" :alt="userName + '的头像'" fit="inherit"></el-avatar>
            个人中心
          </button>
          <button v-if="!$common.isEmpty($store.state.currentUser)"
                  type="button"
                  class="sn-drawer__btn"
                  @click="logoutFromDrawer()">
            <span class="sn-icon" v-html="icons['log-out']"></span>
            退出登录
          </button>

          <!-- 站点标识条：图标 + 域名 · 站点描述，贴在抽屉最下沿 -->
          <div class="sn-drawer__badge">
            <svg class="sn-drawer__badge-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor"
                 stroke-width="2" stroke-linecap="round" aria-hidden="true">
              <path d="M8 19 13 5"/>
              <path d="M14.4 19 19.4 5"/>
            </svg>
            <span class="sn-drawer__badge-text">{{ siteBadgeText }}</span>
          </div>
        </div>
        </div>
      </div>
    </transition>
  </div>
</template>

<script>
  import { allowAdminEntry, clearAdminEntry } from '../utils/adminEntry'
  import { pageOpenState } from '../utils/pageOpen'
  import { fetchWebInfo } from '../utils/siteInfo'
  import { afterFirstPaint } from '../utils/afterPaint'
  import { applyDocumentMeta, applyFavicon } from '../utils/pageMeta'
  import { mergeNavConfig } from '../utils/navOrder'
  import LoginDialog from '../components/common/LoginDialog.vue'
  import ThemeToggle from '../components/common/ThemeToggle.vue'
  import FloatingMusicPlayer from '../components/common/FloatingMusicPlayer.vue'
  import BackToTop from '../components/common/BackToTop.vue'
  import { ArrowRight, SwitchButton, User } from '@element-plus/icons-vue'

  /* ============================================================
   * 导航栏目：与真实路由一一对应（规格 nav-ref/SPEC.md §6）
   * key 与后台「导航管理」的 navConfig 键保持一致（article/dynamic 为历史键名）
   * ============================================================ */
  const NAV_MENU = {
    home: {key: 'home', label: '主页', icon: 'house', href: '/'},
    article: {
      key: 'posts',
      label: '文章',
      icon: 'file-text',
      href: '/sort',
      children: [
        {label: '文章列表', href: '/sort', icon: 'layers'},
        {label: '分类', href: '/categories', icon: 'folder'},
        {label: '标签', href: '/tags', icon: 'tag'},
        {label: '知识图谱', href: '/graph', icon: 'graph'},
        {label: '时光归档', href: '/archive', icon: 'archive'},
        // TODO: RSS / Atom 的 href 待线上原站实测确认（原站是独立页面，不是直链 xml），
        //       确认前 href 留空占位，点击不跳转；桌面下拉展示、手机抽屉仍只显示上面 5 项。
        {label: 'RSS', href: '', icon: 'rss'},
        {label: 'Atom', href: '', icon: 'atom'}
      ],
    },
    social: {
      key: 'social',
      label: '社交',
      icon: 'users',
      href: '/message',
      children: [
        {label: '友链', href: '/favorite', icon: 'link'},
        {label: '朋友圈', href: '/moments', icon: 'message'},
        {label: '留言', href: '/message', icon: 'mail'},
        {label: '留言墙', href: '/wall', icon: 'grid'}
      ],
    },
    music: {key: 'music', label: '音乐', icon: 'music', href: '/music'},
    chat: {key: 'chat', label: '茶室', icon: 'coffee', href: '/chat/'},
    dynamic: {
      key: 'me',
      label: '我的',
      icon: 'user',
      href: '/user',
      children: [
        {label: '随笔', href: '/jotting', icon: 'pen'},
        {label: '相册', href: '/travel', icon: 'images'},
        {label: '哔哩哔哩', href: '/anime', icon: 'clapper'},
        {label: '我的设备', href: '/devices', icon: 'drive'}
      ],
    },
    about: {
      key: 'about',
      label: '关于',
      icon: 'info',
      href: '/about',
      children: [
        {label: '关于我', href: '/about', icon: 'info'},
        {label: '打赏', href: '/sponsor', icon: 'heart'},
        {label: '站点统计', href: '/analytics', icon: 'chart'},
        {label: '博客日志', href: '/blog-log', icon: 'file-text'}
      ]
    }
  }

  // 移动端 Dock：四个高频入口 + 「更多」抽屉
  const DOCK_ITEMS = [
    {key: 'home', label: '主页', icon: 'house', href: '/'},
    {key: 'posts', label: '文章', icon: 'file-text', href: '/sort'},
    {key: 'music', label: '音乐', icon: 'music', href: '/music'},
    {key: 'chat', label: '茶室', icon: 'coffee', href: '/chat/'},
    {key: 'me', label: '我的', icon: 'user', href: '/user'}
  ]

  // 栏目 key → 当前路由归属（文章详情、分类/标签详情都归到对应栏目）
  const NAV_MATCH = {
    home: ['/'],
    posts: ['/sort', '/categories', '/tags', '/graph', '/archive', '/article', '/rss', '/atom'],
    social: ['/favorite', '/moments', '/message', '/wall'],
    music: ['/music', '/musicList'],
    chat: ['/chat'],
    me: ['/user', '/jotting', '/travel', '/anime', '/devices'],
    about: ['/about', '/sponsor', '/analytics', '/blog-log', '/changelog']
  }

  /* ---------------- 图标（lucide 路径，内联 SVG，无外部依赖） ---------------- */
  const icon = (paths) =>
    `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">${paths}</svg>`

  const NAV_ICONS = {
    house: icon('<path d="M3 9.6 12 3l9 6.6V20a1 1 0 0 1-1 1h-5v-6H9v6H4a1 1 0 0 1-1-1z"/>'),
    'file-text': icon(
      '<path d="M14 3H7a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h10a2 2 0 0 0 2-2V8z"/><path d="M14 3v5h5"/><path d="M9 13h6M9 17h6"/>'
    ),
    users: icon(
      '<path d="M16 20v-1.4a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4V20"/><circle cx="9" cy="7" r="3.2"/><path d="M22 20v-1.4a4 4 0 0 0-3-3.8"/><path d="M16.5 4.3a3.2 3.2 0 0 1 0 5.5"/>'
    ),
    music: icon('<circle cx="7.5" cy="18" r="2.8"/><path d="M10.3 18V5l10-2v13"/><circle cx="17.5" cy="16" r="2.8"/>'),
    coffee: icon(
      '<path d="M4 8h13v5.5a5 5 0 0 1-5 5H9a5 5 0 0 1-5-5z"/><path d="M17 9.2h1.8a2.8 2.8 0 0 1 0 5.6H17"/><path d="M4 22h13"/>'
    ),
    user: icon('<circle cx="12" cy="8" r="3.6"/><path d="M4.5 20a7.5 7.5 0 0 1 15 0"/>'),
    info: icon('<circle cx="12" cy="12" r="9"/><path d="M12 11.5v5"/><path d="M12 8h.01"/>'),
    compass: icon('<circle cx="12" cy="12" r="9"/><path d="m15.6 8.4-2 5.2-5.2 2 2-5.2z"/>'),
    'chevron-down': icon('<path d="m6 9.5 6 6 6-6"/>'),
    layers: icon('<path d="m12 3 9 5-9 5-9-5z"/><path d="m3 13 9 5 9-5"/>'),
    folder: icon('<path d="M3 7a2 2 0 0 1 2-2h4l2 2h8a2 2 0 0 1 2 2v9a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z"/>'),
    tag: icon(
      '<path d="M20.6 13.4 13.4 20.6a2 2 0 0 1-2.8 0l-7.2-7.2a2 2 0 0 1-.6-1.4V4a1 1 0 0 1 1-1h8a2 2 0 0 1 1.4.6l7.4 7.4a2 2 0 0 1 0 2.8z"/><circle cx="7.5" cy="7.5" r="1.4"/>'
    ),
    graph: icon(
      '<circle cx="18" cy="5" r="2.6"/><circle cx="6" cy="12" r="2.6"/><circle cx="18" cy="19" r="2.6"/><path d="m8.3 10.8 7.4-4.3M8.3 13.2l7.4 4.3"/>'
    ),
    archive: icon(
      '<rect x="3" y="4" width="18" height="4" rx="1.2"/><path d="M5 8v11a1 1 0 0 0 1 1h12a1 1 0 0 0 1-1V8"/><path d="M10 12h4"/>'
    ),
    rss: icon('<circle cx="6" cy="18" r="2.2"/><path d="M4 11.6a8.4 8.4 0 0 1 8.4 8.4"/><path d="M4 5a15 15 0 0 1 15 15"/>'),
    atom: icon(
      '<ellipse cx="12" cy="12" rx="9.2" ry="3.9"/><ellipse cx="12" cy="12" rx="9.2" ry="3.9" transform="rotate(60 12 12)"/><ellipse cx="12" cy="12" rx="9.2" ry="3.9" transform="rotate(120 12 12)"/><circle cx="12" cy="12" r="1.8" fill="currentColor" stroke="none"/>'
    ),
    link: icon(
      '<path d="m9.5 14.5 5-5"/><path d="M11 6.5 12.8 4.7a3.8 3.8 0 0 1 5.4 5.4l-1.8 1.8"/><path d="M13 17.5l-1.8 1.8a3.8 3.8 0 0 1-5.4-5.4l1.8-1.8"/>'
    ),
    message: icon('<path d="M21 11.6a8 8 0 0 1-8 8H7l-4 2.4v-5.6a8 8 0 0 1 8-12.8 8 8 0 0 1 10 8z"/>'),
    mail: icon('<rect x="3" y="5" width="18" height="14" rx="2.4"/><path d="m4 7 8 6 8-6"/>'),
    grid: icon(
      '<rect x="4" y="4" width="6.4" height="6.4" rx="1.6"/><rect x="13.6" y="4" width="6.4" height="6.4" rx="1.6"/><rect x="4" y="13.6" width="6.4" height="6.4" rx="1.6"/><rect x="13.6" y="13.6" width="6.4" height="6.4" rx="1.6"/>'
    ),
    pen: icon('<path d="M12 20h9"/><path d="M16.5 3.5a2.1 2.1 0 0 1 3 3L7 19l-4 1 1-4z"/>'),
    images: icon(
      '<rect x="3" y="3" width="18" height="18" rx="3"/><circle cx="8.5" cy="8.5" r="1.6"/><path d="m21 15-4.5-4.5L8 19"/>'
    ),
    clapper: icon('<path d="M3 9h18v9a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z"/><path d="m3 9 2.2-4h4L7 9l3.8-4h4L13 9l3.8-4h3l-1.6 4"/>'),
    drive: icon(
      '<rect x="3" y="5" width="18" height="6" rx="2"/><rect x="3" y="13" width="18" height="6" rx="2"/><path d="M7 8h.01M7 16h.01"/>'
    ),
    heart: icon('<path d="M12 20.3s-7.5-4.9-7.5-10A4.3 4.3 0 0 1 12 7.4a4.3 4.3 0 0 1 7.5 2.9c0 5.1-7.5 10-7.5 10z"/>'),
    chart: icon('<path d="M4 20V10M10 20V5M16 20v-6M22 20H2"/>'),
    history: icon('<path d="M3 12a9 9 0 1 0 3-6.7L3 8"/><path d="M3 3v5h5"/><path d="M12 8v4l3 2"/>'),
    x: icon('<path d="M6 6 18 18M18 6 6 18"/>'),
    search: icon('<circle cx="11" cy="11" r="7"/><path d="m20.5 20.5-4.4-4.4"/>'),
    shield: icon('<path d="M12 3 5 6v5.4c0 4.3 2.9 7.6 7 9.6 4.1-2 7-5.3 7-9.6V6z"/><path d="m9.4 12 1.9 1.9 3.4-3.6"/>'),
    'log-in': icon('<path d="M14 4h4a2 2 0 0 1 2 2v12a2 2 0 0 1-2 2h-4"/><path d="M10 8l4 4-4 4"/><path d="M14 12H3"/>'),
    'log-out': icon('<path d="M10 4H6a2 2 0 0 0-2 2v12a2 2 0 0 0 2 2h4"/><path d="m17 8-4 4 4 4"/><path d="M13 12h8"/>')
  }

  export default {
    name: 'HomeLayout',
    components: {
      FloatingMusicPlayer,
      BackToTop,
      LoginDialog,
      ThemeToggle
    },
    data() {
      return {
        grayNow: Date.now(),
        // ?login=1 触发的登录框与登录后要回跳的站内地址
        loginDialogVisible: false,
        loginRedirect: '',
        // 登录成功准备整页回跳时置位：此时不再清理 query，避免打断跳转
        loginRedirecting: false,
        // 滚动压缩（60 → 52）、底部阅读进度与鼠标聚光
        navScrolled: false,
        navProgress: 0,
        navSpot: {x: 0, y: 0, on: false},
        // <1024 切换为「压缩顶栏 + 底部 Dock + 全屏抽屉」
        navCompact: typeof window !== 'undefined' && window.matchMedia('(max-width: 1023px)').matches,
        // 桌面下拉当前展开的栏目 key
        openKey: '',
        // 滑动高亮胶囊（transform + width 由 JS 驱动）
        pillStyle: {width: '0px', transform: 'translate3d(0px, 0, 0)', opacity: 0},
        // 移动端抽屉与分组展开
        drawerOpen: false,
        drawerGroup: '',
        // 站内搜索面板
        searchOpen: false,
        searchKey: '',
        searchResults: [],
        // 结果对应的关键字：回车时只有结果与当前输入一致才直接打开
        searchKeyDone: '',
        // 键盘高亮的下标（上下键移动，回车打开）
        searchIndex: 0,
        searchDebounce: null,
        searchLoading: false,
        searchDone: false,
        // 品牌头像加载失败时回退站名首字，避免出现破图
        avatarError: false,
        navMobileQuery: null,
        navResizeObserver: null,
        // 导航头像 30px 居中在 60px 条内，底边约 57px；offset 32 让卡片顶边稳定落在条体下方
        navUserPopperOptions: {
          modifiers: [{ name: 'offset', options: { offset: [0, 32] } }]
        }
      }
    },
    mounted() {
      window.addEventListener('scroll', this.onNavScroll, {passive: true})
      this.onNavScroll()
      // 支持 /?login=1&redirect=/chat/ 直接弹登录框
      this.maybeShowLoginDialog()
      // 记录首次进入的页面访问（首帧后由 created 里的 afterFirstPaint 触发）
      // 定时刷新当前时间，使灰度在设定时间点自动生效
      this.grayTimer = setInterval(() => {
        this.grayNow = Date.now()
      }, 30000)

      // 断点：<1024 走压缩顶栏 + Dock + 抽屉
      this.navMobileQuery = window.matchMedia('(max-width: 1023px)')
      this.navCompact = this.navMobileQuery.matches
      this.navMobileQuery.addEventListener('change', this.onNavBreakpointChange)
      this.syncDockClass(this.navCompact)

      document.addEventListener('pointerdown', this.onDocumentPointerDown)
      document.addEventListener('keydown', this.onDocumentKeydown)

      this.$nextTick(() => this.settlePill(false))
      // 窄屏导航不渲染 menuRef，ref 可能为空或不是元素：先判断再 observe，避免控制台报错
      if ('ResizeObserver' in window && this.$refs.menuRef instanceof Element) {
        this.navResizeObserver = new ResizeObserver(() => this.settlePill(false))
        this.navResizeObserver.observe(this.$refs.menuRef)
      }
      if (document.fonts && document.fonts.ready) {
        document.fonts.ready.then(() => this.settlePill(false))
      }
    },
    unmounted() {
      window.removeEventListener('scroll', this.onNavScroll)
      clearInterval(this.grayTimer)
      if (this.searchDebounce) {
        clearTimeout(this.searchDebounce)
        this.searchDebounce = null
      }
      document.removeEventListener('pointerdown', this.onDocumentPointerDown)
      document.removeEventListener('keydown', this.onDocumentKeydown)
      if (this.navMobileQuery) {
        this.navMobileQuery.removeEventListener('change', this.onNavBreakpointChange)
      }
      if (this.navResizeObserver) {
        this.navResizeObserver.disconnect()
      }
      document.body.classList.remove('sn-dock-on')
      document.documentElement.classList.remove('site-hide-scrollbar')
      document.body.style.overflow = ''
      // 离开公开页时清除光环类，避免后台等页面残留动画
      document.documentElement.classList.remove('avatar-glow')
    },
    watch: {
      // 输入即检索（260ms 防抖）：结果先在面板里就绪，回车才能直接打开高亮项
      searchKey(value) {
        if (this.searchDebounce) {
          clearTimeout(this.searchDebounce)
          this.searchDebounce = null
        }
        const key = String(value || '').trim()
        if (!key) {
          this.searchResults = []
          this.searchKeyDone = ''
          this.searchIndex = 0
          this.searchDone = false
          return
        }
        this.searchDebounce = setTimeout(() => {
          this.searchDebounce = null
          this.runSearch()
        }, 260)
      },
      // 关闭/取消登录框：带合法 redirect 时回跳目标页，否则只清掉 login、redirect
      loginDialogVisible(value) {
        if (value || this.loginRedirecting) {
          return
        }
        if (this.loginRedirect) {
          this.loginRedirecting = true
          window.location.replace(this.loginRedirect)
          return
        }
        this.stripLoginQuery()
      },
      // ?login=1 在 SPA 内跳转时也要生效
      '$route.query.login'() {
        this.maybeShowLoginDialog()
      },
      // 前台路由切换时上报一次访问（站点统计的页面排行、设备与来源依赖该数据）
      '$route.path'() {
        this.reportVisit()
        // 路由标题优先：路由解析完成后按当前路由重写标题与描述，
        // 避免站点信息返回时把「页面名 · 站点名」覆盖成站点名
        applyDocumentMeta(this.$route, this.$store.state.webInfo)
        // 切页后收起浮层，并把滑动胶囊移到新路由对应的栏目
        this.openKey = ''
        this.closeSearch()
        this.$nextTick(() => this.movePill(this.cellOf(this.navActiveKey), true))
      },
      // 导航配置（后台显隐 / 排序）变化后重新贴合胶囊
      navMenuItems() {
        this.$nextTick(() => this.settlePill(false))
      },
      // 品牌头像地址变更后重新尝试加载图片；favicon 跟随头像（含 localStorage 旧值刷新为新值）
      brandAvatar() {
        this.avatarError = false
        applyFavicon(this.$store.state.webInfo)
      },
      // 头像呼吸光环：后台开关默认关闭，只有开启时才在 html 上挂类
      avatarGlowEnabled: {
        immediate: true,
        handler(enabled) {
          document.documentElement.classList.toggle('avatar-glow', !!enabled)
        }
      },
      // 浏览器标签标题：后台可单独配置（web_info.tab_title），
      // 变化时按当前路由重拼「页面名 · 标签页标题」，路由切换由 router.afterEach 统一处理
      documentTitle: {
        immediate: true,
        handler(title) {
          if (!this.$common.isEmpty(title)) {
            applyDocumentMeta(this.$route, this.$store.state.webInfo)
          }
        }
      },
    },
    created() {
      // 前台页面级滚动条整体隐藏（滚轮 / 触控仍可滚动）；/admin 与内部滚动区保留自己的滚动条
      document.documentElement.classList.add('site-hide-scrollbar')
      this.getWebInfo()
      this.getSysConfig()
      this.getSortInfo()
      // 非首屏必需：站长信息与访问上报让位给首帧，先保证导航与底色尽快可用
      afterFirstPaint(() => {
        this.getBossInfo()
        this.reportVisit()
      })
    },
    computed: {
      // 本次导航是否跳过页面级入场动画（回退/前进、同页锚点）
      pageOpenInstant() {
        return pageOpenState.instant
      },
      // 导航项：默认顺序为骨架，叠加后台「导航管理」保存的显隐与顺序；
      // 保存配置里缺失的新键（如后加的音乐、茶室）按默认位置插入，不再追加到末尾
      navItems() {
        const meta = [
          {key: "home", title: "主页"},
          {key: "article", title: "文章"},
          {key: "social", title: "社交"},
          {key: "music", title: "音乐"},
          {key: "chat", title: "茶室"},
          {key: "dynamic", title: "我的"},
          {key: "about", title: "关于"}
        ];
        let saved = [];
        const raw = this.$store.state.sysConfig.navConfig;
        if (!this.$common.isEmpty(raw)) {
          try {
            const parsed = JSON.parse(raw);
            if (Array.isArray(parsed)) {
              saved = parsed;
            }
          } catch (e) {
            // 配置格式异常时回落到默认导航，不影响前台展示
          }
        }
        const merged = mergeNavConfig(meta.map((item) => item.key), saved);
        const titleMap = {};
        meta.forEach((item) => {
          titleMap[item.key] = item.title;
        });
        return merged.keys.map((key) => {
          return {
            key: key,
            title: titleMap[key] || key,
            visible: merged.visible[key] !== false
          };
        });
      },
      visibleNavKeys() {
        return this.navItems.filter((item) => item.visible).map((item) => item.key);
      },
      // 网站灰度：仅首页生效；到设定日期（当天 0 点）后自动变灰
      siteGrayActive() {
        if (this.$route.path !== "/") {
          return false;
        }
        const raw = this.$store.state.sysConfig.grayMode;
        if (this.$common.isEmpty(raw)) {
          return false;
        }
        let config;
        try {
          config = JSON.parse(raw);
        } catch (e) {
          return false;
        }
        if (!config.enabled) {
          return false;
        }
        let dates = [];
        if (Array.isArray(config.dates)) {
          // 保存的是「月-日」，每年循环生效
          dates = config.dates.map((date) => String(date).slice(-5));
        } else if (config.startTime) {
          // 兼容旧版单日期配置
          dates = [String(config.startTime).slice(-5)];
        }
        // 未设置日期时，开启开关即立即灰度
        if (!dates.length) {
          return true;
        }
        const now = new Date(this.grayNow);
        const pad = (value) => (value < 10 ? "0" + value : "" + value);
        const today = pad(now.getMonth() + 1) + "-" + pad(now.getDate());
        return dates.indexOf(today) > -1;
      },
      // 头像呼吸光环开关（sys_config.avatarGlowEnabled）：缺省/关闭时为 false
      avatarGlowEnabled() {
        const raw = this.$store.state.sysConfig.avatarGlowEnabled
        return raw === '1' || raw === 'true' || raw === true
      },
      toolbar() {
        return this.$store.state.toolbar
      },
      // 导航图标（内联 SVG 字符串，静态常量，不做响应式包装）
      icons() {
        return NAV_ICONS
      },
      // 栏目：按后台「导航管理」的显隐与顺序渲染，键映射到 NAV_MENU
      navMenuItems() {
        return this.visibleNavKeys
          .map((key) => NAV_MENU[key])
          .filter((item) => !!item)
      },
      dockItems() {
        return DOCK_ITEMS
      },
      // 当前路由归属的栏目 key（文章详情、分类/标签详情都归到所属栏目）
      navActiveKey() {
        const path = this.$route.path || '/'
        const items = this.navMenuItems
        for (let i = 0; i < items.length; i += 1) {
          const prefixes = NAV_MATCH[items[i].key] || [items[i].href]
          const hit = prefixes.some((prefix) => {
            if (prefix === '/') {
              return path === '/'
            }
            return path === prefix || path.indexOf(prefix + '/') === 0
          })
          if (hit) {
            return items[i].key
          }
        }
        return ''
      },
      // 品牌副行：当前访问域名，去 www 前缀并转小写；localhost / IP 按实际显示
      brandHost() {
        const host = (typeof window !== 'undefined' && window.location.hostname) || ''
        return host.replace(/^www\./i, '').toLowerCase()
      },
      // 未配置站点头像时品牌位显示站名首字
      siteInitial() {
        return String(this.siteName || 'V').slice(0, 1).toUpperCase()
      },
      // 鼠标聚光：坐标按条体左上角为原点
      navSpotStyle() {
        return {
          '--sn-x': this.navSpot.x + 'px',
          '--sn-y': this.navSpot.y + 'px',
          opacity: this.navSpot.on ? 1 : 0
        }
      },
      // 导航头像：只取当前登录用户自己的头像，缺失时由 el-avatar 展示普通默认占位，
      // 不再回退站点/站长头像
      userAvatar() {
        const user = this.$store.state.currentUser
        if (!this.$common.isEmpty(user) && !this.$common.isEmpty(user.avatar)) {
          return user.avatar
        }
        return ''
      },
      // 导航里代表当前登录用户（头像 alt 等）
      userName() {
        const user = this.$store.state.currentUser
        return this.$common.isEmpty(user.username) ? '用户' : user.username
      },
      // 浏览器标签页标题：独立配置 tabTitle → 站点名称 webName → 通用名
      documentTitle() {
        const info = this.$store.state.webInfo || {}
        if (!this.$common.isEmpty(info.tabTitle)) {
          return info.tabTitle
        }
        if (!this.$common.isEmpty(info.webName)) {
          return info.webName
        }
        return 'Vates'
      },
      // 导航标题：只取站点字段（网站名称 webName，缺失退回网站标题 webTitle，再退回通用名称）
      siteName() {
        const info = this.$store.state.webInfo || {}
        if (!this.$common.isEmpty(info.webName)) {
          return info.webName
        }
        const title = Array.isArray(info.webTitle) ? info.webTitle.join('') : info.webTitle
        return this.$common.isEmpty(title) ? 'Vates' : title
      },
      // 品牌头像：用后台「网站设置 → 站点头像」（web_info.avatar），
      // 未配置时模板回退站名首字；不再使用站点 LOGO 与文字字标。
      brandAvatar() {
        const info = this.$store.state.webInfo || {}
        return this.$common.isEmpty(info.avatar) ? '' : String(info.avatar).trim()
      },
      // 抽屉底部标识条文案：正式域名 + 短描述，保证单行不省略
      siteBadgeText() {
        const info = this.$store.state.webInfo || {}
        const raw = String(info.webUrl || info.siteUrl || info.domain || 'jsnws.com')
        const bare = raw.replace(/^https?:\/\//i, '').replace(/\/.*$/, '').replace(/^www\./i, '')
        // 首字母大写、其余小写（参考站写法 Rainzt.cn → 我们 Jsnws.com）
        const host = bare.charAt(0).toUpperCase() + bare.slice(1).toLowerCase()
        const shortDesc = String(info.description || '').trim() || '开发、写作与记录'
        return host + ' · ' + shortDesc
      },
      // 抽屉头部的「一行签名」：优先签名 / 简介，其次站点点位文案（页脚那句话）
      siteSignature() {
        const info = this.$store.state.webInfo || {}
        const text = info.signature || info.introduction || info.footer || ''
        return this.$common.isEmpty(text) ? '' : String(text).trim()
      },
      // 抽屉头部的社交图标：与页脚、侧边个人卡同一批字段
      siteLinks() {
        const info = this.$store.state.webInfo || {}
        return {
          qq: info.qq || '',
          github: info.github || '',
          gitee: info.gitee || '',
          email: info.email || '',
          bilibili: info.bilibili || ''
        }
      },
      // 下拉卡片里代表当前登录用户：优先昵称，没有昵称时回退账号，不能沿用站长名称
      userDisplayName() {
        const user = this.$store.state.currentUser || {}
        if (!this.$common.isEmpty(user.nickname)) {
          return user.nickname
        }
        if (!this.$common.isEmpty(user.username)) {
          return user.username
        }
        return '用户'
      },
      // 后台入口判断：仅管理员可见，既要有管理员信息，也要有本地 adminToken
      adminLoggedIn() {
        return !this.$common.isEmpty(this.$store.state.currentAdmin) && Boolean(localStorage.getItem('adminToken'))
      }
    },
    methods: {
      /** 只接受站内绝对路径的 redirect，挡住 //evil.com 这类协议相对地址 */
      safeRedirectPath(value) {
        const raw = String(value || '').trim()
        if (!raw || raw.charAt(0) !== '/' || raw.slice(0, 2) === '//') {
          return ''
        }
        try {
          const url = new URL(raw, window.location.origin)
          if (url.origin !== window.location.origin) {
            return ''
          }
          return url.pathname + url.search + url.hash
        } catch (e) {
          return ''
        }
      },

      /** /?login=1[&redirect=站内路径]：已有登录态直接回跳，否则弹登录框 */
      maybeShowLoginDialog() {
        const query = this.$route.query || {}
        if (String(query.login) !== '1') {
          return
        }
        const redirect = this.safeRedirectPath(query.redirect)
        if (!this.$common.isEmpty(this.$store.state.currentUser)) {
          if (redirect) {
            window.location.replace(redirect)
          } else {
            this.stripLoginQuery()
          }
          return
        }
        this.loginRedirect = redirect
        this.loginDialogVisible = true
      },

      /** 去掉 query 里的 login/redirect，避免关闭弹窗后刷新又弹 */
      stripLoginQuery() {
        const query = Object.assign({}, this.$route.query)
        delete query.login
        delete query.redirect
        this.$router.replace({path: this.$route.path, query: query}).catch(() => {})
      },

      onLoginSuccess() {
        if (this.loginRedirect) {
          this.loginRedirecting = true
          window.location.replace(this.loginRedirect)
          return
        }
        this.stripLoginQuery()
      },

      /* ---------------- 导航：滚动压缩 / 阅读进度 / 鼠标聚光 ---------------- */
      onNavScroll() {
        const root = document.documentElement
        const y = window.scrollY || root.scrollTop || 0
        this.navScrolled = y > 4
        const max = root.scrollHeight - window.innerHeight
        this.navProgress = max > 0 ? Math.min(1, Math.max(0, y / max)) : 0
      },

      onBarPointerMove(event) {
        if (event.pointerType && event.pointerType !== 'mouse') {
          return
        }
        const bar = this.$refs.barRef
        if (!bar) {
          return
        }
        const rect = bar.getBoundingClientRect()
        this.navSpot = {x: event.clientX - rect.left, y: event.clientY - rect.top, on: true}
      },

      onBarPointerLeave() {
        this.navSpot = Object.assign({}, this.navSpot, {on: false})
      },

      /* ---------------- 导航：滑动高亮胶囊 ---------------- */
      cellOf(key) {
        if (!this.$refs.menuRef || !key) {
          return null
        }
        return this.$refs.menuRef.querySelector('[data-nav-cell="' + key + '"]')
      },

      movePill(cell, animate = true) {
        if (!cell || !this.$refs.pillRef) {
          return
        }
        const next = {
          width: cell.offsetWidth + 'px',
          transform: 'translate3d(' + cell.offsetLeft + 'px, 0, 0)',
          opacity: 1
        }
        if (!animate) {
          this.$refs.pillRef.style.transition = 'none'
          this.pillStyle = next
          window.requestAnimationFrame(() => {
            window.requestAnimationFrame(() => {
              if (this.$refs.pillRef) {
                this.$refs.pillRef.style.transition = ''
              }
            })
          })
          return
        }
        this.pillStyle = next
      },

      // 无动画贴合当前项：首屏、字体就绪、导航配置变化、断点切换
      settlePill(animate = false) {
        if (this.navCompact) {
          return
        }
        this.$nextTick(() => this.movePill(this.cellOf(this.navActiveKey), animate))
      },

      // 鼠标移出菜单：胶囊回落到当前路由对应项
      resetPill() {
        if (this.navCompact) {
          return
        }
        this.movePill(this.cellOf(this.navActiveKey), true)
      },

      /* ---------------- 导航：下拉面板 ---------------- */
      toggleMenu(key) {
        this.openKey = this.openKey === key ? '' : key
      },

      onCellEnter(item, event) {
        if (this.navCompact) {
          return
        }
        if (event.pointerType && event.pointerType !== 'mouse') {
          return
        }
        this.movePill(event.currentTarget, true)
        // hover 即开：只有带下拉的栏目展开
        this.openKey = item.children ? item.key : ''
      },

      onCellLeave(item, event) {
        if (event.pointerType && event.pointerType !== 'mouse') {
          return
        }
        if (item.children && this.openKey === item.key) {
          this.openKey = ''
        }
      },

      onCellFocusOut(item, event) {
        if (event.currentTarget.contains(event.relatedTarget)) {
          return
        }
        if (this.openKey === item.key) {
          this.openKey = ''
        }
      },

      onTriggerKeydown(item, event) {
        if (event.key === 'ArrowDown' && item.children) {
          event.preventDefault()
          this.openKey = item.key
          this.$nextTick(() => {
            const cell = this.cellOf(item.key)
            const first = cell ? cell.querySelector('[role="menuitem"]') : null
            if (first) {
              first.focus()
            }
          })
        } else if (event.key === 'Escape') {
          this.openKey = ''
        }
      },

      onPanelKeydown(item, event) {
        const nodes = Array.prototype.slice.call(event.currentTarget.querySelectorAll('[role="menuitem"]'))
        if (!nodes.length) {
          return
        }
        const index = nodes.indexOf(document.activeElement)
        const focusAt = (i) => {
          event.preventDefault()
          nodes[(i + nodes.length) % nodes.length].focus()
        }
        if (event.key === 'ArrowDown') {
          focusAt(index + 1)
        } else if (event.key === 'ArrowUp') {
          focusAt(index - 1)
        } else if (event.key === 'Home') {
          focusAt(0)
        } else if (event.key === 'End') {
          focusAt(nodes.length - 1)
        } else if (event.key === 'Escape') {
          event.stopPropagation()
          const cell = this.cellOf(item.key)
          const trigger = cell ? cell.querySelector('button') : null
          this.openKey = ''
          if (trigger) {
            trigger.focus()
          }
        }
      },

      /* ---------------- 导航：移动端 Dock 与抽屉 ---------------- */
      // Dock 与悬浮播放器同处底部：挂 body 类让播放器/返回顶部上移，避免互相遮挡
      syncDockClass(compact) {
        document.body.classList.toggle('sn-dock-on', !!compact)
      },

      onNavBreakpointChange(event) {
        this.navCompact = event.matches
        this.syncDockClass(this.navCompact)
        if (!this.navCompact) {
          this.closeDrawer()
          this.settlePill(false)
        }
      },

      openDrawer() {
        this.drawerGroup = ''
        this.drawerOpen = true
        document.body.style.overflow = 'hidden'
        this.$nextTick(() => {
          if (this.$refs.drawerCloseRef) {
            this.$refs.drawerCloseRef.focus()
          }
        })
      },

      closeDrawer() {
        this.drawerOpen = false
        document.body.style.overflow = ''
        this.$nextTick(() => {
          if (this.$refs.burgerRef) {
            this.$refs.burgerRef.focus()
          }
        })
      },

      toggleDrawer() {
        if (this.drawerOpen) {
          this.closeDrawer()
        } else {
          this.openDrawer()
        }
      },

      toggleDrawerGroup(key) {
        this.drawerGroup = this.drawerGroup === key ? '' : key
      },

      onDrawerKeydown(event) {
        if (event.key === 'Escape') {
          event.stopPropagation()
          this.closeDrawer()
          return
        }
        if (event.key !== 'Tab' || !this.$refs.drawerRef) {
          return
        }
        const nodes = Array.prototype.slice.call(
          this.$refs.drawerRef.querySelectorAll('a[href], button:not([disabled])')
        )
        if (!nodes.length) {
          return
        }
        const first = nodes[0]
        const last = nodes[nodes.length - 1]
        if (event.shiftKey && document.activeElement === first) {
          event.preventDefault()
          last.focus()
        } else if (!event.shiftKey && document.activeElement === last) {
          event.preventDefault()
          first.focus()
        }
      },

      logoutFromDrawer() {
        this.closeDrawer()
        this.logout()
      },

      /* ---------------- 导航：跳转与站内搜索 ---------------- */
      // 抽屉子项：只保留地址已确定的项（RSS / Atom 的 href 待定，暂不进手机抽屉）
      drawerChildren(item) {
        return (item.children || []).filter((child) => Boolean(child.href))
      },
      // 站内路由走 vue-router；茶室是独立应用，整页跳转
      goNav(href) {
        if (!href) {
          return
        }
        this.openKey = ''
        this.closeSearch()
        this.drawerOpen = false
        document.body.style.overflow = ''
        if (href.indexOf('/chat') === 0) {
          window.location.href = href
          return
        }
        if (this.$route.path !== href) {
          this.$router.push(href).catch(() => {})
        }
      },

      toggleSearch() {
        if (this.searchOpen) {
          this.closeSearch()
        } else {
          this.openSearch()
        }
      },

      openSearch() {
        this.openKey = ''
        this.searchOpen = true
        this.searchIndex = 0
        this.$nextTick(() => {
          if (this.$refs.searchInput) {
            this.$refs.searchInput.focus()
          }
        })
      },

      closeSearch() {
        if (this.searchOpen) {
          this.searchOpen = false
        }
      },

      // 站内搜索：沿用文章列表接口的 articleSearch 关键字
      // autoOpen=true 时（输入框回车）在结果回来后直接打开第一条
      runSearch(autoOpen) {
        const key = String(this.searchKey || '').trim()
        if (!key) {
          this.searchResults = []
          this.searchKeyDone = ''
          this.searchDone = false
          return Promise.resolve()
        }
        this.searchLoading = true
        return this.$http.post('/article/listArticle', {current: 1, size: 8, articleSearch: key})
          .then((res) => {
            const records = (res.data && res.data.records) || []
            this.searchResults = records.map((item) => {
              return {
                href: '/article/' + (item.slug || item.id),
                title: item.articleTitle || item.title || '未命名文章',
                desc: item.createTime || ''
              }
            })
            this.searchKeyDone = key
            this.searchIndex = 0
            this.searchDone = true
            if (autoOpen === true && this.searchResults.length > 0) {
              this.openSearchResult()
            }
          })
          .catch(() => {
            this.searchResults = []
            this.searchKeyDone = ''
            this.searchIndex = 0
            this.searchDone = true
          })
          .finally(() => {
            this.searchLoading = false
          })
      },

      // 回车：结果已是最新就直接打开高亮项；否则先检索再打开第一条
      submitSearch() {
        const key = String(this.searchKey || '').trim()
        if (!key) {
          return
        }
        if (this.searchResults.length > 0 && this.searchKeyDone === key) {
          this.openSearchResult()
          return
        }
        this.runSearch(true)
      },

      // 上下键移动高亮，循环选择
      moveSearch(step) {
        if (!this.searchResults.length) {
          return
        }
        const total = this.searchResults.length
        this.searchIndex = (this.searchIndex + step + total) % total
      },

      openSearchResult() {
        const item = this.searchResults[this.searchIndex] || this.searchResults[0]
        if (item) {
          this.goNav(item.href)
        }
      },

      /* ---------------- 全局关闭：点外部 / Esc ---------------- */
      onDocumentPointerDown(event) {
        const bar = this.$refs.barRef
        if (this.openKey && bar && !bar.contains(event.target)) {
          this.openKey = ''
        }
        const search = this.$refs.searchRef
        const searchBtn = this.$refs.searchBtnRef
        if (this.searchOpen && search && !search.contains(event.target)
          && !(searchBtn && searchBtn.contains(event.target))) {
          this.searchOpen = false
        }
      },

      onDocumentKeydown(event) {
        if (event.key !== 'Escape') {
          return
        }
        if (this.searchOpen) {
          this.searchOpen = false
          return
        }
        if (this.openKey) {
          this.openKey = ''
          return
        }
        if (this.drawerOpen) {
          this.closeDrawer()
        }
      },

      goAdmin() {
        // 仅此处放行：先写入本次导航进入标记，再进入后台
        allowAdminEntry()
        // 必须同标签页跳转：sessionStorage 不会随 window.open 的新标签页继承，
        // 新标签页里拿不到进入标记会被路由守卫打回首页（表现为点了没反应）
        this.drawerOpen = false
        document.body.style.overflow = ''
        this.$router.push({path: '/admin'})
      },

      // 头像卡片展开/收起：展开时导航小头像「飞入」卡片头像位，收起时飞回
      onAvatarCardVisibleChange(visible) {
        if (visible) {
          // 重新打开时卡片内容还挂在 body 上，先藏住卡片头像，等飞行起点写好后由 flyAvatarToCard 显形
          this.setCardAvatarVisible(false)
          this.tryFlyAvatarToCard(0)
        } else {
          this.flyAvatarBack()
        }
      },

      isReducedMotion() {
        return Boolean(window.matchMedia) && window.matchMedia('(prefers-reduced-motion: reduce)').matches
      },

      getNavAvatarEl() {
        const ref = this.$refs.navAvatar
        return ref ? (ref.$el || ref) : null
      },

      // 导航头像的完整容器（含 V 角标）：淡入淡出作用于整个容器，飞行结束后不留方块与角标
      getNavAvatarWrap() {
        const trigger = this.getNavAvatarEl()
        if (!trigger) {
          return null
        }
        return (trigger.closest && trigger.closest('.identity-v-wrap')) || trigger
      },

      clearAvatarTimer() {
        if (this._avatarTimer) {
          window.clearTimeout(this._avatarTimer)
          this._avatarTimer = null
        }
      },

      // 导航头像淡出/淡入：时长与飞行保持一致，避免重影或空档
      fadeNavAvatar(opacity, duration, easing) {
        const wrap = this.getNavAvatarWrap()
        if (!wrap) {
          return
        }
        wrap.style.transition = `opacity ${duration}s ${easing}`
        wrap.style.opacity = opacity
      },

      clearNavAvatarTransition(delay) {
        window.setTimeout(() => {
          const wrap = this.getNavAvatarWrap()
          if (wrap) {
            wrap.style.transition = ''
          }
        }, delay)
      },

      // 头部 popper 刚挂载时尺寸是 0（Element Plus 还有缩放展开动画），等卡片头像布局稳定再飞
      tryFlyAvatarToCard(attempt) {
        if (this.isReducedMotion()) {
          return
        }
        this.$nextTick(() => {
          window.requestAnimationFrame(() => {
            if (!this.flyAvatarToCard()) {
              if (attempt < 20) {
                this.tryFlyAvatarToCard(attempt + 1)
              } else {
                // 一直没量到稳定尺寸：兜底显示卡片头像，避免它被默认样式藏住
                this.setCardAvatarVisible()
              }
            }
          })
        })
      },

      // 卡片头像与角标作为一个整体显隐：只藏头像会让角标提前停在卡片位置
      setCardAvatarVisible(visible = true) {
        const target = document.querySelector('.nav-user-popper .nav-user-head .identity-v-wrap')
        if (target) {
          target.style.visibility = visible ? 'visible' : ''
        }
      },

      // 量出导航头像与卡片头像的中心点/尺寸差，只用于 transform，不触发重排
      getAvatarFlight() {
        const trigger = this.getNavAvatarEl()
        const target = document.querySelector('.nav-user-popper .nav-user-avatar')
        if (!trigger || !target || typeof trigger.getBoundingClientRect !== 'function') {
          return null
        }
        const from = trigger.getBoundingClientRect()
        const to = target.getBoundingClientRect()
        // 宽度为 0 或仍处于 popper 缩放过程中（rect 宽和布局宽不一致）时不飞
        if (!from.width || !to.width || Math.abs(to.width - target.offsetWidth) > 1) {
          return null
        }
        return {
          target,
          wrap: target.closest('.identity-v-wrap') || target,
          scale: from.width / to.width,
          dx: (from.left + from.width / 2) - (to.left + to.width / 2),
          dy: (from.top + from.height / 2) - (to.top + to.height / 2)
        }
      },

      flyAvatarToCard() {
        if (this.isReducedMotion()) {
          return true
        }
        const flight = this.getAvatarFlight()
        if (!flight) {
          return false
        }
        const {target, wrap, scale, dx, dy} = flight

        // 起点：卡片头像先叠在导航头像处；导航头像用同一缓动淡出，避免两张头像同时在场
        this.clearAvatarTimer()
        target.style.transition = 'none'
        target.style.transformOrigin = 'center center'
        // 先在导航头像位置显形（此时它与导航头像完全重合），再飞向卡片位置
        wrap.style.visibility = 'visible'
        target.style.transform = `translate(${dx}px, ${dy}px) scale(${scale})`
        this.fadeNavAvatar('0', 0.18, 'cubic-bezier(0.22, 0.61, 0.36, 1)')
        target.getBoundingClientRect()

        // 下一帧再写终点，保证 transition 真正触发（同一帧写起终点会被合并成一步）
        window.requestAnimationFrame(() => {
          target.style.transition = 'transform 0.34s cubic-bezier(0.22, 0.61, 0.36, 1)'
          target.style.transform = 'translate(0, 0) scale(1)'
          this._avatarTimer = window.setTimeout(() => {
            // 飞行结束后清掉内联过渡与 transform，避免覆盖 CSS 里的 hover 过渡/变换
            target.style.transition = ''
            target.style.transform = ''
            // 卡片展开期间导航头像保持隐藏，否则会和卡片头像同时在场（两处都看到头像）；收起时再淡入
            this.clearNavAvatarTransition(0)
            // 记录卡片头像的最终位置，收起时用克隆头像飞回
            this._cardAvatarRect = target.getBoundingClientRect()
          }, 340)
        })
        return true
      },

      // 收起：popper 隐藏时卡片头像已不可见，用导航头像的克隆从卡片位置飞回，结束后恢复原头像
      flyAvatarBack() {
        const trigger = this.getNavAvatarEl()
        const cardRect = this._cardAvatarRect
        if (this.isReducedMotion() || !trigger || !cardRect) {
          const wrap = this.getNavAvatarWrap()
          if (wrap) {
            wrap.style.transition = ''
            wrap.style.opacity = ''
          }
          return
        }
        this.clearAvatarTimer()
        const from = trigger.getBoundingClientRect()
        const clone = trigger.cloneNode(true)
        clone.style.cssText = `position:fixed;left:${cardRect.left}px;top:${cardRect.top}px;width:${cardRect.width}px;height:${cardRect.height}px;margin:0;pointer-events:none;z-index:3000;transform-origin:center center;transition:transform 0.22s cubic-bezier(0.4, 0, 1, 1)`
        document.body.appendChild(clone)
        // 与飞回同参数淡出导航头像
        this.fadeNavAvatar('0', 0.18, 'cubic-bezier(0.4, 0, 1, 1)')
        const dx = (from.left + from.width / 2) - (cardRect.left + cardRect.width / 2)
        const dy = (from.top + from.height / 2) - (cardRect.top + cardRect.height / 2)
        const scale = from.width / cardRect.width
        window.requestAnimationFrame(() => {
          clone.style.transform = `translate(${dx}px, ${dy}px) scale(${scale})`
        })
        this._avatarTimer = window.setTimeout(() => {
          // 飞回到位（克隆正压在导航头像上）后先淡入导航头像，等它被克隆完全盖住再移除克隆，收尾没有空档
          this.fadeNavAvatar('1', 0.12, 'ease')
          window.setTimeout(() => {
            clone.remove()
            this.clearNavAvatarTransition(160)
          }, 140)
        }, 240)
      },

      logout() {
        this.$http.get('/user/logout')
          .then((res) => {
          })
          .catch((error) => {
            this.$message({
              message: error.message,
              type: 'error'
            })
          })
        this.$store.commit('loadCurrentUser', {})
        localStorage.removeItem('userToken')
        // 管理员账号从 /user 登录时共用同一 token，退出时一并清理后台登录态
        this.$store.commit('loadCurrentAdmin', {})
        localStorage.removeItem('adminToken')
        clearAdminEntry()
        this.$router.push({ path: '/' })
      },
      // 访问上报：路径 + 站外来源主机名（直接访问留空，由服务端记为「直接」）
      reportVisit() {
        const path = this.$route.path
        if (!path || path.indexOf('/admin') === 0) {
          return
        }
        let referrer = ''
        if (document.referrer) {
          try {
            const host = new URL(document.referrer).host
            if (host && host !== window.location.host) {
              referrer = host
            }
          } catch (e) {
            referrer = ''
          }
        }
        this.$http.post('/webInfo/recordVisit', {path, referrer})
          .catch(() => {
          })
      },
      getWebInfo() {
        // 与路由守卫共用同一份请求：守卫已取过时这里直接复用结果，不再重复请求
        fetchWebInfo()
          .then((data) => {
            if (!this.$common.isEmpty(data)) {
              this.$store.commit('loadWebInfo', data)
              localStorage.setItem('defaultStoreType', data.defaultStoreType)
            }
          })
          .catch((error) => {
            this.$message({
              message: error.message,
              type: 'error'
            })
          })
      },
      // 站长信息（头像卡片上的站长名称）：站点信息里没有站长姓名字段，取站长账号的昵称
      getBossInfo() {
        this.$http.get('/webInfo/getBossInfo')
          .then((res) => {
            this.$store.commit('loadBossInfo', this.$common.isEmpty(res.data) ? {} : res.data)
          })
          .catch(() => {
            // 接口不可用时保持空对象，卡片名走站点名称兜底
            this.$store.commit('loadBossInfo', {})
          })
      },
      getSysConfig() {
        this.$http.get('/sysConfig/listSysConfig')
          .then((res) => {
            if (!this.$common.isEmpty(res.data)) {
              this.$store.commit('loadSysConfig', res.data)
              this.buildCssPicture()
            }
          })
          .catch((error) => {
            this.$message({
              message: error.message,
              type: 'error'
            })
          })
      },
      buildCssPicture() {
        let root = document.querySelector(':root')
        let webStaticResourcePrefix = this.$store.state.sysConfig['webStaticResourcePrefix']
        // 前缀未配置时不拼 url(assets/...) ：否则会相对前端域名请求，必然 404（如 toolbar.jpg），
        // 改为移除变量，让各处 CSS 的 var(--toolbar, 本地兜底图) 生效。
        // 真正的静态资源需后端把文件放到 upload-base-dir（./resource）并配置正确前缀。
        if (this.$common.isEmpty(webStaticResourcePrefix)) {
          ['--commentURL', '--springBg', '--admireImage', '--backgroundPicture', '--toolbar'].forEach((name) => {
            root.style.removeProperty(name)
          })
          return
        }
        root.style.setProperty('--commentURL', 'url(' + webStaticResourcePrefix + 'assets/commentURL.png)')
        root.style.setProperty('--springBg', 'url(' + webStaticResourcePrefix + 'assets/springBg.png)')
        root.style.setProperty('--admireImage', 'url(' + webStaticResourcePrefix + 'assets/admireImage.jpg)')
        // 首页首屏两层波浪改用项目内本地 SVG（color.css 中按深浅模式切换），不再从静态资源前缀取图
        root.style.setProperty('--backgroundPicture', 'url(' + webStaticResourcePrefix + 'assets/backgroundPicture.jpg)')
        root.style.setProperty('--toolbar', 'url(' + webStaticResourcePrefix + 'assets/toolbar.jpg)')
        // 全站字体已改为自托管的 LXGW WenKai Screen（见 public/index.html 与 index.css 的 --font-sans），
        // 不再从静态资源加载旧的 King-font，避免多下载一份用不到的字库
      },
      getSortInfo() {
        this.$http.get('/webInfo/getSortInfo')
          .then((res) => {
            if (!this.$common.isEmpty(res.data)) {
              this.$store.commit('loadSortInfo', res.data)
            }
          })
          .catch((error) => {
            this.$message({
              message: error.message,
              type: 'error'
            })
          })
      },
    }
  }
</script>

<style scoped>
  /* =====================================================================
   * 顶部导航：居中悬浮胶囊条（数值取自 nav-ref/SPEC.md）
   * 条体不使用 backdrop-filter：靠半透明底 + 内描边 + 内高光伪造玻璃感
   * ===================================================================== */
  .sn-scope {
    --sn-max: 1152px;
    --sn-h: 60px;
    --sn-h-compact: 52px;
    --sn-radius: 19.2px;
    --sn-bg: rgba(255, 255, 255, 0.86);
    --sn-border: rgba(255, 255, 255, 0.8);
    --sn-shadow: 0 12px 36px -12px rgba(14, 116, 198, 0.14), inset 0 1px 0 rgba(255, 255, 255, 0.94),
      inset 0 -1px 0 rgba(186, 230, 253, 0.28);
    --sn-shadow-compact: 0 14px 42px -12px rgba(14, 165, 233, 0.34), inset 0 1px 0 rgba(255, 255, 255, 0.94),
      inset 0 -1px 0 rgba(186, 230, 253, 0.28);
    --sn-seg-bg: rgba(255, 255, 255, 0.3);
    --sn-seg-border: rgba(255, 255, 255, 0.45);
    --sn-pill-bg: linear-gradient(rgba(255, 255, 255, 0.85), rgba(240, 249, 255, 0.75), rgba(224, 242, 254, 0.7));
    --sn-pill-border: rgba(255, 255, 255, 0.8);
    --sn-pill-shadow: 0 4px 16px -4px rgba(14, 165, 233, 0.34), inset 0 1px 0 rgba(255, 255, 255, 0.95);
    --sn-item-fg: #35587c;
    --sn-item-fg-hover: #17537a;
    --sn-item-fg-active: #075985;
    --sn-brand-fg: #0b2a44;
    --sn-btn-bg: rgba(255, 255, 255, 0.55);
    --sn-btn-border: rgba(255, 255, 255, 0.75);
    --sn-btn-bg-hover: rgba(255, 255, 255, 0.9);
    --sn-control-fg: #2c6584;
    --sn-panel-bg: rgba(255, 255, 255, 0.9);
    --sn-panel-border: rgba(255, 255, 255, 0.75);
    --sn-panel-shadow: 0 24px 64px -14px rgba(14, 165, 233, 0.42), inset 0 1px 0 rgba(255, 255, 255, 0.9);
    --sn-card-bg: rgba(255, 255, 255, 0.45);
    --sn-card-bg-hover: rgba(255, 255, 255, 0.75);
    --sn-card-row-hover: rgba(56, 189, 248, 0.1);
    --sn-card-border-hover: rgba(56, 189, 248, 0.45);
    --sn-title: #0f2f47;
    --sn-desc: #7b93a7;
    --sn-muted: #9aacbd;
    --sn-divider: rgba(148, 197, 230, 0.35);
    --sn-dock-fg: #456e8c;
    --sn-drawer-bg: rgba(240, 249, 255, 0.92);
    --sn-drawer-panel-bg: rgba(255, 255, 255, 0.99);
    --sn-drawer-item-bg: rgba(255, 255, 255, 0.55);
    --sn-drawer-item-border: rgba(255, 255, 255, 0.72);
    --sn-drawer-fg: #16394f;
    --sn-active-bg: linear-gradient(rgba(255, 255, 255, 0.95), rgba(224, 242, 254, 0.85));
    --sn-mono: ui-monospace, SFMono-Regular, Menlo, Consolas, monospace;
    --sn-ease-soft: cubic-bezier(0.22, 1, 0.36, 1);
    --sn-ease-std: cubic-bezier(0.4, 0, 0.2, 1);
  }

  /* 深色主题：与站内 html.dark 的中性灰面板对齐 */
  html.dark .sn-scope {
    --sn-bg: rgba(31, 31, 31, 0.9);
    --sn-border: rgba(255, 255, 255, 0.1);
    --sn-shadow: 0 16px 44px -14px rgba(0, 0, 0, 0.62), inset 0 1px 0 rgba(255, 255, 255, 0.08),
      inset 0 -1px 0 rgba(255, 255, 255, 0.03);
    --sn-shadow-compact: 0 16px 44px -12px rgba(0, 0, 0, 0.72), inset 0 1px 0 rgba(255, 255, 255, 0.08),
      inset 0 -1px 0 rgba(255, 255, 255, 0.03);
    --sn-seg-bg: rgba(255, 255, 255, 0.05);
    --sn-seg-border: rgba(255, 255, 255, 0.1);
    --sn-pill-bg: linear-gradient(rgba(56, 189, 248, 0.28), rgba(34, 211, 238, 0.18), rgba(99, 102, 241, 0.18));
    --sn-pill-border: rgba(125, 211, 252, 0.35);
    --sn-pill-shadow: 0 4px 18px -4px rgba(56, 189, 248, 0.38), inset 0 1px 0 rgba(255, 255, 255, 0.14);
    --sn-item-fg: #b6d6f2;
    --sn-item-fg-hover: #dbeafe;
    --sn-item-fg-active: #e0f2fe;
    --sn-brand-fg: #e6f1fa;
    --sn-btn-bg: rgba(255, 255, 255, 0.07);
    --sn-btn-border: rgba(255, 255, 255, 0.12);
    --sn-btn-bg-hover: rgba(255, 255, 255, 0.14);
    --sn-control-fg: #cfe6f7;
    --sn-panel-bg: rgba(28, 28, 28, 0.96);
    --sn-panel-border: rgba(255, 255, 255, 0.1);
    --sn-panel-shadow: 0 24px 64px -12px rgba(0, 0, 0, 0.7), inset 0 1px 0 rgba(255, 255, 255, 0.08);
    --sn-card-bg: rgba(255, 255, 255, 0.05);
    --sn-card-bg-hover: rgba(255, 255, 255, 0.11);
    --sn-card-row-hover: rgba(56, 189, 248, 0.16);
    --sn-card-border-hover: rgba(125, 211, 252, 0.4);
    --sn-title: #e6f1fa;
    --sn-desc: #93a9ba;
    --sn-muted: #7b93a7;
    --sn-divider: rgba(255, 255, 255, 0.09);
    --sn-dock-fg: #a9c4d8;
    --sn-drawer-bg: rgba(22, 22, 22, 0.94);
    --sn-drawer-panel-bg: rgba(38, 38, 38, 0.99);
    --sn-drawer-item-bg: rgba(255, 255, 255, 0.06);
    --sn-drawer-item-border: rgba(255, 255, 255, 0.1);
    --sn-drawer-fg: #dbe9f5;
    --sn-active-bg: linear-gradient(rgba(56, 189, 248, 0.22), rgba(34, 211, 238, 0.12));
  }

  /* ---------------- 顶部 fixed 容器 ---------------- */
  .sn-header {
    position: fixed;
    inset-inline: 0;
    top: 0;
    z-index: 100;
    padding-top: 12px;
    transition: padding-top 300ms var(--sn-ease-std);
    pointer-events: none;
  }

  .sn-header.is-scrolled {
    padding-top: 8px;
  }

  /* 导航外层直接复用页面容器：与内容列同宽同留白（1024/1440/1920 → 16 / 73.6 / 92.8） */
  .sn-header__inner {
    position: relative;
    width: 100%;
    max-width: var(--ui-page-width);
    margin: 0 auto;
    padding: 0 var(--ui-page-gutter);
    box-sizing: border-box;
    pointer-events: none;
  }

  .sn-bar {
    position: relative;
    pointer-events: auto;
    height: var(--sn-h);
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 8px;
    padding: 0 14px;
    border-radius: var(--sn-radius);
    background: var(--sn-bg);
    border: 1px solid var(--sn-border);
    box-shadow: var(--sn-shadow);
    transition: height 300ms var(--sn-ease-std), box-shadow 300ms var(--sn-ease-std),
      background-color 300ms var(--sn-ease-std);
  }

  .sn-header.is-scrolled .sn-bar {
    height: var(--sn-h-compact);
    box-shadow: var(--sn-shadow-compact);
  }

  /* ---------------- 装饰层 ---------------- */
  .sn-decor {
    position: absolute;
    inset: 0;
    pointer-events: none;
    border-radius: inherit;
    overflow: hidden;
  }

  .sn-hairline {
    position: absolute;
    top: 0;
    left: 24px;
    right: 24px;
    height: 1px;
    background: linear-gradient(to right, transparent, rgba(255, 255, 255, 0.85), transparent);
  }

  .sn-spot {
    position: absolute;
    inset: 0;
    background: radial-gradient(
      240px circle at var(--sn-x, 50%) var(--sn-y, 50%),
      rgba(56, 189, 248, 0.2),
      rgba(244, 114, 182, 0.08) 45%,
      transparent 72%
    );
    transition: opacity 300ms ease;
  }

  .sn-progress {
    position: absolute;
    left: 0;
    right: 0;
    bottom: 0;
    height: 2px;
    opacity: 0;
    transition: opacity 220ms ease;
  }

  .sn-progress.is-on {
    opacity: 1;
  }

  .sn-progress i {
    position: relative;
    display: block;
    height: 100%;
    transform-origin: left center;
    background: linear-gradient(90deg, #38bdf8, #22d3ee, #f472b6);
  }

  .sn-progress i::after {
    content: '';
    position: absolute;
    right: 0;
    top: 50%;
    width: 6px;
    height: 6px;
    margin-top: -3px;
    border-radius: 50%;
    background: #fff;
    box-shadow: 0 0 8px 2px rgba(56, 189, 248, 0.95);
  }

  /* ---------------- 品牌 ---------------- */
  .sn-brand {
    display: flex;
    align-items: center;
    gap: 10px;
    flex-shrink: 0;
    min-width: 0;
  }

  .sn-brand__link {
    display: flex;
    align-items: center;
    gap: 9px;
    padding: 4px;
    border-radius: 12px;
    text-decoration: none;
    color: var(--sn-brand-fg);
    min-width: 0;
    max-width: 176px;
  }

  .sn-brand__avatar {
    position: relative;
    width: 40px;
    height: 40px;
    flex-shrink: 0;
    display: grid;
    place-items: center;
    border-radius: 50%;
    padding: 0;
    background: rgba(255, 255, 255, 0.7);
    /* 1px 内描边：深色描边一圈，浅底/浅头像也能看清边界 */
    box-shadow: inset 0 0 0 1px rgba(15, 23, 42, 0.1);
    overflow: hidden;
    transition: transform 300ms var(--sn-ease-std);
  }

  /* 头像不再放大裁切：放大到 1.4 倍时头部会占满整圆，发顶和下巴都会被圆形切掉。
     这里只做 cover + 略微偏上的构图（object-position 50% 12%），
     40px 下头部约占圆的 69%，发顶、下巴完整；竖向长图裁切时优先保留头部而不是从中间切。 */
  .sn-brand__avatar img {
    position: absolute;
    inset: 0;
    width: 100%;
    height: 100%;
    border-radius: 50%;
    object-fit: cover;
    object-position: 50% 12%;
    display: block;
    transition: transform 500ms var(--sn-ease-std);
  }

  .sn-brand__initial {
    width: 40px;
    height: 40px;
    border-radius: 50%;
    display: grid;
    place-items: center;
    font-size: 16px;
    font-weight: 800;
    color: #fff;
    background: linear-gradient(135deg, #38bdf8, #6366f1 60%, #f472b6);
  }

  .sn-brand__text {
    display: flex;
    flex-direction: column;
    gap: 1px;
    min-width: 0;
  }

  .sn-brand__title {
    font-size: 15px;
    font-weight: 800;
    line-height: 1.15;
    letter-spacing: 0.01em;
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
    color: inherit;
  }

  .sn-brand__sub {
    font-size: 10px;
    font-weight: 600;
    line-height: 1.15;
    letter-spacing: 0.06em;
    white-space: nowrap;
    background: linear-gradient(90deg, #38bdf8, #6366f1, #f472b6);
    -webkit-background-clip: text;
    background-clip: text;
    color: transparent;
  }

  @media (hover: hover) {
    /* hover 只放大容器：图片本身再缩放会触发二次重采样，40px 头像会明显发虚 */
    .sn-brand__link:hover .sn-brand__avatar {
      transform: scale(1.05);
    }
  }

  /* ---------------- 主菜单胶囊 ---------------- */
  .sn-menu {
    position: relative;
    display: flex;
    align-items: center;
    height: 41.5px;
    padding: 4px;
    border-radius: 16px;
    background: var(--sn-seg-bg);
    border: 1px solid var(--sn-seg-border);
    box-shadow: inset 0 2px 4px rgba(12, 35, 64, 0.05);
    flex-shrink: 0;
  }

  .sn-pill {
    position: absolute;
    top: 4px;
    bottom: 4px;
    left: 0;
    border-radius: 12px;
    background: var(--sn-pill-bg);
    border: 1px solid var(--sn-pill-border);
    box-shadow: var(--sn-pill-shadow);
    transition: transform 340ms var(--sn-ease-soft), width 340ms var(--sn-ease-soft), opacity 220ms ease;
    pointer-events: none;
    z-index: 0;
  }

  .sn-cell {
    position: relative;
    display: flex;
    align-items: center;
    z-index: 1;
  }

  .sn-item {
    position: relative;
    display: inline-flex;
    align-items: center;
    gap: 4px;
    height: 30.75px;
    padding: 6px 6px;
    border: none;
    border-radius: 12px;
    background: transparent;
    font-size: 12px;
    line-height: 18.75px;
    font-weight: 600;
    color: var(--sn-item-fg);
    text-decoration: none;
    white-space: nowrap;
    cursor: pointer;
    transition: color 200ms var(--sn-ease-std);
  }

  .sn-item.is-active,
  .sn-item.is-open {
    color: var(--sn-item-fg-active);
  }

  .sn-item__label {
    position: relative;
    z-index: 1;
  }

  .sn-icon {
    display: inline-flex;
    width: 14px;
    height: 14px;
    flex-shrink: 0;
    opacity: 0.85;
  }

  .sn-icon :deep(svg) {
    width: 100%;
    height: 100%;
    display: block;
  }

  .sn-icon--chevron {
    width: 12px;
    height: 12px;
    opacity: 0.6;
    margin-left: 1px;
    transition: transform 200ms var(--sn-ease-std);
  }

  .sn-item.is-open .sn-icon--chevron {
    transform: rotate(180deg);
  }

  .sn-item__marker {
    position: absolute;
    left: 50%;
    bottom: 3px;
    width: 12px;
    height: 3px;
    margin-left: -6px;
    border-radius: 999px;
    background: linear-gradient(90deg, #38bdf8, #22d3ee, #f472b6);
  }

  @media (hover: hover) {
    .sn-item:hover {
      color: var(--sn-item-fg-hover);
    }

    .sn-item.is-active:hover,
    .sn-item.is-open:hover {
      color: var(--sn-item-fg-active);
    }
  }

  .sn-item:focus-visible,
  .sn-card:focus-visible,
  .sn-icon-btn:focus-visible,
  .sn-login:focus-visible,
  .sn-burger:focus-visible,
  .sn-dock__item:focus-visible,
  .sn-drawer__item:focus-visible,
  .sn-drawer__btn:focus-visible,
  .sn-drawer__close:focus-visible,
  .sn-drawer__sublink:focus-visible,
  .sn-search__item:focus-visible {
    outline: 2px solid rgba(56, 189, 248, 0.85);
    outline-offset: 2px;
  }

  /* ---------------- 下拉面板 ---------------- */
  .sn-panel-wrap {
    position: absolute;
    top: 100%;
    left: 0;
    padding-top: 12px;
    z-index: 45;
  }

  .sn-panel-wrap.is-right {
    left: auto;
    right: 0;
  }

  .sn-panel {
    width: 308px;
    padding: 12px;
    border-radius: 24px;
    background: var(--sn-panel-bg);
    border: 1px solid var(--sn-panel-border);
    box-shadow: var(--sn-panel-shadow);
  }

  .sn-panel__list {
    display: flex;
    flex-direction: column;
    gap: 6px;
  }

  /* 普通行：无卡片底 / 边框 / 阴影，仅 hover 时一层浅底色 */
  .sn-card {
    display: flex;
    align-items: center;
    gap: 10px;
    height: 46px;
    padding: 0 12px;
    border: 0;
    border-radius: 12px;
    background: transparent;
    text-decoration: none;
    transition: background-color 150ms var(--sn-ease-std);
  }

  /* 图标本身 24×24，不加底色块：行 hover 只给整行浅底 */
  .sn-card__icon {
    width: 24px;
    height: 24px;
    flex-shrink: 0;
    display: grid;
    place-items: center;
    background: transparent;
    color: var(--panelTextSecondary);
    transition: color 0.18s ease;
  }

  .sn-card:hover .sn-card__icon {
    color: var(--panelText);
  }

  .sn-icon--card {
    width: 14px;
    height: 14px;
    opacity: 1;
  }

  .sn-card__text {
    display: flex;
    flex-direction: column;
    gap: 2px;
    min-width: 0;
    flex: 1;
  }

  .sn-card__title {
    display: flex;
    align-items: center;
    gap: 6px;
    font-size: 13px;
    font-weight: 700;
    color: var(--sn-title);
    white-space: nowrap;
  }

  @media (hover: hover) {
    .sn-card:hover {
      background: var(--sn-card-row-hover);
    }
  }

  .sn-pop-enter-active {
    animation: sn-pop-in 240ms var(--sn-ease-soft) both;
  }

  .sn-pop-leave-active {
    transition: opacity 120ms ease;
  }

  .sn-pop-leave-to {
    opacity: 0;
  }

  @keyframes sn-pop-in {
    from {
      opacity: 0;
      transform: translateY(-6px) scale(0.97);
    }
    to {
      opacity: 1;
      transform: none;
    }
  }

  /* ---------------- 右侧控件 ---------------- */
  .sn-actions {
    display: flex;
    align-items: center;
    gap: 6px;
    flex-shrink: 0;
  }

  .sn-actions .sn-icon-btn {
    display: grid;
    place-items: center;
    width: 32px;
    height: 32px;
    padding: 0;
    border: 1px solid var(--sn-btn-border);
    border-radius: 12px;
    background: var(--sn-btn-bg);
    color: var(--sn-control-fg);
    font-size: 14px;
    line-height: 1;
    cursor: pointer;
    transition: background-color 150ms var(--sn-ease-std), color 150ms var(--sn-ease-std),
      transform 150ms var(--sn-ease-std);
  }

  .sn-actions .sn-icon-btn:active {
    transform: scale(0.96);
  }

  .sn-actions .sn-icon-btn.is-on {
    background: var(--sn-pill-bg);
    border-color: var(--sn-pill-border);
    color: var(--sn-item-fg-active);
  }

  .sn-icon--btn {
    width: 15px;
    height: 15px;
    opacity: 0.9;
  }

  @media (hover: hover) {
    .sn-actions .sn-icon-btn:hover {
      background: var(--sn-btn-bg-hover);
      color: var(--sn-item-fg-active);
    }
  }

  /* 登录区沿用旧版：40×40 圆形按钮 */
  /* 液态玻璃登录按钮：半透明白 / 淡蓝渐变 + 毛玻璃 + 内高光，文字用主题蓝 */
  .login-circle {
    position: relative;
    display: inline-flex;
    align-items: center;
    justify-content: center;
    width: 40px;
    height: 40px;
    padding: 0;
    border: 1px solid rgba(255, 255, 255, 0.72);
    border-radius: 50%;
    background: linear-gradient(155deg, rgba(255, 255, 255, 0.72) 0%, rgba(219, 234, 254, 0.5) 46%, rgba(186, 230, 253, 0.42) 100%);
    -webkit-backdrop-filter: blur(12px) saturate(1.4);
    backdrop-filter: blur(12px) saturate(1.4);
    box-shadow: inset 0 1px 0 rgba(255, 255, 255, 0.95), inset 0 -1px 0 rgba(186, 230, 253, 0.5),
      0 6px 18px -8px rgba(14, 116, 198, 0.4);
    color: var(--textBlue, #337ecc);
    font-size: var(--text-md);
    font-weight: 600;
    line-height: var(--leading-md);
    letter-spacing: 0.02em;
    cursor: pointer;
    transition: background 0.2s ease, box-shadow 0.2s ease, border-color 0.2s ease, color 0.2s ease;
  }

  /* 内侧顶部高光：一条弧形亮线，制造玻璃折射感 */
  .login-circle::before {
    content: '';
    position: absolute;
    inset: 2px 4px auto 4px;
    height: 42%;
    border-radius: 999px;
    background: linear-gradient(180deg, rgba(255, 255, 255, 0.85), rgba(255, 255, 255, 0));
    pointer-events: none;
  }

  /* hover 只轻微提亮，不再切换成实心蓝底 */
  .login-circle:hover {
    border-color: rgba(255, 255, 255, 0.9);
    background: linear-gradient(155deg, rgba(255, 255, 255, 0.88) 0%, rgba(224, 242, 254, 0.62) 46%, rgba(191, 235, 255, 0.52) 100%);
    box-shadow: inset 0 1px 0 rgba(255, 255, 255, 1), inset 0 -1px 0 rgba(186, 230, 253, 0.6),
      0 8px 22px -8px rgba(14, 116, 198, 0.5);
  }

  :global(html.dark .login-circle) {
    border-color: rgba(125, 211, 252, 0.32);
    background: linear-gradient(155deg, rgba(255, 255, 255, 0.16) 0%, rgba(56, 189, 248, 0.14) 50%, rgba(99, 102, 241, 0.16) 100%);
    box-shadow: inset 0 1px 0 rgba(255, 255, 255, 0.3), inset 0 -1px 0 rgba(56, 189, 248, 0.14),
      0 8px 22px -10px rgba(0, 0, 0, 0.6);
    color: #bfe6ff;
  }

  :global(html.dark .login-circle:hover) {
    border-color: rgba(125, 211, 252, 0.5);
    background: linear-gradient(155deg, rgba(255, 255, 255, 0.22) 0%, rgba(56, 189, 248, 0.2) 50%, rgba(99, 102, 241, 0.22) 100%);
  }

  /* 后台入口：完全沿用旧版导航项样式（透明底 + 12px 圆角 + 主题文字色） */
  .admin-entry {
    display: flex;
    align-items: center;
    flex-shrink: 0;
    cursor: pointer;
  }

  .nav-pill {
    display: inline-flex;
    align-items: center;
    gap: 7px;
    height: 36px;
    padding: 0 12px;
    flex-shrink: 0;
    white-space: nowrap;
    border-radius: var(--radius-md);
    background: transparent;
    color: var(--fontColor);
    font-size: var(--text-sm);
    font-weight: 500;
    letter-spacing: 1px;
    line-height: var(--leading-sm);
    cursor: pointer;
    transition: background 0.2s ease, color 0.2s ease;
  }

  .nav-pill:hover {
    background: color-mix(in srgb, var(--fontColor) 8%, transparent);
  }

  .nav-pill svg {
    font-size: var(--text-md);
    line-height: var(--leading-md);
    color: inherit;
  }

  .admin-nav-icon {
    width: 16px;
    height: 16px;
    display: block;
    flex-shrink: 0;
  }

  /* 已登录头像：圆形 + 2px 白描边 + 柔和外发光（与旧版一致） */
  .nav-avatar {
    background: transparent;
    border: 2px solid rgba(255, 255, 255, 0.85);
    box-shadow: 0 0 0 3px rgba(255, 255, 255, 0.14), 0 4px 14px rgba(0, 0, 0, 0.18);
    cursor: pointer;
    user-select: none;
    overflow: hidden;
    transition: border-color 0.22s ease, box-shadow 0.22s ease;
  }

  .nav-avatar:hover {
    border-color: #ffffff;
    box-shadow: 0 0 0 4px rgba(255, 255, 255, 0.22), 0 4px 16px rgba(0, 0, 0, 0.2);
  }

  /* 悬停缩放放在内部 img 上：触发器盒子不变，不会把鼠标“甩出”导致 hover 抖动或消失 */
  .nav-avatar :deep(img) {
    width: 100%;
    height: 100%;
    display: block;
    transition: transform 0.22s cubic-bezier(0.22, 0.61, 0.36, 1);
  }

  .nav-avatar:hover :deep(img) {
    transform: scale(1.05);
  }

  .sn-burger {
    position: relative;
    width: 32px;
    height: 32px;
    flex-shrink: 0;
    border: 1px solid var(--sn-btn-border);
    border-radius: 12px;
    background: var(--sn-btn-bg);
    cursor: pointer;
    transition: transform 150ms var(--sn-ease-std), background-color 150ms var(--sn-ease-std);
  }

  .sn-burger:active {
    transform: scale(0.96);
  }

  .sn-burger__line {
    position: absolute;
    left: 50%;
    top: 50%;
    width: 16px;
    height: 1.75px;
    margin-left: -8px;
    border-radius: 2px;
    background: var(--sn-control-fg);
    transition: transform 500ms var(--sn-ease-soft), opacity 300ms ease;
  }

  .sn-burger__line:first-child {
    transform: translateY(-3.5px);
  }

  .sn-burger__line:last-child {
    transform: translateY(3.5px);
  }

  .sn-burger.is-open .sn-burger__line:first-child {
    transform: rotate(45deg);
  }

  .sn-burger.is-open .sn-burger__line:last-child {
    transform: rotate(-45deg);
  }

  /* ---------------- 站内搜索面板 ---------------- */
  .sn-search {
    position: absolute;
    top: calc(100% + 12px);
    right: 8px;
    z-index: 46;
    width: 368px;
    max-width: calc(100vw - 48px);
    padding: 12px;
    border-radius: 24px;
    background: var(--sn-panel-bg);
    border: 1px solid var(--sn-panel-border);
    box-shadow: var(--sn-panel-shadow);
    pointer-events: auto;
  }

  .sn-search__head {
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding: 2px 6px 8px;
    font-family: var(--sn-mono);
    font-size: 10px;
    letter-spacing: 0.12em;
    color: var(--sn-muted);
  }

  .sn-search__field {
    display: flex;
    align-items: center;
    gap: 8px;
    height: 40px;
    padding: 0 6px 0 12px;
    border-radius: 14px;
    background: var(--sn-card-bg);
    border: 1px solid var(--sn-btn-border);
  }

  .sn-search__field input {
    flex: 1;
    min-width: 0;
    height: 100%;
    border: none;
    background: transparent;
    color: var(--sn-title);
    font-size: 13px;
    outline: none;
  }

  .sn-search__field input::placeholder {
    color: var(--sn-muted);
  }

  .sn-search__go {
    flex-shrink: 0;
    height: 28px;
    padding: 0 12px;
    border: none;
    border-radius: 10px;
    background: linear-gradient(135deg, #38bdf8, #6366f1);
    color: #fff;
    font-size: 12px;
    font-weight: 600;
    cursor: pointer;
  }

  .sn-search__empty {
    padding: 14px 6px 4px;
    font-size: 12px;
    color: var(--sn-muted);
  }

  .sn-search__list {
    display: flex;
    flex-direction: column;
    gap: 4px;
    max-height: 268px;
    margin-top: 8px;
    overflow-y: auto;
  }

  .sn-search__item {
    display: flex;
    flex-direction: column;
    gap: 3px;
    padding: 9px 10px;
    border-radius: 12px;
    border: 1px solid transparent;
    background: var(--sn-card-bg);
    text-decoration: none;
    transition: background-color 150ms var(--sn-ease-std), border-color 150ms var(--sn-ease-std);
  }

  .sn-search__item.is-active {
    background: var(--sn-card-bg-hover);
    border-color: var(--sn-card-border-hover);
    outline: 1px solid rgba(56, 189, 248, 0.45);
    outline-offset: -1px;
  }

  .sn-search__item-title {
    font-size: 12.5px;
    font-weight: 600;
    color: var(--sn-title);
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  .sn-search__item-desc {
    font-family: var(--sn-mono);
    font-size: 10px;
    color: var(--sn-muted);
  }

  @media (hover: hover) {
    .sn-search__item:hover {
      background: var(--sn-card-bg-hover);
      border-color: var(--sn-card-border-hover);
    }
  }

  /* ---------------- 移动端 Dock ---------------- */
  .sn-dock {
    position: fixed;
    left: 0;
    right: 0;
    bottom: calc(12px + env(safe-area-inset-bottom, 0px));
    z-index: 92;
    display: flex;
    justify-content: center;
    pointer-events: none;
  }

  .sn-dock__inner {
    pointer-events: auto;
    width: min(366px, calc(100% - 24px));
    height: 60px;
    padding: 6px;
    display: flex;
    gap: 4px;
    border-radius: 24px;
    background: var(--sn-bg);
    border: 1px solid var(--sn-border);
    box-shadow: 0 12px 36px -12px rgba(14, 116, 198, 0.28), inset 0 1px 0 rgba(255, 255, 255, 0.6);
  }

  /* ≤639：Dock、导航与内容卡共用同一个页面 gutter，左右边距严格相等 */
  @media (max-width: 639px) {
    .sn-dock__inner {
      width: calc(100% - var(--ui-page-gutter) * 2);
      max-width: none;
    }
  }

  .sn-dock__item {
    position: relative;
    flex: 1;
    min-width: 0;
    height: 46px;
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    gap: 2px;
    border: 1px solid transparent;
    border-radius: 16px;
    background: transparent;
    color: var(--sn-dock-fg);
    text-decoration: none;
    cursor: pointer;
    transition: transform 200ms var(--sn-ease-std), background-color 200ms var(--sn-ease-std),
      color 200ms var(--sn-ease-std);
  }

  .sn-dock__item:active {
    transform: scale(0.95);
  }

  .sn-dock__item.is-active {
    color: var(--sn-item-fg-active);
    background: var(--sn-active-bg);
    border-color: var(--sn-pill-border);
    box-shadow: 0 4px 14px -6px rgba(14, 165, 233, 0.45);
  }

  .sn-icon--dock {
    width: 18px;
    height: 18px;
    opacity: 0.9;
  }

  .sn-dock__label {
    font-size: 10px;
    font-weight: 600;
    line-height: 1;
    white-space: nowrap;
  }

  .sn-dock__marker {
    position: absolute;
    bottom: 3px;
    left: 50%;
    width: 16px;
    height: 2.5px;
    margin-left: -8px;
    border-radius: 999px;
    background: linear-gradient(90deg, #38bdf8, #22d3ee, #f472b6);
  }

  /* ---------------- 移动端抽屉：遮罩 + 贴左面板 ---------------- */
  .sn-drawer {
    position: fixed;
    inset: 0;
    z-index: 200;
    display: flex;
    justify-content: flex-start;
    background: var(--sn-drawer-bg);
    backdrop-filter: blur(40px);
    -webkit-backdrop-filter: blur(40px);
  }

  /* 面板：贴左、右侧圆角（参考站同款方向），宽度 min(86vw, 344px)；
     内容仍在面板内原样排布，卡片 / 图标 / 字号 / 间距一律不动 */
  .sn-drawer__panel {
    box-sizing: border-box;
    display: flex;
    flex-direction: column;
    width: min(86vw, 344px);
    height: 100%;
    border-radius: 0 24px 24px 0;
    background: var(--sn-drawer-panel-bg);
    box-shadow: 18px 0 48px -24px rgba(0, 0, 0, 0.38);
    overflow: hidden;
  }

  .sn-drawer__head {
    display: flex;
    align-items: center;
    gap: 10px;
    flex-shrink: 0;
    padding: 16px 20px;
    border-bottom: 1px solid var(--sn-divider);
  }

  .sn-drawer__avatar {
    width: 40px;
    height: 40px;
    border-radius: 50%;
  }

  .sn-drawer__names {
    display: flex;
    flex-direction: column;
    gap: 2px;
    flex: 1;
    min-width: 0;
  }

  .sn-drawer__name {
    font-size: 14px;
    font-weight: 600;
    color: var(--sn-title);
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
  }

  .sn-drawer__tag {
    font-family: var(--sn-mono);
    font-size: 10px;
    letter-spacing: 0.08em;
    color: var(--sn-muted);
  }

  .sn-drawer__close {
    width: 36px;
    height: 36px;
    flex-shrink: 0;
    display: grid;
    place-items: center;
    border-radius: 12px;
    border: 1px solid var(--sn-btn-border);
    background: var(--sn-btn-bg);
    color: var(--sn-control-fg);
    cursor: pointer;
    transition: transform 150ms var(--sn-ease-std);
  }

  .sn-drawer__close:active {
    transform: scale(0.96);
  }

  .sn-drawer__close .sn-icon {
    width: 16px;
    height: 16px;
    opacity: 1;
  }

  .sn-drawer__list {
    flex: 1;
    min-height: 0;
    overflow-y: auto;
    padding: 10px 20px;
    /* 竖向滚动条隐藏，内容仍可用滚轮 / 触控滚动；右侧 20px 内边距保留，内容不贴边 */
    scrollbar-width: none;
    -ms-overflow-style: none;
    display: flex;
    flex-direction: column;
    gap: 6px;
  }

  .sn-drawer__list::-webkit-scrollbar {
    display: none;
    width: 0;
    height: 0;
  }

  .sn-drawer__group {
    display: flex;
    flex-direction: column;
    gap: 6px;
  }

  .sn-drawer__item {
    display: flex;
    align-items: center;
    gap: 10px;
    width: 100%;
    height: 50px;
    flex-shrink: 0;
    padding: 0 16px;
    border-radius: 16px;
    border: 1px solid var(--sn-drawer-item-border);
    background: var(--sn-drawer-item-bg);
    color: var(--sn-drawer-fg);
    text-decoration: none;
    font-size: 16px;
    font-weight: 500;
    text-align: left;
    cursor: pointer;
    animation: sn-link-rise 500ms var(--sn-ease-soft) both;
  }

  .sn-icon--drawer {
    width: 16px;
    height: 16px;
    opacity: 0.85;
    color: var(--sn-control-fg);
  }

  .sn-drawer__item.is-active {
    color: var(--sn-item-fg-active);
    background: var(--sn-active-bg);
    border-color: var(--sn-pill-border);
  }

  .sn-drawer__item.is-active .sn-icon--drawer {
    color: #0284c7;
    opacity: 1;
  }

  .sn-drawer__label {
    flex: 1;
    min-width: 0;
  }

  .sn-icon--drawer-caret {
    width: 14px;
    height: 14px;
    color: var(--sn-muted);
    transition: transform 200ms var(--sn-ease-std);
  }

  .sn-icon--drawer-caret.is-open {
    transform: rotate(180deg);
  }

  .sn-drawer__sub {
    /* 子项改为一行一个的垂直排列；左侧缩进对齐父项文字起点（12 内边距 + 20 图标 + 12 间距 = 44） */
    display: flex;
    flex-direction: column;
    flex-wrap: nowrap;
    align-items: flex-start;
    gap: 6px;
    padding: 2px 4px 4px 44px;
  }

  .sn-drawer__sublink {
    display: inline-flex;
    align-items: center;
    gap: 6px;
    height: 36px;
    padding: 0 12px;
    border-radius: 12px;
    background: var(--sn-drawer-item-bg);
    border: 1px solid var(--sn-drawer-item-border);
    font-size: 13px;
    font-weight: 500;
    color: var(--sn-drawer-fg);
    text-decoration: none;
  }

  .sn-drawer__sublink .sn-icon {
    width: 13px;
    height: 13px;
    opacity: 0.8;
  }

  .sn-drawer__foot {
    flex-shrink: 0;
    display: flex;
    flex-wrap: wrap;
    gap: 10px;
    padding: 12px 20px calc(12px + env(safe-area-inset-bottom, 0px));
    border-top: 1px solid var(--sn-divider);
  }

  .sn-drawer__btn {
    flex: 1 1 0;
    min-width: 120px;
    display: inline-flex;
    align-items: center;
    justify-content: center;
    gap: 8px;
    height: 50px;
    border-radius: 16px;
    border: 1px solid var(--sn-drawer-item-border);
    background: var(--sn-drawer-item-bg);
    font-size: 14px;
    font-weight: 600;
    color: var(--sn-control-fg);
    cursor: pointer;
  }

  .sn-drawer__btn .sn-icon {
    width: 15px;
    height: 15px;
    opacity: 0.95;
  }

  /* 抽屉内的登录按钮容器：保持与桌面一致的 40×40 圆形按钮视觉 */
  .sn-drawer__circle {
    flex: 0 0 auto;
    display: inline-flex;
    align-items: center;
    justify-content: center;
    width: 50px;
    height: 50px;
    padding: 0;
    border: none;
    background: transparent;
    cursor: pointer;
  }

  .sn-drawer__user-avatar {
    width: 40px;
    height: 40px;
    flex-shrink: 0;
  }

  @keyframes sn-link-rise {
    from {
      opacity: 0;
      transform: translateY(24px);
    }
    to {
      opacity: 1;
      transform: none;
    }
  }

  /* 抽屉：遮罩淡入 + 面板从左侧滑出（贴左，右侧圆角） */
  .sn-drawer-enter-active,
  .sn-drawer-leave-active {
    transition: opacity 240ms var(--sn-ease-std);
  }

  .sn-drawer-enter-active .sn-drawer__panel,
  .sn-drawer-leave-active .sn-drawer__panel {
    transition: transform 240ms var(--sn-ease-soft);
  }

  .sn-drawer-enter-from,
  .sn-drawer-leave-to {
    opacity: 0;
  }

  .sn-drawer-enter-from .sn-drawer__panel,
  .sn-drawer-leave-to .sn-drawer__panel {
    transform: translateX(-100%);
  }

  /* ---------------- 断点适配 ---------------- */
  @media (min-width: 1280px) {
    .sn-item {
      font-size: 12.5px;
      padding: 6px 8px;
    }
  }

  /* 1024–1120：收品牌宽度与条体内边距，避免菜单挤压 */
  @media (max-width: 1120px) {
    .sn-brand__link {
      max-width: 148px;
    }

    .sn-brand__title {
      font-size: 14px;
    }
  }

  @media (max-width: 1023px) {
    /* 窄屏不再写死 16px：导航与内容卡、底部 Dock 共用同一个页面 gutter（≤767 为 8px） */
    .sn-header__inner {
      max-width: 100%;
      padding: 0 var(--ui-page-gutter);
    }

    .sn-bar {
      gap: 6px;
      padding: 0 12px;
    }

    .sn-brand__link {
      max-width: 132px;
    }

    .sn-brand__title {
      font-size: 14.5px;
    }

    .sn-actions {
      gap: 5px;
    }
  }

  @media (max-width: 380px) {
    .sn-brand__link {
      max-width: 108px;
    }

    .sn-brand__title {
      font-size: 13.5px;
    }

    .sn-brand__sub {
      display: none;
    }

    .sn-actions {
      gap: 4px;
    }

    .sn-actions .sn-icon-btn {
      width: 30px;
      height: 30px;
    }
  }

  @media (max-width: 1023px) and (max-height: 480px) {
    .sn-dock {
      bottom: calc(8px + env(safe-area-inset-bottom, 0px));
    }

    .sn-dock__inner {
      height: 52px;
      border-radius: 20px;
    }

    .sn-dock__item {
      height: 38px;
      border-radius: 14px;
    }
  }

  /* ---------------- 用户下拉卡片（沿用旧版样式，逻辑不变） ---------------- */
  .el-dropdown {
    font-size: unset;
    color: unset;
  }

  .el-dropdown-menu {
    padding: 5px 0;
  }

  .el-dropdown-menu__item {
    font-size: unset;
  }

  /* 头像悬停卡片：宽 300 / 圆角 12 / 头像探出卡片顶部 / 条目 46 高 */
  .nav-user-card {
    width: 300px;
    padding: 0 0 12px;
    background: var(--panelBg);
    border-radius: var(--radius-md);
    /* 只淡入，不做位移/缩放，避免干扰共享元素飞行的起止位置测量 */
    animation: navUserCardFade 0.16s ease-out both;
  }

  @keyframes navUserCardFade {
    from {
      opacity: 0;
    }
    to {
      opacity: 1;
    }
  }

  .nav-user-head {
    position: relative;
    display: flex;
    flex-direction: column;
    align-items: center;
    /* 顶部留出 32px 给探出卡片的大头像 */
    padding: 40px 0 8px;
  }

  .nav-user-avatar-wrap {
    /* 与导航头像同构：容器尺寸等于头像，V 角标才能按 26% / 右下 2% 落在同一几何位置 */
    width: 64px;
    height: 64px;
    /* 抵消 head 的 40px 上内边距，让 64px 头像仍从卡片顶部探出 32px，总高不变 */
    margin-top: -72px;
  }

  .nav-user-avatar {
    position: static;
    width: 64px;
    height: 64px;
    background: var(--panelBg);
    box-shadow: 0 0 0 3px var(--panelBg), 0 0 0 4px rgba(31, 31, 31, 0.08);
  }

  .nav-user-name {
    margin-top: 8px;
    max-width: 220px;
    font-size: var(--text-lg);
    font-weight: 600;
    line-height: var(--leading-lg);
    color: var(--panelText);
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  .nav-user-item {
    display: flex;
    align-items: center;
    gap: 12px;
    height: 46px;
    padding: 0 22px;
    font-size: var(--text-md);
    line-height: var(--leading-md);
    color: var(--panelTextSecondary);
    cursor: pointer;
    transition: background 0.2s ease, color 0.2s ease;
  }

  .nav-user-item:hover {
    background: var(--panelHoverBg);
    color: var(--panelText);
  }

  .nav-user-icon {
    font-size: var(--text-lg);
    line-height: var(--leading-lg);
    color: var(--panelTextSecondary);
    transition: color 0.2s ease;
  }

  .nav-user-item:hover .nav-user-icon {
    color: var(--panelText);
  }

  .nav-user-arrow {
    margin-left: auto;
    font-size: var(--text-sm);
    line-height: var(--leading-sm);
    color: var(--greyFont);
  }

  .nav-user-divider {
    margin: 6px 22px;
    border-top: 1px solid var(--panelDivider);
  }

  #outerImg {
    position: fixed;
    top: 0;
    left: 0;
    background: rgba(0, 0, 0, 0.6);
    /* 与 fancybox 灯箱同层级：必须盖住头部导航（z-index:100）与侧栏 */
    z-index: 99999;
    width: 100%;
    height: 100%;
    display: none;
  }

  /* 尊重系统「减少动态效果」：关闭悬停过渡与头像飞行，卡片保留普通淡入 */
  @media (prefers-reduced-motion: reduce) {
    .sn-pill,
    .sn-bar,
    .sn-header,
    .sn-burger__line,
    .sn-icon--chevron,
    .sn-spot,
    .sn-dock__item {
      transition: none !important;
    }

    .sn-drawer__item {
      animation: none;
    }

    .sn-pop-enter-active {
      animation: none;
    }

    .sn-drawer-enter-active,
    .sn-drawer-leave-active {
      transition: none;
    }

    .login-circle,
    .nav-avatar,
    .nav-avatar :deep(img) {
      transition: none;
    }

    .nav-user-avatar {
      transition: none !important;
      transform: none !important;
    }

    .nav-avatar:hover :deep(img) {
      transform: none;
    }
  }
  /* ===== 抽屉头部按参考站结构重排：封面 + 居中大头像 + 站名 + 一行签名 + 社交图标 =====
     只改结构与排布，配色 / 玻璃质感沿用本站既有令牌 */
  .sn-drawer__head {
    position: relative;
    display: block;
    flex-shrink: 0;
    padding: 0;
    border-bottom: 0;
  }

  .sn-drawer__cover {
    height: 18vh;
    min-height: 118px;
    /* 与桌面侧栏个人信息卡（SiteInfoCard .card-banner）同一张站内封面图 */
    background-image: linear-gradient(to bottom, rgba(255, 255, 255, 0) 62%, var(--sn-drawer-panel-bg) 100%),
      url("/images/site-card-bg-sakura.2c9f74.webp");
    background-position: center 35%, center 35%;
    background-size: cover, cover;
    background-repeat: no-repeat, no-repeat;
  }

  /* 关闭按钮：白色圆形，移到封面右上角 */
  .sn-drawer__close {
    position: absolute;
    top: 10px;
    right: 12px;
    width: 34px;
    height: 34px;
    border-radius: 50%;
    border: 1px solid rgba(255, 255, 255, 0.85);
    background: rgba(255, 255, 255, 0.94);
    color: #0c2340;
    box-shadow: 0 4px 12px -6px rgba(6, 24, 44, 0.45);
  }

  .sn-drawer__profile {
    display: flex;
    flex-direction: column;
    align-items: center;
    gap: 4px;
    margin-top: -43px;
    padding: 0 20px 14px;
    text-align: center;
  }

  /* 头像压在封面与内容的交界处，水平居中 */
  .sn-drawer__avatar {
    width: 86px;
    height: 86px;
    border: 3px solid var(--sn-drawer-panel-bg);
    box-shadow: 0 8px 20px -10px rgba(6, 24, 44, 0.5);
  }

  .sn-drawer__avatar img {
    width: 100%;
    height: 100%;
    object-fit: cover;
    border-radius: 50%;
  }

  .sn-drawer__name {
    margin-top: 8px;
    font-size: 17px;
    font-weight: 700;
    text-align: center;
  }

  .sn-drawer__sign {
    max-width: 100%;
    overflow: hidden;
    font-size: 12.5px;
    line-height: 1.5;
    color: var(--sn-muted);
    white-space: nowrap;
    text-overflow: ellipsis;
    text-align: center;
  }

  .sn-drawer__social {
    display: flex;
    align-items: center;
    justify-content: center;
    gap: 26px;
    margin-top: 8px;
  }

  .sn-drawer__social a {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    width: 20px;
    height: 20px;
    color: var(--sn-muted);
    font-size: 20px;
    line-height: 1;
    text-decoration: none;
    transition: color 160ms var(--sn-ease-std);
  }

  .sn-drawer__social a:hover {
    color: var(--sn-item-fg-active);
  }

  .sn-drawer__social svg {
    width: 20px;
    height: 20px;
    display: block;
  }

  /* 菜单列表：行高 58、左图标 20、文字 15；当前项整行淡色 8px 圆角 + 右侧小指示 */
  .sn-drawer__list {
    padding: 8px 16px;
    gap: 2px;
  }

  .sn-drawer__group {
    gap: 2px;
  }

  .sn-drawer__item {
    height: 58px;
    gap: 12px;
    padding: 0 12px;
    border: 1px solid transparent;
    border-radius: 8px;
    background: transparent;
    font-size: 15px;
  }

  .sn-icon--drawer {
    width: 20px;
    height: 20px;
  }

  .sn-drawer__item.is-active {
    background: var(--sn-active-bg);
    border-color: transparent;
  }

  .sn-drawer__item.is-active::after {
    content: "";
    flex: 0 0 auto;
    width: 6px;
    height: 6px;
    margin-left: 2px;
    border-radius: 50%;
    background: var(--sn-item-fg-active);
  }

  .sn-drawer__item.is-active .sn-drawer__label {
    font-weight: 600;
  }

  /* 遮罩：抽屉以外的区域压暗但保持页面可辨（不要纯白 / 纯灰实心层，也不做模糊） */
  .sn-drawer {
    background: rgba(9, 19, 33, 0.42);
    backdrop-filter: none;
    -webkit-backdrop-filter: none;
  }

  :global(html.dark) .sn-drawer {
    background: rgba(0, 0, 0, 0.56);
  }

  /* 底部标识条：三行按钮的相对间距保持原样，整块随列表收缩自然上移 */
  .sn-drawer__foot {
    gap: 10px;
    padding: 12px 20px calc(12px + env(safe-area-inset-bottom, 0px));
  }

  .sn-drawer__badge {
    flex: 1 1 100%;
    min-width: 0;
    max-width: 100%;
    box-sizing: border-box;
    display: flex;
    align-items: center;
    justify-content: center;
    gap: 6px;
    padding: 2px 0;
    border: 0;
    background: none;
    color: var(--sn-muted);
    font-size: 12px;
    line-height: 1.3;
  }

  .sn-drawer__badge-icon {
    flex: 0 0 auto;
    width: 15px;
    height: 15px;
    opacity: 0.9;
  }

  .sn-drawer__badge-text {
    min-width: 0;
    overflow: hidden;
    white-space: nowrap;
    text-overflow: ellipsis;
  }
</style>

<style>
  /* 前台页面级滚动条隐藏：滚动仍可用滚轮 / 触控；下拉面板、代码块、抽屉列表等内部滚动区各自保留滚动条 */
  html.site-hide-scrollbar {
    scrollbar-width: none;
    -ms-overflow-style: none;
  }

  html.site-hide-scrollbar::-webkit-scrollbar,
  html.site-hide-scrollbar body::-webkit-scrollbar {
    width: 0;
    height: 0;
    display: none;
  }

  /* 头像下拉卡片 teleport 到 body，popper 外框需用非 scoped 样式重置 */
  .nav-user-popper.el-popper {
    padding: 0;
    border: none;
    border-radius: var(--radius-md);
    background: var(--panelBg);
    box-shadow: 0 8px 28px rgba(0, 0, 0, 0.14);
  }

  .nav-user-popper .el-popper__arrow {
    display: none;
  }

  /* 卡片头像要探出卡片顶部：Element Plus 下拉内容外层的 el-scrollbar（overflow:hidden）会裁掉它 */
  .nav-user-popper .el-scrollbar {
    overflow: visible !important;
  }

  .nav-user-popper .el-scrollbar__wrap {
    overflow: visible !important;
  }

  .nav-user-popper .el-scrollbar__bar {
    display: none;
  }

  /* 关掉 Element Plus 自带的缩放展开：整卡缩放会盖住「头像飞入」的位移，也导致测量到缩放中的尺寸 */
  .nav-user-popper.el-zoom-in-top-enter-active,
  .nav-user-popper.el-zoom-in-top-leave-active {
    transition: none !important;
  }

  .nav-user-popper.el-zoom-in-top-enter-from,
  .nav-user-popper.el-zoom-in-top-leave-to {
    opacity: 1 !important;
    transform: none !important;
  }

  /* 共享元素飞行开始前先藏住卡片头像（含角标）：否则卡片挂载的第一帧会和导航头像同时出现（开局重影） */
  @media (prefers-reduced-motion: no-preference) {
    .nav-user-popper .nav-user-head .identity-v-wrap {
      visibility: hidden;
    }
  }

  /* ===== 导航焦点样式：去掉浏览器默认的黑色方框 =====
     鼠标 hover / 点击不出框，只保留现有浅底高亮；
     键盘（Tab）操作改用 2px 主题蓝描边，仍然可见可辨 */
  .sn-bar a,
  .sn-bar button,
  .sn-panel a,
  .sn-panel button,
  .sn-drawer a,
  .sn-drawer button,
  .nav-user-popper a,
  .nav-user-popper button,
  .nav-user-popper .nav-user-item,
  .nav-user-popper .identity-v-wrap {
    outline: none;
    -webkit-tap-highlight-color: transparent;
  }

  .sn-bar a:focus,
  .sn-bar button:focus,
  .sn-panel a:focus,
  .sn-panel button:focus,
  .sn-drawer a:focus,
  .sn-drawer button:focus,
  .nav-user-popper a:focus,
  .nav-user-popper button:focus,
  .nav-user-popper .nav-user-item:focus {
    outline: none;
    box-shadow: none;
  }

  .sn-bar a:focus-visible,
  .sn-bar button:focus-visible,
  .sn-panel a:focus-visible,
  .sn-panel button:focus-visible,
  .sn-drawer a:focus-visible,
  .sn-drawer button:focus-visible,
  .nav-user-popper a:focus-visible,
  .nav-user-popper button:focus-visible,
  .nav-user-popper .nav-user-item:focus-visible {
    outline: 2px solid var(--textBlue, #0284c7);
    outline-offset: 2px;
  }

  /* 网站灰度遮罩：用 backdrop-filter 去色，避免 filter 影响页面内 fixed 背景定位 */
  .site-gray-overlay {
    position: fixed;
    inset: 0;
    z-index: 2147483000;
    pointer-events: none;
    -webkit-backdrop-filter: grayscale(1);
    backdrop-filter: grayscale(1);
  }

  /* 窄屏底部有 Dock 时，悬浮播放器与返回顶部整体上移，避免与 Dock 互相遮挡；
     播放器在 ≤639 固定 right 12 / bottom 86（与 Dock 顶部仍留 20px 以上），
     返回顶部保持「胶囊上方 12px」：86 + 50 + 12 = 148 */
  @media (max-width: 1023px) {
    body.sn-dock-on .bgm-dock {
      bottom: calc(86px + env(safe-area-inset-bottom, 0px));
    }

    body.sn-dock-on .bgm-top {
      bottom: calc(148px + env(safe-area-inset-bottom, 0px));
    }
  }
</style>
