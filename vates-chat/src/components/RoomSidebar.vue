<template>
  <aside class="room-sidebar">
    <header class="brand">
      <div class="brand__mark">
        <svg viewBox="0 0 24 24" fill="none" aria-hidden="true">
          <path
            d="M4.5 6.8A3.8 3.8 0 0 1 8.3 3h7.4a3.8 3.8 0 0 1 3.8 3.8v4.9a3.8 3.8 0 0 1-3.8 3.8h-4.1L7 19.2v-3.7h-.2a2.3 2.3 0 0 1-2.3-2.3V6.8Z"
            fill="currentColor"
          />
          <circle cx="9.2" cy="9.1" r="1.05" fill="#fff" />
          <circle cx="12.4" cy="9.1" r="1.05" fill="#fff" />
          <circle cx="15.6" cy="9.1" r="1.05" fill="#fff" />
        </svg>
      </div>
      <div class="brand__text">
        <strong>Vates Chat</strong>
        <span>团队聊天室</span>
      </div>
      <el-tooltip :content="modeTip" placement="bottom">
        <span class="mode-chip">{{ modeLabel }}</span>
      </el-tooltip>
    </header>

    <div class="search">
      <el-input v-model="keyword" placeholder="搜索房间" clearable>
        <template #prefix>
          <el-icon><Search /></el-icon>
        </template>
      </el-input>
    </div>

    <div class="section-label">
      <span>房间</span>
      <em>{{ filteredRooms.length }}</em>
    </div>

    <nav class="room-list scroll-thin">
      <button
        v-for="room in filteredRooms"
        :key="room.id"
        type="button"
        class="room-item"
        :class="{ 'is-active': room.id === activeRoomId }"
        @click="selectRoom(room.id)"
      >
        <span
          class="room-item__icon"
          :style="{ background: `linear-gradient(135deg, ${room.theme?.[0] || '#6366f1'}, ${room.theme?.[1] || '#8b5cf6'})` }"
          >{{ room.icon }}</span
        >
        <span class="room-item__body">
          <span class="room-item__top">
            <span class="room-item__name">{{ room.name }}</span>
            <span class="room-item__time">{{ formatListTime(room.lastMessage?.createdAt) }}</span>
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

    <footer class="me">
      <el-avatar :src="self.avatar" :size="38" class="me__avatar" @click="openSelfCard" />
      <div class="me__info">
        <strong>{{ self.name || 'Vates' }}<span v-if="self.role === 'owner'" class="me__role">站长</span></strong>
        <span class="me__status"><i class="status-dot" :class="connection" />{{ statusText }}</span>
      </div>
      <el-tooltip content="查看我的成员名片" placement="top">
        <el-icon class="me__settings" @click="openSelfCard"><Setting /></el-icon>
      </el-tooltip>
    </footer>
  </aside>
</template>

<script setup>
import { computed, ref } from 'vue'
import { useStore } from 'vuex'
import { formatListTime } from '@/utils/time'

const emit = defineEmits(['select'])

const store = useStore()
const keyword = ref('')

const self = computed(() => store.state.chat.self)
const rooms = computed(() => store.state.chat.rooms)
const activeRoomId = computed(() => store.state.chat.activeRoomId)
const connection = computed(() => store.state.chat.connection)

const modeLabel = '在线'
const modeTip = '已接入 vates-server 的 REST + WebSocket 实时通道'

const filteredRooms = computed(() => {
  const value = keyword.value.trim().toLowerCase()
  if (!value) return rooms.value
  return rooms.value.filter((room) => `${room.name} ${room.topic}`.toLowerCase().includes(value))
})

const statusText = computed(() => {
  const map = {
    connecting: '连接中…',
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
  padding: 18px 14px 14px;
  background: linear-gradient(180deg, #fcfcff 0%, #f7f8fd 100%);
  border-right: 1px solid var(--chat-border);
}

.brand {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 2px 6px 18px;
}

.brand__mark {
  width: 38px;
  height: 38px;
  border-radius: 12px;
  display: grid;
  place-items: center;
  color: #fff;
  background: linear-gradient(135deg, #6366f1 0%, #8b5cf6 55%, #d946ef 100%);
  box-shadow: 0 8px 18px rgba(99, 102, 241, 0.3);
}

.brand__mark svg {
  width: 20px;
  height: 20px;
}

.brand__text {
  display: flex;
  flex-direction: column;
  gap: 2px;
  min-width: 0;
}

.brand__text strong {
  font-size: 15.5px;
  font-weight: 700;
  letter-spacing: 0.01em;
}

.brand__text span {
  font-size: 11.5px;
  color: var(--chat-text-3);
}

.mode-chip {
  margin-left: auto;
  font-size: 9.5px;
  font-weight: 700;
  letter-spacing: 0.09em;
  color: #6d5ce0;
  background: #eeebff;
  border: 1px solid #ded8ff;
  padding: 3px 6px;
  border-radius: 6px;
  cursor: help;
}

.search {
  padding: 0 2px;
}

.search :deep(.el-input__wrapper) {
  border-radius: 10px;
  background: #f1f3fa;
  padding-left: 10px;
}

.section-label {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 18px 8px 8px;
  font-size: 11px;
  font-weight: 600;
  letter-spacing: 0.12em;
  text-transform: uppercase;
  color: var(--chat-text-3);
}

.section-label em {
  font-style: normal;
  letter-spacing: 0;
  font-weight: 600;
  color: #a7aec0;
}

.room-list {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  display: flex;
  flex-direction: column;
  gap: 3px;
  padding: 0 2px 8px;
}

.room-item {
  display: flex;
  align-items: center;
  gap: 10px;
  width: 100%;
  padding: 9px 9px;
  border: 1px solid transparent;
  border-radius: 13px;
  background: transparent;
  text-align: left;
  transition: background 0.16s ease, border-color 0.16s ease, box-shadow 0.16s ease,
    transform 0.16s ease;
}

.room-item:hover {
  background: #f1f3fa;
}

.room-item.is-active {
  background: linear-gradient(135deg, #eef2ff 0%, #f7f4ff 100%);
  border-color: #e2e2ff;
  box-shadow: 0 6px 16px rgba(79, 70, 229, 0.08);
}

.room-item__icon {
  width: 38px;
  height: 38px;
  flex-shrink: 0;
  border-radius: 12px;
  display: grid;
  place-items: center;
  font-size: 18px;
  color: #fff;
  box-shadow: inset 0 1px 0 rgba(255, 255, 255, 0.24);
}

.room-item__body {
  display: flex;
  flex-direction: column;
  gap: 3px;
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
  color: #2a3040;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.room-item.is-active .room-item__name {
  color: #4038c9;
}

.room-item__time {
  font-size: 10.5px;
  color: #a2aabc;
  flex-shrink: 0;
}

.room-item__preview {
  font-size: 11.5px;
  color: #929bb0;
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
  background: linear-gradient(135deg, #6366f1, #8b5cf6);
  color: #fff;
  font-size: 10px;
  font-weight: 600;
  display: grid;
  place-items: center;
  box-shadow: 0 2px 6px rgba(99, 102, 241, 0.35);
}

.room-empty {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8px;
  padding: 28px 0;
  color: var(--chat-text-3);
  font-size: 12px;
}

.room-empty .el-icon {
  font-size: 20px;
}

.me {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 13px 8px 2px;
  border-top: 1px solid var(--chat-border);
}

.me__avatar {
  border: 2px solid #fff;
  box-shadow: 0 2px 8px rgba(30, 36, 50, 0.1);
  cursor: pointer;
}

.me__info {
  display: flex;
  flex-direction: column;
  gap: 3px;
  min-width: 0;
  flex: 1;
}

.me__info strong {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 13px;
  font-weight: 600;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.me__role {
  font-size: 9.5px;
  font-weight: 600;
  color: #6d5ce0;
  background: #eeebff;
  padding: 1px 5px;
  border-radius: 5px;
}

.me__status {
  display: flex;
  align-items: center;
  gap: 5px;
  font-size: 10.5px;
  color: #96a0b4;
}

.status-dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: #c3cad8;
  flex-shrink: 0;
}

.status-dot.connected {
  background: #22c55e;
  box-shadow: 0 0 0 3px rgba(34, 197, 94, 0.14);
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
  color: #b3bacb;
  font-size: 16px;
  transition: color 0.15s ease;
}

.me__settings:hover {
  color: var(--chat-accent);
}
</style>
