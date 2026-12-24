<template>
  <footer class="composer">
    <transition name="slide-up">
      <div v-if="replyTarget" class="reply-bar">
        <span class="reply-bar__line" />
        <div class="reply-bar__body">
          <span class="reply-bar__label">回复 <b>{{ replyTarget.senderName }}</b></span>
          <p class="reply-bar__text">{{ replyTarget.summary }}</p>
        </div>
        <button type="button" class="reply-bar__close" aria-label="取消回复" @click="clearReply">
          <el-icon><Close /></el-icon>
        </button>
      </div>
    </transition>

    <div v-if="attachment" class="attachment">
      <div v-if="isImage" class="attachment__thumb">
        <img :src="attachment.url" :alt="attachment.name" />
      </div>
      <div v-else class="attachment__icon">
        <el-icon><Document /></el-icon>
      </div>
      <div class="attachment__info">
        <strong>{{ attachment.name }}</strong>
        <span>{{ formatFileSize(attachment.size) }} · 待发送</span>
      </div>
      <button type="button" class="attachment__close" aria-label="移除附件" @click="attachment = null">
        <el-icon><Close /></el-icon>
      </button>
    </div>

    <div
      class="composer__box"
      :class="{ 'is-dragging': dragging, 'is-uploading': uploading }"
      @dragover.prevent="dragging = true"
      @dragleave.prevent="dragging = false"
      @drop.prevent="onDrop"
    >
      <el-input
        ref="inputRef"
        v-model="text"
        type="textarea"
        resize="none"
        :autosize="{ minRows: 3, maxRows: 8 }"
        :placeholder="placeholder"
        @keydown="onKeydown"
        @input="onInput"
        @blur="stopTyping"
      />

      <transition name="slide-up">
        <div v-if="mentionOpen && filteredMembers.length" class="mention-pop">
          <div class="mention-pop__title">提及成员</div>
          <button
            v-for="(member, index) in filteredMembers"
            :key="member.id"
            type="button"
            class="mention-pop__item"
            :class="{ 'is-active': index === mentionIndex }"
            @mousedown.prevent="insertMention(member)"
          >
            <el-avatar :size="24" :src="member.avatar" />
            <span>{{ member.name }}</span>
            <em v-if="member.id === self.id">你</em>
          </button>
        </div>
      </transition>

      <div class="composer__footer">
        <div class="tools">
          <el-popover
            placement="top-start"
            :width="268"
            trigger="click"
            popper-class="emoji-popover"
            :show-arrow="false"
            :offset="8"
          >
            <template #reference>
              <button type="button" class="tool" title="插入表情" aria-label="插入表情">
                <el-icon><Sunny /></el-icon>
              </button>
            </template>
            <EmojiPicker title="常用表情" @select="insertEmoji" />
          </el-popover>

          <el-popover
            placement="top-start"
            :width="312"
            trigger="click"
            popper-class="sticker-popover"
            :show-arrow="false"
            :offset="8"
          >
            <template #reference>
              <button type="button" class="tool" title="贴纸表情" aria-label="贴纸表情">
                <el-icon><MagicStick /></el-icon>
              </button>
            </template>
            <div class="sticker-packs">
              <div v-for="pack in STICKER_PACKS" :key="pack.name" class="sticker-pack">
                <span class="sticker-pack__title">{{ pack.name }}</span>
                <div class="sticker-grid">
                  <button
                    v-for="sticker in pack.items"
                    :key="sticker"
                    type="button"
                    class="sticker-grid__item"
                    @click="sendSticker(sticker)"
                  >
                    {{ sticker }}
                  </button>
                </div>
              </div>
            </div>
          </el-popover>

          <el-tooltip content="发起投票" placement="top" :show-after="300">
            <button type="button" class="tool" title="发起投票" @click="openPoll">
              <el-icon><DataAnalysis /></el-icon>
            </button>
          </el-tooltip>

          <el-tooltip content="发送图片" placement="top" :show-after="300">
            <button type="button" class="tool" :disabled="uploading" @click="imageInput?.click()">
              <el-icon><Picture /></el-icon>
            </button>
          </el-tooltip>

          <el-tooltip content="发送文件（≤ 10 MB）" placement="top" :show-after="300">
            <button type="button" class="tool" :disabled="uploading" @click="fileInput?.click()">
              <el-icon><Paperclip /></el-icon>
            </button>
          </el-tooltip>

          <el-tooltip content="以 Markdown 渲染发送" placement="top" :show-after="300">
            <button
              type="button"
              class="tool tool--md"
              :class="{ 'is-active': markdownMode }"
              @click="markdownMode = !markdownMode"
            >
              <el-icon><EditPen /></el-icon>
            </button>
          </el-tooltip>

          <span class="tools__hint">
            <template v-if="uploading">正在上传附件…</template>
            <template v-else-if="typingNames.length">
              <span class="typing-dots"><i /><i /><i /></span>
              {{ typingNames.join('、') }} 正在输入
            </template>
            <template v-else>Enter 发送 · Shift + Enter 换行</template>
          </span>
        </div>

        <button type="button" class="send" :disabled="!canSend" @click="send">
          <el-icon v-if="sending" class="is-loading"><Loading /></el-icon>
          <span>{{ sending ? '发送中' : '发送' }}</span>
          <el-icon v-if="!sending" class="send__plane"><Promotion /></el-icon>
        </button>
      </div>

      <div v-if="dragging" class="drop-mask">
        <el-icon><UploadFilled /></el-icon>
        <span>松开即可添加附件</span>
      </div>

      <input ref="imageInput" type="file" accept="image/*" hidden @change="onPickImage" />
      <input ref="fileInput" type="file" hidden @change="onPickFile" />
    </div>

    <el-dialog v-model="pollOpen" title="发起投票" width="400px" append-to-body class="poll-dialog">
      <label class="poll-field">
        <span>投票问题</span>
        <el-input v-model="pollQuestion" maxlength="80" show-word-limit placeholder="例如：今晚几点发版？" />
      </label>
      <div class="poll-field">
        <span>选项（2 - 6 个）</span>
        <div class="poll-option-list">
          <div v-for="(option, index) in pollOptions" :key="index" class="poll-option-row">
            <el-input v-model="pollOptions[index]" :placeholder="`选项 ${index + 1}`" maxlength="40" />
            <button
              v-if="pollOptions.length > 2"
              type="button"
              class="poll-option-remove"
              aria-label="删除选项"
              @click="pollOptions.splice(index, 1)"
            >
              <el-icon><Close /></el-icon>
            </button>
          </div>
          <button
            v-if="pollOptions.length < 6"
            type="button"
            class="poll-option-add"
            @click="pollOptions.push('')"
          >
            + 添加选项
          </button>
        </div>
      </div>
      <template #footer>
        <el-button round @click="pollOpen = false">取消</el-button>
        <el-button type="primary" round :loading="pollSending" @click="sendPoll">发布投票</el-button>
      </template>
    </el-dialog>
  </footer>
</template>

<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useStore } from 'vuex'
import { ElMessage } from 'element-plus'
import EmojiPicker from './EmojiPicker.vue'
import { formatFileSize } from '@/utils/time'

const store = useStore()

const STICKER_PACKS = [
  { name: '摸鱼日常', items: ['🐟', '☕', '🛌', '🍜', '🧋', '🌙', '💤', '🎧'] },
  { name: '情绪反应', items: ['😭', '😤', '🥳', '🤯', '😴', '🫠', '🙃', '😎'] },
  { name: '加油打气', items: ['🚀', '💪', '🎉', '🔥', '✨', '👏', '🙌', '💯'] }
]

const text = ref('')
const markdownMode = ref(false)
const attachment = ref(null)
const uploading = ref(false)
const sending = ref(false)
const dragging = ref(false)
const inputRef = ref(null)
const imageInput = ref(null)
const fileInput = ref(null)

const mentionOpen = ref(false)
const mentionQuery = ref('')
const mentionStart = ref(-1)
const mentionIndex = ref(0)

const pollOpen = ref(false)
const pollQuestion = ref('')
const pollOptions = ref(['', ''])
const pollSending = ref(false)

let typingTimer = null
let typingSent = false

const replyTarget = computed(() => store.state.chat.replyTarget)
const room = computed(() => store.getters['chat/activeRoom'])
const typingMembers = computed(() => store.getters['chat/activeTyping'])
const members = computed(() => store.getters['chat/activeMembers'])
const self = computed(() => store.state.chat.self)

const filteredMembers = computed(() => {
  const query = mentionQuery.value.trim().toLowerCase()
  const list = members.value.filter((member) => !query || member.name.toLowerCase().includes(query))
  return list.slice(0, 6)
})

const typingNames = computed(() => typingMembers.value.slice(0, 2).map((member) => member.name))
const isImage = computed(() => attachment.value?.mime?.startsWith('image/'))
const canSend = computed(() => Boolean(text.value.trim() || attachment.value) && !uploading.value && !sending.value)
const placeholder = computed(() => `在 #${room.value?.name || '聊天室'} 中说点什么…`)

watch(replyTarget, async (target) => {
  if (!target) return
  await nextTick()
  inputRef.value?.focus()
})

onBeforeUnmount(() => {
  clearTimeout(typingTimer)
  window.removeEventListener('chat-mention-user', onMentionUser)
})

onMounted(() => {
  window.addEventListener('chat-mention-user', onMentionUser)
})

function onMentionUser(event) {
  const name = event.detail?.name
  if (!name) return
  const spacer = text.value && !text.value.endsWith(' ') ? ' ' : ''
  text.value += `${spacer}@${name} `
  nextTick(() => inputRef.value?.focus())
}

function onInput() {
  detectMention()
  if (!text.value.trim()) {
    stopTyping()
    return
  }
  if (!typingSent) {
    typingSent = true
    store.dispatch('chat/setTyping', true)
  }
  clearTimeout(typingTimer)
  typingTimer = setTimeout(stopTyping, 1600)
}

/** 输入框里出现 @xxx 时给出成员候选 */
function detectMention() {
  const value = text.value
  const match = value.match(/@([^\s@]{0,24})$/)
  if (!match) {
    mentionOpen.value = false
    return
  }
  mentionStart.value = match.index
  mentionQuery.value = match[1]
  mentionIndex.value = 0
  mentionOpen.value = true
}

function insertMention(member) {
  const before = text.value.slice(0, mentionStart.value)
  text.value = `${before}@${member.name} `
  mentionOpen.value = false
  nextTick(() => inputRef.value?.focus())
}

function stopTyping() {
  clearTimeout(typingTimer)
  typingTimer = null
  if (typingSent) {
    typingSent = false
    store.dispatch('chat/setTyping', false)
  }
}

function onKeydown(event) {
  if (mentionOpen.value && filteredMembers.value.length) {
    if (event.key === 'ArrowDown') {
      event.preventDefault()
      mentionIndex.value = (mentionIndex.value + 1) % filteredMembers.value.length
      return
    }
    if (event.key === 'ArrowUp') {
      event.preventDefault()
      mentionIndex.value = (mentionIndex.value - 1 + filteredMembers.value.length) % filteredMembers.value.length
      return
    }
    if (event.key === 'Enter' || event.key === 'Tab') {
      event.preventDefault()
      insertMention(filteredMembers.value[mentionIndex.value])
      return
    }
    if (event.key === 'Escape') {
      mentionOpen.value = false
      return
    }
  }
  if (event.key === 'Escape' && replyTarget.value) {
    event.preventDefault()
    clearReply()
    return
  }
  if (event.key === 'Enter' && !event.shiftKey && !event.isComposing && event.keyCode !== 229) {
    event.preventDefault()
    send()
  }
}

function insertEmoji(emoji) {
  text.value += emoji
  nextTick(() => inputRef.value?.focus())
}

function clearReply() {
  store.dispatch('chat/setReplyTarget', null)
}

function collectMentions(content) {
  const ids = []
  members.value.forEach((member) => {
    if (member.name && content.includes(`@${member.name}`) && !ids.includes(member.id)) {
      ids.push(member.id)
    }
  })
  return ids
}

async function send() {
  if (!canSend.value) return

  let content = text.value.trim()
  let type = 'text'
  let code = null

  if (attachment.value) {
    type = isImage.value ? 'image' : 'file'
  } else {
    const fenced = content.match(/^```([\w+-]*)[ \t]*\n([\s\S]*?)\n```$/)
    if (fenced) {
      type = 'code'
      code = { language: fenced[1] || 'text', code: fenced[2] }
      content = ''
    } else if (markdownMode.value) {
      type = 'markdown'
    }
  }

  const mentions = collectMentions(content)
  sending.value = true
  stopTyping()
  try {
    await store.dispatch('chat/sendMessage', {
      type,
      content,
      code,
      attachment: attachment.value,
      mentions
    })
    text.value = ''
    attachment.value = null
    markdownMode.value = false
    mentionOpen.value = false
  } catch (error) {
    ElMessage.error(error.message || '发送失败')
  } finally {
    sending.value = false
  }
}

async function sendSticker(sticker) {
  try {
    await store.dispatch('chat/sendMessage', { type: 'sticker', content: sticker })
  } catch (error) {
    ElMessage.error(error.message || '发送失败')
  }
}

function openPoll() {
  pollQuestion.value = ''
  pollOptions.value = ['', '']
  pollOpen.value = true
}

async function sendPoll() {
  const question = pollQuestion.value.trim()
  const options = pollOptions.value.map((option) => option.trim()).filter(Boolean)
  if (!question) {
    ElMessage.warning('请填写投票问题')
    return
  }
  if (options.length < 2) {
    ElMessage.warning('至少需要两个选项')
    return
  }
  pollSending.value = true
  try {
    await store.dispatch('chat/sendMessage', {
      type: 'poll',
      content: '',
      poll: { question, options, multiple: false }
    })
    pollOpen.value = false
  } catch (error) {
    ElMessage.error(error.message || '发布投票失败')
  } finally {
    pollSending.value = false
  }
}

async function upload(file) {
  if (!file) return
  if (file.size > 10 * 1024 * 1024) {
    ElMessage.warning('附件大小不能超过 10 MB')
    return
  }
  uploading.value = true
  try {
    attachment.value = await store.dispatch('chat/uploadFile', file)
  } catch (error) {
    ElMessage.error(error.message || '上传失败')
  } finally {
    uploading.value = false
  }
}

function onPickImage(event) {
  const file = event.target.files?.[0]
  event.target.value = ''
  upload(file)
}

function onPickFile(event) {
  const file = event.target.files?.[0]
  event.target.value = ''
  upload(file)
}

function onDrop(event) {
  dragging.value = false
  const file = event.dataTransfer?.files?.[0]
  upload(file)
}
</script>

<style scoped>
.composer {
  flex-shrink: 0;
  background: rgba(255, 255, 255, 0.74);
  backdrop-filter: blur(20px) saturate(1.04);
  border-top: 1px solid var(--chat-border);
}

.reply-bar,
.attachment {
  display: flex;
  align-items: center;
  gap: 10px;
  margin: 8px 28px 0;
  padding: 8px 10px;
  background: #f4f7f6;
  border: 1px solid var(--chat-border);
  border-radius: 10px;
}

.reply-bar__line {
  width: 3px;
  align-self: stretch;
  border-radius: 3px;
  background: var(--chat-accent-line);
  flex-shrink: 0;
}

.reply-bar__body {
  min-width: 0;
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.reply-bar__label {
  font-size: 11px;
  color: var(--chat-text-2);
}

.reply-bar__label b {
  color: var(--chat-accent);
  font-weight: 600;
}

.reply-bar__text {
  margin: 0;
  font-size: 12px;
  color: var(--chat-text-3);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.reply-bar__close,
.attachment__close {
  width: 24px;
  height: 24px;
  flex-shrink: 0;
  border: none;
  background: transparent;
  border-radius: 6px;
  color: var(--chat-text-3);
  display: grid;
  place-items: center;
  font-size: 13px;
}

.reply-bar__close:hover,
.attachment__close:hover {
  background: #eaf1ef;
  color: var(--chat-text-2);
}

.attachment__thumb {
  width: 42px;
  height: 42px;
  border-radius: 8px;
  overflow: hidden;
  flex-shrink: 0;
  background: #eef3f1;
}

.attachment__thumb img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.attachment__icon {
  width: 42px;
  height: 42px;
  flex-shrink: 0;
  border-radius: 9px;
  display: grid;
  place-items: center;
  font-size: 19px;
  color: var(--chat-accent);
  background: var(--chat-accent-soft);
}

.attachment__info {
  display: flex;
  flex-direction: column;
  gap: 3px;
  min-width: 0;
  flex: 1;
}

.attachment__info strong {
  font-size: 12.5px;
  font-weight: 600;
  color: var(--chat-text);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.attachment__info span {
  font-size: 10.5px;
  color: var(--chat-text-3);
}

.composer__box {
  position: relative;
  display: flex;
  flex-direction: column;
  padding: 13px 28px 6px;
  background: transparent;
}

.composer__box.is-dragging {
  background: #f6fbf9;
}

.composer__box :deep(.el-textarea__inner) {
  padding: 0;
  min-height: 64px;
  font-size: 14px;
  line-height: 1.55;
}

.composer__footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  min-height: 48px;
  padding: 4px 28px 12px 23px;
}

.tools {
  display: flex;
  align-items: center;
  gap: 2px;
  flex: 1;
  min-width: 0;
}

.tool {
  width: 28px;
  height: 28px;
  border: none;
  background: transparent;
  border-radius: 7px;
  color: #8a948f;
  display: grid;
  place-items: center;
  font-size: 19px;
  transition: background 0.12s ease, color 0.12s ease, transform 0.12s ease;
}

.tool:hover:not(:disabled) {
  background: #f3f7f6;
  color: var(--chat-accent);
}

.tool:disabled {
  opacity: 0.45;
  cursor: default;
}

.tool.is-active {
  color: var(--chat-accent);
  background: var(--chat-accent-soft);
}

.mention-pop {
  position: absolute;
  left: 28px;
  right: 28px;
  bottom: calc(100% + 8px);
  padding: 6px;
  background: #fff;
  border: 1px solid var(--chat-border);
  border-radius: 12px;
  box-shadow: 0 14px 34px rgba(24, 42, 36, 0.14);
  z-index: 6;
  max-height: 220px;
  overflow-y: auto;
}

.mention-pop__title {
  padding: 3px 8px 6px;
  font-size: 10.5px;
  font-weight: 600;
  letter-spacing: 0.06em;
  color: var(--chat-text-3);
}

.mention-pop__item {
  display: flex;
  align-items: center;
  gap: 8px;
  width: 100%;
  padding: 5px 8px;
  border: none;
  border-radius: 8px;
  background: transparent;
  font-size: 12.5px;
  color: var(--chat-text);
  text-align: left;
}

.mention-pop__item:hover,
.mention-pop__item.is-active {
  background: var(--chat-accent-soft);
}

.mention-pop__item em {
  margin-left: auto;
  font-style: normal;
  font-size: 9px;
  color: var(--chat-text-2);
  background: #eef2f1;
  border-radius: 4px;
  padding: 1px 4px;
}

.sticker-packs {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.sticker-pack__title {
  display: block;
  margin-bottom: 5px;
  font-size: 10.5px;
  font-weight: 600;
  color: var(--chat-text-3);
  letter-spacing: 0.04em;
}

.sticker-grid {
  display: grid;
  grid-template-columns: repeat(8, 1fr);
  gap: 2px;
}

.sticker-grid__item {
  width: 34px;
  height: 34px;
  border: none;
  border-radius: 8px;
  background: transparent;
  font-size: 23px;
  line-height: 1;
  display: grid;
  place-items: center;
  transition: background 0.12s ease, transform 0.12s ease;
}

.sticker-grid__item:hover {
  background: var(--chat-accent-soft);
  transform: scale(1.08);
}

.poll-field {
  display: flex;
  flex-direction: column;
  gap: 7px;
  margin-bottom: 16px;
}

.poll-field > span {
  font-size: 12px;
  font-weight: 600;
  color: var(--chat-text-2);
}

.poll-option-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.poll-option-row {
  display: flex;
  align-items: center;
  gap: 7px;
}

.poll-option-remove {
  width: 26px;
  height: 26px;
  flex-shrink: 0;
  border: none;
  border-radius: 7px;
  background: #f4f7f6;
  color: #93a09c;
  display: grid;
  place-items: center;
}

.poll-option-remove:hover {
  background: #ffe8ee;
  color: var(--chat-red);
}

.poll-option-add {
  align-self: flex-start;
  border: 1px dashed var(--chat-border-strong);
  border-radius: 8px;
  background: transparent;
  color: var(--chat-accent);
  font-size: 12px;
  padding: 6px 12px;
}

.poll-option-add:hover {
  border-color: var(--chat-accent-line);
  background: #f6fbf9;
}

.tools__hint {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  margin-left: auto;
  padding-left: 8px;
  font-size: 11px;
  color: #a3aeab;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.send {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 4px;
  width: 76px;
  height: 32px;
  flex-shrink: 0;
  border: none;
  border-radius: 8px;
  background: var(--chat-accent);
  color: #fff;
  font-size: 12px;
  font-weight: 600;
  letter-spacing: 0.02em;
  transition: background 0.15s ease, opacity 0.15s ease, transform 0.12s ease;
}

.send:hover:not(:disabled) {
  background: #0c655e;
}

.send:active:not(:disabled) {
  transform: scale(0.97);
}

.send:disabled {
  opacity: 0.45;
  cursor: default;
}

.send__plane {
  font-size: 13px;
}

.drop-mask {
  position: absolute;
  inset: 6px 20px;
  border-radius: 12px;
  background: rgba(246, 251, 249, 0.94);
  border: 1.5px dashed var(--chat-accent-line);
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 6px;
  color: var(--chat-accent);
  font-size: 12px;
  z-index: 2;
}

.drop-mask .el-icon {
  font-size: 22px;
}

.slide-up-enter-active,
.slide-up-leave-active {
  transition: opacity 0.18s ease, transform 0.18s ease;
}

.slide-up-enter-from,
.slide-up-leave-to {
  opacity: 0;
  transform: translateY(4px);
}

@media (max-width: 900px) {
  .composer__box {
    padding: 10px 14px 4px;
  }

  .composer__box :deep(.el-textarea__inner) {
    min-height: 40px;
  }

  .composer__footer {
    padding: 2px 14px 10px 9px;
    min-height: 44px;
  }

  .reply-bar,
  .attachment {
    margin: 8px 14px 0;
  }

  .tools__hint {
    display: none;
  }

  .mention-pop {
    left: 14px;
    right: 14px;
  }

  .drop-mask {
    inset: 6px 10px;
  }
}
</style>
