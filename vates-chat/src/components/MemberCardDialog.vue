<template>
  <el-dialog
    v-model="visible"
    width="1040px"
    top="6vh"
    append-to-body
    :show-close="false"
    class="member-card-dialog"
  >
    <div v-if="card.loading" class="card-loading">
      <el-icon class="is-loading"><Loading /></el-icon>
      正在加载成员名片…
    </div>

    <div v-else-if="card.data" class="card">
      <button type="button" class="card__close" aria-label="关闭" @click="visible = false">
        <el-icon><Close /></el-icon>
      </button>

      <aside class="profile">
        <div class="profile__scroll scroll-thin">
          <div class="profile__hero">
            <el-avatar shape="square" :size="84" :src="card.data.avatar" class="profile__avatar" />
            <div class="profile__identity">
              <h3>
                {{ card.data.name }}
                <span v-if="card.data.isSelf" class="chip chip--plain">你</span>
              </h3>
              <p class="profile__chips">
                <span class="chip chip--amber">{{ card.data.roleLabel }}</span>
                <span v-if="card.data.title && card.data.title !== card.data.roleLabel" class="chip chip--plain">{{ card.data.title }}</span>
              </p>
              <p class="profile__meta">
                <span class="presence" :class="{ 'is-online': card.data.online }"><i />{{ card.data.online ? '在线' : '离线' }}</span>
                <span class="dot" />
                <span>{{ card.data.roomCount }} 个房间</span>
                <span class="dot" />
                <span>{{ joinedDate }} 加入</span>
              </p>
            </div>
          </div>

          <p class="profile__bio">{{ card.data.introduction || '这个成员还没有填写简介。' }}</p>

          <div v-if="activeRoom" class="belong">
            <div class="belong__head">
              <span>归属聊天室</span>
              <em>站长：{{ card.data.name }}</em>
            </div>
            <div class="belong__room">
              <span
                class="belong__icon"
                :style="{ background: `linear-gradient(135deg, ${activeRoom.theme?.[0] || '#0f766e'}, ${activeRoom.theme?.[1] || '#0d9488'})` }"
              >
                {{ activeRoom.icon }}
              </span>
              <div class="belong__text">
                <strong>{{ activeRoom.name }}</strong>
                <span>{{ activeRoom.topic || '房间简介待补充' }}</span>
              </div>
            </div>
            <button type="button" class="belong__enter" @click="enterRoom(activeRoom.id)">
              进入聊天室
              <el-icon><TopRight /></el-icon>
            </button>
            <div class="belong__rows">
              <div class="belong__row">
                <span>聊天账号</span>
                <button type="button" class="belong__value" @click="copy(card.data.id)">
                  {{ card.data.id }}
                  <el-icon><CopyDocument /></el-icon>
                </button>
              </div>
              <div class="belong__row">
                <span>当前状态</span>
                <strong :class="{ 'is-online': card.data.online }">{{ card.data.online ? '在线中' : '离线' }}</strong>
              </div>
            </div>
          </div>

          <div class="stats">
            <div class="stats__item">
              <strong>{{ card.data.messageCount }}</strong>
              <span>聊天发言</span>
            </div>
            <div class="stats__item">
              <strong>{{ card.data.songCount || 0 }}</strong>
              <span>累计点歌</span>
            </div>
            <div class="stats__item">
              <strong class="stats__date">{{ joinedDate }}</strong>
              <span>初次来访</span>
            </div>
            <div class="stats__item">
              <strong class="stats__live" :class="{ 'is-online': card.data.online }">
                {{ card.data.online ? '在线中' : lastSeenLabel }}
              </strong>
              <span>最近活跃</span>
            </div>
          </div>

          <div v-if="card.data.roomNames?.length" class="rooms">
            <div class="rooms__head">
              <span>常驻房间</span>
              <em>{{ card.data.roomCount }}</em>
            </div>
            <div class="rooms__list">
              <button v-for="name in card.data.roomNames" :key="name" type="button" @click="enterRoomByName(name)">
                {{ name }}
              </button>
            </div>
          </div>
        </div>

        <div class="profile__foot">
          <button type="button" class="mention-btn" @click="mention">@{{ card.data.name }}</button>
        </div>
      </aside>

      <section class="feed">
        <div class="feed__tabs">
          <button
            v-for="tab in tabs"
            :key="tab.key"
            type="button"
            class="feed__tab"
            :class="{ 'is-active': activeTab === tab.key }"
            @click="activeTab = tab.key"
          >
            {{ tab.label }}<em>{{ tab.count }}</em>
          </button>
        </div>

        <div class="feed__scroll scroll-thin">
          <template v-if="activeTab === 'messages'">
            <article v-for="item in card.data.recentMessages" :key="item.id" class="feed-row">
              <div class="feed-row__body">
                <p class="feed-row__title">{{ item.title }}</p>
                <p class="feed-row__meta">
                  <span>{{ formatTime(item.time) }}</span>
                  <span v-if="item.roomName" class="feed-row__room">#{{ item.roomName }}</span>
                </p>
              </div>
              <button type="button" class="locate-btn" @click="focusMessage(item)">定位</button>
            </article>
            <p v-if="!card.data.recentMessages?.length" class="feed-empty">还没有发言记录</p>
          </template>

          <template v-else-if="activeTab === 'songs'">
            <article v-for="item in card.data.requestedSongs" :key="item.id" class="feed-row">
              <span class="song-icon"><el-icon><Headset /></el-icon></span>
              <div class="feed-row__body">
                <p class="feed-row__title">{{ item.title }}</p>
                <p class="feed-row__meta">
                  <span>{{ item.subtitle }}</span>
                  <span class="feed-row__room">{{ formatTime(item.time) }}</span>
                </p>
              </div>
              <button type="button" class="locate-btn" @click="openSong">播放</button>
            </article>
            <p v-if="!card.data.requestedSongs?.length" class="feed-empty">还没有点过歌</p>
          </template>

          <template v-else>
            <article v-for="name in card.data.roomNames" :key="name" class="feed-row">
              <div class="feed-row__body">
                <p class="feed-row__title">{{ name }}</p>
                <p class="feed-row__meta"><span>常驻房间</span></p>
              </div>
              <button type="button" class="locate-btn" @click="enterRoomByName(name)">进入</button>
            </article>
            <p v-if="!card.data.roomNames?.length" class="feed-empty">还没有加入房间</p>
          </template>
        </div>
      </section>
    </div>
  </el-dialog>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import { useStore } from 'vuex'
import { ElMessage } from 'element-plus'

const store = useStore()
const card = computed(() => store.state.chat.memberCard)
const activeTab = ref('messages')

const visible = computed({
  get: () => card.value.open,
  set: (value) => {
    if (!value) store.dispatch('chat/closeMemberCard')
  }
})

watch(visible, (open) => {
  if (open) activeTab.value = 'messages'
})

const activeRoom = computed(() => store.getters['chat/activeRoom'])

const tabs = computed(() => [
  { key: 'messages', label: '最近发言', count: card.value.data?.messageCount || 0 },
  { key: 'songs', label: '点过的歌', count: card.value.data?.songCount || 0 },
  { key: 'rooms', label: '常驻房间', count: card.value.data?.roomCount || 0 }
])

const joinedDate = computed(() => {
  const raw = card.value.data?.joinedAt
  if (!raw) return '—'
  const date = new Date(raw)
  return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}-${String(date.getDate()).padStart(2, '0')}`
})

const lastSeenLabel = computed(() => {
  const raw = card.value.data?.lastSeen
  if (!raw) return '—'
  return formatTime(raw)
})

function formatTime(raw) {
  if (!raw) return ''
  const date = new Date(raw)
  const now = new Date()
  const sameDay = date.toDateString() === now.toDateString()
  const yesterday = new Date(now.getTime() - 86400000).toDateString() === date.toDateString()
  const hhmm = `${String(date.getHours()).padStart(2, '0')}:${String(date.getMinutes()).padStart(2, '0')}`
  if (sameDay) return `今天 ${hhmm}`
  if (yesterday) return `昨天 ${hhmm}`
  return `${date.getMonth() + 1}月${date.getDate()}日 ${hhmm}`
}

async function focusMessage(item) {
  visible.value = false
  store.commit('chat/SET_FOCUS_MESSAGE', item.id)
}

async function openSong() {
  visible.value = false
  await store.dispatch('chat/openPlayerPanel')
}

async function enterRoom(roomId) {
  visible.value = false
  await store.dispatch('chat/openRoom', roomId)
}

async function enterRoomByName(name) {
  const room = (store.state.chat.rooms || []).find((item) => item.name === name)
  if (room) enterRoom(room.id)
}

function copy(text) {
  if (!text) return
  navigator.clipboard?.writeText(text).then(
    () => ElMessage.success('已复制'),
    () => ElMessage.warning('复制失败，请手动选择')
  )
}

async function mention() {
  const name = card.value.data?.name
  if (!name) return
  visible.value = false
  window.dispatchEvent(new CustomEvent('chat-mention-user', { detail: { name } }))
  ElMessage.success(`已插入 @${name}`)
}
</script>

<style scoped>
.card-loading {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  height: 320px;
  font-size: 13px;
  color: var(--chat-text-3);
}

.card {
  position: relative;
  display: grid;
  grid-template-columns: 372px minmax(0, 1fr);
  height: min(736px, 84vh);
  background: #fff;
  border-radius: 16px;
  overflow: hidden;
}

.card__close {
  position: absolute;
  top: 14px;
  right: 14px;
  z-index: 3;
  width: 28px;
  height: 28px;
  display: grid;
  place-items: center;
  border: none;
  border-radius: 8px;
  background: transparent;
  color: #8a9491;
  font-size: 15px;
  transition: background 0.15s ease, color 0.15s ease;
}

.card__close:hover {
  background: #f1f4f3;
  color: #26302e;
}

/* ---------- 左栏资料 ---------- */

.profile {
  display: flex;
  flex-direction: column;
  min-height: 0;
  padding: 19px 18px 16px 20px;
  background: #f6f9f8;
  border-right: 1px solid rgba(0, 0, 0, 0.05);
}

.profile__scroll {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  padding-right: 6px;
}

.profile__hero {
  display: flex;
  align-items: flex-start;
  gap: 14px;
  padding: 2px 0 12px;
}

.profile__avatar {
  border-radius: 20px;
  box-shadow: 0 8px 18px rgba(15, 118, 110, 0.18);
  flex-shrink: 0;
}

.profile__identity {
  min-width: 0;
}

.profile__identity h3 {
  display: flex;
  align-items: center;
  gap: 7px;
  margin: 4px 0 8px;
  font-size: 21px;
  font-weight: 700;
  letter-spacing: -0.01em;
  color: #1f2a28;
}

.chip {
  display: inline-flex;
  align-items: center;
  height: 20px;
  padding: 0 7px;
  border-radius: 999px;
  font-size: 10.5px;
  font-weight: 600;
  white-space: nowrap;
}

.chip--plain {
  color: #6f7c79;
  background: rgba(0, 0, 0, 0.045);
  font-weight: 500;
}

.chip--amber {
  color: #8a5a00;
  background: #f7e3bd;
}

.profile__chips {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  margin: 0 0 8px;
}

.profile__meta {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 6px;
  margin: 0;
  font-size: 11px;
  color: #7c8885;
}

.presence {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  color: #9aa4a1;
}

.presence i {
  width: 5px;
  height: 5px;
  border-radius: 50%;
  background: #c2cbc8;
}

.presence.is-online {
  color: #0f766e;
}

.presence.is-online i {
  background: #17a394;
}

.dot {
  width: 2px;
  height: 2px;
  border-radius: 50%;
  background: #b9c2bf;
}

.profile__bio {
  margin: 0 0 12px;
  padding: 10px 12px;
  font-size: 12.5px;
  line-height: 1.7;
  color: #4d5b58;
  background: #fff;
  border: 1px solid rgba(0, 0, 0, 0.045);
  border-radius: 10px;
}

.belong {
  margin-bottom: 12px;
  padding: 11px 12px 12px;
  background: #fff;
  border: 1px solid rgba(0, 0, 0, 0.045);
  border-radius: 12px;
}

.belong__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 9px;
  font-size: 11px;
  color: #8a9491;
}

.belong__head em {
  font-style: normal;
  font-size: 10px;
  color: #a3aeab;
}

.belong__room {
  display: flex;
  align-items: center;
  gap: 9px;
  padding: 9px 10px;
  background: #f5f8f7;
  border-radius: 9px;
}

.belong__icon {
  width: 34px;
  height: 34px;
  border-radius: 10px;
  display: grid;
  place-items: center;
  font-size: 17px;
  color: #fff;
  flex-shrink: 0;
}

.belong__text {
  display: flex;
  flex-direction: column;
  gap: 2px;
  min-width: 0;
}

.belong__text strong {
  font-size: 12.5px;
  font-weight: 600;
  color: #26302e;
}

.belong__text span {
  font-size: 10.5px;
  color: #8a9491;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.belong__enter {
  width: 100%;
  height: 32px;
  margin-top: 9px;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 5px;
  border: none;
  border-radius: 8px;
  background: #e6f2ee;
  color: #0f766e;
  font-size: 12px;
  font-weight: 600;
  transition: background 0.15s ease;
}

.belong__enter:hover {
  background: #d9ece7;
}

.belong__rows {
  margin-top: 10px;
  display: flex;
  flex-direction: column;
  gap: 7px;
}

.belong__row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-size: 10.5px;
  color: #8a9491;
}

.belong__row strong {
  font-size: 10.5px;
  font-weight: 500;
  color: #6f7c79;
}

.belong__row strong.is-online {
  color: #0f766e;
}

.belong__value {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  border: none;
  background: transparent;
  padding: 0;
  font-size: 10.5px;
  color: #4d5b58;
}

.belong__value:hover {
  color: #0f766e;
}

.stats {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 7px;
  margin-bottom: 12px;
}

.stats__item {
  display: flex;
  flex-direction: column;
  gap: 3px;
  padding: 9px 11px;
  background: #fff;
  border: 1px solid rgba(0, 0, 0, 0.045);
  border-radius: 10px;
}

.stats__item strong {
  font-size: 14.5px;
  font-weight: 700;
  color: #26302e;
  line-height: 1.25;
}

.stats__date {
  font-size: 12.5px !important;
}

.stats__live {
  font-size: 13px !important;
  color: #6f7c79 !important;
}

.stats__live.is-online {
  color: #0f766e !important;
}

.stats__item span {
  font-size: 10px;
  color: #9aa4a1;
}

.rooms {
  padding: 11px 12px;
  background: #fff;
  border: 1px solid rgba(0, 0, 0, 0.045);
  border-radius: 12px;
}

.rooms__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 8px;
  font-size: 11px;
  color: #8a9491;
}

.rooms__head em {
  font-style: normal;
  font-size: 10px;
  color: #a3aeab;
}

.rooms__list {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.rooms__list button {
  height: 24px;
  padding: 0 9px;
  border: none;
  border-radius: 7px;
  background: #eef6f3;
  color: #0f766e;
  font-size: 10.5px;
  font-weight: 500;
  transition: background 0.15s ease;
}

.rooms__list button:hover {
  background: #dcece7;
}

.profile__foot {
  padding-top: 12px;
}

.mention-btn {
  width: 100%;
  height: 40px;
  border: none;
  border-radius: 9px;
  background: #0f766e;
  color: #fff;
  font-size: 13px;
  font-weight: 600;
  letter-spacing: 0.01em;
  transition: background 0.15s ease, transform 0.12s ease;
}

.mention-btn:hover {
  background: #0c635c;
}

.mention-btn:active {
  transform: scale(0.985);
}

/* ---------- 右栏页签 ---------- */

.feed {
  display: flex;
  flex-direction: column;
  min-width: 0;
  min-height: 0;
  padding: 16px 18px 14px;
  background: #fbfcfc;
}

.feed__tabs {
  display: flex;
  align-items: center;
  gap: 8px;
  padding-bottom: 12px;
  border-bottom: 1px solid rgba(0, 0, 0, 0.05);
  flex-shrink: 0;
}

.feed__tab {
  height: 30px;
  padding: 0 12px;
  display: inline-flex;
  align-items: center;
  gap: 5px;
  border: none;
  border-radius: 999px;
  background: transparent;
  color: #6f7c79;
  font-size: 12.5px;
  font-weight: 500;
  transition: background 0.15s ease, color 0.15s ease;
}

.feed__tab em {
  font-style: normal;
  font-size: 10.5px;
  color: #9aa4a1;
}

.feed__tab:hover {
  background: #f0f4f3;
}

.feed__tab.is-active {
  background: #0f766e;
  color: #fff;
}

.feed__tab.is-active em {
  color: rgba(255, 255, 255, 0.78);
}

.feed__scroll {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  padding: 12px 6px 4px 0;
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.feed-row {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 11px 12px;
  background: #fff;
  border: 1px solid rgba(0, 0, 0, 0.05);
  border-radius: 10px;
  transition: border-color 0.15s ease, box-shadow 0.15s ease;
}

.feed-row:hover {
  border-color: rgba(15, 118, 110, 0.22);
  box-shadow: 0 4px 14px rgba(15, 118, 110, 0.06);
}

.feed-row__body {
  flex: 1;
  min-width: 0;
}

.feed-row__title {
  margin: 0 0 4px;
  font-size: 13px;
  line-height: 1.55;
  color: #26302e;
  overflow: hidden;
  text-overflow: ellipsis;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
}

.feed-row__meta {
  display: flex;
  align-items: center;
  gap: 8px;
  margin: 0;
  font-size: 10.5px;
  color: #9aa4a1;
}

.feed-row__room {
  padding-left: 8px;
  border-left: 1px solid rgba(0, 0, 0, 0.07);
}

.locate-btn {
  height: 26px;
  padding: 0 11px;
  border: none;
  border-radius: 999px;
  background: #e6f2ee;
  color: #0f766e;
  font-size: 11.5px;
  font-weight: 600;
  flex-shrink: 0;
  transition: background 0.15s ease, transform 0.12s ease;
}

.locate-btn:hover {
  background: #d7ebe5;
}

.locate-btn:active {
  transform: scale(0.95);
}

.song-icon {
  width: 32px;
  height: 32px;
  border-radius: 9px;
  display: grid;
  place-items: center;
  background: #eef6f3;
  color: #0f766e;
  font-size: 15px;
  flex-shrink: 0;
}

.feed-empty {
  margin: 26px 0;
  text-align: center;
  font-size: 11.5px;
  color: #a3aeab;
}

@media (max-width: 900px) {
  .card {
    grid-template-columns: minmax(0, 1fr);
    height: min(80vh, 700px);
    overflow-y: auto;
  }

  .profile {
    border-right: none;
    border-bottom: 1px solid rgba(0, 0, 0, 0.05);
  }

  .profile__scroll {
    overflow: visible;
  }

  .feed {
    min-height: 320px;
  }
}
</style>

<style>
.member-card-dialog.el-dialog {
  max-width: 94vw;
  margin-top: 6vh !important;
  padding: 0;
  border-radius: 16px;
  overflow: hidden;
  background: #fff;
  box-shadow: 0 30px 80px rgba(18, 38, 34, 0.26);
}

.member-card-dialog .el-dialog__header {
  display: none;
}

.member-card-dialog .el-dialog__body {
  padding: 0;
}

.member-card-dialog .el-dialog__headerbtn {
  display: none;
}
</style>
