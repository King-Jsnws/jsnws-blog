<template>
  <article
    class="message"
    :class="{
      'is-self': isSelf,
      'is-compact': compact,
      'is-revoked': message.revoked,
      'is-highlight': highlighted
    }"
    :data-message-id="message.id"
  >
    <div class="gutter">
      <el-avatar
        v-if="!compact"
        shape="square"
        :size="38"
        :src="message.sender.avatar"
        class="gutter__avatar"
        @click="$emit('member', message.sender.id)"
      />
      <span v-else class="gutter__time">{{ formatTime(message.createdAt) }}</span>
    </div>

    <div class="body">
      <div v-if="!compact" class="meta">
        <span class="meta__name" @click="$emit('member', message.sender.id)">{{ message.sender.name }}</span>
        <span v-if="isSelf" class="tag tag--self">我</span>
        <span v-else-if="roleTag" class="tag" :class="`tag--${message.sender.role}`">{{ roleTag }}</span>
        <span v-if="message.pinned" class="tag tag--pin"><el-icon><Top /></el-icon>置顶</span>
        <time class="meta__time">{{ formatTime(message.createdAt) }}</time>
      </div>

      <div v-if="message.revoked" class="revoked-line">
        <el-icon><RefreshLeft /></el-icon>
        <span>{{ isSelf ? '你' : message.sender.name }} 撤回了一条消息</span>
      </div>

      <template v-else>
        <div v-if="message.replyTo" class="reply" @click="$emit('jump', message.replyTo.id)">
          <span class="reply__bar" />
          <span class="reply__name">{{ message.replyTo.senderName }}</span>
          <span class="reply__text">{{ message.replyTo.summary }}</span>
        </div>

        <div v-if="message.type === 'text'" class="bubble bubble--text" v-html="contentHtml"></div>

        <div v-else-if="message.type === 'sticker'" class="sticker" :title="message.content">
          {{ message.content }}
        </div>

        <PollCard
          v-else-if="message.type === 'poll' && message.poll"
          class="poll"
          :poll="message.poll"
          @vote="vote"
        />

        <div
          v-else-if="message.type === 'markdown'"
          class="bubble bubble--markdown md-content"
          @click="onMarkdownClick"
          v-html="markdownHtml"
        ></div>

        <div v-else-if="message.type === 'code'" class="code-wrap">
          <p v-if="message.content" class="bubble bubble--text code-caption">{{ message.content }}</p>
          <CodeBlock :code="message.code" />
        </div>

        <div v-else-if="message.type === 'image'" class="image-wrap">
          <p v-if="message.content" class="bubble bubble--text">{{ message.content }}</p>
          <el-image
            class="image"
            :src="message.attachment?.url"
            :preview-src-list="[message.attachment?.url]"
            :initial-index="0"
            fit="cover"
            preview-teleported
            hide-on-click-modal
            :z-index="3000"
          >
            <template #placeholder>
              <div class="image__placeholder">
                <el-icon><Picture /></el-icon>
              </div>
            </template>
          </el-image>
          <div class="image__meta">
            <span>{{ message.attachment?.name }}</span>
            <span>{{ formatFileSize(message.attachment?.size) }}</span>
          </div>
        </div>

        <div v-else-if="message.type === 'file'" class="file-wrap">
          <p v-if="message.content" class="bubble bubble--text">{{ message.content }}</p>
          <div class="file-card">
            <div class="file-card__icon">
              <el-icon><Document /></el-icon>
            </div>
            <div class="file-card__info">
              <strong>{{ message.attachment?.name }}</strong>
              <span>{{ formatFileSize(message.attachment?.size) }} · {{ message.attachment?.mime }}</span>
            </div>
            <a
              class="file-card__action"
              :href="message.attachment?.url"
              :download="message.attachment?.name"
              title="下载文件"
            >
              <el-icon><Download /></el-icon>
            </a>
          </div>
        </div>

        <div v-else-if="message.type === 'share' && message.share" class="share-msg">
          <a
            class="share-msg__card"
            :href="message.share.url || '#'"
            target="_blank"
            rel="noopener noreferrer"
          >
            <span class="share-msg__cover" :class="`share-msg__cover--${message.share.kind}`">
              <img v-if="message.share.cover" :src="message.share.cover" alt="" />
              <el-icon v-else>
                <Document v-if="message.share.kind === 'article'" />
                <ChatDotRound v-else-if="message.share.kind === 'note'" />
                <Link v-else />
              </el-icon>
            </span>
            <span class="share-msg__body">
              <span class="share-msg__kind">{{ shareKindLabel(message.share.kind) }}</span>
              <strong>{{ message.share.title }}</strong>
              <p v-if="message.share.summary">{{ message.share.summary }}</p>
              <span class="share-msg__meta">
                <em>{{ message.share.author }}</em>
                <em v-if="message.share.meta">{{ message.share.meta }}</em>
              </span>
            </span>
            <span class="share-msg__arrow">↗</span>
          </a>
        </div>

        <div v-if="reactions.length || message.status === 'sending' || message.status === 'failed'" class="footer">
          <button
            v-for="reaction in reactions"
            :key="reaction.emoji"
            type="button"
            class="reaction"
            :class="{ 'is-mine': reaction.mine }"
            :title="reaction.names"
            @click="$emit('react', reaction.emoji)"
          >
            <span class="reaction__emoji">{{ reaction.emoji }}</span>
            <span class="reaction__count">{{ reaction.count }}</span>
          </button>

          <span v-if="message.status === 'sending'" class="status">
            <el-icon class="is-loading"><Loading /></el-icon> 发送中
          </span>
          <button
            v-else-if="message.status === 'failed'"
            type="button"
            class="status status--error"
            :title="message.failReason"
            @click="$emit('retry', message)"
          >
            发送失败，点击重试
          </button>
        </div>

        <button
          v-if="message.threadCount"
          type="button"
          class="thread-link"
          @click="$emit('thread', message)"
        >
          <el-icon><ChatLineRound /></el-icon>
          <span>{{ message.threadCount }} 条话题回复</span>
        </button>
      </template>

      <div class="actions" v-if="!message.revoked">
        <el-tooltip content="回复" placement="top" :show-after="300">
          <button type="button" class="actions__btn" aria-label="回复" @click="$emit('reply', message)">
            <el-icon><ChatLineSquare /></el-icon>
          </button>
        </el-tooltip>

        <el-tooltip v-if="!hideThread" content="在话题中回复" placement="top" :show-after="300">
          <button type="button" class="actions__btn" aria-label="话题回复" @click="openThread">
            <el-icon><ChatLineRound /></el-icon>
          </button>
        </el-tooltip>

        <el-tooltip content="分享卡片" placement="top" :show-after="300">
          <button type="button" class="actions__btn" aria-label="分享卡片" @click="shareVisible = true">
            <el-icon><Share /></el-icon>
          </button>
        </el-tooltip>

        <el-tooltip v-if="canPin" :content="message.pinned ? '取消置顶' : '置顶消息'" placement="top" :show-after="300">
          <button type="button" class="actions__btn" :class="{ 'is-active': message.pinned }" aria-label="置顶" @click="togglePin">
            <el-icon><Top /></el-icon>
          </button>
        </el-tooltip>

        <el-popover
          ref="popoverRef"
          placement="bottom-end"
          :width="252"
          trigger="click"
          popper-class="emoji-popover"
          :show-arrow="false"
          :offset="6"
        >
          <template #reference>
            <button type="button" class="actions__btn" title="添加回应" aria-label="添加回应">
              <el-icon><Star /></el-icon>
            </button>
          </template>
          <EmojiPicker :emojis="REACTION_EMOJIS" title="添加回应" @select="onReact" />
        </el-popover>

        <el-tooltip
          v-if="canRevoke"
          :content="isSelf ? '撤回（2 分钟内）' : '管理员撤回'"
          placement="top"
          :show-after="300"
        >
          <button type="button" class="actions__btn" aria-label="撤回" @click="$emit('revoke', message)">
            <el-icon><RefreshLeft /></el-icon>
          </button>
        </el-tooltip>
      </div>
    </div>

    <ShareCardDialog v-model="shareVisible" :message="message" />
  </article>
</template>

<script setup>
import { computed, ref } from 'vue'
import { useStore } from 'vuex'
import { ElMessage } from 'element-plus'
import CodeBlock from './CodeBlock.vue'
import EmojiPicker from './EmojiPicker.vue'
import PollCard from './PollCard.vue'
import ShareCardDialog from './ShareCardDialog.vue'
import { formatTime, formatFileSize, minutesBetween } from '@/utils/time'
import { isSameDay, ROLE_LABELS } from '@/utils/message'
import { renderMarkdown } from '@/utils/markdown'

const REACTION_EMOJIS = ['👍', '❤️', '😂', '🎉', '👀', '🚀']

const props = defineProps({
  message: { type: Object, required: true },
  previous: { type: Object, default: null },
  highlighted: { type: Boolean, default: false },
  hideThread: { type: Boolean, default: false }
})

const emit = defineEmits(['reply', 'react', 'revoke', 'jump', 'retry', 'member', 'thread'])

const store = useStore()
const popoverRef = ref(null)
const shareVisible = ref(false)

const self = computed(() => store.state.chat.self)
const members = computed(() => store.getters['chat/activeMembers'])
const isSelf = computed(() => props.message.sender.id === self.value.id)

const compact = computed(() => {
  const previous = props.previous
  if (!previous || previous.revoked || props.message.revoked) return false
  if (previous.sender.id !== props.message.sender.id) return false
  if (props.message.replyTo) return false
  return (
    isSameDay(previous.createdAt, props.message.createdAt) &&
    minutesBetween(previous.createdAt, props.message.createdAt) < 5
  )
})

const roleTag = computed(() => {
  const role = props.message.sender.role
  return role === 'member' ? '' : ROLE_LABELS[role] || ''
})

const markdownHtml = computed(() =>
  props.message.type === 'markdown' ? renderMarkdown(props.message.content) : ''
)

const mentionNames = computed(() => new Set(members.value.map((member) => member.name)))
const selfName = computed(() => self.value.name)

/** 纯文本消息：转义后高亮 @昵称，自己被 @ 时换成强调色 */
const contentHtml = computed(() => {
  const raw = props.message.content || ''
  const escaped = raw
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
  return escaped.replace(/@([^\s@]{1,24})/g, (all, name) => {
    if (!mentionNames.value.has(name)) return all
    const me = name === selfName.value
    return `<span class="mention${me ? ' mention--me' : ''}">@${name}</span>`
  })
})

const canPin = computed(() => store.getters['chat/canPin'])

const memberNames = computed(() => new Map(members.value.map((member) => [member.id, member.name])))

const reactions = computed(() =>
  (props.message.reactions || [])
    .filter((reaction) => reaction.userIds?.length)
    .map((reaction) => ({
      emoji: reaction.emoji,
      count: reaction.userIds.length,
      mine: reaction.userIds.includes(self.value.id),
      names: reaction.userIds
        .map((id) => (id === self.value.id ? '你' : memberNames.value.get(id) || '成员'))
        .join('、')
    }))
)

const canRevoke = computed(() => {
  const message = props.message
  if (message.revoked || message.status === 'sending') return false
  if (canPin.value) return true
  return isSelf.value && Date.now() - new Date(message.createdAt).getTime() < 2 * 60 * 1000
})

function onReact(emoji) {
  emit('react', emoji)
  popoverRef.value?.hide()
}

function openThread() {
  emit('thread', props.message)
}

function shareKindLabel(kind) {
  if (kind === 'note') return '说说'
  if (kind === 'link') return '友链'
  return '博客文章'
}

async function togglePin() {
  const next = !props.message.pinned
  try {
    await store.dispatch('chat/togglePin', { message: props.message, pinned: next })
    ElMessage.success(next ? '已置顶' : '已取消置顶')
  } catch (error) {
    ElMessage.error(error.message || '操作失败')
  }
}

async function vote(index) {
  try {
    await store.dispatch('chat/votePoll', { messageId: props.message.id, optionIndex: index })
  } catch (error) {
    ElMessage.error(error.message || '投票失败')
  }
}

async function onMarkdownClick(event) {
  const button = event.target.closest('.md-code__copy')
  if (!button) return
  const code = button.closest('.md-code')?.querySelector('code')?.innerText || ''
  try {
    await navigator.clipboard.writeText(code)
  } catch {
    return
  }
  button.textContent = '已复制'
  ElMessage.success('代码已复制')
  setTimeout(() => {
    button.textContent = '复制'
  }, 1500)
}
</script>

<style scoped>
.message {
  position: relative;
  display: flex;
  gap: 11px;
  padding: 6px 22px;
  border-radius: 14px;
  transition: background 0.15s ease;
}

.message:hover {
  background: rgba(246, 247, 252, 0.9);
}

.message.is-compact {
  padding-top: 2px;
  padding-bottom: 2px;
}

.message.is-highlight {
  animation: message-flash 1.8s ease;
}

@keyframes message-flash {
  0%,
  100% {
    background: transparent;
  }
  18%,
  55% {
    background: #fff7d6;
  }
}

.gutter {
  width: 38px;
  flex-shrink: 0;
  display: flex;
  justify-content: center;
  padding-top: 2px;
}

.gutter__avatar {
  border-radius: 11px;
  box-shadow: 0 2px 6px rgba(30, 36, 50, 0.08);
}

.gutter__time {
  width: 38px;
  text-align: center;
  font-size: 10px;
  color: #b3bacb;
  opacity: 0;
  transition: opacity 0.15s ease;
  line-height: 28px;
}

.message:hover .gutter__time {
  opacity: 1;
}

.body {
  min-width: 0;
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  gap: 4px;
}

.meta {
  display: flex;
  align-items: center;
  gap: 7px;
  min-height: 20px;
}

.meta__name {
  font-size: 13px;
  font-weight: 600;
  color: #333a4a;
}

.is-self .meta__name {
  color: #4338ca;
}

.meta__time {
  font-size: 10.5px;
  color: #a7aec0;
  margin-left: 1px;
}

.tag {
  font-size: 9.5px;
  font-weight: 600;
  line-height: 1;
  padding: 3px 5px;
  border-radius: 5px;
  letter-spacing: 0.02em;
}

.tag--owner {
  color: #b45309;
  background: #fef3c7;
  border: 1px solid #fde68a;
}

.tag--admin {
  color: #1d4ed8;
  background: #e0ecff;
  border: 1px solid #c7ddff;
}

.tag--self {
  color: #6d5ce0;
  background: #eeebff;
  border: 1px solid #ded8ff;
}

.tag--pin {
  display: inline-flex;
  align-items: center;
  gap: 2px;
  color: #b45309;
  background: #fffbeb;
  border: 1px solid #fde68a;
}

.tag--pin .el-icon {
  font-size: 9px;
}

.meta__name {
  cursor: pointer;
}

.meta__name:hover {
  color: var(--chat-accent);
}

.gutter__avatar {
  cursor: pointer;
}

.mention {
  color: #4f46e5;
  background: #eef2ff;
  border-radius: 4px;
  padding: 0 2px;
  font-weight: 500;
}

.mention--me {
  color: #b45309;
  background: #fff7e0;
  box-shadow: inset 0 0 0 1px #fde68a;
}

.sticker {
  font-size: 62px;
  line-height: 1.05;
  filter: drop-shadow(0 6px 12px rgba(30, 36, 50, 0.14));
  user-select: none;
}

.poll {
  margin-top: 1px;
}

.thread-link {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  margin-top: 2px;
  padding: 2px 8px 2px 2px;
  border: none;
  background: transparent;
  font-size: 11px;
  font-weight: 500;
  color: #6d5ce0;
  border-radius: 6px;
}

.thread-link:hover {
  background: #f3f2ff;
}

.thread-link .el-icon {
  font-size: 12px;
}

.actions__btn.is-active {
  color: #b45309;
  background: #fff7e0;
}

.bubble {
  max-width: min(680px, 100%);
  font-size: 14px;
  line-height: 1.7;
  word-break: break-word;
}

.bubble--text {
  padding: 8px 13px;
  background: #f4f5fa;
  border-radius: 4px 13px 13px 13px;
  white-space: pre-wrap;
  color: #262d3d;
}

.is-self .bubble--text {
  background: linear-gradient(135deg, #eef2ff, #f5f1ff);
  border: 1px solid #e4e5fb;
}

.bubble--markdown {
  padding: 11px 15px;
  background: #fff;
  border: 1px solid #e9ebf4;
  border-radius: 4px 13px 13px 13px;
  box-shadow: 0 2px 10px rgba(30, 36, 50, 0.035);
}

.is-compact .bubble--text {
  border-radius: 4px 13px 13px 13px;
}

.reply {
  display: flex;
  align-items: center;
  gap: 7px;
  max-width: min(660px, 100%);
  padding: 4px 9px 4px 0;
  font-size: 11.5px;
  color: #7c8599;
  background: #f7f8fc;
  border-radius: 8px;
  cursor: pointer;
  overflow: hidden;
  transition: background 0.15s ease;
}

.reply:hover {
  background: #eef1fa;
}

.reply__bar {
  width: 3px;
  height: 24px;
  border-radius: 2px;
  background: #a5b4fc;
  flex-shrink: 0;
}

.reply__name {
  font-weight: 600;
  color: #5560a8;
  flex-shrink: 0;
}

.reply__text {
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  color: #8a93a8;
}

.code-wrap {
  max-width: min(680px, 100%);
  display: flex;
  flex-direction: column;
  gap: 5px;
}

.code-caption {
  margin: 0;
}

.revoked-line {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 4px 10px;
  font-size: 11.5px;
  color: #9aa2b4;
  background: #f7f8fc;
  border: 1px dashed #e3e6f0;
  border-radius: 8px;
}

.revoked-line .el-icon {
  font-size: 12px;
}

.image-wrap {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  gap: 5px;
  max-width: min(360px, 100%);
}

.image {
  display: block;
  max-width: 320px;
  max-height: 260px;
  border-radius: 12px;
  border: 1px solid #e9ebf4;
  cursor: zoom-in;
  overflow: hidden;
  background: #f2f4f9;
}

.image :deep(img) {
  display: block;
  max-height: 260px;
  object-fit: cover;
}

.image__placeholder {
  width: 220px;
  height: 140px;
  display: grid;
  place-items: center;
  color: #b6bdcd;
  font-size: 22px;
}

.image__meta {
  display: flex;
  gap: 8px;
  font-size: 10.5px;
  color: #a4acbe;
}

.file-wrap {
  display: flex;
  flex-direction: column;
  gap: 5px;
  max-width: min(420px, 100%);
}

.file-card {
  display: flex;
  align-items: center;
  gap: 11px;
  width: 320px;
  max-width: 100%;
  padding: 10px 11px;
  background: #fff;
  border: 1px solid #e7eaf3;
  border-radius: 12px;
  box-shadow: 0 2px 10px rgba(30, 36, 50, 0.04);
  transition: border-color 0.15s ease, box-shadow 0.15s ease;
}

.file-card:hover {
  border-color: #d8ddf0;
  box-shadow: 0 4px 14px rgba(30, 36, 50, 0.07);
}

.file-card__icon {
  width: 38px;
  height: 38px;
  flex-shrink: 0;
  border-radius: 10px;
  display: grid;
  place-items: center;
  font-size: 18px;
  color: #4f46e5;
  background: #eef2ff;
}

.file-card__info {
  display: flex;
  flex-direction: column;
  gap: 3px;
  min-width: 0;
  flex: 1;
}

.file-card__info strong {
  font-size: 12.5px;
  font-weight: 600;
  color: #333a4a;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.file-card__info span {
  font-size: 10.5px;
  color: #9aa2b4;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.file-card__action {
  width: 30px;
  height: 30px;
  border-radius: 8px;
  display: grid;
  place-items: center;
  color: #7b849a;
  background: #f4f6fb;
  text-decoration: none;
  transition: background 0.15s ease, color 0.15s ease;
}

.file-card__action:hover {
  background: #eef2ff;
  color: var(--chat-accent);
}

.footer {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 5px;
  margin-top: 1px;
}

.reaction {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  height: 24px;
  padding: 0 8px;
  border: 1px solid #e6e8f0;
  border-radius: 999px;
  background: #fff;
  font-size: 12px;
  color: #5d6679;
  transition: all 0.13s ease;
}

.reaction:hover {
  border-color: #cfd4e6;
  transform: translateY(-1px);
}

.reaction.is-mine {
  background: #eef2ff;
  border-color: #c7d0fc;
  color: #4338ca;
}

.reaction__emoji {
  font-size: 12.5px;
  line-height: 1;
}

.reaction__count {
  font-size: 10.5px;
  font-weight: 600;
}

.status {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  font-size: 10.5px;
  color: #a4acbe;
  background: transparent;
  border: none;
  padding: 0 2px;
}

.status--error {
  color: #e11d48;
  cursor: pointer;
}

.actions {
  position: absolute;
  top: -12px;
  right: 20px;
  display: flex;
  align-items: center;
  gap: 1px;
  padding: 2px;
  background: #fff;
  border: 1px solid #e8eaf2;
  border-radius: 9px;
  box-shadow: 0 6px 18px rgba(24, 32, 56, 0.1);
  opacity: 0;
  transform: translateY(3px);
  pointer-events: none;
  transition: opacity 0.14s ease, transform 0.14s ease;
  z-index: 3;
}

.message:hover .actions,
.actions:focus-within {
  opacity: 1;
  transform: translateY(0);
  pointer-events: auto;
}

.actions__btn {
  width: 26px;
  height: 26px;
  border: none;
  background: transparent;
  border-radius: 6px;
  color: #78829a;
  display: grid;
  place-items: center;
  font-size: 14px;
  transition: background 0.12s ease, color 0.12s ease;
}

.actions__btn:hover {
  background: #f2f4fa;
  color: var(--chat-accent);
}

@media (max-width: 640px) {
  .message {
    padding: 6px 14px;
    gap: 9px;
  }

  .actions {
    right: 12px;
  }

  .file-card {
    width: 100%;
  }

  .image {
    max-width: 100%;
  }
}

/* ---------------- 分享卡片 ---------------- */

.share-msg {
  max-width: 430px;
}

.share-msg__card {
  position: relative;
  display: flex;
  gap: 11px;
  padding: 11px;
  border: 1px solid var(--chat-border);
  border-radius: 14px;
  background: linear-gradient(160deg, #ffffff, #fbfcff);
  text-decoration: none;
  color: inherit;
  box-shadow: 0 5px 16px rgba(30, 36, 50, 0.05);
  transition: border-color 0.15s ease, transform 0.15s ease, box-shadow 0.15s ease;
}

.share-msg__card:hover {
  border-color: rgba(99, 102, 241, 0.32);
  transform: translateY(-1px);
  box-shadow: 0 9px 22px rgba(30, 36, 50, 0.09);
}

.share-msg__cover {
  width: 58px;
  height: 58px;
  flex-shrink: 0;
  border-radius: 11px;
  display: grid;
  place-items: center;
  color: #fff;
  font-size: 22px;
  overflow: hidden;
  background: linear-gradient(135deg, #818cf8, #c084fc);
}

.share-msg__cover--note {
  background: linear-gradient(135deg, #34d399, #0ea5e9);
}

.share-msg__cover--link {
  background: linear-gradient(135deg, #fbbf24, #f97316);
}

.share-msg__cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.share-msg__body {
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 3px;
  padding-right: 18px;
}

.share-msg__kind {
  align-self: flex-start;
  font-size: 9px;
  font-weight: 600;
  color: var(--chat-accent);
  background: var(--chat-accent-soft);
  padding: 1px 6px;
  border-radius: 999px;
}

.share-msg__body strong {
  font-size: 12.5px;
  font-weight: 650;
  color: var(--chat-text);
  line-height: 1.45;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.share-msg__body p {
  margin: 0;
  font-size: 10.5px;
  line-height: 1.55;
  color: var(--chat-text-3);
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.share-msg__meta {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 9.5px;
  color: #a2aabc;
  overflow: hidden;
  white-space: nowrap;
}

.share-msg__meta em {
  font-style: normal;
  overflow: hidden;
  text-overflow: ellipsis;
}

.share-msg__arrow {
  position: absolute;
  top: 8px;
  right: 9px;
  width: 20px;
  height: 20px;
  border-radius: 50%;
  display: grid;
  place-items: center;
  font-size: 10px;
  color: #8f98ab;
  background: #f2f4fa;
}
</style>
