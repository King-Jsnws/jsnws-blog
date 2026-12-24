<template>
  <el-dialog
    v-model="visible"
    width="780px"
    append-to-body
    class="search-dialog"
    :show-close="false"
    @closed="reset"
  >
    <template #header>
      <div class="search-top">
        <div class="search-title">
          <el-icon><Search /></el-icon>
          <h2>搜索聊天记录</h2>
          <span>跨房间检索消息、话题与分享</span>
        </div>
        <button type="button" class="search-close" aria-label="关闭搜索" @click="visible = false">
          <el-icon><Close /></el-icon>
        </button>
      </div>

      <div class="search-head">
        <el-icon><Search /></el-icon>
        <el-input
          ref="inputRef"
          v-model="keyword"
          placeholder="输入关键词，回车搜索"
          clearable
          @keyup.enter="submit"
        />
        <el-button type="primary" round size="small" :loading="search.loading" @click="submit">搜索</el-button>
      </div>

      <div class="search-filters">
        <button type="button" :class="{ 'is-active': scope === 'all' }" @click="scope = 'all'">全部房间</button>
        <button type="button" :class="{ 'is-active': scope === 'room' }" @click="scope = 'room'">
          当前房间
        </button>
        <span v-if="queried && !search.loading" class="search-count">共 {{ results.length }} 条结果</span>
      </div>
    </template>

    <div class="search-body scroll-thin">
      <p v-if="!search.loading && queried && !results.length" class="search-empty">
        没有找到与「{{ search.keyword }}」相关的消息
      </p>

      <button
        v-for="item in results"
        :key="item.id"
        type="button"
        class="search-item"
        @click="open(item)"
      >
        <el-avatar shape="square" :size="32" :src="item.sender?.avatar" />
        <span class="search-item__body">
          <span class="search-item__top">
            <strong>{{ item.sender?.name }}</strong>
            <em>{{ roomName(item.roomId) }}</em>
            <time>{{ formatTime(item.createdAt) }}</time>
          </span>
          <span class="search-item__text" v-html="highlight(item)"></span>
        </span>
        <span class="search-item__go">定位</span>
      </button>

      <div v-if="!queried && !search.loading" class="search-tip">
        <el-icon><Search /></el-icon>
        <span>输入关键词后回车，搜索所有房间的聊天记录</span>
      </div>
    </div>

    <footer class="search-foot">
      <span>Enter 搜索 · 点击结果跳转到对应消息</span>
      <span>Esc 关闭</span>
    </footer>
  </el-dialog>
</template>

<script setup>
import { computed, nextTick, ref, watch } from 'vue'
import { useStore } from 'vuex'
import { formatTime } from '@/utils/time'

const store = useStore()
const keyword = ref('')
const queried = ref(false)
const inputRef = ref(null)

const search = computed(() => store.state.chat.search)
const scope = ref('all')

const results = computed(() => {
  const items = search.value.items || []
  if (scope.value === 'all') return items
  const roomId = store.getters['chat/activeRoom']?.id
  return items.filter((item) => item.roomId === roomId)
})

const visible = computed({
  get: () => search.value.open,
  set: (value) => {
    if (!value) store.dispatch('chat/closeSearch')
  }
})

watch(visible, async (value) => {
  if (!value) return
  queried.value = Boolean(search.value.keyword)
  keyword.value = search.value.keyword || ''
  await nextTick()
  inputRef.value?.focus()
})

function roomName(roomId) {
  return store.state.chat.rooms.find((room) => room.id === roomId)?.name || '聊天室'
}

function submit() {
  const value = keyword.value.trim()
  if (!value) return
  queried.value = true
  store.dispatch('chat/search', value)
}

function reset() {
  keyword.value = ''
  queried.value = false
}

async function open(item) {
  store.dispatch('chat/closeSearch')
  await store.dispatch('chat/openRoom', item.roomId)
  if (item.threadRootId) {
    store.dispatch('chat/openThread', item.threadRootId)
    return
  }
  store.commit('chat/SET_FOCUS_MESSAGE', item.id)
}

function highlight(item) {
  const content = item.revoked ? '消息已撤回' : item.content || ''
  const escaped = String(content)
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
  const key = search.value.keyword.trim()
  if (!key) return escaped
  const safe = key.replace(/[.*+?^${}()|[\]\\]/g, '\\$&')
  return escaped.replace(new RegExp(safe, 'gi'), (match) => `<mark>${match}</mark>`)
}
</script>

<style scoped>
.search-top {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 12px;
}

.search-title {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}

.search-title .el-icon {
  font-size: 17px;
  color: var(--chat-accent);
}

.search-title h2 {
  margin: 0;
  font-size: 15px;
  font-weight: 650;
  color: var(--chat-text);
}

.search-title span {
  font-size: 11px;
  color: var(--chat-text-3);
}

.search-close {
  width: 28px;
  height: 28px;
  border: none;
  border-radius: 8px;
  background: transparent;
  color: var(--chat-text-3);
  display: grid;
  place-items: center;
}

.search-close:hover {
  background: #f1f4f3;
}

.search-filters {
  display: flex;
  align-items: center;
  gap: 6px;
  margin-top: 10px;
}

.search-filters button {
  height: 25px;
  padding: 0 11px;
  border: none;
  border-radius: 999px;
  background: #f3f6f5;
  color: var(--chat-text-2);
  font-size: 11px;
  transition: background 0.15s ease, color 0.15s ease;
}

.search-filters button.is-active {
  background: var(--chat-accent-soft);
  color: var(--chat-accent);
  font-weight: 600;
}

.search-count {
  margin-left: auto;
  font-size: 10.5px;
  color: var(--chat-text-3);
}

.search-head {
  display: flex;
  align-items: center;
  gap: 10px;
}

.search-head > .el-icon {
  color: #8b94a8;
  font-size: 17px;
  flex-shrink: 0;
}

.search-body {
  max-height: 46vh;
  min-height: 140px;
  overflow-y: auto;
  margin: 8px -6px 0;
  padding: 2px 4px;
}

.search-item {
  display: flex;
  gap: 10px;
  width: 100%;
  padding: 10px 9px;
  border: none;
  border-radius: 11px;
  background: transparent;
  text-align: left;
  transition: background 0.14s ease;
}

.search-item:hover {
  background: #f6f7fc;
}

.search-item :deep(.el-avatar) {
  border-radius: 9px;
  flex-shrink: 0;
}

.search-item__body {
  display: flex;
  flex-direction: column;
  gap: 4px;
  min-width: 0;
  flex: 1;
}

.search-item__top {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 11px;
  color: #98a1b4;
}

.search-item__top strong {
  font-size: 12px;
  color: #333a4a;
  font-weight: 600;
}

.search-item__top em {
  font-style: normal;
  font-size: 10px;
  color: var(--chat-accent);
  background: var(--chat-accent-soft);
  border-radius: 4px;
  padding: 1px 5px;
}

.search-item__top time {
  margin-left: auto;
}

.search-item__text {
  font-size: 12px;
  color: #59627a;
  line-height: 1.6;
  overflow: hidden;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
}

.search-item__text :deep(mark) {
  background: #fff2a8;
  color: #7a4b00;
  padding: 0 1px;
  border-radius: 2px;
}

.search-item__go {
  align-self: center;
  height: 24px;
  padding: 0 10px;
  display: inline-flex;
  align-items: center;
  border-radius: 999px;
  background: var(--chat-accent-soft);
  color: var(--chat-accent);
  font-size: 11px;
  font-weight: 600;
  flex-shrink: 0;
  opacity: 0;
  transition: opacity 0.15s ease;
}

.search-item:hover .search-item__go {
  opacity: 1;
}

.search-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-top: 10px;
  padding-top: 10px;
  border-top: 1px solid var(--chat-border);
  font-size: 10.5px;
  color: var(--chat-text-3);
}

.search-empty,
.search-tip {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 7px;
  padding: 46px 20px;
  font-size: 12px;
  color: #9aa2b4;
}

.search-tip .el-icon {
  font-size: 17px;
}
</style>
