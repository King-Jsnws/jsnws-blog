<template>
  <header class="chat-header">
    <button class="ghost-btn header__menu" type="button" aria-label="打开房间列表" @click="$emit('open-rooms')">
      <el-icon><Menu /></el-icon>
    </button>

    <div v-if="room" class="room-mark">{{ room.icon }}</div>

    <div class="room-title">
      <div class="room-title__line">
        <button type="button" class="room-title__button" title="查看房间信息与统计" @click="openRoomInfo">
          <h1>{{ room?.name || '聊天室' }}</h1>
          <el-icon><InfoFilled /></el-icon>
        </button>
        <span v-if="room" class="room-title__topic">{{ room.topic }}</span>
      </div>
      <div class="room-title__meta">
        <span class="connection" :class="connection"><i />{{ statusText }}</span>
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
      <div v-if="onlineMembers.length" class="avatar-stack">
        <el-avatar
          v-for="member in onlineMembers.slice(0, 4)"
          :key="member.id"
          :src="member.avatar"
          :size="26"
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
          <button v-for="item in pinned" :key="item.id" type="button" class="pin-item" @click="jumpPinned(item)">
            <strong>{{ item.sender?.name }}</strong>
            <span>{{ pinPreview(item) }}</span>
          </button>
        </div>
      </el-popover>

      <el-tooltip content="分享博客文章 / 说说 / 友链" placement="bottom">
        <button class="ghost-btn" type="button" aria-label="分享博客内容" @click="openShare">
          <el-icon><Share /></el-icon>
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

function openSearch() {
  store.commit('chat/SET_SEARCH', { open: true })
}

function openRoomInfo() {
  store.dispatch('chat/openRoomInfo')
}

function openShare() {
  store.dispatch('chat/openSharePicker', 'article')
}

function jumpPinned(message) {
  store.commit('chat/SET_FOCUS_MESSAGE', message.id)
}

function pinPreview(message) {
  return messagePreview(message).slice(0, 60)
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
  gap: 14px;
  height: 90px;
  flex-shrink: 0;
  padding: 0 36px 0 32px;
  background: rgba(255, 255, 255, 0.72);
  backdrop-filter: blur(12px);
  border-bottom: 1px solid var(--chat-border);
  position: relative;
  z-index: 5;
}

.header__menu {
  display: none;
}

.ghost-btn {
  position: relative;
  width: 36px;
  height: 36px;
  border: none;
  background: transparent;
  border-radius: 9px;
  color: #66726f;
  display: grid;
  place-items: center;
  font-size: 19px;
  transition: background 0.15s ease, color 0.15s ease, transform 0.12s ease;
}

.ghost-btn:hover {
  background: #f3f6f5;
  color: var(--chat-accent);
}

.room-mark {
  width: 42px;
  height: 42px;
  flex-shrink: 0;
  border-radius: 12px;
  display: grid;
  place-items: center;
  font-size: 21px;
  background: var(--chat-accent-soft);
  color: var(--chat-accent);
}

.room-title {
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 3px;
}

.room-title__line {
  display: flex;
  align-items: center;
  gap: 10px;
  min-width: 0;
}

.room-title__button {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 0;
  border: none;
  background: transparent;
  color: inherit;
}

.room-title__button h1 {
  margin: 0;
  font-size: 17px;
  font-weight: 600;
  letter-spacing: 0.01em;
  color: var(--chat-text);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.room-title__button .el-icon {
  font-size: 13px;
  color: #b0bbb7;
  opacity: 0;
  transition: opacity 0.15s ease, color 0.15s ease;
}

.room-title__button:hover .el-icon {
  opacity: 1;
  color: var(--chat-accent);
}

.room-title__topic {
  font-size: 12.5px;
  color: var(--chat-text-2);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  min-width: 0;
}

.room-title__meta {
  display: flex;
  align-items: center;
  gap: 7px;
  font-size: 11.5px;
  color: var(--chat-text-3);
  min-width: 0;
}

.connection {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  color: var(--chat-text-2);
}

.connection i {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: #c8d1ce;
}

.connection.connected i {
  background: #22c55e;
}

.connection.connecting i {
  background: #f59e0b;
}

.connection.disconnected i,
.connection.closed i {
  background: #ef4444;
}

.dot-sep {
  width: 1px;
  height: 10px;
  background: var(--chat-border-strong);
}

.typing {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  color: var(--chat-accent);
  font-size: 11.5px;
  white-space: nowrap;
}

.header__right {
  display: flex;
  align-items: center;
  gap: 2px;
  margin-left: auto;
}

.avatar-stack {
  display: flex;
  align-items: center;
  padding-right: 10px;
}

.avatar-stack__item {
  border: 2px solid #fff;
  border-radius: 50%;
  margin-left: -7px;
}

.avatar-stack__item:first-child {
  margin-left: 0;
}

.avatar-stack__more {
  display: grid;
  place-items: center;
  min-width: 26px;
  height: 26px;
  margin-left: -7px;
  padding: 0 5px;
  border: 2px solid #fff;
  border-radius: 999px;
  background: #f0f4f3;
  color: var(--chat-text-2);
  font-size: 10.5px;
  font-weight: 500;
}

.pin-count {
  position: absolute;
  top: 3px;
  right: 3px;
  min-width: 15px;
  height: 15px;
  padding: 0 4px;
  border-radius: 999px;
  background: var(--chat-accent);
  color: #fff;
  font-size: 9px;
  font-weight: 600;
  display: grid;
  place-items: center;
}

.pin-list__title {
  padding: 2px 4px 8px;
  font-size: 12px;
  font-weight: 600;
  color: var(--chat-text);
}

.pin-list__empty {
  margin: 0;
  padding: 6px 4px 10px;
  font-size: 12px;
  color: var(--chat-text-3);
}

.pin-item {
  display: flex;
  flex-direction: column;
  gap: 2px;
  width: 100%;
  padding: 7px 8px;
  border: none;
  border-radius: 8px;
  background: transparent;
  text-align: left;
}

.pin-item:hover {
  background: #f3f7f6;
}

.pin-item strong {
  font-size: 11.5px;
  font-weight: 600;
  color: var(--chat-accent);
}

.pin-item span {
  font-size: 12px;
  color: var(--chat-text-2);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.fade-slide-enter-active,
.fade-slide-leave-active {
  transition: opacity 0.18s ease, transform 0.18s ease;
}

.fade-slide-enter-from,
.fade-slide-leave-to {
  opacity: 0;
  transform: translateY(3px);
}

@media (max-width: 1180px) {
  .avatar-stack {
    display: none;
  }
}

@media (max-width: 900px) {
  .chat-header {
    height: 64px;
    padding: 0 12px;
    gap: 9px;
  }

  .header__menu {
    display: grid;
  }

  .room-mark {
    width: 36px;
    height: 36px;
    border-radius: 10px;
    font-size: 18px;
  }

  .room-title__button h1 {
    font-size: 15px;
  }

  .room-title__topic,
  .dot-sep {
    display: none;
  }

  .ghost-btn {
    width: 32px;
    height: 32px;
    font-size: 17px;
  }

  .pin-btn {
    display: none;
  }
}
</style>
