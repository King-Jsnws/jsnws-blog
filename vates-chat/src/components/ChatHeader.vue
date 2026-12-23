<template>
  <header class="chat-header">
    <button class="ghost-btn header__menu" type="button" aria-label="打开房间列表" @click="$emit('open-rooms')">
      <el-icon><Menu /></el-icon>
    </button>

    <div
      v-if="room"
      class="room-mark"
      :style="{ background: `linear-gradient(135deg, ${room.theme?.[0] || '#6366f1'}, ${room.theme?.[1] || '#8b5cf6'})` }"
    >
      {{ room.icon }}
    </div>

    <div class="room-title">
      <div class="room-title__line">
        <button type="button" class="room-title__button" title="查看房间信息与统计" @click="openRoomInfo">
          <h1>{{ room?.name || '聊天室' }}</h1>
          <el-icon><InfoFilled /></el-icon>
        </button>
        <span v-if="room" class="room-title__topic">{{ room.topic }}</span>
      </div>
      <div class="room-title__meta">
        <span class="connection" :class="connection">
          <i />{{ statusText }}
        </span>
        <span class="dot-sep" />
        <span>{{ onlineCount }} 在线 · {{ memberCount }} 成员</span>
        <transition name="fade-slide">
          <span v-if="typingText" class="typing">
            <span class="typing-dots"><i /><i /><i /></span>
            <span class="typing__text">{{ typingText }}</span>
          </span>
        </transition>
      </div>
    </div>

    <div class="header__right">
      <div class="avatar-stack" v-if="onlineMembers.length">
        <el-avatar
          v-for="member in onlineMembers.slice(0, 4)"
          :key="member.id"
          :src="member.avatar"
          :size="28"
          class="avatar-stack__item"
        />
        <span v-if="onlineMembers.length > 4" class="avatar-stack__more">+{{ onlineMembers.length - 4 }}</span>
      </div>

      <el-tooltip content="搜索聊天记录" placement="bottom">
        <button class="ghost-btn" type="button" aria-label="搜索聊天记录" @click="openSearch">
          <el-icon><Search /></el-icon>
        </button>
      </el-tooltip>

      <el-popover
        placement="bottom-end"
        :width="320"
        trigger="click"
        popper-class="pin-popover"
        :show-arrow="false"
      >
        <template #reference>
          <button class="ghost-btn pin-btn" type="button" aria-label="置顶消息">
            <el-icon><Top /></el-icon>
            <span v-if="pinned.length" class="pin-count">{{ pinned.length }}</span>
          </button>
        </template>
        <div class="pin-list">
          <div class="pin-list__title">置顶消息</div>
          <p v-if="!pinned.length" class="pin-list__empty">当前房间还没有置顶消息</p>
          <button
            v-for="item in pinned"
            :key="item.id"
            type="button"
            class="pin-item"
            @click="jumpPinned(item)"
          >
            <strong>{{ item.sender?.name }}</strong>
            <span>{{ pinPreview(item) }}</span>
          </button>
        </div>
      </el-popover>

      <el-tooltip content="点歌台 · 房间同步播放" placement="bottom">
        <button class="ghost-btn" type="button" aria-label="点歌台" @click="openMusic">
          <el-icon><Headset /></el-icon>
          <span v-if="currentSong" class="music-dot" :class="{ 'is-playing': playing }" />
        </button>
      </el-tooltip>

      <el-tooltip content="分享博客文章 / 说说 / 友链" placement="bottom">
        <button class="ghost-btn header__share" type="button" aria-label="分享博客内容" @click="openShare">
          <el-icon><Share /></el-icon>
        </button>
      </el-tooltip>

      <el-tooltip content="主题、壁纸与通知" placement="bottom">
        <button class="ghost-btn" type="button" aria-label="聊天室设置" @click="openSettings">
          <el-icon><Brush /></el-icon>
        </button>
      </el-tooltip>

      <el-tooltip :content="notifyTip" placement="bottom">
        <button class="ghost-btn" type="button" aria-label="桌面通知" @click="toggleNotify">
          <el-icon><BellFilled v-if="notifications" /><Bell v-else /></el-icon>
          <span v-if="unreadMentions" class="mention-dot">{{ unreadMentions > 9 ? '9+' : unreadMentions }}</span>
        </button>
      </el-tooltip>

      <el-tooltip content="成员列表" placement="bottom">
        <button class="ghost-btn" type="button" aria-label="成员列表" @click="$emit('toggle-members')">
          <el-icon><User /></el-icon>
        </button>
      </el-tooltip>
    </div>
  </header>
</template>

<script setup>
import { computed } from 'vue'
import { useStore } from 'vuex'
import { ElMessage } from 'element-plus'
import { messagePreview } from '@/utils/message'

defineEmits(['open-rooms', 'toggle-members'])

const store = useStore()

const room = computed(() => store.getters['chat/activeRoom'])
const members = computed(() => store.getters['chat/activeMembers'])
const onlineMembers = computed(() => store.getters['chat/onlineMembers'])
const typingMembers = computed(() => store.getters['chat/activeTyping'])
const connection = computed(() => store.state.chat.connection)

const onlineCount = computed(() => onlineMembers.value.length)
const memberCount = computed(() => members.value.length || room.value?.memberCount || 0)

const typingText = computed(() => {
  if (!typingMembers.value.length) return ''
  const names = typingMembers.value.slice(0, 2).map((member) => member.name)
  return `${names.join('、')}${typingMembers.value.length > 2 ? ' 等人' : ''}正在输入`
})

const pinned = computed(() => store.getters['chat/activePinned'])
const notifications = computed(() => store.state.chat.notifications)
const unreadMentions = computed(() => store.state.chat.unreadMentions)
const notifyTip = computed(() => (notifications.value ? '桌面通知已开启' : '开启桌面通知'))
const currentSong = computed(() => store.getters['chat/currentSong'])
const playing = computed(() => store.getters['chat/isPlayerPlaying'])

function openSearch() {
  store.commit('chat/SET_SEARCH', { open: true })
}

function openRoomInfo() {
  store.dispatch('chat/openRoomInfo')
}

function openMusic() {
  store.dispatch('chat/openPlayerPanel')
}

function openShare() {
  store.dispatch('chat/openSharePicker', 'article')
}

function openSettings() {
  store.commit('chat/SET_SETTINGS_OPEN', true)
}

function jumpPinned(message) {
  store.commit('chat/SET_FOCUS_MESSAGE', message.id)
}

function pinPreview(message) {
  return messagePreview(message).slice(0, 60)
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

const statusText = computed(() => {
  const map = {
    connecting: '连接中',
    connected: '实时在线',
    disconnected: '连接已断开',
    closed: '连接已关闭'
  }
  return map[connection.value] || '未连接'
})
</script>

<style scoped>
.chat-header {
  display: flex;
  align-items: center;
  gap: 13px;
  height: 74px;
  flex-shrink: 0;
  padding: 0 18px 0 22px;
  background: rgba(255, 255, 255, 0.86);
  backdrop-filter: blur(12px);
  border-bottom: 1px solid var(--chat-border);
  position: relative;
  z-index: 5;
}

.ghost-btn {
  position: relative;
  width: 34px;
  height: 34px;
  border: 1px solid transparent;
  background: transparent;
  border-radius: 10px;
  color: #6b7488;
  display: grid;
  place-items: center;
  font-size: 17px;
  transition: background 0.15s ease, color 0.15s ease, border-color 0.15s ease;
}

.ghost-btn:hover {
  background: #f2f4fa;
  color: var(--chat-accent);
  border-color: var(--chat-border);
}

.pin-btn {
  position: relative;
}

.pin-count {
  position: absolute;
  top: 2px;
  right: 1px;
  min-width: 14px;
  height: 14px;
  padding: 0 3px;
  border-radius: 999px;
  background: linear-gradient(135deg, #f59e0b, #ea580c);
  color: #fff;
  font-size: 8.5px;
  font-weight: 700;
  display: grid;
  place-items: center;
}

.mention-dot {
  position: absolute;
  top: 3px;
  right: 2px;
  min-width: 14px;
  height: 14px;
  padding: 0 3px;
  border-radius: 999px;
  background: #e11d48;
  color: #fff;
  font-size: 8.5px;
  font-weight: 700;
  display: grid;
  place-items: center;
}

.pin-list {
  display: flex;
  flex-direction: column;
  gap: 3px;
  max-height: 320px;
  overflow-y: auto;
}

.pin-list__title {
  padding: 2px 6px 7px;
  font-size: 10px;
  font-weight: 600;
  letter-spacing: 0.08em;
  color: #a1a9bb;
}

.pin-list__empty {
  margin: 0;
  padding: 18px 8px;
  text-align: center;
  font-size: 11.5px;
  color: #a2aabc;
}

.pin-item {
  display: flex;
  flex-direction: column;
  gap: 3px;
  padding: 7px 9px;
  border: none;
  border-radius: 8px;
  background: transparent;
  text-align: left;
}

.pin-item:hover {
  background: #f6f7fc;
}

.pin-item strong {
  font-size: 11.5px;
  color: #4f46e5;
  font-weight: 600;
}

.pin-item span {
  font-size: 11.5px;
  color: #5c6579;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.header__menu {
  display: none;
}

.room-mark {
  width: 42px;
  height: 42px;
  border-radius: 13px;
  display: grid;
  place-items: center;
  font-size: 20px;
  color: #fff;
  flex-shrink: 0;
  box-shadow: 0 6px 14px rgba(79, 70, 229, 0.18), inset 0 1px 0 rgba(255, 255, 255, 0.25);
}

.room-title {
  display: flex;
  flex-direction: column;
  gap: 5px;
  min-width: 0;
  flex: 1;
}

.room-title__line {
  display: flex;
  align-items: baseline;
  gap: 10px;
  min-width: 0;
}

.room-title__line h1 {
  margin: 0;
  font-size: 16px;
  font-weight: 650;
  letter-spacing: 0.01em;
  white-space: nowrap;
}

.room-title__button {
  display: flex;
  align-items: center;
  gap: 5px;
  border: none;
  background: transparent;
  padding: 0;
  color: inherit;
  border-radius: 6px;
}

.room-title__button .el-icon {
  font-size: 13px;
  color: #b3bac9;
  opacity: 0.55;
  transition: opacity 0.15s ease, color 0.15s ease;
}

.room-title__button:hover .el-icon {
  opacity: 1;
  color: var(--chat-accent);
}

.music-dot {
  position: absolute;
  right: 5px;
  bottom: 5px;
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: #c3cad8;
  border: 1px solid #fff;
}

.music-dot.is-playing {
  background: #22c55e;
  box-shadow: 0 0 0 2px rgba(34, 197, 94, 0.18);
}

.room-title__topic {
  font-size: 11.5px;
  color: var(--chat-text-3);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.room-title__meta {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 11px;
  color: #8f98ab;
  white-space: nowrap;
  overflow: hidden;
}

.connection {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  font-weight: 500;
  color: #6f788c;
}

.connection i {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: #c3cad8;
}

.connection.connected {
  color: #15803d;
}

.connection.connected i {
  background: #22c55e;
  box-shadow: 0 0 0 3px rgba(34, 197, 94, 0.14);
}

.connection.connecting {
  color: #b45309;
}

.connection.connecting i {
  background: #f59e0b;
  animation: blink 1.2s infinite;
}

.connection.disconnected,
.connection.closed {
  color: #b91c1c;
}

.connection.disconnected i,
.connection.closed i {
  background: #ef4444;
}

.dot-sep {
  width: 3px;
  height: 3px;
  border-radius: 50%;
  background: #cbd1de;
  flex-shrink: 0;
}

.typing {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  color: #6d5ce0;
  font-weight: 500;
  margin-left: 2px;
  overflow: hidden;
}

.typing__text {
  overflow: hidden;
  text-overflow: ellipsis;
}

.header__right {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-shrink: 0;
}

.avatar-stack {
  display: flex;
  align-items: center;
  padding-left: 4px;
}

.avatar-stack__item {
  border: 2px solid #fff;
  margin-left: -8px;
  box-shadow: 0 1px 4px rgba(30, 36, 50, 0.12);
}

.avatar-stack__item:first-child {
  margin-left: 0;
}

.avatar-stack__more {
  margin-left: -6px;
  width: 28px;
  height: 28px;
  border-radius: 50%;
  background: #eef0f7;
  border: 2px solid #fff;
  color: #7b849a;
  font-size: 10px;
  font-weight: 600;
  display: grid;
  place-items: center;
}

@keyframes blink {
  0%,
  100% {
    opacity: 1;
  }
  50% {
    opacity: 0.3;
  }
}

.fade-slide-enter-active,
.fade-slide-leave-active {
  transition: opacity 0.2s ease, transform 0.2s ease;
}

.fade-slide-enter-from,
.fade-slide-leave-to {
  opacity: 0;
  transform: translateY(3px);
}

@media (max-width: 1280px) {
  .avatar-stack {
    display: none;
  }

  .header__right {
    gap: 8px;
  }
}

@media (max-width: 900px) {
  .chat-header {
    height: 66px;
    padding: 0 12px;
    gap: 10px;
  }

  .header__menu {
    display: grid;
  }

  .room-mark {
    width: 36px;
    height: 36px;
    border-radius: 11px;
    font-size: 17px;
  }

  .room-title__topic,
  .avatar-stack {
    display: none;
  }

  .room-title__line h1 {
    font-size: 15px;
  }
}

@media (max-width: 640px) {
  .header__share {
    display: none;
  }

  .header__right {
    gap: 4px;
  }
}
</style>
