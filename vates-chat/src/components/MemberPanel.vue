<template>
  <aside class="member-panel">
    <header class="member-panel__head">
      <div>
        <h2>成员</h2>
        <span>{{ onlineCount }} 在线 · {{ members.length }} 人</span>
      </div>
      <button v-if="embedded" type="button" class="close-btn" aria-label="关闭成员面板" @click="$emit('close')">
        <el-icon><Close /></el-icon>
      </button>
    </header>

    <div class="member-search">
      <el-input v-model="keyword" placeholder="搜索成员" clearable>
        <template #prefix>
          <el-icon><Search /></el-icon>
        </template>
      </el-input>
    </div>

    <div class="member-scroll scroll-thin">
      <section v-for="group in groups" :key="group.key" class="group">
        <div v-if="group.members.length" class="group__title">
          <span>{{ group.label }}</span>
          <em>{{ group.members.length }}</em>
        </div>
        <div
          v-for="member in group.members"
          :key="member.id"
          class="member"
          :class="{ 'is-offline': !member.online }"
          @click="openCard(member.id)"
        >
          <div class="member__avatar">
            <el-avatar shape="square" :size="34" :src="member.avatar" />
            <i class="member__dot" :class="{ 'is-online': member.online }" />
          </div>
          <div class="member__info">
            <strong>
              {{ member.name }}
              <span v-if="member.isSelf" class="you">你</span>
            </strong>
            <span>{{ member.title || '成员' }}</span>
          </div>
          <span v-if="isTyping(member)" class="member__typing">
            <span class="typing-dots"><i /><i /><i /></span>
          </span>
          <span v-else-if="member.role !== 'member'" class="member__role" :class="`is-${member.role}`">
            {{ ROLE_LABELS[member.role] }}
          </span>
        </div>
      </section>

      <div v-if="!members.length" class="member-empty">
        <el-icon><User /></el-icon>
        <span>成员加载中…</span>
      </div>
    </div>

    <footer class="member-panel__foot">
      <template v-if="typingMembers.length">
        <span class="typing-dots"><i /><i /><i /></span>
        <span>{{ typingMembers.map((member) => member.name).join('、') }} 正在输入…</span>
      </template>
      <template v-else>
        <i class="pulse-dot" />
        <span>当前房间实时在线状态</span>
      </template>
    </footer>
  </aside>
</template>

<script setup>
import { computed, ref } from 'vue'
import { useStore } from 'vuex'
import { ROLE_LABELS } from '@/utils/message'

defineProps({
  embedded: { type: Boolean, default: false }
})
defineEmits(['close'])

const store = useStore()
const keyword = ref('')

const members = computed(() => store.getters['chat/activeMembers'])
const onlineCount = computed(() => members.value.filter((member) => member.online).length)
const typingMembers = computed(() => store.getters['chat/activeTyping'])

const filtered = computed(() => {
  const value = keyword.value.trim().toLowerCase()
  if (!value) return members.value
  return members.value.filter((member) => member.name.toLowerCase().includes(value))
})

const groups = computed(() => [
  { key: 'online', label: '在线', members: filtered.value.filter((member) => member.online) },
  { key: 'offline', label: '离线', members: filtered.value.filter((member) => !member.online) }
])

function isTyping(member) {
  return typingMembers.value.some((item) => item.userId === member.id)
}

function openCard(userId) {
  store.dispatch('chat/openMemberCard', userId)
}
</script>

<style scoped>
.member-panel {
  display: flex;
  flex-direction: column;
  width: 100%;
  height: 100%;
  padding: 18px 12px 12px;
  background: linear-gradient(180deg, #fcfcff 0%, #f9f9fe 100%);
  border-left: 1px solid var(--chat-border);
}

.member-panel__head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 8px;
  padding: 0 6px 14px;
}

.member-panel__head h2 {
  margin: 0 0 3px;
  font-size: 14px;
  font-weight: 650;
  letter-spacing: 0.01em;
}

.member-panel__head span {
  font-size: 10.5px;
  color: #9aa2b4;
}

.close-btn {
  width: 28px;
  height: 28px;
  border: none;
  border-radius: 8px;
  background: transparent;
  color: #8b94a8;
  display: grid;
  place-items: center;
  font-size: 14px;
}

.close-btn:hover {
  background: #f0f2fa;
  color: #5b6478;
}

.member-search {
  padding: 0 4px 14px;
}

.member-search :deep(.el-input__wrapper) {
  background: #f1f3fa;
}

.member-scroll {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  padding: 0 2px;
}

.group + .group {
  margin-top: 8px;
}

.group__title {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 8px 8px 6px;
  font-size: 10px;
  font-weight: 600;
  letter-spacing: 0.1em;
  color: #a1a9bb;
  text-transform: uppercase;
}

.group__title em {
  font-style: normal;
  font-weight: 600;
  letter-spacing: 0;
  color: #b2b9c9;
}

.member {
  display: flex;
  align-items: center;
  gap: 9px;
  padding: 6px 8px;
  border-radius: 10px;
  cursor: pointer;
  transition: background 0.14s ease;
}

.member:hover {
  background: #f2f4fa;
}

.member.is-offline {
  opacity: 0.62;
}

.member__avatar {
  position: relative;
  flex-shrink: 0;
}

.member__avatar :deep(.el-avatar) {
  border-radius: 10px;
}

.member__dot {
  position: absolute;
  right: -2px;
  bottom: -2px;
  width: 9px;
  height: 9px;
  border-radius: 50%;
  background: #c6ccda;
  border: 2px solid #fbfbfe;
}

.member__dot.is-online {
  background: #22c55e;
}

.member__info {
  display: flex;
  flex-direction: column;
  gap: 2px;
  min-width: 0;
  flex: 1;
}

.member__info strong {
  display: flex;
  align-items: center;
  gap: 5px;
  font-size: 12.5px;
  font-weight: 600;
  color: #333a4a;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.you {
  font-size: 9px;
  font-weight: 500;
  color: #7a849a;
  background: #eef0f7;
  border-radius: 4px;
  padding: 1px 4px;
}

.member__info > span {
  font-size: 10.5px;
  color: #9aa2b4;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.member__role {
  flex-shrink: 0;
  font-size: 9px;
  font-weight: 600;
  padding: 2px 5px;
  border-radius: 5px;
  line-height: 1.2;
}

.member__role.is-owner {
  color: #b45309;
  background: #fef3c7;
}

.member__role.is-admin {
  color: #1d4ed8;
  background: #e0ecff;
}

.member__typing {
  flex-shrink: 0;
  font-size: 10px;
  padding-right: 2px;
}

.member-empty {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8px;
  padding: 32px 0;
  color: #a4acbe;
  font-size: 11.5px;
}

.member-empty .el-icon {
  font-size: 20px;
}

.member-panel__foot {
  display: flex;
  align-items: center;
  gap: 7px;
  min-height: 34px;
  margin-top: 8px;
  padding: 9px 10px 2px;
  border-top: 1px solid var(--chat-border);
  font-size: 10.5px;
  color: #9aa2b4;
}

.member-panel__foot .typing-dots {
  font-size: 10px;
}

.pulse-dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: #22c55e;
  box-shadow: 0 0 0 3px rgba(34, 197, 94, 0.14);
  flex-shrink: 0;
}
</style>
