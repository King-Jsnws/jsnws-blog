<template>
  <ChatLogin v-if="authRequired" />

  <div v-else class="app-frame">
    <div class="chat-shell" :class="{ 'without-members': !desktopMembersVisible }">
      <RoomSidebar class="chat-shell__rooms" />

      <section class="chat-main">
        <ChatHeader @open-rooms="roomsDrawer = true" @toggle-members="toggleMembers" />

        <template v-if="ready">
          <MessageList />
          <MusicBar />
          <MessageComposer />
        </template>

        <div v-else class="boot">
          <template v-if="error">
            <div class="boot__icon boot__icon--error">
              <el-icon><WarningFilled /></el-icon>
            </div>
            <h2>聊天室加载失败</h2>
            <p>{{ error }}</p>
            <el-button type="primary" round @click="reload">重新加载</el-button>
          </template>
          <template v-else>
            <div class="boot__icon">
              <svg viewBox="0 0 24 24" fill="none" aria-hidden="true">
                <path
                  d="M4.5 6.8A3.8 3.8 0 0 1 8.3 3h7.4a3.8 3.8 0 0 1 3.8 3.8v4.9a3.8 3.8 0 0 1-3.8 3.8h-4.1L7 19.2v-3.7h-.2a2.3 2.3 0 0 1-2.3-2.3V6.8Z"
                  fill="currentColor"
                />
              </svg>
            </div>
            <h2>正在连接聊天室</h2>
            <p>初始化房间、消息与实时通道…</p>
            <span class="boot__bar"><i /></span>
          </template>
        </div>
      </section>

      <MemberPanel v-if="desktopMembersVisible" class="chat-shell__members" />
    </div>

    <el-drawer
      v-model="roomsDrawer"
      direction="ltr"
      size="286px"
      :with-header="false"
      class="drawer-plain chat-drawer"
    >
      <RoomSidebar @select="roomsDrawer = false" />
    </el-drawer>

    <el-drawer
      v-model="membersDrawer"
      direction="rtl"
      size="300px"
      :with-header="false"
      class="drawer-plain chat-drawer"
    >
      <MemberPanel embedded @close="membersDrawer = false" />
    </el-drawer>

    <ThreadPanel />
    <SearchDialog />
    <MemberCardDialog />
    <MusicPanel />
    <RoomInfoDialog />
    <SharePickerDialog />
    <SettingsDialog />
  </div>
</template>

<script setup>
import { computed, onMounted, ref, watch, watchEffect } from 'vue'
import { useStore } from 'vuex'
import RoomSidebar from '@/components/RoomSidebar.vue'
import ChatHeader from '@/components/ChatHeader.vue'
import MessageList from '@/components/MessageList.vue'
import MessageComposer from '@/components/MessageComposer.vue'
import MemberPanel from '@/components/MemberPanel.vue'
import ChatLogin from '@/components/ChatLogin.vue'
import ThreadPanel from '@/components/ThreadPanel.vue'
import SearchDialog from '@/components/SearchDialog.vue'
import MemberCardDialog from '@/components/MemberCardDialog.vue'
import MusicBar from '@/components/MusicBar.vue'
import MusicPanel from '@/components/MusicPanel.vue'
import RoomInfoDialog from '@/components/RoomInfoDialog.vue'
import SharePickerDialog from '@/components/SharePickerDialog.vue'
import SettingsDialog from '@/components/SettingsDialog.vue'
import { useMediaQuery } from '@/composables/useMediaQuery'

const store = useStore()

const ready = computed(() => store.state.chat.ready)
const error = computed(() => store.state.chat.error)
const authRequired = computed(() => store.state.chat.authRequired)
const roomsDrawer = ref(false)
const membersDrawer = ref(false)
const desktopMembersVisible = ref(true)

const isMedium = useMediaQuery('(max-width: 1180px)')

watch(
  isMedium,
  (value) => {
    desktopMembersVisible.value = !value
  },
  { immediate: true }
)

function toggleMembers() {
  if (isMedium.value) membersDrawer.value = true
  else desktopMembersVisible.value = !desktopMembersVisible.value
}

function reload() {
  location.reload()
}

onMounted(() => {
  store.dispatch('chat/bootstrap')
  if ('serviceWorker' in navigator) {
    navigator.serviceWorker.addEventListener('message', onServiceWorkerMessage)
  }
})

async function onServiceWorkerMessage(event) {
  const data = event.data || {}
  if (data.type !== 'chat:navigate' || !data.url) return
  try {
    const url = new URL(data.url, location.origin)
    const roomId = url.searchParams.get('room')
    if (roomId) await store.dispatch('chat/openRoom', roomId)
    const messageId = url.searchParams.get('message')
    if (messageId) store.commit('chat/SET_FOCUS_MESSAGE', messageId)
  } catch (error) {
    // 忽略非法通知链接
  }
}

watchEffect(() => {
  const room = store.getters['chat/activeRoom']
  const unread = store.getters['chat/unreadTotal']
  if (unread) document.title = `(${unread}) ${room?.name || 'Vates Chat'}`
  else if (room) document.title = `${room.name} · Vates Chat`
  else document.title = 'Vates Chat · 团队聊天室'
})
</script>

<style scoped>
.app-frame {
  height: 100vh;
  height: 100dvh;
  display: flex;
  padding: 18px;
}

.chat-shell {
  flex: 1;
  min-width: 0;
  max-width: 1680px;
  margin: 0 auto;
  display: grid;
  grid-template-columns: 278px minmax(0, 1fr) 272px;
  background: var(--chat-surface);
  border-radius: 22px;
  overflow: hidden;
  border: 1px solid rgba(255, 255, 255, 0.8);
  box-shadow: 0 26px 70px rgba(23, 31, 56, 0.14), 0 2px 8px rgba(23, 31, 56, 0.04);
}

.chat-shell.without-members {
  grid-template-columns: 278px minmax(0, 1fr);
}

.chat-shell__rooms {
  min-height: 0;
}

.chat-shell__members {
  min-height: 0;
}

.chat-main {
  display: flex;
  flex-direction: column;
  min-width: 0;
  min-height: 0;
  background: #fff;
}

.boot {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 8px;
  padding: 30px;
  text-align: center;
  background:
    radial-gradient(500px 280px at 50% 20%, #f2f0ff 0%, transparent 70%),
    #fff;
}

.boot__icon {
  width: 58px;
  height: 58px;
  border-radius: 18px;
  display: grid;
  place-items: center;
  color: #fff;
  background: linear-gradient(135deg, #6366f1, #8b5cf6);
  box-shadow: 0 14px 30px rgba(99, 102, 241, 0.32);
  margin-bottom: 8px;
}

.boot__icon svg {
  width: 27px;
  height: 27px;
}

.boot__icon--error {
  background: linear-gradient(135deg, #fb7185, #e11d48);
  box-shadow: 0 14px 30px rgba(225, 29, 72, 0.24);
  font-size: 26px;
}

.boot h2 {
  margin: 0;
  font-size: 16px;
  font-weight: 600;
}

.boot p {
  margin: 0 0 8px;
  font-size: 12px;
  color: var(--chat-text-3);
}

.boot__bar {
  width: 140px;
  height: 4px;
  border-radius: 999px;
  background: #eef0f8;
  overflow: hidden;
  margin-top: 6px;
}

.boot__bar i {
  display: block;
  width: 40%;
  height: 100%;
  border-radius: inherit;
  background: linear-gradient(90deg, #818cf8, #c084fc);
  animation: boot-slide 1.2s ease-in-out infinite;
}

@keyframes boot-slide {
  0% {
    transform: translateX(-100%);
  }
  100% {
    transform: translateX(350%);
  }
}

@media (max-width: 1280px) {
  .app-frame {
    padding: 10px;
  }

  .chat-shell {
    border-radius: 18px;
    grid-template-columns: 256px minmax(0, 1fr) 250px;
  }

  .chat-shell.without-members {
    grid-template-columns: 256px minmax(0, 1fr);
  }
}

@media (max-width: 900px) {
  .app-frame {
    padding: 0;
  }

  .chat-shell {
    border-radius: 0;
    grid-template-columns: minmax(0, 1fr);
    border: none;
    box-shadow: none;
  }

  .chat-shell.without-members {
    grid-template-columns: minmax(0, 1fr);
  }

  .chat-shell__rooms {
    display: none;
  }
}
</style>
