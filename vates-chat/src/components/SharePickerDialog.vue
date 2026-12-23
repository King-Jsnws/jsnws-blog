<template>
  <el-dialog
    v-model="visible"
    width="720px"
    align-center
    class="plain-dialog share-picker-dialog"
    :show-close="false"
    @closed="reset"
  >
    <div class="picker">
      <header class="picker__head">
        <div>
          <h2>分享到聊天室</h2>
          <p>从博客文章、说说与友链里挑一条，发送成卡片。</p>
        </div>
        <button type="button" class="picker__close" aria-label="关闭" @click="visible = false">
          <el-icon><Close /></el-icon>
        </button>
      </header>

      <div class="picker__toolbar">
        <div class="picker__tabs">
          <button
            v-for="tab in tabs"
            :key="tab.key"
            type="button"
            :class="{ 'is-active': type === tab.key }"
            @click="switchType(tab.key)"
          >
            {{ tab.label }}
          </button>
        </div>
        <el-input
          v-model="keyword"
          placeholder="搜索标题、摘要或作者"
          clearable
          class="picker__search"
          @input="onSearch"
        >
          <template #prefix><el-icon><Search /></el-icon></template>
        </el-input>
      </div>

      <div class="picker__body" v-loading="loading">
        <div class="picker__list scroll-thin">
          <p v-if="!items.length && !loading" class="picker__empty">
            没有找到内容，换个关键词试试，或先去博客发布一条。
          </p>
          <button
            v-for="item in items"
            :key="`${item.kind}-${item.refId}`"
            type="button"
            class="share-item"
            :class="{ 'is-active': selected?.refId === item.refId && selected?.kind === item.kind }"
            @click="select(item)"
          >
            <span class="share-item__thumb" :style="thumbStyle(item)">
              <img v-if="item.cover" :src="item.cover" alt="" />
              <el-icon v-else>
                <Document v-if="item.kind === 'article'" />
                <ChatDotRound v-else-if="item.kind === 'note'" />
                <Link v-else />
              </el-icon>
            </span>
            <span class="share-item__meta">
              <strong>{{ item.title }}</strong>
              <span>{{ item.summary || item.meta }}</span>
              <em>{{ item.author }}<template v-if="item.meta"> · {{ item.meta }}</template></em>
            </span>
          </button>
        </div>

        <aside class="picker__preview">
          <span class="picker__preview-label">卡片预览</span>
          <div v-if="selected" class="preview-card" :class="`preview-card--${selected.kind}`">
            <div v-if="selected.cover" class="preview-card__cover" :style="{ backgroundImage: `url(${selected.cover})` }" />
            <div class="preview-card__body">
              <span class="preview-card__kind">{{ kindLabel(selected.kind) }}</span>
              <strong>{{ selected.title }}</strong>
              <p>{{ selected.summary }}</p>
              <div class="preview-card__meta">
                <span>{{ selected.author }}</span>
                <span>{{ selected.meta }}</span>
              </div>
            </div>
            <span class="preview-card__arrow">↗</span>
          </div>
          <div v-else class="preview-empty">
            <el-icon><Share /></el-icon>
            <p>选择左侧内容后在这里预览</p>
          </div>
          <el-button
            type="primary"
            round
            class="picker__send"
            :disabled="!selected"
            :loading="sending"
            @click="send"
          >
            发送到「{{ roomName }}」
          </el-button>
        </aside>
      </div>
    </div>
  </el-dialog>
</template>

<script setup>
import { computed, ref } from 'vue'
import { useStore } from 'vuex'
import { ElMessage } from 'element-plus'

const store = useStore()
const keyword = ref('')
const sending = ref(false)
let searchTimer = null

const visible = computed({
  get: () => store.state.chat.sharePicker.open,
  set: (value) => (value ? null : store.dispatch('chat/closeSharePicker'))
})

const type = computed(() => store.state.chat.sharePicker.type)
const items = computed(() => store.state.chat.sharePicker.items)
const selected = computed(() => store.state.chat.sharePicker.selected)
const loading = computed(() => store.state.chat.sharePicker.loading)
const roomName = computed(() => store.getters['chat/activeRoom']?.name || '当前房间')

const tabs = [
  { key: 'article', label: '博客文章' },
  { key: 'note', label: '说说' },
  { key: 'link', label: '友链' }
]

function switchType(next) {
  if (next === type.value) return
  store.dispatch('chat/loadShareFeed', { type: next, keyword: keyword.value })
}

function onSearch() {
  clearTimeout(searchTimer)
  searchTimer = setTimeout(() => {
    store.dispatch('chat/loadShareFeed', { type: type.value, keyword: keyword.value })
  }, 320)
}

function select(item) {
  store.commit('chat/SET_SHARE_PICKER', { selected: item })
}

function kindLabel(kind) {
  if (kind === 'note') return '说说'
  if (kind === 'link') return '友链'
  return '博客文章'
}

function thumbStyle(item) {
  if (item.cover) return {}
  return {
    background:
      item.kind === 'article'
        ? 'linear-gradient(140deg,#12968c,#0f766e)'
        : item.kind === 'note'
          ? 'linear-gradient(140deg,#38b2a5,#0d9488)'
          : 'linear-gradient(140deg,#8bc9b5,#4d9c8b)'
  }
}

async function send() {
  if (!selected.value) return
  sending.value = true
  try {
    await store.dispatch('chat/sendShare', selected.value)
    ElMessage.success('分享卡片已发送')
    visible.value = false
  } catch (error) {
    ElMessage.error(error.message || '发送失败')
  } finally {
    sending.value = false
  }
}

function reset() {
  keyword.value = ''
  store.commit('chat/SET_SHARE_PICKER', { selected: null })
}
</script>

<style scoped>
.picker {
  padding: 2px;
}

.picker__head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  margin-bottom: 14px;
}

.picker__head h2 {
  margin: 0;
  font-size: 17px;
  font-weight: 650;
}

.picker__head p {
  margin: 5px 0 0;
  font-size: 11.5px;
  color: var(--chat-text-3);
}

.picker__close {
  width: 30px;
  height: 30px;
  border: none;
  border-radius: 9px;
  background: #f4f5fa;
  color: #6b7488;
  display: grid;
  place-items: center;
}

.picker__toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 12px;
}

.picker__tabs {
  display: flex;
  gap: 4px;
  padding: 3px;
  border-radius: 10px;
  background: #f4f5fa;
}

.picker__tabs button {
  border: none;
  background: transparent;
  padding: 5px 12px;
  border-radius: 8px;
  font-size: 11px;
  color: #7a8295;
}

.picker__tabs button.is-active {
  background: #fff;
  color: var(--chat-accent);
  font-weight: 600;
  box-shadow: 0 1px 4px rgba(30, 36, 50, 0.08);
}

.picker__search {
  width: 240px;
}

.picker__search :deep(.el-input__wrapper) {
  border-radius: 10px;
  box-shadow: 0 0 0 1px var(--chat-border) inset;
  background: #fbfbfe;
}

.picker__body {
  display: grid;
  grid-template-columns: minmax(0, 1.35fr) minmax(0, 1fr);
  gap: 14px;
  min-height: 360px;
}

.picker__list {
  max-height: 396px;
  overflow-y: auto;
  padding-right: 4px;
}

.picker__empty {
  margin: 40px 10px;
  font-size: 11.5px;
  color: var(--chat-text-3);
  text-align: center;
  line-height: 1.7;
}

.share-item {
  width: 100%;
  display: flex;
  gap: 10px;
  padding: 9px;
  border: 1px solid transparent;
  border-radius: 12px;
  background: transparent;
  text-align: left;
}

.share-item:hover {
  background: #f7f8fc;
}

.share-item.is-active {
  background: var(--chat-accent-soft);
  border-color: rgba(15, 118, 110, 0.18);
}

.share-item__thumb {
  width: 46px;
  height: 46px;
  flex-shrink: 0;
  border-radius: 11px;
  display: grid;
  place-items: center;
  color: #fff;
  font-size: 18px;
  overflow: hidden;
}

.share-item__thumb img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.share-item__meta {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.share-item__meta strong {
  font-size: 12px;
  font-weight: 600;
  color: var(--chat-text);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.share-item__meta span {
  font-size: 10.5px;
  color: var(--chat-text-3);
  line-height: 1.45;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.share-item__meta em {
  font-style: normal;
  font-size: 9.5px;
  color: #a2aabc;
}

.picker__preview {
  display: flex;
  flex-direction: column;
  align-items: stretch;
  gap: 10px;
  padding: 14px;
  border-radius: 15px;
  background: linear-gradient(160deg, #f8f9ff, #eef1fb);
  border: 1px solid #edf0f8;
}

.picker__preview-label {
  font-size: 10px;
  letter-spacing: 0.08em;
  color: #8f98ab;
}

.preview-card {
  position: relative;
  background: #fff;
  border: 1px solid var(--chat-border);
  border-radius: 14px;
  overflow: hidden;
  box-shadow: 0 10px 26px rgba(30, 36, 50, 0.08);
}

.preview-card__cover {
  height: 92px;
  background-size: cover;
  background-position: center;
}

.preview-card__body {
  padding: 12px 13px 13px;
}

.preview-card__kind {
  font-size: 9.5px;
  font-weight: 600;
  letter-spacing: 0.04em;
  color: var(--chat-accent);
  background: var(--chat-accent-soft);
  padding: 2px 7px;
  border-radius: 999px;
}

.preview-card__body strong {
  display: block;
  margin-top: 7px;
  font-size: 13px;
  line-height: 1.45;
  color: var(--chat-text);
}

.preview-card__body p {
  margin: 6px 0 9px;
  font-size: 10.5px;
  line-height: 1.6;
  color: var(--chat-text-3);
  display: -webkit-box;
  -webkit-line-clamp: 4;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.preview-card__meta {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  font-size: 9.5px;
  color: #a2aabc;
  border-top: 1px dashed #eef0f7;
  padding-top: 8px;
}

.preview-card__arrow {
  position: absolute;
  top: 9px;
  right: 11px;
  width: 24px;
  height: 24px;
  border-radius: 50%;
  display: grid;
  place-items: center;
  font-size: 11px;
  color: #fff;
  background: rgba(15, 23, 42, 0.35);
  backdrop-filter: blur(4px);
}

.preview-empty {
  flex: 1;
  min-height: 220px;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 8px;
  color: #a2aabc;
  font-size: 11px;
}

.preview-empty .el-icon {
  font-size: 26px;
}

.picker__send {
  margin-top: auto;
}

@media (max-width: 760px) {
  .picker__toolbar {
    flex-direction: column;
    align-items: stretch;
  }

  .picker__search {
    width: 100%;
  }

  .picker__body {
    grid-template-columns: 1fr;
  }

  .preview-empty {
    min-height: 90px;
  }
}
</style>
