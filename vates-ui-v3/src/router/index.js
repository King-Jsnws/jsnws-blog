import { createRouter, createWebHistory } from 'vue-router'
import { canEnterAdmin, clearAdminEntry } from '../utils/adminEntry'
import { pageOpenState, isHistoryPop } from '../utils/pageOpen'
import store from '../store'
import constant from '../utils/constant'
import { fetchWebInfo, readMaintenanceFlag } from '../utils/siteInfo'
import { applyDocumentMeta } from '../utils/pageMeta'

// 公开站点外壳
const HomeLayout = () => import('../layout/HomeLayout.vue')
// 后台外壳
const AdminLayout = () => import('../layout/AdminLayout.vue')

const routes = [
  {
    path: '/',
    component: HomeLayout,
    children: [
      {
        path: '/',
        name: 'index',
        component: () => import('../views/IndexView.vue')
      },
      {
        path: '/categories',
        name: 'categories',
        component: () => import('../views/CategoriesView.vue')
      },
      {
        // 分类详情：/categories/{slug}；旧 id / 中文名地址由 SortView 兼容跳转
        path: '/categories/:slug',
        name: 'category',
        component: () => import('../views/SortView.vue')
      },
      {
        path: '/tags',
        name: 'tags',
        component: () => import('../views/TagsView.vue')
      },
      {
        // 标签详情：/tags/{slug}；旧 id / 中文名地址由 SortView 兼容跳转
        path: '/tags/:slug',
        name: 'tag',
        component: () => import('../views/SortView.vue')
      },
      {
        path: '/archive',
        name: 'archive',
        component: () => import('../views/ArchiveView.vue')
      },
      {
        // 我的设备：当前登录用户自己的设备与最近活跃记录
        path: '/devices',
        name: 'devices',
        component: () => import('../views/DevicesView.vue')
      },
      {
        // 订阅页：内容分别读取 /rss.xml 与 /atom.xml，共用一个页面组件
        path: '/rss',
        name: 'rss',
        meta: { feed: 'rss' },
        component: () => import('../views/SubscribeView.vue')
      },
      {
        path: '/atom',
        name: 'atom',
        meta: { feed: 'atom' },
        component: () => import('../views/SubscribeView.vue')
      },
      {
        path: '/sort',
        name: 'sort',
        component: () => import('../views/SortView.vue')
      },
      {
        path: '/graph',
        name: 'graph',
        component: () => import('../views/GraphView.vue')
      },
      {
        // 音乐页：页面级大播放器，与右下角悬浮播放器共用同一个音源
        path: '/music',
        name: 'music',
        component: () => import('../views/MusicView.vue')
      },
      {
        // 文章短路径：/article/{slug}；旧的 /article/{数字id} 由 ArticleView 兼容跳转
        path: '/article/:slug',
        name: 'article',
        component: () => import('../views/ArticleView.vue')
      },
      {
        path: '/jotting',
        name: 'jotting',
        component: () => import('../views/JottingView.vue')
      },
      {
        path: '/favorite',
        name: 'favorite',
        component: () => import('../views/FavoriteView.vue')
      },
      {
        path: '/anime',
        name: 'anime',
        component: () => import('../views/AnimeView.vue')
      },
      {
        path: '/sponsor',
        name: 'sponsor',
        component: () => import('../views/SponsorView.vue')
      },
      {
        path: '/travel',
        name: 'travel',
        component: () => import('../views/TravelView.vue')
      },
      {
        path: '/travel/:slug',
        name: 'travel-album',
        component: () => import('../views/TravelView.vue')
      },
      {
        path: '/message',
        name: 'message',
        component: () => import('../views/MessageView.vue')
      },
      {
        // 留言墙：卡片墙形式的留言列表，数据接留言页同一套 comment(message) 接口
        path: '/wall',
        name: 'wall',
        component: () => import('../views/WallView.vue')
      },
      {
        path: '/about',
        name: 'about',
        component: () => import('../views/AboutView.vue')
      },
      {
        path: '/moments',
        name: 'moments',
        component: () => import('../views/MomentsView.vue')
      },
      {
        path: '/analytics',
        name: 'analytics',
        component: () => import('../views/AnalyticsView.vue')
      },
      {
        path: '/user',
        name: 'user',
        component: () => import('../views/UserView.vue')
      },
      {
        path: '/changelog',
        name: 'changelog',
        component: () => import('../views/ChangelogView.vue')
      },
      {
        path: '/blog-log',
        name: 'blog-log',
        component: () => import('../views/BlogLogView.vue')
      }
    ]
  },
  {
    path: '/admin',
    redirect: '/welcome',
    meta: { requiresAuth: true, adminArea: true },
    component: AdminLayout,
    children: [
      {
        path: '/welcome',
        name: 'welcome',
        component: () => import('../views/admin/WelcomeView.vue')
      },
      {
        path: '/main',
        name: 'main',
        component: () => import('../views/admin/MainView.vue')
      },
      {
        path: '/webEdit',
        name: 'webEdit',
        component: () => import('../views/admin/WebEditView.vue')
      },
      {
        path: '/aboutPage',
        name: 'aboutPage',
        component: () => import('../views/admin/AboutPageEditView.vue')
      },
      {
        path: '/userList',
        name: 'userList',
        component: () => import('../views/admin/UserListView.vue')
      },
      {
        path: '/postList',
        name: 'postList',
        component: () => import('../views/admin/PostListView.vue')
      },
      {
        path: '/postEdit',
        name: 'postEdit',
        component: () => import('../views/admin/PostEditView.vue')
      },
      {
        // 标签管理已并入分类管理，旧地址保留并跳到标签视图
        path: '/labelList',
        name: 'labelList',
        redirect: { path: '/sortList', query: { tab: 'labels' } }
      },
      {
        path: '/sortList',
        name: 'sortList',
        component: () => import('../views/admin/SortListView.vue')
      },
      {
        path: '/navManage',
        name: 'navManage',
        component: () => import('../views/admin/NavManageView.vue')
      },
      {
        path: '/configList',
        name: 'configList',
        component: () => import('../views/admin/ConfigListView.vue')
      },
      {
        path: '/emailConfig',
        name: 'emailConfig',
        component: () => import('../views/admin/EmailConfigView.vue')
      },
      {
        // 评论、留言、弹幕已合并为互动管理，旧地址保留并跳到对应标签
        path: '/interaction',
        name: 'interaction',
        component: () => import('../views/admin/InteractionManageView.vue')
      },
      {
        // 留言墙管理已并入互动管理，旧地址保留并跳到留言墙分区
        path: '/wallList',
        name: 'wallList',
        redirect: { path: '/interaction', query: { tab: 'wall' } }
      },
      {
        path: '/commentList',
        name: 'commentList',
        redirect: { path: '/interaction', query: { tab: 'comments' } }
      },
      {
        path: '/treeHoleList',
        name: 'treeHoleList',
        redirect: { path: '/interaction', query: { tab: 'messages' } }
      },
      {
        path: '/barrageList',
        name: 'barrageList',
        redirect: { path: '/interaction', query: { tab: 'barrage' } }
      },
      {
        // 聊天室管理：独立后台页
        path: '/admin/chat',
        name: 'chatAdmin',
        component: () => import('../views/admin/ChatAdminView.vue')
      },
      {
        path: '/resourceList',
        name: 'resourceList',
        component: () => import('../views/admin/ResourceListView.vue')
      },
      {
        path: '/animeList',
        name: 'animeList',
        component: () => import('../views/admin/AnimeListView.vue')
      },
      {
        path: '/musicList',
        name: 'musicList',
        component: () => import('../views/admin/MusicListView.vue')
      },
      {
        path: '/deviceList',
        name: 'deviceList',
        component: () => import('../views/admin/DeviceListView.vue')
      },
      {
        path: '/friendList',
        name: 'friendList',
        component: () => import('../views/admin/FriendListView.vue')
      },
      {
        path: '/photoList',
        name: 'photoList',
        component: () => import('../views/admin/PhotoListView.vue')
      },
      {
        path: '/sponsorList',
        name: 'sponsorList',
        component: () => import('../views/admin/SponsorListView.vue')
      },
      {
        path: '/changelogList',
        name: 'changelogList',
        component: () => import('../views/admin/ChangelogListView.vue')
      }
    ]
  },
  {
    path: '/verify',
    name: 'verify',
    component: () => import('../views/admin/VerifyView.vue')
  },
  {
    // 站点维护页：维护状态下前台访客被导到这里，站长仍可点「登录入口」进后台恢复
    path: '/maintenance',
    name: 'maintenance',
    component: () => import('../views/MaintenanceView.vue')
  },
  {
    path: '/:pathMatch(.*)*',
    name: 'not-found',
    component: () => import('../views/NotFoundView.vue')
  }
]

const router = createRouter({
  history: createWebHistory(process.env.BASE_URL),
  routes,
  // 每次切换回到顶部
  scrollBehavior(to, from, savedPosition) {
    return savedPosition || { left: 0, top: 0 }
  }
})

// 后台各页面允许的角色等级（1 主理人 2 管理员 3 作者 4 普通用户 5 AI 站长）
const ADMIN_ROLE_PATHS = {
  '/welcome': [1, 2, 3, 5],
  '/main': [1],
  '/postList': [1, 2, 3, 5],
  '/postEdit': [1, 2, 3, 5],
  // 分类与标签合并后沿用两页角色的并集，页内再按角色控制分类视图
  '/labelList': [1, 2, 3, 5],
  '/sortList': [1, 2, 3, 5],
  '/resourceList': [1, 2, 5],
  '/interaction': [1, 2, 5],
  '/commentList': [1, 2, 5],
  '/treeHoleList': [1, 2, 5],
  '/barrageList': [1, 2, 5],
  // 聊天室管理：服务端只允许站长与管理员，AI 站长无权限
  '/admin/chat': [1, 2],
  '/friendList': [1, 2],
  '/sponsorList': [1, 2],
  '/changelogList': [1],
  '/animeList': [1, 2, 5],
  '/musicList': [1, 2, 5],
  '/deviceList': [1, 2, 5],
  '/photoList': [1, 2, 5],
  '/userList': [1],
  '/webEdit': [1],
  '/emailConfig': [1],
  '/configList': [1],
  '/navManage': [1]
}

// 当前后台登录者的角色等级，口径与侧边栏一致
function adminRoleLevel() {
  let admin = {}
  try {
    admin = JSON.parse(localStorage.getItem('currentAdmin') || '{}')
  } catch (e) {
    admin = {}
  }
  if (admin.isBoss) {
    return 1
  }
  // 与后端 resolveRole 兜底一致：站长固定 id=1 且 user_type=1 时始终按主理人处理，
  // 避免线上 boss-username 与用户名不一致、isBoss=false 时站长进不了 /webEdit 关维护
  if (Number(admin.id) === Number(constant.userId) && Number(admin.userType) === 1) {
    return 1
  }
  const type = Number(admin.userType)
  if (type === 5) {
    // AI 站长：独立等级，不走 1-4 的兼容归一化
    return 5
  }
  if (type === 1) {
    return 2 // 兼容未迁移的旧管理员数据
  }
  return type >= 2 && type <= 4 ? type : 4
}

// 后台鉴权：维护模式规则见下方守卫
// ===== 维护模式 =====
// 站点状态来自 web_info.status。守卫优先用本地缓存同步判断，不再为每次导航先等接口；
// 首次访问没有缓存时最多等 250ms 做首判，避免维护站点先渲染正常内容再跳转。
const MAINTENANCE_DECISION_MS = 250

function readJson(key) {
  try {
    return JSON.parse(localStorage.getItem(key) || '{}')
  } catch (e) {
    return {}
  }
}

// 站长身份：后端计算的 isBoss，兜底「固定 id=1 且 user_type=1」
function isBossUser() {
  const user = readJson('currentUser')
  if (!user) {
    return false
  }
  return user.isBoss === true ||
    (Number(user.id) === Number(constant.userId) && Number(user.userType) === 1)
}

// 站点已处于维护态时，异步刷新后把仍在正常页面上的访客补送到维护页
function redirectToMaintenanceIfNeeded() {
  if (isBossUser()) {
    return
  }
  const current = router.currentRoute.value
  if (!current) {
    return
  }
  if (current.path === '/maintenance' || current.path === '/user' || current.path === '/verify') {
    return
  }
  if (current.matched.some(record => record.meta.adminArea)) {
    return
  }
  router.replace({ path: '/maintenance' })
}

/**
 * 最多等 MAINTENANCE_DECISION_MS 拿到最新站点状态：
 * - fallbackOn=true（本地缓存明确维护中）：超时仍按维护处理，正常内容不会被渲染出来
 * - fallbackOn=false（首次访问无缓存）：超时先放行，接口晚到且确实维护时再补跳
 */
function decideMaintenance(next, fallbackOn) {
  let done = false
  const finish = (on) => {
    if (done) {
      return
    }
    done = true
    clearTimeout(timer)
    if (on && !isBossUser()) {
      next({ path: '/maintenance' })
    } else {
      next()
    }
  }
  const timer = setTimeout(() => {
    if (done) {
      return
    }
    done = true
    if (fallbackOn && !isBossUser()) {
      next({ path: '/maintenance' })
      // 缓存可能刚被关闭：继续刷新，下一次导航即可恢复正常
      fetchWebInfo().catch(() => {})
    } else {
      next()
      // 首判超时后接口才回来：确实维护中则补跳，避免访客停留在正常页面
      fetchWebInfo()
        .then((data) => {
          if (data && data.status === false) {
            redirectToMaintenanceIfNeeded()
          }
        })
        .catch(() => {})
    }
  }, MAINTENANCE_DECISION_MS)

  fetchWebInfo()
    .then((data) => finish(Boolean(data) && data.status === false))
    .catch(() => finish(fallbackOn))
}

router.beforeEach((to, from, next) => {
  // 旧分类/标签地址兼容：/archive?category=中文名、/archive?tag=中文名
  // 先跳到新前缀，再由 SortView 根据 id/中文名解析成正式 slug 地址
  if (to.name === 'archive') {
    const first = (value) => (Array.isArray(value) ? value[0] : value)
    const tagKey = first(to.query.tag)
    if (tagKey) {
      next({ name: 'tag', params: { slug: String(tagKey) } })
      return
    }
    const categoryKey = first(to.query.category)
    if (categoryKey) {
      next({ name: 'category', params: { slug: String(categoryKey) } })
      return
    }
  }

  // 统计页首屏背景图较大：进入路由时先预加载，不等异步 chunk 里的 CSS 解析后才开始下载
  if (to.path === '/analytics' && !document.querySelector('link[data-preload="analytics-hero"]')) {
    const heroPreload = document.createElement('link')
    heroPreload.rel = 'preload'
    heroPreload.as = 'image'
    heroPreload.href = '/images/analytics/analytics-hero.7c3f21.webp'
    heroPreload.setAttribute('data-preload', 'analytics-hero')
    document.head.appendChild(heroPreload)
  }

  // 老收藏链接不 404：/sort 仍是文章列表页，sortId/labelId 由页面自身识别

  // 页面打开动画：同页锚点/查询变化、浏览器回退与前进都不重播，避免闪一下
  const samePage = Boolean(from.name) && to.path === from.path
  pageOpenState.instant = isHistoryPop() || samePage

  const isAdminArea = to.matched.some(record => record.meta.adminArea)

  // 独立后台登录页：有导航标记直接放行；维护状态下始终可进入，避免关闭站点后无法登录后台
  if (to.path === '/verify') {
    if (canEnterAdmin()) {
      next()
      return
    }
    fetchWebInfo()
      .then((data) => {
        if (Boolean(data) && data.status === false) {
          next()
        } else {
          next({ path: '/' })
        }
      })
      .catch(() => {
        // 接口异常时回退本地缓存，避免把维护中的站点彻底锁死
        if (readMaintenanceFlag() === true) {
          next()
        } else {
          next({ path: '/' })
        }
      })
    return
  }

  if (isAdminArea) {
    // 后台只认可「从导航点击进入」后写入的标记
    if (!canEnterAdmin()) {
      next({ path: '/' })
      return
    }
    if (!Boolean(localStorage.getItem('adminToken'))) {
      next({
        path: '/verify',
        query: { redirect: to.fullPath }
      })
      return
    }
    const allowedRoles = ADMIN_ROLE_PATHS[to.path]
    if (allowedRoles && !allowedRoles.includes(adminRoleLevel())) {
      const level = adminRoleLevel()
      // 普通用户不应停留在后台，作者回文章列表，其余回仪表盘
      next({ path: level === 4 ? '/' : (level === 3 ? '/postList' : '/welcome') })
      return
    }
    next()
    return
  }

  // 维护页与个人中心（登录入口）始终放行
  if (to.path === '/maintenance' || to.path === '/user') {
    next()
    return
  }

  // 前台访客页面：维护状态下只允许站长继续访问
  const cachedMaintenance = readMaintenanceFlag()
  if (cachedMaintenance === false) {
    // 本地明确正常：立即放行渲染，接口在后台刷新（若刚开启维护则补跳）
    next()
    fetchWebInfo()
      .then((data) => {
        if (data && data.status === false) {
          redirectToMaintenanceIfNeeded()
        }
      })
      .catch(() => {})
    return
  }
  // 缓存明确维护中，或首次访问没有缓存：最多等 250ms 确认，不阻塞首帧
  decideMaintenance(next, cachedMaintenance === true)
})

// 一旦离开后台/后台登录页进入前台，立即作废本次进入标记
router.afterEach((to) => {
  const isAdminArea = to.matched.some(record => record.meta.adminArea)
  if (!isAdminArea && to.path !== '/verify') {
    clearAdminEntry()
  }
  // 每个路由（含后台、维护页、404）都写一次标题与描述，来源见 assets/data/page-meta.json
  applyDocumentMeta(to, store.state.webInfo)
})

export default router
