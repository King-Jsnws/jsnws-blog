<template>
  <el-dialog v-model="visible" width="360px" append-to-body class="member-card-dialog" :show-close="false">
    <div v-if="card.loading" class="member-card__loading">
      <el-icon class="is-loading"><Loading /></el-icon>
      正在加载成员名片…
    </div>
    <div v-else-if="card.data" class="member-card">
      <button type="button" class="member-card__close" aria-label="关闭" @click="visible = false">
        <el-icon><Close /></el-icon>
      </button>

      <div class="member-card__hero">
        <el-avatar shape="square" :size="66" :src="card.data.avatar" class="member-card__avatar" />
        <div class="member-card__identity">
          <h3>
            {{ card.data.name }}
            <span v-if="card.data.isSelf" class="member-card__self">你</span>
          </h3>
          <p>
            <span class="member-card__role" :class="`is-${card.data.role}`">{{ card.data.roleLabel }}</span>
            <span class="member-card__online" :class="{ 'is-online': card.data.online }">
              <i />{{ card.data.online ? '在线' : '离线' }}
            </span>
          </p>
        </div>
      </div>

      <div v-if="card.data.badges?.length" class="member-card__badges">
        <span v-for="badge in card.data.badges" :key="badge.key" class="badge" :class="`badge--${badge.color}`">
          {{ badge.label }}
        </span>
      </div>

      <p class="member-card__intro">{{ card.data.introduction || '这个成员还没有填写简介。' }}</p>

      <div class="member-card__stats">
        <div>
          <strong>{{ card.data.messageCount }}</strong>
          <span>条消息</span>
        </div>
        <div>
          <strong>{{ card.data.roomCount }}</strong>
          <span>个房间</span>
        </div>
        <div>
          <strong>{{ joinedLabel }}</strong>
          <span>加入时间</span>
        </div>
      </div>

      <div v-if="card.data.roomNames?.length" class="member-card__rooms">
        <span class="member-card__label">常驻房间</span>
        <div class="member-card__room-list">
          <span v-for="name in card.data.roomNames" :key="name">{{ name }}</span>
        </div>
      </div>

      <div class="member-card__actions">
        <el-button round size="small" @click="mention">@ 提及 TA</el-button>
        <el-button type="primary" round size="small" @click="visible = false">关闭</el-button>
      </div>
    </div>
  </el-dialog>
</template>

<script setup>
import { computed } from 'vue'
import { useStore } from 'vuex'
import { ElMessage } from 'element-plus'

const store = useStore()
const card = computed(() => store.state.chat.memberCard)

const visible = computed({
  get: () => card.value.open,
  set: (value) => {
    if (!value) store.dispatch('chat/closeMemberCard')
  }
})

const joinedLabel = computed(() => {
  const raw = card.value.data?.joinedAt
  if (!raw) return '—'
  const date = new Date(raw)
  return `${date.getFullYear()}/${date.getMonth() + 1}`
})

async function mention() {
  const name = card.value.data?.name
  if (!name) return
  visible.value = false
  window.dispatchEvent(new CustomEvent('chat-mention-user', { detail: { name } }))
  ElMessage.success(`已插入 @${name}`)
}
</script>

<style scoped>
.member-card__loading {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 7px;
  padding: 40px;
  font-size: 12px;
  color: #9aa2b4;
}

.member-card {
  position: relative;
}

.member-card__close {
  position: absolute;
  top: -8px;
  right: -8px;
  width: 28px;
  height: 28px;
  border: none;
  border-radius: 8px;
  background: transparent;
  color: #98a1b4;
  display: grid;
  place-items: center;
  font-size: 14px;
}

.member-card__close:hover {
  background: #f1f3fa;
}

.member-card__hero {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 4px 0 14px;
}

.member-card__avatar {
  border-radius: 18px;
  box-shadow: 0 8px 20px rgba(30, 36, 50, 0.14);
}

.member-card__identity h3 {
  display: flex;
  align-items: center;
  gap: 7px;
  margin: 0 0 6px;
  font-size: 17px;
  font-weight: 700;
  color: #232a3a;
}

.member-card__self {
  font-size: 9.5px;
  font-weight: 500;
  color: #7a849a;
  background: #eef0f7;
  border-radius: 4px;
  padding: 1px 5px;
}

.member-card__identity p {
  display: flex;
  align-items: center;
  gap: 8px;
  margin: 0;
}

.member-card__role {
  font-size: 10px;
  font-weight: 600;
  padding: 2px 7px;
  border-radius: 5px;
  color: var(--chat-accent);
  background: var(--chat-accent-soft);
}

.member-card__role.is-owner {
  color: #b45309;
  background: #fef3c7;
}

.member-card__role.is-admin {
  color: #1d4ed8;
  background: #e0ecff;
}

.member-card__online {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  font-size: 10.5px;
  color: #98a1b4;
}

.member-card__online i {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: #c3cad8;
}

.member-card__online.is-online {
  color: #15803d;
}

.member-card__online.is-online i {
  background: #22c55e;
}

.member-card__badges {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  margin-bottom: 12px;
}

.badge {
  font-size: 10px;
  font-weight: 600;
  padding: 3px 8px;
  border-radius: 999px;
  border: 1px solid transparent;
}

.badge--amber {
  color: #b45309;
  background: #fffbeb;
  border-color: #fde68a;
}

.badge--blue {
  color: #1d4ed8;
  background: #eff6ff;
  border-color: #bfdbfe;
}

.badge--green {
  color: #15803d;
  background: #f0fdf4;
  border-color: #bbf7d0;
}

.badge--violet {
  color: #0f766e;
  background: #eef8f5;
  border-color: #cfe6e0;
}

.badge--sky {
  color: #0369a1;
  background: #f0f9ff;
  border-color: #bae6fd;
}

.member-card__intro {
  margin: 0 0 14px;
  font-size: 12px;
  line-height: 1.7;
  color: #5c6579;
  background: #f8f9fd;
  border-radius: 10px;
  padding: 10px 12px;
}

.member-card__stats {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 8px;
  margin-bottom: 14px;
}

.member-card__stats div {
  display: flex;
  flex-direction: column;
  gap: 3px;
  padding: 9px 10px;
  background: #fbfbfe;
  border: 1px solid #eef0f7;
  border-radius: 10px;
}

.member-card__stats strong {
  font-size: 14px;
  font-weight: 700;
  color: #2f3646;
}

.member-card__stats span {
  font-size: 10px;
  color: #9aa2b4;
}

.member-card__label {
  font-size: 10px;
  font-weight: 600;
  color: #a1a9bb;
  letter-spacing: 0.06em;
}

.member-card__room-list {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  margin-top: 7px;
}

.member-card__room-list span {
  font-size: 10.5px;
  color: var(--chat-accent);
  background: var(--chat-accent-soft);
  border-radius: 6px;
  padding: 3px 8px;
}

.member-card__actions {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
  margin-top: 18px;
  padding-top: 13px;
  border-top: 1px solid #f0f1f7;
}
</style>
