<template>
  <el-dialog v-model="visible" width="480px" append-to-body class="share-dialog" :show-close="false">
    <template #header>
      <div class="share-head">
        <div class="share-head__title">
          <el-icon><Share /></el-icon>
          <h2>分享卡片</h2>
        </div>
        <button type="button" class="share-head__close" aria-label="关闭" @click="visible = false">
          <el-icon><Close /></el-icon>
        </button>
      </div>
    </template>
    <div ref="cardRef" class="share-card">
      <div class="share-card__glow" />
      <header class="share-card__head">
        <span class="share-card__brand">Vates Chat</span>
        <span class="share-card__room">{{ roomName }}</span>
      </header>
      <div class="share-card__body">
        <div class="share-card__sender">
          <el-avatar shape="square" :size="34" :src="message.sender?.avatar" />
          <div>
            <strong>{{ message.sender?.name }}</strong>
            <span>{{ formatTime(message.createdAt) }}</span>
          </div>
        </div>
        <p class="share-card__text">{{ text }}</p>
        <div v-if="message.type === 'poll' && message.poll" class="share-card__poll">
          {{ message.poll.question }} · {{ message.poll.total }} 人已投
        </div>
      </div>
      <footer class="share-card__foot">
        <span>来自 Vates 博客团队聊天室</span>
        <span>{{ dateLabel }}</span>
      </footer>
    </div>

    <template #footer>
      <div class="share-actions">
        <el-button round @click="copyText">复制文字</el-button>
        <el-button round @click="copyLink">复制链接</el-button>
        <el-button type="primary" round @click="download">下载图片</el-button>
      </div>
    </template>
  </el-dialog>
</template>

<script setup>
import { computed, ref } from 'vue'
import { useStore } from 'vuex'
import { ElMessage } from 'element-plus'
import { formatTime } from '@/utils/time'
import { messagePreview } from '@/utils/message'

const props = defineProps({
  modelValue: { type: Boolean, default: false },
  message: { type: Object, required: true }
})

const emit = defineEmits(['update:modelValue'])

const store = useStore()
const cardRef = ref(null)

const visible = computed({
  get: () => props.modelValue,
  set: (value) => emit('update:modelValue', value)
})

const roomName = computed(() => store.getters['chat/activeRoom']?.name || '聊天室')
const text = computed(() => {
  const message = props.message
  if (message.type === 'text' || message.type === 'markdown') return message.content
  return messagePreview(message)
})
const dateLabel = computed(() => {
  const date = new Date(props.message.createdAt)
  return `${date.getFullYear()}/${date.getMonth() + 1}/${date.getDate()}`
})

function linkOf() {
  const base = `${location.origin}${location.pathname}`
  return `${base}#message-${props.message.id}`
}

async function copyText() {
  const content = `${props.message.sender?.name}：${text.value}\n—— ${roomName.value} · ${formatTime(
    props.message.createdAt
  )}`
  await copy(content)
}

async function copyLink() {
  await copy(linkOf())
}

async function copy(value) {
  try {
    await navigator.clipboard.writeText(value)
    ElMessage.success('已复制')
  } catch {
    ElMessage.warning('复制失败，请手动选择文本')
  }
}

/** 用 Canvas 生成一张纯文本分享卡片，避免引入额外截图依赖 */
function download() {
  const width = 720
  const padding = 44
  const lines = wrapText(text.value, width - padding * 2, '24px sans-serif')
  const height = 300 + lines.length * 38
  const canvas = document.createElement('canvas')
  canvas.width = width
  canvas.height = height
  const ctx = canvas.getContext('2d')

  const gradient = ctx.createLinearGradient(0, 0, width, height)
  gradient.addColorStop(0, '#e6f2ee')
  gradient.addColorStop(0.55, '#ffffff')
  gradient.addColorStop(1, '#eef7e9')
  ctx.fillStyle = gradient
  ctx.fillRect(0, 0, width, height)

  ctx.fillStyle = '#0f766e'
  ctx.fillRect(0, 0, width, 6)

  ctx.fillStyle = '#1e2432'
  ctx.font = '700 27px -apple-system, "PingFang SC", "Microsoft YaHei", sans-serif'
  ctx.fillText('Vates Chat', padding, 72)

  ctx.fillStyle = '#98a1b4'
  ctx.font = '15px -apple-system, "PingFang SC", "Microsoft YaHei", sans-serif'
  ctx.fillText(`${roomName.value} · ${dateLabel.value} ${formatTime(props.message.createdAt)}`, padding, 102)

  ctx.fillStyle = '#5c6579'
  ctx.font = '600 17px -apple-system, "PingFang SC", "Microsoft YaHei", sans-serif'
  ctx.fillText(props.message.sender?.name || '成员', padding, 152)

  ctx.fillStyle = '#262d3d'
  ctx.font = '22px -apple-system, "PingFang SC", "Microsoft YaHei", sans-serif'
  lines.forEach((line, index) => {
    ctx.fillText(line, padding, 204 + index * 38)
  })

  ctx.fillStyle = '#b0b7c7'
  ctx.font = '14px -apple-system, "PingFang SC", "Microsoft YaHei", sans-serif'
  ctx.fillText('来自 Vates 博客团队聊天室', padding, height - 38)

  const link = document.createElement('a')
  link.download = `vates-chat-${props.message.id}.png`
  link.href = canvas.toDataURL('image/png')
  link.click()
  ElMessage.success('分享卡片已生成')
}

function wrapText(value, maxWidth, font) {
  const canvas = document.createElement('canvas')
  const ctx = canvas.getContext('2d')
  ctx.font = font
  const result = []
  let line = ''
  for (const char of String(value || '')) {
    if (char === '\n') {
      result.push(line)
      line = ''
      continue
    }
    if (ctx.measureText(line + char).width > maxWidth) {
      result.push(line)
      line = char
    } else {
      line += char
    }
  }
  if (line) result.push(line)
  const limited = result.slice(0, 12)
  if (result.length > 12) {
    limited[11] = `${limited[11].slice(0, -1)}…`
  }
  return limited.length ? limited : ['']
}
</script>

<style scoped>
.share-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
}

.share-head__title {
  display: flex;
  align-items: center;
  gap: 8px;
}

.share-head__title .el-icon {
  font-size: 17px;
  color: var(--chat-accent);
}

.share-head__title h2 {
  margin: 0;
  font-size: 15px;
  font-weight: 650;
  color: var(--chat-text);
}

.share-head__close {
  width: 28px;
  height: 28px;
  display: grid;
  place-items: center;
  border: none;
  border-radius: 8px;
  background: transparent;
  color: var(--chat-text-3);
}

.share-head__close:hover {
  background: #f1f4f3;
}

.share-card {
  position: relative;
  overflow: hidden;
  padding: 20px 22px 16px;
  border-radius: 16px;
  background:
    radial-gradient(320px 180px at 8% 4%, #e6f2ee 0%, transparent 70%),
    radial-gradient(260px 160px at 96% 96%, #eef7e9 0%, transparent 72%),
    #fff;
  border: 1px solid var(--chat-border);
}

.share-card__glow {
  position: absolute;
  inset: 0 0 auto;
  height: 4px;
  background: linear-gradient(90deg, #12968c, #2fae9c, #7ec9a6);
}

.share-card__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 16px;
}

.share-card__brand {
  font-size: 15px;
  font-weight: 700;
  letter-spacing: 0.01em;
}

.share-card__room {
  font-size: 11px;
  color: #8b94a8;
  background: #f4f5fb;
  border-radius: 999px;
  padding: 3px 10px;
}

.share-card__sender {
  display: flex;
  align-items: center;
  gap: 9px;
  margin-bottom: 10px;
}

.share-card__sender :deep(.el-avatar) {
  border-radius: 10px;
}

.share-card__sender div {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.share-card__sender strong {
  font-size: 12.5px;
  font-weight: 600;
  color: #333a4a;
}

.share-card__sender span {
  font-size: 10.5px;
  color: #a2aabc;
}

.share-card__text {
  margin: 0;
  font-size: 13px;
  line-height: 1.75;
  color: #2c3344;
  white-space: pre-wrap;
  word-break: break-word;
}

.share-card__poll {
  margin-top: 9px;
  font-size: 11.5px;
  color: #0f766e;
  background: #f3f2ff;
  border-radius: 8px;
  padding: 6px 10px;
}

.share-card__foot {
  display: flex;
  justify-content: space-between;
  margin-top: 16px;
  padding-top: 11px;
  border-top: 1px dashed #eceef6;
  font-size: 10px;
  color: #b0b7c7;
}

.share-actions {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
}
</style>
