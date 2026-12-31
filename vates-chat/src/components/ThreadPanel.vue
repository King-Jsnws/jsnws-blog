<template>
  <el-drawer
    v-model="visible"
    direction="rtl"
    size="460px"
    :with-header="false"
    class="drawer-plain thread-drawer"
    @closed="onClosed"
  >
    <section class="thread-panel">
      <header class="thread-head">
        <div>
          <h2>话题回复</h2>
          <span>{{ replies.length }} 条回复</span>
        </div>
        <button type="button" class="thread-close" aria-label="关闭话题" @click="visible = false">
          <el-icon><Close /></el-icon>
        </button>
      </header>

      <div v-if="thread.loading" class="thread-loading">
        <el-icon class="is-loading"><Loading /></el-icon>
        正在加载话题…
      </div>

      <template v-else-if="thread.root">
        <div class="thread-scroll scroll-thin">
          <div class="thread-root">
            <span class="thread-label">话题起点</span>
            <MessageItem
              :message="thread.root"
              hide-thread
              @reply="handleReply"
              @react="handleReact(thread.root, $event)"
              @revoke="handleRevoke"
              @jump="jumpTo"
              @member="openMember"
            />
          </div>

          <div class="thread-divider">
            <span>{{ replies.length ? `${replies.length} 条回复` : '还没有回复' }}</span>
          </div>

          <MessageItem
            v-for="message in replies"
            :key="message.id"
            :message="message"
            @reply="handleReply"
            @react="handleReact(message, $event)"
            @revoke="handleRevoke"
            @jump="jumpTo"
            @member="openMember"
          />
        </div>

        <footer class="thread-composer">
          <div v-if="replyTarget" class="thread-reply-tip">
            回复 <b>{{ replyTarget.senderName }}</b>
            <button type="button" @click="clearReply"><el-icon><Close /></el-icon></button>
          </div>
          <el-input
            v-model="text"
            type="textarea"
            resize="none"
            :autosize="{ minRows: 1, maxRows: 5 }"
            placeholder="回复这个话题…"
            @keydown="onKeydown"
          />
          <div class="thread-actions">
            <span>Enter 发送 · Shift + Enter 换行</span>
            <el-button type="primary" round size="small" :loading="sending" :disabled="!text.trim()" @click="send">
              回复
            </el-button>
          </div>
        </footer>
      </template>

      <div v-else class="thread-loading">话题不存在或已被撤回</div>
    </section>
  </el-drawer>
</template>

<script setup>
import { computed, nextTick, ref, watch } from 'vue'
import { useStore } from 'vuex'
import { ElMessage, ElMessageBox } from 'element-plus'
import MessageItem from './MessageItem.vue'

const store = useStore()
const text = ref('')
const sending = ref(false)

const thread = computed(() => store.state.chat.thread)
const replies = computed(() => thread.value.replies || [])
const replyTarget = computed(() => store.state.chat.replyTarget)

const visible = computed({
  get: () => thread.value.open,
  set: (value) => {
    if (!value) store.dispatch('chat/closeThread')
  }
})

watch(
  () => thread.value.root?.id,
  () => {
    text.value = ''
  }
)

function onClosed() {
  store.dispatch('chat/closeThread')
}

function clearReply() {
  store.dispatch('chat/setReplyTarget', null)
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

function openMember(userId) {
  store.dispatch('chat/openMemberCard', userId)
}

function jumpTo(messageId) {
  nextTick(() => {
    const el = document.querySelector(`.thread-panel [data-message-id="${CSS.escape(messageId)}"]`)
    el?.scrollIntoView({ block: 'center', behavior: 'smooth' })
  })
}

function onKeydown(event) {
  if (event.key === 'Enter' && !event.shiftKey && !event.isComposing && event.keyCode !== 229) {
    event.preventDefault()
    send()
  }
}

async function send() {
  const content = text.value.trim()
  if (!content || sending.value || !thread.value.root) return
  sending.value = true
  try {
    await store.dispatch('chat/sendMessage', {
      type: 'text',
      content,
      threadRootId: thread.value.root.id
    })
    text.value = ''
    await nextTick()
    const el = document.querySelector('.thread-scroll')
    if (el) el.scrollTop = el.scrollHeight
  } catch (error) {
    ElMessage.error(error.message || '发送失败')
  } finally {
    sending.value = false
  }
}
</script>

<style scoped>
.thread-panel {
  display: flex;
  flex-direction: column;
  height: 100%;
  background: #fbfcfc;
}

.thread-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 10px;
  padding: 18px 18px 13px;
  background: rgba(255, 255, 255, 0.86);
  backdrop-filter: blur(16px);
  border-bottom: 1px solid var(--chat-border);
}

.thread-head h2 {
  margin: 0 0 3px;
  font-size: 15px;
  font-weight: 650;
  color: var(--chat-text);
}

.thread-head span {
  display: inline-flex;
  align-items: center;
  height: 19px;
  padding: 0 8px;
  border-radius: 999px;
  background: var(--chat-accent-soft);
  font-size: 10px;
  color: var(--chat-accent);
}

.thread-close {
  width: 28px;
  height: 28px;
  border: none;
  border-radius: 8px;
  background: transparent;
  color: var(--chat-text-3);
  display: grid;
  place-items: center;
  font-size: 14px;
}

.thread-close:hover {
  background: #f1f4f3;
}

.thread-loading {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 7px;
  padding: 40px 20px;
  font-size: 12px;
  color: var(--chat-text-3);
}

.thread-scroll {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  padding: 12px 0;
}

.thread-root {
  padding-bottom: 4px;
  background: #fff;
  border-bottom: 1px solid var(--chat-border);
}

.thread-label {
  display: inline-block;
  margin: 0 20px 6px;
  font-size: 9.5px;
  font-weight: 700;
  letter-spacing: 0.08em;
  color: var(--chat-accent);
  text-transform: uppercase;
}

.thread-divider {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 14px 20px;
  font-size: 10.5px;
  color: var(--chat-text-3);
}

.thread-divider::before,
.thread-divider::after {
  content: '';
  height: 1px;
  flex: 1;
  background: #eef2f0;
}

.thread-composer {
  flex-shrink: 0;
  padding: 10px 16px 14px;
  border-top: 1px solid var(--chat-border);
  background: rgba(255, 255, 255, 0.92);
}

.thread-reply-tip {
  display: flex;
  align-items: center;
  gap: 6px;
  margin-bottom: 7px;
  font-size: 10.5px;
  color: var(--chat-text-3);
}

.thread-reply-tip b {
  color: var(--chat-accent);
}

.thread-reply-tip button {
  margin-left: auto;
  border: none;
  background: transparent;
  color: var(--chat-text-3);
  display: grid;
  place-items: center;
}

.thread-actions {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 8px;
}

.thread-actions span {
  font-size: 10px;
  color: #a3aeab;
}
</style>
