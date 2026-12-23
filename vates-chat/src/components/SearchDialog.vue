<template>
  <el-dialog
    v-model="visible"
    width="560px"
    append-to-body
    class="search-dialog"
    :show-close="false"
    @closed="reset"
  >
    <template #header>
      <div class="search-head">
        <el-icon><Search /></el-icon>
        <el-input
          ref="inputRef"
          v-model="keyword"
          placeholder="搜索聊天记录，支持跨房间"
          clearable
          @keyup.enter="submit"
        />
        <el-button type="primary" round size="small" :loading="search.loading" @click="submit">搜索</el-button>
      </div>
    </template>

    <div class="search-body scroll-thin">
      <p v-if="!search.loading && queried && !search.items.length" class="search-empty">
        没有找到与「{{ search.keyword }}」相关的消息
      </p>

      <button
        v-for="item in search.items"
        :key="item.id"
        type="button"
        class="search-item"
        @click="open(item)"
      >
        <el-avatar shape="square" :size="30" :src="item.sender?.avatar" />
        <span class="search-item__body">
          <span class="search-item__top">
            <strong>{{ item.sender?.name }}</strong>
            <em>{{ roomName(item.roomId) }}</em>
            <time>{{ formatTime(item.createdAt) }}</time>
          </span>
          <span class="search-item__text" v-html="highlight(item)"></span>
        </span>
      </button>

      <div v-if="!queried && !search.loading" class="search-tip">
        <el-icon><Search /></el-icon>
        <span>输入关键词后回车，搜索所有房间的聊天记录</span>
      </div>
    </div>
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
  max-height: 440px;
  min-height: 120px;
  overflow-y: auto;
  margin: -6px -6px 0;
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
