<template>
  <aside class="member-panel" :class="{ 'is-inline': inline }">
    <header v-if="!inline" class="member-panel__head">
      <div>
        <h2>成员</h2>
        <span>{{ onlineCount }} 在线 · {{ members.length }} 人</span>
      </div>
      <button v-if="embedded" type="button" class="close-btn" aria-label="关闭成员面板" @click="$emit('close')">
        <el-icon><Close /></el-icon>
      </button>
    </header>

    <div v-if="!inline" class="member-search">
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
          <span class="member__avatar">
            <el-avatar :size="32" :src="member.avatar" />
            <i class="member__dot" :class="{ 'is-online': member.online }" />
          </span>
          <span class="member__info">
            <span class="member__name">
              {{ member.name }}
              <span v-if="member.isSelf" class="you">你</span>
              <span v-if="member.role !== 'member'" class="member__role" :class="`is-${member.role}`">
                {{ ROLE_LABELS[member.role] }}
              </span>
            </span>
            <span class="member__title">{{ statusText(member) }}</span>
          </span>
          <span v-if="isTyping(member)" class="member__typing">
            <span class="typing-dots"><i /><i /><i /></span>
          </span>
        </div>
      </section>

      <div v-if="!members.length" class="member-empty">
        <el-icon><User /></el-icon>
        <span>成员加载中…</span>
      </div>
    </div>

    <footer v-if="!inline" class="member-panel__foot">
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
  embedded: { type: Boolean, default: false },
  inline: { type: Boolean, default: false }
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

const roomName = computed(() => store.getters['chat/activeRoom']?.name || '')

function statusText(member) {
  return `${member.online ? '在线' : '离线'}${roomName.value ? ` · ${roomName.value}` : ''}`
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
  min-height: 0;
  background: #fff;
}

.member-panel.is-inline {
  height: auto;
  background: transparent;
}

.member-panel__head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 8px;
  padding: 18px 18px 12px;
}

.member-panel__head h2 {
  margin: 0 0 3px;
  font-size: 14px;
  font-weight: 600;
}

.member-panel__head span {
  font-size: 11px;
  color: var(--chat-text-3);
}

.close-btn {
  width: 28px;
  height: 28px;
  border: none;
  border-radius: 8px;
  background: transparent;
  color: #93a09c;
  display: grid;
  place-items: center;
  font-size: 14px;
}

.close-btn:hover {
  background: #f3f6f5;
  color: var(--chat-text-2);
}

.member-search {
  padding: 0 14px 12px;
}

.member-search :deep(.el-input__wrapper) {
  background: #f4f7f6;
  height: 32px;
}

.member-scroll {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  padding: 0 2px 6px;
}

.is-inline .member-scroll {
  flex: none;
  overflow: visible;
  padding: 0;
}

.group + .group {
  margin-top: 6px;
}

.group__title {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 10px 10px 4px;
  font-size: 12px;
  font-weight: 500;
  color: var(--chat-text-3);
}

.group__title em {
  font-style: normal;
  font-weight: 500;
  font-size: 11px;
  color: #a9b4b0;
}

.member {
  display: flex;
  align-items: center;
  gap: 10px;
  min-height: 46px;
  padding: 6px 10px;
  border-radius: 10px;
  cursor: pointer;
  transition: background 0.14s ease, transform 0.12s ease;
}

.member:hover {
  background: #f5f8f7;
}

.member.is-offline {
  opacity: 0.55;
}

.member__avatar {
  position: relative;
  flex-shrink: 0;
  display: inline-flex;
}

.member__avatar :deep(.el-avatar) {
  border-radius: 50%;
}

.member__dot {
  position: absolute;
  right: -2px;
  bottom: -2px;
  width: 9px;
  height: 9px;
  border-radius: 50%;
  background: #c8d1ce;
  border: 2px solid #fff;
}

.member__dot.is-online {
  background: #22c55e;
}

.member__info {
  display: flex;
  flex-direction: column;
  gap: 1px;
  min-width: 0;
  flex: 1;
}

.member__name {
  display: flex;
  align-items: center;
  gap: 5px;
  font-size: 13px;
  font-weight: 500;
  color: var(--chat-text);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.member__title {
  font-size: 11.5px;
  color: var(--chat-text-3);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.you {
  font-size: 9.5px;
  font-weight: 500;
  color: var(--chat-text-2);
  background: #f1f4f3;
  border-radius: 999px;
  padding: 1px 5px;
  flex-shrink: 0;
}

.member__role {
  flex-shrink: 0;
  font-size: 10px;
  font-weight: 600;
  padding: 2px 6px;
  border-radius: 999px;
  line-height: 1.25;
}

.member__role.is-owner {
  color: #8a5a00;
  background: #f7e3bd;
}

.member__role.is-admin {
  color: var(--chat-accent);
  background: var(--chat-accent-soft);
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
  padding: 28px 0;
  color: #a4aeab;
  font-size: 12px;
}

.member-empty .el-icon {
  font-size: 18px;
}

.member-panel__foot {
  flex-shrink: 0;
  display: flex;
  align-items: center;
  gap: 7px;
  min-height: 34px;
  padding: 9px 14px;
  border-top: 1px solid var(--chat-border);
  font-size: 11px;
  color: var(--chat-text-3);
}

.member-panel__foot .typing-dots {
  font-size: 10px;
}

.pulse-dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: #22c55e;
  flex-shrink: 0;
}
</style>
