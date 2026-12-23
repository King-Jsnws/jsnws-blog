<template>
  <header class="site-nav">
    <a class="site-nav__brand" href="/" title="返回博客首页">
      <span class="site-nav__logo" aria-hidden="true">
        <svg viewBox="0 0 24 24" fill="none">
          <path
            d="M4.6 6.9A3.9 3.9 0 0 1 8.5 3h7a3.9 3.9 0 0 1 3.9 3.9v4.6a3.9 3.9 0 0 1-3.9 3.9h-3.9L7.2 19v-3.6h-.4a2.2 2.2 0 0 1-2.2-2.2V6.9Z"
            fill="currentColor"
          />
          <circle cx="9.4" cy="9" r="1" fill="#fff" />
          <circle cx="12.4" cy="9" r="1" fill="#fff" />
          <circle cx="15.4" cy="9" r="1" fill="#fff" />
        </svg>
      </span>
      <span class="site-nav__name">Vates</span>
    </a>

    <nav class="site-nav__links" aria-label="站点导航">
      <a v-for="item in links" :key="item.key" :href="item.href" :class="{ 'is-active': item.active }">
        <el-icon><component :is="item.icon" /></el-icon>
        <span>{{ item.label }}</span>
      </a>
    </nav>

    <div class="site-nav__tools">
      <button type="button" class="site-nav__btn" aria-label="搜索聊天记录" title="搜索聊天记录" @click="openSearch">
        <el-icon><Search /></el-icon>
      </button>
      <button
        type="button"
        class="site-nav__btn"
        :aria-label="notifications ? '关闭桌面通知' : '开启桌面通知'"
        :title="notifications ? '桌面通知已开启' : '开启桌面通知'"
        @click="toggleNotify"
      >
        <el-icon><BellFilled v-if="notifications" /><Bell v-else /></el-icon>
        <i v-if="unreadMentions" class="site-nav__dot">{{ unreadMentions > 9 ? '9+' : unreadMentions }}</i>
      </button>
      <button type="button" class="site-nav__btn" aria-label="主题与壁纸" title="主题与壁纸" @click="openSettings">
        <el-icon><Brush /></el-icon>
      </button>
      <button type="button" class="site-nav__avatar" aria-label="我的名片" title="我的名片" @click="openSelfCard">
        <el-avatar :src="self.avatar" :size="30" />
      </button>
    </div>
  </header>
</template>

<script setup>
import { computed } from 'vue'
import { useStore } from 'vuex'
import { ElMessage } from 'element-plus'
import { House, Notebook, ChatDotRound, Link, ChatLineRound } from '@element-plus/icons-vue'

const store = useStore()

const self = computed(() => store.state.chat.self)
const notifications = computed(() => store.state.chat.notifications)
const unreadMentions = computed(() => store.state.chat.unreadMentions)

const links = [
  { key: 'home', label: '首页', href: '/', icon: House },
  { key: 'article', label: '文章', href: '/#/articles', icon: Notebook },
  { key: 'note', label: '说说', href: '/#/notes', icon: ChatDotRound },
  { key: 'link', label: '友链', href: '/#/links', icon: Link },
  { key: 'chat', label: '聊天室', href: '/chat/', icon: ChatLineRound, active: true }
]

function openSearch() {
  store.commit('chat/SET_SEARCH', { open: true })
}

function openSettings() {
  store.commit('chat/SET_SETTINGS_OPEN', true)
}

function openSelfCard() {
  if (self.value.id) store.dispatch('chat/openMemberCard', self.value.id)
}

async function toggleNotify() {
  const next = !notifications.value
  const allowed = await store.dispatch('chat/setNotifications', next)
  if (next && !allowed) {
    ElMessage.warning('浏览器未授予通知权限，可在地址栏权限设置里开启')
  } else {
    ElMessage.success(next ? '已开启桌面通知' : '已关闭桌面通知')
  }
}
</script>

<style scoped>
.site-nav {
  position: relative;
  z-index: 20;
  flex-shrink: 0;
  display: flex;
  align-items: center;
  gap: 16px;
  height: 72px;
  padding: 0 28px;
  background: rgba(255, 255, 255, 0.86);
  backdrop-filter: blur(14px) saturate(140%);
  border-bottom: 1px solid var(--chat-border);
}

.site-nav__brand {
  display: flex;
  align-items: center;
  gap: 10px;
  text-decoration: none;
  color: var(--chat-text);
  min-width: 132px;
}

.site-nav__logo {
  width: 30px;
  height: 30px;
  border-radius: 9px;
  display: grid;
  place-items: center;
  color: #fff;
  background: linear-gradient(140deg, #12968c, #0f766e);
  box-shadow: 0 6px 14px rgba(15, 118, 110, 0.24);
}

.site-nav__logo svg {
  width: 18px;
  height: 18px;
}

.site-nav__name {
  font-size: 16px;
  font-weight: 700;
  letter-spacing: 0.01em;
}

.site-nav__links {
  position: absolute;
  left: 50%;
  top: 50%;
  transform: translate(-50%, -50%);
  display: flex;
  align-items: center;
  gap: 4px;
}

.site-nav__links a {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  height: 40px;
  padding: 0 13px;
  border-radius: 8px;
  font-size: 15px;
  font-weight: 600;
  color: var(--chat-text-2);
  text-decoration: none;
  transition: background 0.15s ease, color 0.15s ease;
}

.site-nav__links a .el-icon {
  font-size: 16px;
  color: #8a9692;
  transition: color 0.15s ease;
}

.site-nav__links a:hover {
  background: #f3f6f5;
  color: var(--chat-text);
}

.site-nav__links a:hover .el-icon {
  color: var(--chat-text-2);
}

.site-nav__links a.is-active {
  color: var(--chat-accent);
  background: var(--chat-accent-soft);
}

.site-nav__links a.is-active .el-icon {
  color: var(--chat-accent);
}

.site-nav__tools {
  display: flex;
  align-items: center;
  gap: 4px;
  margin-left: auto;
}

.site-nav__btn {
  position: relative;
  width: 38px;
  height: 38px;
  border: none;
  border-radius: 10px;
  background: transparent;
  color: #5f6b68;
  display: grid;
  place-items: center;
  font-size: 19px;
  transition: background 0.15s ease, color 0.15s ease, transform 0.12s ease;
}

.site-nav__btn:hover {
  background: #f3f6f5;
  color: var(--chat-accent);
}

.site-nav__btn:active {
  transform: scale(0.94);
}

.site-nav__dot {
  position: absolute;
  top: 4px;
  right: 4px;
  min-width: 16px;
  height: 16px;
  padding: 0 4px;
  border-radius: 999px;
  background: #dc2626;
  color: #fff;
  font-size: 9px;
  font-style: normal;
  font-weight: 600;
  display: grid;
  place-items: center;
}

.site-nav__avatar {
  width: 38px;
  height: 38px;
  margin-left: 4px;
  padding: 0;
  border: none;
  border-radius: 50%;
  background: transparent;
  display: grid;
  place-items: center;
  transition: transform 0.12s ease;
}

.site-nav__avatar:hover {
  transform: translateY(-1px);
}

.site-nav__avatar :deep(.el-avatar) {
  border-radius: 50%;
  box-shadow: 0 0 0 2px #fff, 0 0 0 3px var(--chat-accent-line);
}

@media (max-width: 900px) {
  .site-nav {
    height: 58px;
    padding: 0 14px;
    gap: 8px;
  }

  .site-nav__links {
    display: none;
  }

  .site-nav__brand {
    min-width: 0;
  }

  .site-nav__btn {
    width: 34px;
    height: 34px;
    font-size: 18px;
  }

  .site-nav__btn:nth-child(2),
  .site-nav__btn:nth-child(3) {
    display: none;
  }
}
</style>
