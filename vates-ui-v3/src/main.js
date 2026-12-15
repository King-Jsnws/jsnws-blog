import { createApp } from 'vue'
import {
  ElAvatar,
  ElButton,
  ElDialog,
  ElDrawer,
  ElDropdown,
  ElIcon,
  ElImage,
  ElInput,
  ElPopover,
  ElRadio,
  ElRadioGroup,
  ElResult,
  ElTooltip,
  ElMessage,
  ElMessageBox,
  ElNotification,
  provideGlobalConfig
} from 'element-plus'
import zhCn from 'element-plus/es/locale/lang/zh-cn.mjs'
import {
  ArrowDown,
  ArrowRight,
  Calendar,
  EditPen,
  Operation,
  Picture,
  Pointer,
  Sunny,
  SwitchButton,
  User
} from '@element-plus/icons-vue'

// 按需样式：每个入口会带上自身的依赖样式（base / popper / overlay 等）
// 后台专用的表格、表单、日期选择等样式随 AdminLayout 异步加载，文章页/上传组件各自引入，
// 首屏只保留公共站点真正用到的这些样式
import 'element-plus/es/components/avatar/style/css.mjs'
import 'element-plus/es/components/button/style/css.mjs'
import 'element-plus/es/components/dialog/style/css.mjs'
import 'element-plus/es/components/drawer/style/css.mjs'
import 'element-plus/es/components/dropdown/style/css.mjs'
import 'element-plus/es/components/icon/style/css.mjs'
import 'element-plus/es/components/image/style/css.mjs'
import 'element-plus/es/components/input/style/css.mjs'
// 全局方法 $message / $notify / $confirm 用到的样式
import 'element-plus/es/components/message/style/css.mjs'
import 'element-plus/es/components/message-box/style/css.mjs'
import 'element-plus/es/components/notification/style/css.mjs'
import 'element-plus/es/components/popover/style/css.mjs'
import 'element-plus/es/components/radio/style/css.mjs'
import 'element-plus/es/components/radio-group/style/css.mjs'
import 'element-plus/es/components/result/style/css.mjs'
import 'element-plus/es/components/tooltip/style/css.mjs'

// Element Plus 官方暗色变量（html.dark 生效），与项目自定义变量共用同一套切换开关
import 'element-plus/theme-chalk/dark/css-vars.css'

// 项目自定义样式放在 Element Plus 之后，保证覆盖顺序
// 首屏只保留全站共用样式；后台、正文高亮、正文自定义标签与目录样式
// 分别由 AdminLayout / ArticleView 等异步路由按需引入，避免挤进首屏 CSS。
import './assets/css/animation.css'
import './assets/css/index.css'
import './assets/css/button.css'
import './assets/css/color.css'
// FontAwesome 精简为内联 SVG mask：只保留站点实际使用的 17 个图标，不再加载字体文件
import './assets/css/font-awesome-slim.css'
// 评论区身份徽章与用户名配色：评论区与站点统计「最近评论」共用
import './assets/css/comment-identity.css'
// 移动端样式：规则限制在 ≤767px 媒体查询内，桌面端不受影响
import './assets/css/mobile.css'
// 头像呼吸光环：后台开关控制，仅 html.avatar-glow 时生效
import './assets/css/avatar-glow.css'

import App from './App.vue'
import router from './router'
import store from './store'
import http from './utils/request'
import common from './utils/common'
import constant from './utils/constant'
import avatar from './utils/avatar'
import { applyTheme, startAutoTheme } from './utils/theme'
// 注册正文自定义标签（joe-mtitle / joe-abtn / ...），供 v-html 渲染时自动升级
import './utils/joeComponents'
// 媒体类标签（B 站视频 / APlayer 音频 / 歌单），APlayer 按需从本地加载
import './utils/joeMedia'

const app = createApp(App)

// 项目实际用到的 Element Plus 组件（按需注册）
// 仅保留公共站点首屏会出现的组件；后台专用组件在 AdminLayout 里异步注册，
// 日期选择、上传、折叠面板在实际使用的异步路由里局部注册，避免整包进首屏
const components = [
  ElAvatar,
  ElButton,
  ElDialog,
  ElDrawer,
  ElDropdown,
  ElIcon,
  ElImage,
  ElInput,
  ElPopover,
  ElRadio,
  ElRadioGroup,
  ElResult,
  ElTooltip
]

components.forEach(component => {
  app.component(component.name, component)
})

// 公共站点首屏用到的图标；后台侧栏/列表用到的图标在 AdminLayout 里注册
const icons = {
  ArrowDown,
  ArrowRight,
  Calendar,
  EditPen,
  Operation,
  Picture,
  Pointer,
  Sunny,
  SwitchButton,
  User
}

Object.keys(icons).forEach(name => {
  app.component(name, icons[name])
})

app.use(store)
app.use(router)

// 按 store 中解析好的主题同步一次 html.dark，保证首屏与后续路由一致
applyTheme(store.state.theme)

// 夜间自动进入黑夜模式：每 30 秒检查一次时段，手动切换过的用户不受影响
startAutoTheme((theme) => store.commit('syncTheme', theme))

// 等价于 app.use(ElementPlus, { locale: zhCn }) 的全局配置，但不引入整包
provideGlobalConfig({ locale: zhCn }, app, true)

// 全局挂载接口、工具与常量
app.config.globalProperties.$http = http
app.config.globalProperties.$common = common
app.config.globalProperties.$constant = constant
app.config.globalProperties.$avatar = avatar

// Element Plus 的全局方法（等价于全量安装时挂载的那几个）
app.config.globalProperties.$message = ElMessage
app.config.globalProperties.$notify = ElNotification
app.config.globalProperties.$msgbox = ElMessageBox
app.config.globalProperties.$alert = ElMessageBox.alert
app.config.globalProperties.$confirm = ElMessageBox.confirm
app.config.globalProperties.$prompt = ElMessageBox.prompt

app.mount('#app')
