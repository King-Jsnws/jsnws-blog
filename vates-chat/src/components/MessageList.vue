<template>
  <div class="message-list-wrap">
    <div ref="scrollRef" class="message-list scroll-thin" @scroll.passive="onScroll">
      <div class="list-head">
        <button v-if="hasMore" type="button" class="load-more" :disabled="loading" @click="loadMore">
          <el-icon v-if="loading" class="is-loading"><Loading /></el-icon>
          <el-icon v-else><ArrowUp /></el-icon>
          <span>{{ loading ? '正在加载历史消息…' : '加载更早的消息' }}</span>
        </button>
        <span v-else-if="messages.length" class="list-head__end">已经到聊天室的最开始了</span>
      </div>

      <template v-if="messages.length">
        <template v-for="group in groups" :key="group.key">
          <div class="day">
            <span>{{ group.label }}</span>
          </div>
          <MessageItem
            v-for="(message, index) in group.messages"
            :key="message.id"
            :message="message"
            :previous="group.messages[index - 1] || null"
            :highlighted="highlightedId === message.id"
            @reply="handleReply"
            @react="handleReact(message, $event)"
            @revoke="handleRevoke"
            @jump="jumpTo"
            @retry="handleRetry"
            @thread="handleThread"
            @member="handleMember"
          />
        </template>
      </template>

      <div v-else class="state">
        <div v-if="loading" class="skeleton">
          <div v-for="index in 5" :key="index" class="skeleton__row">
            <div class="skeleton__avatar" />
            <div class="skeleton__body">
              <div class="skeleton-line skeleton__name" />
              <div class="skeleton-line skeleton__bubble" :style="{ width: `${40 + ((index * 13) % 35)}%` }" />
            </div>
          </div>
        </div>
        <div v-else class="empty">
          <div class="empty__icon">
            <el-icon><ChatDotRound /></el-icon>
          </div>
          <h3>这里还很安静</h3>
          <p>发送第一条消息，和大家打个招呼吧。</p>
        </div>
      </div>

      <div class="list-tail" />
    </div>

    <transition name="pop">
      <button v-if="showJump" type="button" class="jump" @click="scrollBottom(true)">
        <el-icon><ArrowDown /></el-icon>
        有新消息
      </button>
    </transition>
  </div>
</template>

<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useStore } from 'vuex'
import { ElMessage, ElMessageBox } from 'element-plus'
import MessageItem from './MessageItem.vue'
import { formatDayLabel } from '@/utils/time'

const store = useStore()
const scrollRef = ref(null)
const stickToBottom = ref(true)
const showJump = ref(false)
const highlightedId = ref('')
const restoring = ref(false)

let autoScrollUntil = 0
let highlightTimer = null

const messages = computed(() => store.getters['chat/activeMessages'])
const historyMeta = computed(() => store.getters['chat/historyMeta'])
const hasMore = computed(() => historyMeta.value.hasMore)
const loading = computed(() => historyMeta.value.loading)
const selfId = computed(() => store.state.chat.self.id)

const groups = computed(() => {
  const result = []
  let current = null
  for (const message of messages.value) {
    const date = new Date(message.createdAt)
    const key = `${date.getFullYear()}-${date.getMonth()}-${date.getDate()}`
    if (!current || current.key !== key) {
      current = { key, label: formatDayLabel(message.createdAt), messages: [] }
      result.push(current)
    }
    current.messages.push(message)
  }
  return result
})

const lastId = computed(() => messages.value[messages.value.length - 1]?.id)

watch(
  () => store.state.chat.activeRoomId,
  async () => {
    stickToBottom.value = true
    showJump.value = false
    await nextTick()
    scrollBottom(false)
  }
)

watch(
  [() => messages.value.length, lastId],
  async ([length], [previousLength]) => {
    if (restoring.value) return
    await nextTick()
    if (!length) return

    if (stickToBottom.value) {
      scrollBottom(true)
      return
    }

    const last = messages.value[messages.value.length - 1]
    const grew = !previousLength || length > previousLength
    if (last?.sender?.id === selfId.value) {
      scrollBottom(true)
    } else if (grew) {
      showJump.value = true
    }
  }
)

onBeforeUnmount(() => {
  clearTimeout(highlightTimer)
})

onMounted(async () => {
  await nextTick()
  scrollBottom(false)
  setTimeout(() => {
    if (stickToBottom.value) scrollBottom(false)
  }, 180)
})

function scrollBottom(smooth) {
  const el = scrollRef.value
  if (!el) return
  autoScrollUntil = Date.now() + (smooth ? 650 : 120)
  stickToBottom.value = true
  showJump.value = false
  if (smooth) el.scrollTo({ top: el.scrollHeight, behavior: 'smooth' })
  else el.scrollTop = el.scrollHeight
}

function onScroll() {
  if (Date.now() < autoScrollUntil) return
  const el = scrollRef.value
  if (!el) return
  const distance = el.scrollHeight - el.scrollTop - el.clientHeight
  if (distance < 110) {
    stickToBottom.value = true
    showJump.value = false
  } else {
    stickToBottom.value = false
  }
  if (el.scrollTop < 50 && hasMore.value && !loading.value && !restoring.value) {
    loadMore()
  }
}

async function loadMore() {
  if (!hasMore.value || loading.value) return
  const el = scrollRef.value
  if (!el) return
  const previousHeight = el.scrollHeight
  const previousTop = el.scrollTop
  restoring.value = true
  try {
    await store.dispatch('chat/loadMore')
    await nextTick()
    el.scrollTop = el.scrollHeight - previousHeight + previousTop
    stickToBottom.value = false
  } finally {
    restoring.value = false
  }
}

function jumpTo(messageId) {
  const el = scrollRef.value?.querySelector(`[data-message-id="${CSS.escape(messageId)}"]`)
  if (!el) return false
  stickToBottom.value = false
  el.scrollIntoView({ block: 'center', behavior: 'smooth' })
  highlightedId.value = messageId
  clearTimeout(highlightTimer)
  highlightTimer = setTimeout(() => {
    highlightedId.value = ''
  }, 1900)
  return true
}

/** 搜索命中后的定位：消息不在当前分页时继续向上加载，最多补 6 页 */
async function focusMessage(messageId) {
  if (!messageId) return
  await nextTick()
  if (jumpTo(messageId)) {
    store.commit('chat/SET_FOCUS_MESSAGE', '')
    return
  }
  for (let attempt = 0; attempt < 6; attempt += 1) {
    if (!hasMore.value) break
    await loadMore()
    await nextTick()
    if (jumpTo(messageId)) {
      store.commit('chat/SET_FOCUS_MESSAGE', '')
      return
    }
  }
  store.commit('chat/SET_FOCUS_MESSAGE', '')
}

watch(
  () => store.state.chat.focusMessageId,
  (messageId) => {
    if (messageId) focusMessage(messageId)
  }
)

function handleThread(message) {
  store.dispatch('chat/openThread', message.id)
}

function handleMember(userId) {
  store.dispatch('chat/openMemberCard', userId)
}

function handleReply(message) {
  store.dispatch('chat/setReplyTarget', message)
}

async function handleReact(message, emoji) {
  try {
    await store.dispatch('chat/toggleReaction', { messageId: message.id, emoji })
  } catch (error) {
    ElMessage.error(error.message || '操作失败')
  }
}

async function handleRevoke(message) {
  try {
    await ElMessageBox.confirm('撤回后，消息内容会被替换为撤回提示。', '撤回这条消息？', {
      confirmButtonText: '撤回',
      cancelButtonText: '取消',
      type: 'warning'
    })
  } catch {
    return
  }
  try {
    await store.dispatch('chat/revokeMessage', message.id)
    ElMessage.success('已撤回')
  } catch (error) {
    ElMessage.error(error.message || '撤回失败')
  }
}

async function handleRetry(message) {
  store.commit('chat/REMOVE_MESSAGE', { roomId: message.roomId, messageId: message.id })
  try {
    await store.dispatch('chat/sendMessage', {
      type: message.type,
      content: message.content,
      code: message.code,
      attachment: message.attachment
    })
  } catch (error) {
    ElMessage.error(error.message || '发送失败')
  }
}
</script>

<style scoped>
.message-list-wrap {
  position: relative;
  flex: 1;
  min-height: 0;
  display: flex;
}

.message-list {
  flex: 1;
  min-width: 0;
  overflow-y: auto;
  overflow-x: hidden;
  padding: 4px 0 0;
  background:
    radial-gradient(680px 380px at 88% -6%, rgba(223, 241, 235, 0.6), transparent 68%),
    radial-gradient(520px 300px at 4% 6%, rgba(232, 245, 240, 0.45), transparent 70%);
  scroll-behavior: auto;
}

.list-head {
  min-height: 30px;
  display: flex;
  justify-content: center;
  align-items: center;
  padding: 2px 20px 4px;
}

.load-more {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  height: 27px;
  padding: 0 13px;
  border: 1px solid var(--chat-border);
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.78);
  color: var(--chat-text-2);
  font-size: 11.5px;
  transition: all 0.15s ease;
}

.load-more:hover:not(:disabled) {
  color: var(--chat-accent);
  border-color: var(--chat-accent-line);
  background: #fff;
  box-shadow: 0 3px 10px rgba(15, 118, 110, 0.08);
}

.load-more:disabled {
  cursor: default;
  opacity: 0.8;
}

.load-more .el-icon {
  font-size: 12px;
}

.list-head__end {
  font-size: 10.5px;
  color: #a9b4b0;
  letter-spacing: 0.02em;
}

.day {
  display: flex;
  justify-content: center;
  padding: 14px 20px 8px;
}

.day span {
  font-size: 11px;
  font-weight: 500;
  color: var(--chat-text-3);
  background: rgba(255, 255, 255, 0.72);
  border: 1px solid var(--chat-border);
  border-radius: 999px;
  padding: 3px 11px;
  letter-spacing: 0.02em;
  backdrop-filter: blur(4px);
}

.list-tail {
  height: 16px;
}

.state {
  flex: 1;
  padding: 40px 24px;
}

.skeleton {
  max-width: 720px;
  margin: 0 auto;
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.skeleton__row {
  display: flex;
  gap: 12px;
}

.skeleton__avatar {
  width: 38px;
  height: 38px;
  border-radius: 50%;
  background: #eff4f2;
  flex-shrink: 0;
}

.skeleton__body {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 9px;
  padding-top: 2px;
}

.skeleton__name {
  width: 84px;
  height: 10px;
}

.skeleton__bubble {
  height: 34px;
  border-radius: 10px;
}

.empty {
  max-width: 360px;
  margin: 8vh auto 0;
  text-align: center;
  color: var(--chat-text-2);
}

.empty__icon {
  width: 62px;
  height: 62px;
  margin: 0 auto 14px;
  border-radius: 20px;
  display: grid;
  place-items: center;
  font-size: 27px;
  color: var(--chat-accent);
  background: #f1f8f6;
  border: 1px solid var(--chat-border);
  box-shadow: 0 10px 26px rgba(15, 118, 110, 0.08);
}

.empty h3 {
  margin: 0 0 6px;
  font-size: 15px;
  font-weight: 600;
  color: var(--chat-text);
}

.empty p {
  margin: 0;
  font-size: 12px;
  color: var(--chat-text-3);
}

.jump {
  position: absolute;
  right: 22px;
  bottom: 16px;
  display: inline-flex;
  align-items: center;
  gap: 5px;
  height: 32px;
  padding: 0 13px;
  border: none;
  border-radius: 999px;
  background: var(--chat-accent);
  color: #fff;
  font-size: 11.5px;
  font-weight: 500;
  box-shadow: 0 8px 20px rgba(15, 118, 110, 0.26);
  z-index: 4;
}

.jump .el-icon {
  font-size: 12px;
}

.pop-enter-active,
.pop-leave-active {
  transition: opacity 0.18s ease, transform 0.18s ease;
}

.pop-enter-from,
.pop-leave-to {
  opacity: 0;
  transform: translateY(6px);
}

@media (max-width: 640px) {
  .jump {
    right: 14px;
  }
}
</style>
