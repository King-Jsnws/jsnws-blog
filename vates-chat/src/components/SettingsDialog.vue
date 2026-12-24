<template>
  <el-dialog
    v-model="visible"
    width="860px"
    align-center
    class="plain-dialog settings-dialog"
    :show-close="false"
  >
    <div class="settings">
      <header class="settings__head">
        <div>
          <h2>聊天室设置</h2>
          <p>外观会跟随账号同步，换设备也能恢复。</p>
        </div>
        <button type="button" class="settings__close" aria-label="关闭" @click="visible = false">
          <el-icon><Close /></el-icon>
        </button>
      </header>

      <div class="settings__layout">
        <nav class="settings__nav">
          <button type="button" :class="{ 'is-active': tab === 'appearance' }" @click="tab = 'appearance'">
            <el-icon><Brush /></el-icon><span>主题与壁纸</span>
          </button>
          <button type="button" :class="{ 'is-active': tab === 'notify' }" @click="tab = 'notify'">
            <el-icon><Bell /></el-icon><span>通知与推送</span>
          </button>
          <button type="button" :class="{ 'is-active': tab === 'about' }" @click="tab = 'about'">
            <el-icon><InfoFilled /></el-icon><span>关于聊天室</span>
          </button>
          <p class="settings__nav-tip">外观设置会跟随账号同步，换设备也能恢复。</p>
        </nav>

        <div class="settings__main">
          <div v-if="tab === 'appearance'" class="settings__body">
        <section class="block">
          <header class="block__head">
            <h3>主题色</h3>
            <span>{{ accentLabel }}</span>
          </header>
          <div class="accents">
            <button
              v-for="accent in accents"
              :key="accent.id"
              type="button"
              class="accent"
              :class="{ 'is-active': pref.accent === accent.id }"
              :aria-label="accent.label"
              @click="selectAccent(accent.id)"
            >
              <span class="accent__dot" :style="{ background: accent.dot }" />
              <span class="accent__label">{{ accent.label }}</span>
              <el-icon v-if="pref.accent === accent.id" class="accent__check"><Check /></el-icon>
            </button>
          </div>
        </section>

        <section class="block">
          <header class="block__head">
            <h3>聊天壁纸</h3>
            <span>只影响页面背景</span>
          </header>
          <div class="wallpapers">
            <button
              v-for="wallpaper in wallpapers"
              :key="wallpaper.id"
              type="button"
              class="wallpaper"
              :class="{ 'is-active': pref.wallpaper === wallpaper.id }"
              @click="selectWallpaper(wallpaper.id)"
            >
              <span class="wallpaper__preview" :style="{ background: wallpaper.preview }" />
              <span>{{ wallpaper.label }}</span>
            </button>
            <button
              type="button"
              class="wallpaper"
              :class="{ 'is-active': pref.wallpaper === 'custom' }"
              @click="selectWallpaper('custom')"
            >
              <span class="wallpaper__preview wallpaper__preview--custom">
                <el-icon><Picture /></el-icon>
              </span>
              <span>自定义图片</span>
            </button>
          </div>

          <div v-if="pref.wallpaper === 'custom'" class="custom-wallpaper">
            <el-input v-model="customUrl" placeholder="粘贴图片地址，例如 https://…/wallpaper.jpg" clearable />
            <el-button type="primary" round :loading="saving" @click="applyCustomWallpaper">应用图片</el-button>
          </div>
          <p class="block__hint">壁纸仅保存在你的账号下，不会改变其他成员的界面。</p>
        </section>

        <div class="appearance-note">
          <el-icon><MagicStick /></el-icon>
          <span>主题色会同步影响按钮、选中态与消息高亮，改动会自动保存。</span>
          <em v-if="savedTip">{{ savedTip }}</em>
        </div>
      </div>

      <div v-else-if="tab === 'notify'" class="settings__body">
        <section class="block">
          <header class="block__head">
            <h3>页面内通知</h3>
            <el-switch :model-value="desktopNotifications" @change="toggleDesktopNotify" />
          </header>
          <p class="block__hint">
            标签页在前台或后台时，用系统通知提醒新消息与被 @ 的内容。
          </p>
        </section>

        <section class="block">
          <header class="block__head">
            <h3>Web Push 离线推送</h3>
            <span class="status-pill" :class="{ 'is-on': push.subscribed }">
              {{ push.subscribed ? `已订阅 ${push.devices} 台设备` : '未订阅' }}
            </span>
          </header>

          <div class="push-state">
            <div class="push-state__icon" :class="{ 'is-on': push.subscribed }">
              <el-icon><BellFilled v-if="push.subscribed" /><Bell v-else /></el-icon>
            </div>
            <div class="push-state__meta">
              <strong>{{ pushTitle }}</strong>
              <span>{{ pushHint }}</span>
            </div>
          </div>

          <div class="push-row">
            <label>推送范围</label>
            <el-radio-group v-model="scope" size="small">
              <el-radio-button label="mentions">仅 @ 与回复</el-radio-button>
              <el-radio-button label="all">全部房间消息</el-radio-button>
            </el-radio-group>
          </div>

          <div class="push-actions">
            <el-button
              v-if="!push.subscribed"
              type="primary"
              round
              :loading="push.checking"
              :disabled="!push.supported"
              @click="enablePush"
            >
              开启离线推送
            </el-button>
            <el-button v-else round :loading="push.checking" @click="disablePush">关闭离线推送</el-button>
            <el-button round :disabled="!push.subscribed" @click="testPush">发送测试推送</el-button>
            <el-button link type="primary" @click="localPreview">本地通知预览</el-button>
            <el-button link type="primary" @click="cryptoCheck">加密链路自检</el-button>
          </div>

          <p class="block__hint">
            离线推送使用标准 Web Push（VAPID + aes128gcm）。浏览器需要能访问推送服务（Chrome 为 FCM）；
            当前网络不通时，页面内通知仍然可用。
          </p>
        </section>
      </div>

          <div v-else class="settings__body about">
            <section class="block">
              <header class="block__head">
                <h3>Vates Chat</h3>
                <span>v0.1.0</span>
              </header>
              <ul class="about-list">
                <li><span>后端服务</span><strong>vates-server · Spring Boot</strong></li>
                <li><span>实时通道</span><strong>WebSocket 房间广播</strong></li>
                <li><span>曲库</span><strong>本站自托管 · 全房间同步播放</strong></li>
                <li><span>通知</span><strong>页面内通知 + Web Push 离线推送</strong></li>
              </ul>
            </section>
            <section class="block">
              <header class="block__head"><h3>快捷入口</h3></header>
              <div class="about-actions">
                <el-button round @click="tab = 'appearance'">修改主题与壁纸</el-button>
                <el-button round @click="tab = 'notify'">配置消息通知</el-button>
              </div>
            </section>
            <p class="block__hint">账号与博客前台共用，登录一次即可在 /chat/ 与站点之间保持在线。</p>
          </div>
        </div>
      </div>
    </div>
  </el-dialog>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import { useStore } from 'vuex'
import { ElMessage } from 'element-plus'
import {
  ACCENT_OPTIONS,
  WALLPAPER_OPTIONS,
  normalizePreference,
  applyAppearance
} from '@/utils/appearance'
import { showLocalNotification, requestNotificationPermission } from '@/utils/push'

const store = useStore()
const tab = ref('appearance')
const customUrl = ref('')
const scope = ref('mentions')
const saving = ref(false)
const savedTip = ref('')

let saveTimer = null

const visible = computed({
  get: () => store.state.chat.settingsOpen,
  set: (value) => store.commit('chat/SET_SETTINGS_OPEN', value)
})

const pref = computed(() => normalizePreference(store.state.chat.preferences))
const accents = ACCENT_OPTIONS
const wallpapers = WALLPAPER_OPTIONS
const accentLabel = computed(() => ACCENT_OPTIONS.find((item) => item.id === pref.value.accent)?.label || '靛紫')

const push = computed(() => store.state.chat.push)
const desktopNotifications = computed(() => store.state.chat.notifications)

const pushTitle = computed(() => {
  if (!push.value.supported) return '当前浏览器不支持 Web Push'
  if (push.value.subscribed) return '离线推送已开启'
  if (push.value.permission === 'denied') return '通知权限被拒绝'
  return '关闭标签页也能收到提醒'
})

const pushHint = computed(() => {
  if (!push.value.supported) return '请使用 Chrome / Edge 等 Chromium 内核浏览器'
  if (push.value.permission === 'denied') return '在地址栏左侧的站点权限里重新允许通知'
  if (push.value.subscribed) return push.value.message || '有新消息时会通过系统通知提醒你'
  return '订阅后可接收 @、回复，或全部房间消息'
})

watch(
  () => store.state.chat.preferences,
  (value) => {
    customUrl.value = value.wallpaperImage || ''
  },
  { immediate: true, deep: true }
)

watch(
  () => store.state.chat.push.scope,
  (value) => {
    scope.value = value || 'mentions'
  },
  { immediate: true }
)

watch(
  () => visible.value,
  (value) => {
    if (value) {
      savedTip.value = ''
      store.dispatch('chat/refreshPushStatus')
    }
  }
)

function selectAccent(id) {
  updatePref({ accent: id })
}

function selectWallpaper(id) {
  updatePref({ wallpaper: id })
}

function updatePref(patch) {
  const next = { ...pref.value, ...patch }
  store.commit('chat/SET_PREFERENCES', next)
  applyAppearance(next)
  savedTip.value = '正在保存…'
  clearTimeout(saveTimer)
  saveTimer = setTimeout(() => persist(next), 450)
}

function applyCustomWallpaper() {
  if (!customUrl.value.trim()) {
    ElMessage.warning('请先填写图片地址')
    return
  }
  updatePref({ wallpaper: 'custom', wallpaperImage: customUrl.value.trim() })
}

async function persist(next) {
  saving.value = true
  try {
    await store.dispatch('chat/savePreferences', next)
    savedTip.value = '已保存'
    setTimeout(() => {
      if (savedTip.value === '已保存') savedTip.value = ''
    }, 1800)
  } catch (error) {
    savedTip.value = '保存失败'
    ElMessage.error(error.message || '外观保存失败')
  } finally {
    saving.value = false
  }
}

async function toggleDesktopNotify(value) {
  const allowed = await store.dispatch('chat/setNotifications', value)
  if (value && !allowed) ElMessage.warning('浏览器未授予通知权限，可在地址栏权限设置里开启')
}

async function enablePush() {
  try {
    await store.dispatch('chat/enableOfflinePush', scope.value)
    ElMessage.success('离线推送已开启')
    await store.dispatch('chat/refreshPushStatus')
  } catch (error) {
    ElMessage.error(error.message || '开启离线推送失败')
  }
}

async function disablePush() {
  try {
    await store.dispatch('chat/disableOfflinePush')
    ElMessage.success('已关闭离线推送')
    await store.dispatch('chat/refreshPushStatus')
  } catch (error) {
    ElMessage.error(error.message || '关闭离线推送失败')
  }
}

async function testPush() {
  try {
    const result = await store.dispatch('chat/testOfflinePush')
    if (result.delivered > 0) ElMessage.success(result.message)
    else ElMessage.warning(result.message)
  } catch (error) {
    ElMessage.error(error.message || '测试推送失败')
  }
}

async function cryptoCheck() {
  try {
    const result = await store.dispatch('chat/pushCryptoCheck')
    if (result.encryption && result.decryption) ElMessage.success(result.message)
    else ElMessage.error(result.message)
  } catch (error) {
    ElMessage.error(error.message || '自检失败')
  }
}

async function localPreview() {
  try {
    const permission = await requestNotificationPermission()
    if (permission !== 'granted') {
      ElMessage.warning('请先在浏览器地址栏允许本站通知')
      return
    }
    const ok = await showLocalNotification(
      'Vates Chat · 通知预览',
      '这是页面内通知样式，离线推送到达时展示效果一致。',
      '/chat/'
    )
    if (ok) ElMessage.success('已发送本地通知，请查看系统通知中心')
    else ElMessage.warning('当前浏览器不支持通知预览')
  } catch (error) {
    ElMessage.error(error.message || '本地通知发送失败')
  }
}
</script>

<style scoped>
.settings__head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  margin-bottom: 14px;
}

.settings__head h2 {
  margin: 0;
  font-size: 17px;
  font-weight: 650;
}

.settings__head p {
  margin: 5px 0 0;
  font-size: 11.5px;
  color: var(--chat-text-3);
}

.settings__close {
  width: 30px;
  height: 30px;
  border: none;
  border-radius: 9px;
  background: #f4f5fa;
  color: #6b7488;
  display: grid;
  place-items: center;
}

.settings__tabs {
  display: flex;
  gap: 4px;
  padding: 3px;
  border-radius: 11px;
  background: #f4f5fa;
  margin-bottom: 16px;
}

.settings__tabs button {
  flex: 1;
  border: none;
  background: transparent;
  padding: 8px 10px;
  border-radius: 9px;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 5px;
  font-size: 11.5px;
  color: #7a8295;
}

.settings__tabs button.is-active {
  background: #fff;
  color: var(--chat-accent);
  font-weight: 600;
  box-shadow: 0 1px 5px rgba(30, 36, 50, 0.08);
}

.settings__layout {
  display: grid;
  grid-template-columns: 184px minmax(0, 1fr);
  gap: 16px;
}

.settings__nav {
  display: flex;
  flex-direction: column;
  gap: 4px;
  padding: 8px;
  background: #f6f9f8;
  border-radius: 12px;
}

.settings__nav button {
  display: flex;
  align-items: center;
  gap: 8px;
  height: 38px;
  padding: 0 11px;
  border: none;
  border-radius: 9px;
  background: transparent;
  color: var(--chat-text-2);
  font-size: 12px;
  text-align: left;
  transition: background 0.15s ease, color 0.15s ease;
}

.settings__nav button .el-icon {
  font-size: 15px;
  color: #8a9693;
}

.settings__nav button:hover {
  background: rgba(255, 255, 255, 0.7);
}

.settings__nav button.is-active {
  background: #fff;
  color: var(--chat-accent);
  font-weight: 600;
  box-shadow: 0 2px 8px rgba(20, 45, 40, 0.07);
}

.settings__nav button.is-active .el-icon {
  color: var(--chat-accent);
}

.settings__nav-tip {
  margin: 10px 4px 2px;
  font-size: 10.5px;
  line-height: 1.6;
  color: var(--chat-text-3);
}

.settings__main {
  min-width: 0;
  max-height: min(560px, 66vh);
  overflow-y: auto;
  padding-right: 4px;
}

.about-list {
  margin: 0;
  padding: 0;
  list-style: none;
  display: flex;
  flex-direction: column;
  gap: 9px;
}

.about-list li {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  font-size: 11.5px;
  color: var(--chat-text-3);
}

.about-list strong {
  font-weight: 500;
  color: var(--chat-text-2);
}

.about-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.settings__body {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.block {
  border: 1px solid var(--chat-border);
  border-radius: 15px;
  padding: 14px 16px;
}

.block__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  margin-bottom: 10px;
}

.block__head h3 {
  margin: 0;
  font-size: 12.5px;
  font-weight: 650;
}

.block__head > span {
  font-size: 10.5px;
  color: var(--chat-text-3);
}

.block__hint {
  margin: 9px 0 0;
  font-size: 10.5px;
  line-height: 1.65;
  color: var(--chat-text-3);
}

.accents {
  display: grid;
  grid-template-columns: repeat(6, 1fr);
  gap: 8px;
}

.accent {
  position: relative;
  border: 1px solid var(--chat-border);
  background: #fff;
  border-radius: 12px;
  padding: 9px 6px 8px;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 6px;
}

.accent:hover {
  border-color: var(--chat-accent);
}

.accent.is-active {
  border-color: var(--chat-accent);
  background: var(--chat-accent-soft);
}

.accent__dot {
  width: 26px;
  height: 26px;
  border-radius: 9px;
  box-shadow: 0 4px 10px rgba(15, 118, 110, 0.22);
}

.accent__label {
  font-size: 10px;
  color: var(--chat-text-2);
}

.accent__check {
  position: absolute;
  top: 4px;
  right: 4px;
  font-size: 10px;
  color: var(--chat-accent);
}

.wallpapers {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 8px;
}

.wallpaper {
  border: 1px solid var(--chat-border);
  background: #fff;
  border-radius: 12px;
  padding: 6px;
  display: flex;
  flex-direction: column;
  gap: 5px;
  font-size: 10px;
  color: var(--chat-text-2);
}

.wallpaper.is-active {
  border-color: var(--chat-accent);
  box-shadow: 0 0 0 2px var(--chat-accent-soft);
}

.wallpaper__preview {
  height: 48px;
  border-radius: 8px;
  display: grid;
  place-items: center;
  color: #fff;
  font-size: 17px;
  background-size: cover;
  background-position: center;
}

.wallpaper__preview--custom {
  background: repeating-linear-gradient(45deg, #eef0f8, #eef0f8 6px, #f8f9fd 6px, #f8f9fd 12px);
  color: #8f98ab;
}

.custom-wallpaper {
  display: flex;
  gap: 8px;
  margin-top: 10px;
}

.appearance-note {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 10px 13px;
  border-radius: 12px;
  background: linear-gradient(140deg, #eef8f5, #e6f2ee);
  color: #0f766e;
  font-size: 10.5px;
}

.appearance-note em {
  margin-left: auto;
  font-style: normal;
  color: #15803d;
  white-space: nowrap;
}

.status-pill {
  font-size: 10px !important;
  padding: 3px 8px;
  border-radius: 999px;
  background: #f1f3fa;
  color: #7a8295 !important;
}

.status-pill.is-on {
  background: #dcfce7;
  color: #15803d !important;
}

.push-state {
  display: flex;
  align-items: center;
  gap: 11px;
  padding: 10px 12px;
  border-radius: 12px;
  background: linear-gradient(150deg, #f8f9ff, #f1f4fd);
  margin-bottom: 12px;
}

.push-state__icon {
  width: 38px;
  height: 38px;
  border-radius: 11px;
  display: grid;
  place-items: center;
  color: #fff;
  font-size: 17px;
  background: linear-gradient(135deg, #94a3b8, #64748b);
}

.push-state__icon.is-on {
  background: linear-gradient(135deg, var(--chat-accent), var(--chat-accent-2));
}

.push-state__meta {
  display: flex;
  flex-direction: column;
  gap: 2px;
  min-width: 0;
}

.push-state__meta strong {
  font-size: 12px;
  font-weight: 600;
}

.push-state__meta span {
  font-size: 10.5px;
  color: var(--chat-text-3);
}

.push-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  margin-bottom: 12px;
}

.push-row label {
  font-size: 11px;
  color: var(--chat-text-2);
}

.push-actions {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 6px;
}

@media (max-width: 700px) {
  .accents {
    grid-template-columns: repeat(3, 1fr);
  }

  .wallpapers {
    grid-template-columns: repeat(3, 1fr);
  }

  .push-row {
    flex-direction: column;
    align-items: flex-start;
  }
}
</style>
