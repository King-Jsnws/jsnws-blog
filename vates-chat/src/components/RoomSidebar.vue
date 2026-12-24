<template>
  <aside class="room-sidebar">
    <header class="sidebar-head">
      <h2>房间与成员</h2>
      <span class="conn-pill" :class="connection"><i />{{ connectionLabel }}</span>
      <button
        type="button"
        class="head-btn"
        :aria-label="searchOpen ? '收起房间搜索' : '搜索房间'"
        :title="searchOpen ? '收起房间搜索' : '搜索房间'"
        @click="searchOpen = !searchOpen"
      >
        <el-icon><Search /></el-icon>
      </button>
    </header>

    <div class="sidebar-body scroll-thin">
      <transition name="fade-slide">
        <div v-if="searchOpen" class="search">
          <el-input v-model="keyword" placeholder="搜索房间" clearable>
            <template #prefix>
              <el-icon><Search /></el-icon>
            </template>
          </el-input>
        </div>
      </transition>

      <div class="list-label">
        <span>全部房间</span>
        <em>{{ filteredRooms.length }}</em>
      </div>

      <nav class="room-list">
        <button
          v-for="room in filteredRooms"
          :key="room.id"
          type="button"
          class="room-item"
          :class="{ 'is-active': room.id === activeRoomId }"
          @click="selectRoom(room.id)"
        >
          <span class="room-item__icon">{{ room.icon }}</span>
          <span class="room-item__body">
            <span class="room-item__top">
              <span class="room-item__name">{{ room.name }}</span>
              <span class="room-item__time">{{ room.memberCount || '' }}</span>
            </span>
            <span class="room-item__bottom">
              <span class="room-item__preview">{{ previewOf(room) }}</span>
              <span v-if="room.unread" class="room-item__badge">{{ room.unread > 99 ? '99+' : room.unread }}</span>
            </span>
          </span>
        </button>

        <div v-if="!filteredRooms.length" class="room-empty">
          <el-icon><Search /></el-icon>
          <span>没有找到相关房间</span>
        </div>
      </nav>

      <div class="section-divider" />

      <MemberPanel inline />
    </div>

    <footer class="me">
      <el-avatar :src="self.avatar" :size="36" class="me__avatar" @click="openSelfCard" />
      <div class="me__info">
        <strong>
          {{ self.name || 'Vates' }}
          <span v-if="self.role === 'owner'" class="me__role">站长</span>
        </strong>
        <span class="me__status"><i class="status-dot" :class="connection" />{{ statusText }}</span>
      </div>
      <button type="button" class="me__settings" aria-label="我的成员名片" title="我的成员名片" @click="openSelfCard">
        <el-icon><Setting /></el-icon>
      </button>
    </footer>
  </aside>
</template>

<script setup>
import { computed, ref } from 'vue'
import { useStore } from 'vuex'
import MemberPanel from './MemberPanel.vue'

const emit = defineEmits(['select'])

const store = useStore()
const keyword = ref('')
const searchOpen = ref(false)

const self = computed(() => store.state.chat.self)
const rooms = computed(() => store.state.chat.rooms)
const activeRoomId = computed(() => store.state.chat.activeRoomId)
const connection = computed(() => store.state.chat.connection)

const filteredRooms = computed(() => {
  const value = keyword.value.trim().toLowerCase()
  if (!value) return rooms.value
  return rooms.value.filter((room) => `${room.name} ${room.topic}`.toLowerCase().includes(value))
})

const connectionLabel = computed(() => (connection.value === 'connected' ? '已连接' : '连接中'))

const statusText = computed(() => {
  const map = {
    connecting: '正在连接实时通道',
    connected: '已连接实时通道',
    disconnected: '实时通道已断开',
    closed: '实时通道已关闭'
  }
  return map[connection.value] || '未连接'
})

function previewOf(room) {
  const last = room.lastMessage
  if (!last) return '还没有消息'
  const prefix = last.senderId === self.value.id ? '你' : last.senderName
  return `${prefix}：${last.preview}`
}

function selectRoom(roomId) {
  if (roomId !== activeRoomId.value) store.dispatch('chat/openRoom', roomId)
  emit('select', roomId)
}

function openSelfCard() {
  if (self.value.id) store.dispatch('chat/openMemberCard', self.value.id)
}
</script>

<style scoped>
.room-sidebar {
  display: flex;
  flex-direction: column;
  width: 100%;
  height: 100%;
  min-height: 0;
  background: linear-gradient(180deg, rgba(255, 255, 255, 0.8), rgba(255, 255, 255, 0.62));
  backdrop-filter: blur(22px) saturate(1.08);
  border-right: 1px solid var(--chat-border);
}

.sidebar-head {
  flex-shrink: 0;
  display: flex;
  align-items: center;
  gap: 8px;
  height: 54px;
  padding: 0 14px 0 16px;
  border-bottom: 1px solid var(--chat-border);
}

.sidebar-head h2 {
  margin: 0;
  font-size: 13.5px;
  font-weight: 600;
  letter-spacing: 0.01em;
  color: var(--chat-text);
}

.conn-pill {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  height: 20px;
  padding: 0 8px;
  border-radius: 999px;
  background: var(--chat-accent-soft);
  color: var(--chat-accent);
  font-size: 10.5px;
  font-weight: 500;
  white-space: nowrap;
}

.conn-pill i {
  width: 5px;
  height: 5px;
  border-radius: 50%;
  background: currentColor;
}

.conn-pill.connecting {
  background: #fdf3e3;
  color: #b45309;
}

.head-btn {
  margin-left: auto;
  width: 28px;
  height: 28px;
  border: none;
  border-radius: 8px;
  background: transparent;
  color: #93a09c;
  display: grid;
  place-items: center;
  font-size: 16px;
  transition: background 0.15s ease, color 0.15s ease;
}

.head-btn:hover {
  background: #f3f6f5;
  color: var(--chat-accent);
}

.sidebar-body {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  padding: 8px 10px 10px;
}

.search {
  padding: 2px 2px 8px;
}

.search :deep(.el-input__wrapper) {
  border-radius: 8px;
  background: #f4f7f6;
  height: 32px;
}

.search :deep(.el-input__inner) {
  font-size: 13px;
}

.list-label {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 12px 10px 4px;
  font-size: 12px;
  font-weight: 500;
  color: var(--chat-text-3);
}

.list-label em {
  font-style: normal;
  font-size: 11px;
  color: #a9b4b0;
}

.room-list {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.room-item {
  display: flex;
  align-items: center;
  gap: 10px;
  width: 100%;
  min-height: 50px;
  padding: 8px 12px;
  border: none;
  border-radius: 12px;
  background: transparent;
  text-align: left;
  transition: background 0.15s ease, transform 0.12s ease;
}

.room-item:hover {
  background: #f5f8f7;
}

.room-item.is-active {
  background: var(--chat-accent-soft);
}

.room-item__icon {
  width: 32px;
  height: 32px;
  flex-shrink: 0;
  border-radius: 8px;
  display: grid;
  place-items: center;
  font-size: 16px;
  color: var(--chat-accent);
  background: var(--chat-accent-soft);
}

.room-item.is-active .room-item__icon {
  background: #fff;
}

.room-item__body {
  display: flex;
  flex-direction: column;
  gap: 2px;
  min-width: 0;
  flex: 1;
}

.room-item__top,
.room-item__bottom {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  min-width: 0;
}

.room-item__name {
  font-size: 13.5px;
  font-weight: 600;
  color: var(--chat-text);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.room-item.is-active .room-item__name {
  color: var(--chat-accent);
}

.room-item__time {
  font-size: 10.5px;
  color: var(--chat-text-3);
  flex-shrink: 0;
}

.room-item__preview {
  font-size: 11.5px;
  color: var(--chat-text-3);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  min-width: 0;
}

.room-item__badge {
  flex-shrink: 0;
  min-width: 18px;
  height: 18px;
  padding: 0 5px;
  border-radius: 999px;
  background: var(--chat-accent);
  color: #fff;
  font-size: 10px;
  font-weight: 600;
  display: grid;
  place-items: center;
}

.room-empty {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8px;
  padding: 24px 0;
  color: var(--chat-text-3);
  font-size: 12px;
}

.room-empty .el-icon {
  font-size: 18px;
}

.section-divider {
  height: 1px;
  margin: 12px 6px 4px;
  background: var(--chat-border);
}

.me {
  flex-shrink: 0;
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px 14px;
  border-top: 1px solid var(--chat-border);
}

.me__avatar {
  border-radius: 50%;
  cursor: pointer;
}

.me__info {
  display: flex;
  flex-direction: column;
  gap: 2px;
  min-width: 0;
  flex: 1;
}

.me__info strong {
  display: flex;
  align-items: center;
  gap: 5px;
  font-size: 13px;
  font-weight: 600;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.me__role {
  font-size: 10px;
  font-weight: 600;
  color: #8a5a00;
  background: #f7e3bd;
  padding: 1px 6px;
  border-radius: 999px;
}

.me__status {
  display: flex;
  align-items: center;
  gap: 5px;
  font-size: 11px;
  color: var(--chat-text-3);
}

.status-dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: #c8d1ce;
  flex-shrink: 0;
}

.status-dot.connected {
  background: #22c55e;
}

.status-dot.connecting {
  background: #f59e0b;
  animation: pulse 1.2s infinite;
}

.status-dot.disconnected,
.status-dot.closed {
  background: #ef4444;
}

@keyframes pulse {
  0%,
  100% {
    opacity: 1;
  }
  50% {
    opacity: 0.35;
  }
}

.me__settings {
  width: 28px;
  height: 28px;
  border: none;
  border-radius: 8px;
  background: transparent;
  color: #b0bbb7;
  display: grid;
  place-items: center;
  font-size: 16px;
  transition: color 0.15s ease, background 0.15s ease;
}

.me__settings:hover {
  color: var(--chat-accent);
  background: #f3f6f5;
}

.fade-slide-enter-active,
.fade-slide-leave-active {
  transition: opacity 0.16s ease, transform 0.16s ease;
}

.fade-slide-enter-from,
.fade-slide-leave-to {
  opacity: 0;
  transform: translateY(-4px);
}
</style>
