import { createApp } from 'vue'
import ElementPlus from 'element-plus'
import zhCn from 'element-plus/es/locale/lang/zh-cn'
import * as ElementPlusIconsVue from '@element-plus/icons-vue'
import { lineIcons } from './icons'
import 'element-plus/dist/index.css'
import './assets/styles.css'
import App from './App.vue'
import store from './store'

const app = createApp(App)

for (const [name, component] of Object.entries(ElementPlusIconsVue)) {
  app.component(name, component)
}

// 自绘线性图标覆盖 Element Plus 同名图标（统一 20px、1.6 描边）
for (const [name, component] of Object.entries(lineIcons)) {
  app.component(name, component)
}

app.use(ElementPlus, { locale: zhCn })
app.use(store)
app.mount('#app')
