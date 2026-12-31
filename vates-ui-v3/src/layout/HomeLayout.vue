<template>
  <div>
    <!-- 网站灰度：到设定时间后整体去色，后台页面不受影响 -->
    <div v-if="siteGrayActive" class="site-gray-overlay" aria-hidden="true"></div>
    <!-- el过渡动画 -->
    <transition name="el-fade-in-linear">
      <!-- 导航栏 -->
      <div v-show="toolbar.visible || ($common.mobile() || mobile)"
           class="toolbar-content myBetween"
           :class="{ 'is-over-image': headerOnImage, 'is-scrolled': toolbarScrolled }">
        <!-- 站点标识：后台「网站设置 → 站点 LOGO」独立配置，配置了就显示图片，否则回退文字站名 -->
        <div class="toolbar-title" @click="$router.push({path: '/'})">
          <img v-if="siteLogo && !logoError"
               :src="siteLogo"
               :alt="siteName"
               class="toolbar-logo"
               :class="{ 'toolbar-logo--mobile': isMobileLogo }"
               @error="logoError = true">
          <h2 v-else>{{ siteName }}</h2>
        </div>

        <!-- 手机导航按钮 -->
        <div v-if="$common.mobile() || mobile"
             class="toolbar-mobile-menu"
             @click="toolbarDrawer = !toolbarDrawer">
          <el-icon><Operation /></el-icon>
        </div>

        <!-- 导航列表 -->
        <div v-else>
          <ul class="scroll-menu">
            <!-- 导航项由后台「导航管理」控制显示与排序 -->
            <template v-for="navKey in visibleNavKeys" :key="navKey">
              <!-- 主页 -->
              <li v-if="navKey === 'home'" class="nav-pill-cell" @click="$router.push({path: '/'})">
                <div class="nav-pill" :class="{ 'is-active': $route.path === '/' }">
                  <i class="fa fa-home" aria-hidden="true"></i> <span>主页</span>
                </div>
              </li>

              <!-- 文章：文章列表 / 分类 / 图谱 / 归档 -->
              <li v-else-if="navKey === 'article'" class="article-menu-cell">
                <NavDropdown label="文章"
                             variant="article"
                             :trigger-icon="icons.list"
                             :items="articleMenuItems"></NavDropdown>
              </li>

              <!-- 社交：友链 / 朋友圈 / 留言 -->
              <li v-else-if="navKey === 'social'" class="article-menu-cell">
                <NavDropdown label="社交"
                             variant="article"
                             :trigger-icon="icons.social"
                             :items="socialMenuItems"
                             :active="socialActive"></NavDropdown>
              </li>

              <!-- 我的：随笔 / 相册 / 哔哩哔哩 / 我的设备 -->
              <li v-else-if="navKey === 'dynamic'" class="article-menu-cell">
                <NavDropdown label="我的"
                             variant="article"
                             :trigger-icon="icons.dynamic"
                             :items="dynamicMenuItems"
                             :active="dynamicActive"></NavDropdown>
              </li>

              <!-- 音乐：站内音乐页（页面级大播放器） -->
              <li v-else-if="navKey === 'music'" class="nav-pill-cell" @click="$router.push({path: '/music'})">
                <div class="nav-pill" :class="{ 'is-active': $route.path === '/music' }">
                  <svg class="nav-music-icon" viewBox="0 0 24 24" aria-hidden="true" focusable="false">
                    <path d="M9 18V5l12-2v13" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round"/>
                    <circle cx="6" cy="18" r="3" fill="currentColor"/>
                    <circle cx="18" cy="16" r="3" fill="currentColor"/>
                  </svg> <span>音乐</span>
                </div>
              </li>

              <!-- 茶室：独立页面，整页跳转（不走 vue-router，不参与当前项高亮） -->
              <li v-else-if="navKey === 'chat'" class="nav-pill-cell">
                <a class="nav-pill nav-chat-link" href="/chat/">
                  <svg class="nav-chat-icon" viewBox="0 0 24 24" aria-hidden="true" focusable="false">
                    <path d="M4 5.5h16v10H9l-5 4z" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round"/>
                    <path d="M8 9.5h8M8 12.5h5" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round"/>
                  </svg> <span>茶室</span>
                </a>
              </li>

              <!-- 关于：关于我 / 打赏 / 站点统计 -->
              <li v-else-if="navKey === 'about'" class="article-menu-cell">
                <NavDropdown label="关于"
                             variant="article"
                             :trigger-icon="icons.info"
                             :items="aboutMenuItems"></NavDropdown>
              </li>
            </template>

            <!-- 后台（仅管理员登录后显示） -->
            <li v-if="adminLoggedIn" class="nav-pill-cell" @click="goAdmin()">
              <div class="nav-pill">
                <svg class="admin-nav-icon" viewBox="0 0 1024 1024" aria-hidden="true" focusable="false">
                  <path fill="currentColor" d="M544 768v128h192a32 32 0 1 1 0 64H288a32 32 0 1 1 0-64h192V768H192A128 128 0 0 1 64 640V256a128 128 0 0 1 128-128h640a128 128 0 0 1 128 128v384a128 128 0 0 1-128 128zM192 192a64 64 0 0 0-64 64v384a64 64 0 0 0 64 64h640a64 64 0 0 0 64-64V256a64 64 0 0 0-64-64z"/>
                </svg>
                <span>后台</span>
              </div>
            </li>

            <!-- 未登录：圆形登录按钮（色值用项目蓝）；已登录：头像 + 下拉 -->
            <li v-if="$common.isEmpty($store.state.currentUser)" class="login-cell">
              <button type="button" class="login-circle"
                      @click="$router.push({path: '/user'})">登录</button>
            </li>
            <li v-else class="avatar-cell">
              <el-dropdown placement="bottom-end"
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
            </li>
          </ul>
        </div>
      </div>
    </transition>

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

    <el-drawer v-model="toolbarDrawer"
               :show-close="false"
               size="86%"
               class="toolbarDrawer"
               title="欢迎光临"
               direction="ltr">
      <div>
        <ul class="small-menu">
          <!-- 导航项由后台「导航管理」控制显示与排序 -->
          <template v-for="navKey in visibleNavKeys" :key="navKey">
            <li v-if="navKey === 'home'" class="nav-pill-cell" @click="smallMenu({path: '/'})">
              <div class="nav-pill" :class="{ 'is-active': $route.path === '/' }">
                <i class="fa fa-home" aria-hidden="true"></i> <span>主页</span>
              </div>
            </li>

            <li v-else-if="navKey === 'article'" class="drawer-article-menu">
              <NavDropdown label="文章" inline
                           variant="article"
                           :trigger-icon="icons.list"
                           :items="articleMenuItems"></NavDropdown>
            </li>

            <!-- 社交：友链 / 朋友圈 / 留言 -->
            <li v-else-if="navKey === 'social'" class="drawer-article-menu">
              <NavDropdown label="社交" inline
                           variant="article"
                           :trigger-icon="icons.social"
                           :items="socialMenuItems"
                           :active="socialActive"></NavDropdown>
            </li>

            <!-- 我的：随笔 / 相册 / 哔哩哔哩 / 我的设备 -->
            <li v-else-if="navKey === 'dynamic'" class="drawer-article-menu">
              <NavDropdown label="我的" inline
                           variant="article"
                           :trigger-icon="icons.dynamic"
                           :items="dynamicMenuItems"
                           :active="dynamicActive"></NavDropdown>
            </li>

            <!-- 音乐：站内音乐页（抽屉内为直链） -->
            <li v-else-if="navKey === 'music'" class="nav-pill-cell" @click="smallMenu({path: '/music'})">
              <div class="nav-pill" :class="{ 'is-active': $route.path === '/music' }">
                <svg class="nav-music-icon" viewBox="0 0 24 24" aria-hidden="true" focusable="false">
                  <path d="M9 18V5l12-2v13" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round"/>
                  <circle cx="6" cy="18" r="3" fill="currentColor"/>
                  <circle cx="18" cy="16" r="3" fill="currentColor"/>
                </svg> <span>音乐</span>
              </div>
            </li>

            <!-- 茶室：独立页面，整页跳转（抽屉内同为直链，不走 vue-router） -->
            <li v-else-if="navKey === 'chat'" class="nav-pill-cell">
              <a class="nav-pill nav-chat-link" href="/chat/">
                <svg class="nav-chat-icon" viewBox="0 0 24 24" aria-hidden="true" focusable="false">
                  <path d="M4 5.5h16v10H9l-5 4z" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round"/>
                  <path d="M8 9.5h8M8 12.5h5" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round"/>
                </svg> <span>茶室</span>
              </a>
            </li>

            <!-- 关于：关于我 / 打赏 / 站点统计 -->
            <li v-else-if="navKey === 'about'" class="drawer-article-menu">
              <NavDropdown label="关于" inline
                           variant="article"
                           :trigger-icon="icons.info"
                           :items="aboutMenuItems"></NavDropdown>
            </li>
          </template>

          <!-- 后台（仅管理员登录后显示） -->
          <li v-if="adminLoggedIn" class="nav-pill-cell" @click="goAdmin()">
            <div class="nav-pill">
              <svg class="admin-nav-icon" viewBox="0 0 1024 1024" aria-hidden="true" focusable="false">
                <path fill="currentColor" d="M544 768v128h192a32 32 0 1 1 0 64H288a32 32 0 1 1 0-64h192V768H192A128 128 0 0 1 64 640V256a128 128 0 0 1 128-128h640a128 128 0 0 1 128 128v384a128 128 0 0 1-128 128zM192 192a64 64 0 0 0-64 64v384a64 64 0 0 0 64 64h640a64 64 0 0 0 64-64V256a64 64 0 0 0-64-64z"/>
              </svg>
              <span>后台</span>
            </div>
          </li>

          <template v-if="$common.isEmpty($store.state.currentUser)">
            <li class="drawer-login" @click="smallMenu({path: '/user'})">
              <span class="login-circle">登录</span>
            </li>
          </template>
          <template v-else>
            <li class="drawer-user-head">
              <span class="identity-v-wrap">
                <el-avatar class="drawer-user-avatar" :size="56" :src="userAvatar"
                           :src-set="$avatar.srcSet(userAvatar, 56)" :alt="userName + '的头像'" fit="inherit"></el-avatar>
              </span>
              <div class="nav-user-name">{{ userDisplayName }}</div>
            </li>
            <li class="nav-user-item" @click="smallMenu({path: '/user'})">
              <el-icon class="nav-user-icon"><User /></el-icon>
              <span>个人中心</span>
              <el-icon class="nav-user-arrow"><ArrowRight /></el-icon>
            </li>
            <li class="nav-user-divider"></li>
            <li class="nav-user-item" @click="smallMenuLogout()">
              <el-icon class="nav-user-icon"><SwitchButton /></el-icon>
              <span>退出登录</span>
            </li>
          </template>
        </ul>
      </div>
    </el-drawer>
  </div>
</template>

<script>
  import { h } from 'vue'
  import { allowAdminEntry, clearAdminEntry } from '../utils/adminEntry'
  import { pageOpenState } from '../utils/pageOpen'
  import { fetchWebInfo } from '../utils/siteInfo'
  import { afterFirstPaint } from '../utils/afterPaint'
  import { applyDocumentMeta } from '../utils/pageMeta'
  import { mergeNavConfig } from '../utils/navOrder'
  import LoginDialog from '../components/common/LoginDialog.vue'
  import NavDropdown from '../components/common/NavDropdown.vue'
  import FloatingMusicPlayer from '../components/common/FloatingMusicPlayer.vue'
  import BackToTop from '../components/common/BackToTop.vue'
  import BilibiliSolidIcon from '../components/common/BilibiliSolidIcon'
  import { DeviceSolidIcon } from '../components/common/DeviceSolidIcon'
  import { ArrowRight, InfoFilled, List, SwitchButton, User } from '@element-plus/icons-vue'

  // 下拉项与图标放在模块作用域，避免图标组件被 Vue 的响应式包装
  // 「社交」「我的」的实心图标在下方 UserSolidIcon / UsersSolidIcon 定义后再挂载
  const NAV_ICONS = {
    list: List,
    info: InfoFilled
  }

  // 文章下拉的实心图标：归档（圆角方块 + 下载箭头）、分类（实心文件夹）、标签（#）
  const ArchiveSolidIcon = {
    name: 'ArchiveSolidIcon',
    render() {
      return h('svg', {
        viewBox: '0 0 24 24',
        width: '1em',
        height: '1em',
        fill: 'none',
        'aria-hidden': 'true'
      }, [
        h('rect', {x: 3, y: 3, width: 18, height: 18, rx: 5, fill: 'currentColor'}),
        h('path', {
          d: 'M12 6.8v5.6',
          stroke: 'var(--panelBg, #ffffff)',
          'stroke-width': 1.9,
          'stroke-linecap': 'round'
        }),
        h('path', {
          d: 'm9.3 10 2.7 2.7L14.7 10',
          stroke: 'var(--panelBg, #ffffff)',
          'stroke-width': 1.9,
          'stroke-linecap': 'round',
          'stroke-linejoin': 'round'
        }),
        h('path', {
          d: 'M8.6 16.2h6.8',
          stroke: 'var(--panelBg, #ffffff)',
          'stroke-width': 1.9,
          'stroke-linecap': 'round'
        })
      ])
    }
  }

  // 图谱：三个实心节点用连线串起来
  const GraphSolidIcon = {
    name: 'GraphSolidIcon',
    render() {
      return h('svg', {
        viewBox: '0 0 24 24',
        width: '1em',
        height: '1em',
        fill: 'none',
        'aria-hidden': 'true'
      }, [
        h('path', {
          d: 'M7 6.6h10M7 6.6l4.4 9.6M17 6.6l-4.4 9.6',
          stroke: 'currentColor',
          'stroke-width': 2,
          'stroke-linecap': 'round'
        }),
        h('circle', {cx: 7, cy: 6.4, r: 2.7, fill: 'currentColor'}),
        h('circle', {cx: 17, cy: 6.4, r: 2.7, fill: 'currentColor'}),
        h('circle', {cx: 12, cy: 17.2, r: 2.7, fill: 'currentColor'})
      ])
    }
  }

  const FolderSolidIcon = {
    name: 'FolderSolidIcon',
    render() {
      return h('svg', {
        viewBox: '0 0 24 24',
        width: '1em',
        height: '1em',
        fill: 'none',
        'aria-hidden': 'true'
      }, [
        h('path', {
          d: 'M3.2 7.2A2.2 2.2 0 0 1 5.4 5h3.9l2.1 2.5h7.2a2.2 2.2 0 0 1 2.2 2.2v7.6a2.2 2.2 0 0 1-2.2 2.2H5.4a2.2 2.2 0 0 1-2.2-2.2z',
          fill: 'currentColor'
        })
      ])
    }
  }

  const HashSolidIcon = {
    name: 'HashSolidIcon',
    render() {
      return h('svg', {
        viewBox: '0 0 24 24',
        width: '1em',
        height: '1em',
        fill: 'none',
        'aria-hidden': 'true'
      }, [
        h('path', {
          d: 'M9.4 4.2 7.8 19.8M16.2 4.2l-1.6 15.6M4.8 9.4h14.6M4.2 14.6h14.6',
          stroke: 'currentColor',
          'stroke-width': 2.2,
          'stroke-linecap': 'round'
        })
      ])
    }
  }

  // 文章列表：实心文档 + 两行白色列表线，与归档/分类/标签同一套实心风格
  const DocumentSolidIcon = {
    name: 'DocumentSolidIcon',
    render() {
      return h('svg', {
        viewBox: '0 0 24 24',
        width: '1em',
        height: '1em',
        fill: 'none',
        'aria-hidden': 'true'
      }, [
        h('path', {
          d: 'M6 3.6h8.6l4 4V20a1.4 1.4 0 0 1-1.4 1.4H6A1.4 1.4 0 0 1 4.6 20V5A1.4 1.4 0 0 1 6 3.6z',
          fill: 'currentColor'
        }),
        h('path', {
          d: 'M8.4 11h7.2M8.4 14.6h7.2M8.4 18.2h4.6',
          stroke: 'var(--panelBg, #ffffff)',
          'stroke-width': 1.7,
          'stroke-linecap': 'round'
        })
      ])
    }
  }

  // RSS 订阅：左下实心圆点 + 两道向右上扩散的同心弧线
  const RssFeedIcon = {
    name: 'RssFeedIcon',
    render() {
      return h('svg', {
        viewBox: '0 0 24 24',
        width: '1em',
        height: '1em',
        fill: 'none',
        'aria-hidden': 'true'
      }, [
        h('circle', {cx: 5.8, cy: 18.2, r: 2.4, fill: 'currentColor'}),
        h('path', {
          d: 'M4.2 11.6a8.4 8.4 0 0 1 8.2 8.2',
          stroke: 'currentColor',
          'stroke-width': 2.2,
          'stroke-linecap': 'round'
        }),
        h('path', {
          d: 'M4.2 5a15 15 0 0 1 14.8 14.8',
          stroke: 'currentColor',
          'stroke-width': 2.2,
          'stroke-linecap': 'round'
        })
      ])
    }
  }

  // Atom 订阅：三条交叉椭圆轨道 + 中心原子核
  const AtomFeedIcon = {
    name: 'AtomFeedIcon',
    render() {
      return h('svg', {
        viewBox: '0 0 24 24',
        width: '1em',
        height: '1em',
        fill: 'none',
        'aria-hidden': 'true'
      }, [
        h('ellipse', {
          cx: 12,
          cy: 12,
          rx: 9.2,
          ry: 3.9,
          stroke: 'currentColor',
          'stroke-width': 1.7
        }),
        h('ellipse', {
          cx: 12,
          cy: 12,
          rx: 9.2,
          ry: 3.9,
          stroke: 'currentColor',
          'stroke-width': 1.7,
          transform: 'rotate(60 12 12)'
        }),
        h('ellipse', {
          cx: 12,
          cy: 12,
          rx: 9.2,
          ry: 3.9,
          stroke: 'currentColor',
          'stroke-width': 1.7,
          transform: 'rotate(120 12 12)'
        }),
        h('circle', {cx: 12, cy: 12, r: 2.1, fill: 'currentColor'})
      ])
    }
  }

  // 文章下拉：文章列表（独立列表页）→ 图谱 → 归档 → 分类 → 标签 → 订阅
  // 订阅项指向站内订阅页 /rss、/atom（页内引用真实 feed /rss.xml、/atom.xml）
  const ARTICLE_MENU_ITEMS = [
    {label: '文章列表', to: '/sort', icon: DocumentSolidIcon},
    {label: '图谱', to: '/graph', icon: GraphSolidIcon},
    {label: '归档', to: '/archive', icon: ArchiveSolidIcon},
    {label: '分类', to: '/categories', icon: FolderSolidIcon},
    {label: '标签', to: '/tags', icon: HashSolidIcon},
    {label: 'RSS 订阅', to: '/rss', icon: RssFeedIcon},
    {label: 'Atom 订阅', to: '/atom', icon: AtomFeedIcon}
  ]

  // 博客日志：实心表盘 + 白色指针 + 左上角回溯箭头
  const HistoryIcon = {
    name: 'HistoryIcon',
    render() {
      return h('svg', {
        viewBox: '0 0 24 24',
        width: '1em',
        height: '1em',
        fill: 'none',
        'aria-hidden': 'true'
      }, [
        h('circle', {cx: 12.6, cy: 12.8, r: 7.4, fill: 'currentColor'}),
        h('path', {
          d: 'M12.6 8.8v4.6l3.1 1.8',
          stroke: 'var(--panelBg, #ffffff)',
          'stroke-width': 1.8,
          'stroke-linecap': 'round',
          'stroke-linejoin': 'round'
        }),
        h('path', {
          d: 'M3.6 3.6v4.8h4.8',
          stroke: 'currentColor',
          'stroke-width': 2,
          'stroke-linecap': 'round',
          'stroke-linejoin': 'round'
        }),
        h('path', {
          d: 'M4.2 8.2a8.4 8.4 0 0 1 4.4-4.2',
          stroke: 'currentColor',
          'stroke-width': 2,
          'stroke-linecap': 'round'
        })
      ])
    }
  }

  // 项目更新日志：实心文档 + 折角与文本线
  const ScrollPenIcon = {
    name: 'ScrollPenIcon',
    render() {
      return h('svg', {
        viewBox: '0 0 24 24',
        width: '1em',
        height: '1em',
        fill: 'none',
        'aria-hidden': 'true'
      }, [
        h('path', {
          d: 'M6 3.4h8.4L19 7.9v12.7H6z',
          fill: 'currentColor'
        }),
        h('path', {
          d: 'M14.2 3.7v4.3h4.3',
          stroke: 'var(--panelBg, #ffffff)',
          'stroke-width': 1.6,
          'stroke-linejoin': 'round'
        }),
        h('path', {
          d: 'M8.9 12.1h7.2M8.9 15.3h5',
          stroke: 'var(--panelBg, #ffffff)',
          'stroke-width': 1.6,
          'stroke-linecap': 'round'
        })
      ])
    }
  }

  // 随笔：实心钢笔
  const PenSolidIcon = {
    name: 'PenSolidIcon',
    render() {
      return h('svg', {
        viewBox: '0 0 24 24',
        width: '1em',
        height: '1em',
        fill: 'none',
        'aria-hidden': 'true'
      }, [
        h('path', {
          d: 'M4 20.2 5.2 16 15.9 5.3a2.3 2.3 0 0 1 3.3 0l.5.5a2.3 2.3 0 0 1 0 3.3L9 19.9 4 20.2Z',
          fill: 'currentColor'
        }),
        h('path', {
          d: 'm14.8 6.4 2.8 2.8',
          stroke: 'var(--panelBg, #ffffff)',
          'stroke-width': 1.6,
          'stroke-linecap': 'round'
        })
      ])
    }
  }

  // 相册：实心相框 + 白色太阳与山形
  const ImageSolidIcon = {
    name: 'ImageSolidIcon',
    render() {
      return h('svg', {
        viewBox: '0 0 24 24',
        width: '1em',
        height: '1em',
        fill: 'none',
        'aria-hidden': 'true'
      }, [
        h('rect', {x: 3.2, y: 4.4, width: 17.6, height: 15.2, rx: 3.2, fill: 'currentColor'}),
        h('circle', {cx: 8.6, cy: 9.4, r: 1.7, fill: 'var(--panelBg, #ffffff)'}),
        h('path', {
          d: 'M4.6 18.8 9.4 13.2l2.9 3.4 2.4-2.7 4.1 4.9Z',
          fill: 'var(--panelBg, #ffffff)'
        })
      ])
    }
  }

  // 留言：实心气泡 + 白色文本线
  const ChatSolidIcon = {
    name: 'ChatSolidIcon',
    render() {
      return h('svg', {
        viewBox: '0 0 24 24',
        width: '1em',
        height: '1em',
        fill: 'none',
        'aria-hidden': 'true'
      }, [
        h('path', {
          d: 'M4.4 5.8a2.4 2.4 0 0 1 2.4-2.4h10.4a2.4 2.4 0 0 1 2.4 2.4v7.4a2.4 2.4 0 0 1-2.4 2.4h-6.7l-3.9 3.2a.7.7 0 0 1-1.1-.55V15.5h-.1a2.4 2.4 0 0 1-2.4-2.4V5.8Z',
          fill: 'currentColor'
        }),
        h('path', {
          d: 'M8 7.6h8M8 10.8h5.6',
          stroke: 'var(--panelBg, #ffffff)',
          'stroke-width': 1.7,
          'stroke-linecap': 'round'
        })
      ])
    }
  }

  // 留言墙：实心墙面 + 白色砖缝
  const WallSolidIcon = {
    name: 'WallSolidIcon',
    render() {
      return h('svg', {
        viewBox: '0 0 24 24',
        width: '1em',
        height: '1em',
        fill: 'none',
        'aria-hidden': 'true'
      }, [
        h('rect', {x: 3.2, y: 4.6, width: 17.6, height: 14.8, rx: 2.6, fill: 'currentColor'}),
        h('path', {
          d: 'M3.6 9.7h16.8M3.6 14.5h16.8',
          stroke: 'var(--panelBg, #ffffff)',
          'stroke-width': 1.5
        }),
        h('path', {
          d: 'M9.2 4.9v4.6M14.8 9.9v4.4M9.2 14.7v4.6',
          stroke: 'var(--panelBg, #ffffff)',
          'stroke-width': 1.5
        })
      ])
    }
  }

  // 打赏：实心礼盒 + 白色缎带
  const GiftSolidIcon = {
    name: 'GiftSolidIcon',
    render() {
      return h('svg', {
        viewBox: '0 0 24 24',
        width: '1em',
        height: '1em',
        fill: 'none',
        'aria-hidden': 'true'
      }, [
        h('rect', {x: 3.4, y: 8.2, width: 17.2, height: 3.8, rx: 1.2, fill: 'currentColor'}),
        h('path', {
          d: 'M5 12.6h14v6.4a1.6 1.6 0 0 1-1.6 1.6H6.6A1.6 1.6 0 0 1 5 19z',
          fill: 'currentColor'
        }),
        h('path', {
          d: 'M12 8.2v12.4',
          stroke: 'var(--panelBg, #ffffff)',
          'stroke-width': 1.8
        }),
        h('path', {
          d: 'M12 8.2c-3.4 0-4.6-1-4.6-2.4S8.6 3.4 9.6 4.2c1 .8 2.4 2.5 2.4 4Z',
          fill: 'currentColor'
        }),
        h('path', {
          d: 'M12 8.2c3.4 0 4.6-1 4.6-2.4s-1.2-2.4-2.2-1.6c-1 .8-2.4 2.5-2.4 4Z',
          fill: 'currentColor'
        })
      ])
    }
  }

  // 站点统计：三根实心柱状
  const ChartSolidIcon = {
    name: 'ChartSolidIcon',
    render() {
      return h('svg', {
        viewBox: '0 0 24 24',
        width: '1em',
        height: '1em',
        fill: 'none',
        'aria-hidden': 'true'
      }, [
        h('rect', {x: 3.6, y: 13.4, width: 4, height: 7, rx: 1.2, fill: 'currentColor'}),
        h('rect', {x: 10, y: 9, width: 4, height: 11.4, rx: 1.2, fill: 'currentColor'}),
        h('rect', {x: 16.4, y: 4.6, width: 4, height: 15.8, rx: 1.2, fill: 'currentColor'})
      ])
    }
  }

  // 关于/社交图标：Bootstrap Icons 的实心单人、双人，16 格视口 + 轻微放大，视觉尺寸对齐其他导航图标
  const UserSolidIcon = {
    name: 'UserSolidIcon',
    render() {
      return h('svg', {
        viewBox: '0 0 16 16',
        width: '1em',
        height: '1em',
        fill: 'currentColor',
        style: { overflow: 'visible' },
        'aria-hidden': 'true'
      }, [
        h('path', {
          d: 'M3 14s-1 0-1-1 1-4 6-4 6 3 6 4-1 1-1 1zm5-6a3 3 0 1 0 0-6 3 3 0 0 0 0 6',
          transform: 'translate(8 8) scale(1.16) translate(-8 -8)'
        })
      ])
    }
  }

  const UsersSolidIcon = {
    name: 'UsersSolidIcon',
    render() {
      return h('svg', {
        viewBox: '0 0 16 16',
        width: '1em',
        height: '1em',
        fill: 'currentColor',
        style: { overflow: 'visible' },
        'aria-hidden': 'true'
      }, [
        h('path', {
          d: 'M7 14s-1 0-1-1 1-4 5-4 5 3 5 4-1 1-1 1zm4-6a3 3 0 1 0 0-6 3 3 0 0 0 0 6m-5.784 6A2.24 2.24 0 0 1 5 13c0-1.355.68-2.75 1.936-3.72A6.3 6.3 0 0 0 5 9c-4 0-5 3-5 4s1 1 1 1zM4.5 8a2.5 2.5 0 1 0 0-5 2.5 2.5 0 0 0 0 5',
          transform: 'translate(8 8) scale(1.16) translate(-8 -8)'
        })
      ])
    }
  }

  // 顶部导航触发器：社交=双人实心，我的=单人实心
  NAV_ICONS.social = UsersSolidIcon
  NAV_ICONS.dynamic = UserSolidIcon

  const ABOUT_MENU_ITEMS = [
    {label: '关于我', to: '/about', icon: UserSolidIcon},
    {label: '打赏', to: '/sponsor', icon: GiftSolidIcon},
    {label: '站点统计', to: '/analytics', icon: ChartSolidIcon},
    {label: '项目更新日志', to: '/changelog', icon: ScrollPenIcon},
    {label: '博客日志', to: '/blog-log', icon: HistoryIcon}
  ]

  const DYNAMIC_MENU_ITEMS = [
    {label: '随笔', to: '/jotting', icon: PenSolidIcon},
    {label: '相册', to: '/travel', icon: ImageSolidIcon},
    {label: '哔哩哔哩', to: '/anime', icon: BilibiliSolidIcon},
    {label: '我的设备', to: '/devices', icon: DeviceSolidIcon}
  ]

  const SOCIAL_MENU_ITEMS = [
    {label: '友链', to: '/favorite', icon: UsersSolidIcon},
    {label: '朋友圈', to: '/moments', icon: ImageSolidIcon},
    {label: '留言', to: '/message', icon: ChatSolidIcon},
    {label: '留言墙', to: '/wall', icon: WallSolidIcon}
  ]

  export default {
    name: 'HomeLayout',
    components: {
      NavDropdown,
      FloatingMusicPlayer,
      BackToTop,
      LoginDialog
    },
    data() {
      return {
        grayNow: Date.now(),
        toolbarDrawer: false,
        mobile: false,
        // ?login=1 触发的登录框与登录后要回跳的站内地址
        loginDialogVisible: false,
        loginRedirect: '',
        // 登录成功准备整页回跳时置位：此时不再清理 query，避免打断跳转
        loginRedirecting: false,
        // 仅用于驱动导航栏的显示/隐藏，与已移除的右侧工具条无关
        scrollTop: 0,
        // 头部是否压在背景图（首页大图 / 诗句横幅 / 登录封面）上：是则加暗色蒙层并改用白字
        headerOnImage: false,
        // 顶栏是否已离开页面顶部：窄屏静止时顶栏透明，滚动后才补玻璃底避免正文文字与图标叠加
        toolbarScrolled: false,
        // 站点 LOGO 加载失败时回退文字站名，避免出现破图
        logoError: false,
        resizeHandler: null,
        // 导航头像 40px 居中在 60px 导航里，底边在 50px；默认 offset 12 会让卡片顶边落在 62px，紧贴导航底边。
        // 改成 32px 后卡片顶边稳定落在 82px（导航底边 60px 以下 22px），卡片本体不再与导航重叠。
        navUserPopperOptions: {
          modifiers: [{ name: 'offset', options: { offset: [0, 32] } }]
        }
      }
    },
    mounted() {
      window.addEventListener('scroll', this.onScrollPage)
      this.$nextTick(() => this.updateHeaderOnImage())
      // 支持 /?login=1&redirect=/chat/ 直接弹登录框
      this.maybeShowLoginDialog()
      // 记录首次进入的页面访问（首帧后由 created 里的 afterFirstPaint 触发）
      // 定时刷新当前时间，使灰度在设定时间点自动生效
      this.grayTimer = setInterval(() => {
        this.grayNow = Date.now()
      }, 30000)
    },
    unmounted() {
      window.removeEventListener('scroll', this.onScrollPage)
      clearInterval(this.grayTimer)
      if (this.resizeHandler) {
        window.removeEventListener('resize', this.resizeHandler)
      }
      // 离开公开页时清除光环类，避免后台等页面残留动画
      document.documentElement.classList.remove('avatar-glow')
    },
    watch: {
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
        this.$nextTick(() => this.updateHeaderOnImage())
      },
      // 站点 LOGO 地址变更后重新尝试加载图片
      siteLogo() {
        this.logoError = false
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
      scrollTop(scrollTop, oldScrollTop) {
        //如果滑动距离超过屏幕高度三分之一视为进入页面，背景改为白色
        let enter = scrollTop > window.innerHeight / 2
        const top = scrollTop - oldScrollTop < 0

        //导航栏显示与颜色
        let toolbarStatus = {
          enter: enter,
          visible: top
        }
        this.$store.commit('changeToolbarStatus', toolbarStatus)
      }
    },
    created() {
      let toolbarStatus = {
        enter: false,
        visible: true
      }
      this.$store.commit('changeToolbarStatus', toolbarStatus)
      this.getWebInfo()
      this.getSysConfig()
      this.getSortInfo()
      // 非首屏必需：站长信息与访问上报让位给首帧，先保证导航与底色尽快可用
      afterFirstPaint(() => {
        this.getBossInfo()
        this.reportVisit()
      })

      this.mobile = document.body.clientWidth < 1100

      this.resizeHandler = () => {
        let docWidth = document.body.clientWidth
        if (docWidth < 810) {
          this.mobile = true
        } else {
          this.mobile = false
        }
        this.updateHeaderOnImage()
      }
      window.addEventListener('resize', this.resizeHandler)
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
      // 导航下拉：触发器图标与面板项
      icons() {
        return NAV_ICONS
      },
      articleMenuItems() {
        return ARTICLE_MENU_ITEMS
      },
      aboutMenuItems() {
        return ABOUT_MENU_ITEMS
      },
      dynamicMenuItems() {
        return DYNAMIC_MENU_ITEMS
      },
      socialMenuItems() {
        return SOCIAL_MENU_ITEMS
      },
      // 「社交」激活态：友链 / 朋友圈 / 留言 / 留言墙 任一页面
      socialActive() {
        return ['/favorite', '/moments', '/message', '/wall'].includes(this.$route.path)
      },
      // 「我的」激活态：随笔 / 相册 / 哔哩哔哩 / 我的设备 任一页面
      dynamicActive() {
        return ['/devices', '/anime', '/travel', '/jotting'].includes(this.$route.path)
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
      // 站点 LOGO：只使用后台「网站设置 → 站点 LOGO」（web_info.logo）；
      // 未配置时模板回退文字站名，不再写死内置品牌图，保证后台改名/换 LOGO 后顶栏同步。
      // 图片加载失败仍由 logoError 回退文字站名。
      siteLogo() {
        const info = this.$store.state.webInfo || {}
        return this.$common.isEmpty(info.logo) ? '' : String(info.logo).trim()
      },
      // 与导航折叠同一判断：移动端 LOGO 高度更小
      isMobileLogo() {
        return this.$common.mobile() || this.mobile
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

      smallMenu(data) {
        this.$router.push(data)
        this.toolbarDrawer = false
      },

      smallMenuLogout() {
        this.logout()
        this.toolbarDrawer = false
      },

      goAdmin() {
        // 仅此处放行：先写入本次导航进入标记，再进入后台
        allowAdminEntry()
        // 必须同标签页跳转：sessionStorage 不会随 window.open 的新标签页继承，
        // 新标签页里拿不到进入标记会被路由守卫打回首页（表现为点了没反应）
        this.toolbarDrawer = false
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
      onScrollPage() {
        this.scrollTop = document.documentElement.scrollTop || document.body.scrollTop
        this.updateHeaderOnImage()
      },
      // 只在页面顶部、且头部下方确实压着背景图时启用蒙层；滚动后头部下方是正文卡片，不需要变白
      updateHeaderOnImage() {
        this.toolbarScrolled = window.scrollY > 4
        if (window.scrollY > 8) {
          this.headerOnImage = false
          return
        }
        const images = document.querySelectorAll('.background-image-index, .poem-image, .login-bg, .message-background, .gallery-hero-image')
        let overImage = false
        for (const image of images) {
          const rect = image.getBoundingClientRect()
          if (rect.width > 0 && rect.height > 0 && rect.top <= 60 && rect.bottom > 0) {
            overImage = true
            break
          }
        }
        this.headerOnImage = overImage
      }
    }
  }
</script>

<style scoped>

  /* 「音乐」导航项的图标：项目只引了精简版 Font Awesome，这里用内联 SVG 保持同样尺寸 */
  .nav-music-icon {
    width: 1em;
    height: 1em;
    vertical-align: -0.13em;
  }

  .toolbar-content {
    width: 100%;
    height: 60px;
    color: var(--fontColor);
    /* 固定位置，不随滚动条滚动 */
    position: fixed;
    z-index: 100;
    /* 禁止选中文字 */
    user-select: none;
    transition: color 0.3s ease-in-out;
  }

  /* 内容层压在背景层之上 */
  .toolbar-content > * {
    position: relative;
    z-index: 1;
  }

  /* 头部压在背景图（首页大图 / 诗句横幅 / 登录封面）上：顶部渐变蒙层 + 白字，保证导航可读。
     窄屏已有玻璃底，不重复处理。 */
  @media screen and (min-width: 768px) {
    .toolbar-content.is-over-image {
      color: var(--white);
    }

    .toolbar-content.is-over-image::before {
      content: '';
      position: absolute;
      top: 0;
      left: 0;
      right: 0;
      height: 120px;
      pointer-events: none;
      background: linear-gradient(180deg, rgba(0, 0, 0, 0.62) 0%, rgba(0, 0, 0, 0.32) 52%, rgba(0, 0, 0, 0) 100%);
    }

    .toolbar-content.is-over-image .toolbar-title,
    .toolbar-content.is-over-image .toolbar-title h2,
    .toolbar-content.is-over-image .toolbar-mobile-menu,
    .toolbar-content.is-over-image .nav-pill {
      color: var(--white);
      text-shadow: 0 1px 3px rgba(0, 0, 0, 0.55);
    }

    .toolbar-content.is-over-image .scroll-menu :deep(.nav-dropdown-trigger) {
      color: var(--white);
      text-shadow: 0 1px 3px rgba(0, 0, 0, 0.55);
    }

    .toolbar-content.is-over-image .nav-pill:hover,
    .toolbar-content.is-over-image .scroll-menu :deep(.nav-dropdown-trigger:hover),
    .toolbar-content.is-over-image .scroll-menu :deep(.nav-dropdown-trigger.is-open) {
      background: rgba(255, 255, 255, 0.14);
    }

    .toolbar-content.is-over-image .nav-pill.is-active,
    .toolbar-content.is-over-image .scroll-menu :deep(.nav-dropdown-trigger.is-active) {
      color: var(--white);
      background: rgba(255, 255, 255, 0.22);
    }
  }

  .toolbar-title {
    margin-left: 30px;
    cursor: pointer;
    display: flex;
    align-items: center;
    font-family: var(--font-display);
    text-shadow: none;
  }

  /* 未配置 LOGO 时回退的站点名称，尺寸与原先横版 LOGO 接近 */
  .toolbar-title h2 {
    margin: 0;
    font-size: 20px;
    font-weight: 700;
    line-height: 1.2;
    white-space: nowrap;
    color: var(--fontColor);
  }

  /* 顶栏没有背景图，LOGO 直接压在页面底色上，只留轻微投影 */
  .toolbar-logo {
    display: block;
    height: 32px;
    width: auto;
    max-width: 180px;
    max-height: 32px;
    flex: 0 0 auto;
    object-fit: contain;
    object-position: center;
    overflow: visible;
    border-radius: var(--radius-sm);
    filter: drop-shadow(0 1px 2px rgba(0, 0, 0, 0.18));
  }

  /* 移动端（与导航折叠同一判断）LOGO 高度降为 26px，宽度 auto 等比不变形 */
  .toolbar-logo--mobile {
    height: 26px;
  }

  .toolbar-mobile-menu {
    font-size: 30px;
    margin-right: 15px;
    cursor: pointer;
    color: inherit;
  }

  .scroll-menu {
    margin: 0 25px 0 0;
    display: flex;
    justify-content: flex-end;
    padding: 0;
    /* 顶栏透明，文字颜色跟随主题字体色 */
    text-shadow: none;
  }

  .scroll-menu li {
    list-style: none;
    margin: 0 9px;
    flex: 0 0 auto;
    font-size: var(--text-md);
    line-height: var(--leading-md);
    height: 60px;
    line-height: 60px;
    position: relative;
    cursor: pointer;
  }

  /* 追番图标：描边电视框 + 实心播放三角，颜色全部跟随文字，避免浅色主题下糊成黑块 */
  .anime-nav-icon {
    width: 18px;
    height: 18px;
    display: block;
    overflow: visible;
  }

  /* 后台入口图标：显示器轮廓，尺寸与 14px 文字等高，flex 居中即与文字居中对齐 */
  .admin-nav-icon {
    width: 16px;
    height: 16px;
    display: block;
    flex-shrink: 0;
  }

  .article-menu-cell,
  .login-cell,
  .avatar-cell {
    display: flex;
    align-items: center;
    height: 60px;
  }

  .scroll-menu .nav-pill-cell {
    display: flex;
    align-items: center;
    height: 60px;
    flex: 0 0 auto;
  }

  .small-menu .nav-pill-cell {
    padding: 3px 0;
    line-height: normal;
    flex: 0 0 auto;
  }

  /* 导航项统一规格：透明底 + 12px 圆角 + 14px 横向内边距，文字跟随主题；悬停/激活用主题色透明底区分 */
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

  /* 茶室：整页跳转的直链，沿用胶囊样式，去掉下划线 */
  .nav-chat-link {
    text-decoration: none;
  }

  /* 茶室图标：固定 14px，不参与收缩，保证 1440 与 390 抽屉都单行 */
  .nav-chat-icon {
    width: 14px;
    height: 14px;
    display: block;
    flex: 0 0 14px;
  }

  .nav-pill i,
  .nav-pill svg {
    font-size: var(--text-md);
    line-height: var(--leading-md);
    color: inherit;
  }

  .nav-pill:hover {
    background: color-mix(in srgb, var(--fontColor) 8%, transparent);
  }

  .nav-pill.is-active {
    background: color-mix(in srgb, var(--fontColor) 14%, transparent);
    color: var(--fontColor);
  }

  .nav-pill.is-active i,
  .nav-pill.is-active svg {
    color: inherit;
  }

  .nav-pill.is-active:hover {
    background: color-mix(in srgb, var(--fontColor) 18%, transparent);
  }

  /* 头部下拉触发器同样跟随主题文字色（抽屉内的行内菜单不受影响） */
  .scroll-menu :deep(.nav-dropdown-trigger) {
    color: var(--fontColor);
  }

  .scroll-menu :deep(.nav-dropdown-trigger:hover),
  .scroll-menu :deep(.nav-dropdown-trigger.is-open) {
    background: color-mix(in srgb, var(--fontColor) 8%, transparent);
  }

  .scroll-menu :deep(.nav-dropdown-trigger.is-active) {
    color: var(--fontColor);
    background: color-mix(in srgb, var(--fontColor) 14%, transparent);
  }

  .scroll-menu :deep(.nav-dropdown-trigger.is-active:hover),
  .scroll-menu :deep(.nav-dropdown-trigger.is-active.is-open) {
    background: color-mix(in srgb, var(--fontColor) 18%, transparent);
  }

  /* 与相邻菜单项间距 16px（poetize 实测）：相邻 li 自带 12px 右间距，这里补 4px */
  .login-cell {
    margin: 0 0 0 4px;
  }

  .login-circle {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    width: 40px;
    height: 40px;
    padding: 0;
    border: none;
    border-radius: 50%;
    background: var(--themeBackground);
    color: var(--ui-accent-contrast);
    font-size: var(--text-md);
    font-weight: 400;
    line-height: var(--leading-md);
    cursor: pointer;
    transition: background 0.2s ease, box-shadow 0.2s ease;
  }

  .login-circle:hover {
    background: #337ecc;
    /* 与头像 hover 同一套「浅色外发光」语言 */
    box-shadow: 0 0 0 4px rgba(64, 158, 255, 0.16);
  }

  /* 导航头像：圆形 + 约 2px 白色描边 + 柔和外发光（视频关键帧：白环清晰、外沿有轻微白光） */
  .nav-avatar,
  .drawer-user-avatar {
    background: transparent;
    border: 2px solid rgba(255, 255, 255, 0.85);
    box-shadow: 0 0 0 3px rgba(255, 255, 255, 0.14), 0 4px 14px rgba(0, 0, 0, 0.18);
    cursor: pointer;
    user-select: none;
    overflow: hidden;
    transition: border-color 0.22s ease, box-shadow 0.22s ease;
  }

  .nav-avatar:hover,
  .drawer-user-avatar:hover {
    border-color: #ffffff;
    box-shadow: 0 0 0 4px rgba(255, 255, 255, 0.22), 0 4px 16px rgba(0, 0, 0, 0.2);
  }

  /* 悬停缩放放在内部 img 上：触发器盒子不变，不会把鼠标"甩出"导致 hover 抖动或消失 */
  .nav-avatar :deep(img),
  .drawer-user-avatar :deep(img) {
    width: 100%;
    height: 100%;
    display: block;
    transition: transform 0.22s cubic-bezier(0.22, 0.61, 0.36, 1);
  }

  .nav-avatar:hover :deep(img),
  .drawer-user-avatar:hover :deep(img) {
    transform: scale(1.05);
  }

  .drawer-article-menu {
    padding: 6px 0;
    line-height: normal;
  }

  .drawer-login {
    display: flex;
    align-items: center;
    padding: 6px 0;
    line-height: normal;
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

  .drawer-user-head {
    display: flex;
    flex-direction: column;
    align-items: center;
    padding: 10px 0 16px;
  }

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
    .login-circle,
    .nav-avatar,
    .drawer-user-avatar,
    .nav-avatar :deep(img),
    .drawer-user-avatar :deep(img) {
      transition: none;
    }

    .nav-user-avatar {
      transition: none !important;
      transform: none !important;
    }

    .nav-avatar:hover :deep(img),
    .drawer-user-avatar:hover :deep(img) {
      transform: none;
    }
  }
</style>

<style>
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

  /* 网站灰度遮罩：用 backdrop-filter 去色，避免 filter 影响页面内 fixed 背景定位 */
  .site-gray-overlay {
    position: fixed;
    inset: 0;
    z-index: 2147483000;
    pointer-events: none;
    -webkit-backdrop-filter: grayscale(1);
    backdrop-filter: grayscale(1);
  }
</style>
