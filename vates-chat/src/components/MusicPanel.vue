<template>
  <el-drawer
    v-model="visible"
    direction="rtl"
    size="392px"
    :with-header="false"
    class="drawer-plain chat-drawer music-drawer"
  >
    <div class="music-panel">
      <header class="music-panel__head">
        <div>
          <h2>点歌台</h2>
          <p>房间同步播放 · {{ queue.length }} 首待播</p>
        </div>
        <button type="button" class="close-btn" aria-label="关闭点歌台" @click="visible = false">
          <el-icon><Close /></el-icon>
        </button>
      </header>

      <section class="now" :class="{ 'is-idle': !song }">
        <div class="now__cover">
          <img v-if="song?.cover" :src="song.cover" alt="" />
          <el-icon v-else><Headset /></el-icon>
          <span v-if="state.playing" class="now__wave"><i /><i /><i /><i /></span>
        </div>
        <div class="now__meta">
          <span class="now__label">{{ song ? (state.playing ? '正在播放' : '已暂停') : '还没有播放中的歌曲' }}</span>
          <strong>{{ song?.title || '从曲库点一首歌' }}</strong>
          <span>{{ song ? `${song.artist || '未知歌手'}${song.requester ? ' · ' + song.requester.name + ' 点播' : ''}` : '房间里的所有人会同步听到同一段音乐' }}</span>
        </div>
      </section>

      <template v-if="song">
        <div class="progress">
          <el-slider
            v-model="sliderTime"
            :max="duration"
            :show-tooltip="false"
            @input="dragging = true"
            @change="seek"
          />
          <div class="progress__time">
            <span>{{ formatTime(dragging ? sliderTime : elapsed) }}</span>
            <span>{{ formatTime(duration) }}</span>
          </div>
        </div>

        <div class="controls">
          <button type="button" class="mode" :title="modeTip" @click="cycleMode">
            <el-icon v-if="state.mode === 'single'"><RefreshRight /></el-icon>
            <el-icon v-else-if="state.mode === 'shuffle'"><Sort /></el-icon>
            <el-icon v-else><List /></el-icon>
            <span>{{ modeLabel }}</span>
          </button>
          <div class="controls__main">
            <button type="button" aria-label="上一首" @click="control('prev')">
              <el-icon><CaretLeft /></el-icon>
            </button>
            <button type="button" class="play" aria-label="播放或暂停" @click="toggle">
              <el-icon v-if="state.playing"><VideoPause /></el-icon>
              <el-icon v-else><VideoPlay /></el-icon>
            </button>
            <button type="button" aria-label="下一首" @click="control('next')">
              <el-icon><CaretRight /></el-icon>
            </button>
          </div>
          <button type="button" class="mode" title="清空待播" @click="clearQueue">
            <el-icon><Delete /></el-icon>
            <span>清空</span>
          </button>
        </div>
      </template>

      <div class="tabs">
        <button
          v-for="tab in tabs"
          :key="tab.key"
          type="button"
          :class="{ 'is-active': activeTab === tab.key }"
          @click="activeTab = tab.key"
        >
          {{ tab.label }}
          <em>{{ tab.count }}</em>
        </button>
      </div>

      <div class="panel-body scroll-thin">
        <template v-if="activeTab === 'library'">
          <p class="hint">曲库由本站自托管，离线环境也能播放。</p>
          <div v-for="track in library" :key="track.id" class="track">
            <div class="track__cover">
              <el-icon><Headset /></el-icon>
            </div>
            <div class="track__meta">
              <strong>{{ track.title }}</strong>
              <span>{{ track.artist }} · {{ formatTime(track.durationMs / 1000) }}</span>
            </div>
            <button
              type="button"
              class="track__action"
              :disabled="song?.musicId === track.id && state.playing"
              @click="request(track)"
            >
              {{ song?.musicId === track.id ? '已加入' : '点歌' }}
            </button>
          </div>
        </template>

        <template v-else-if="activeTab === 'queue'">
          <p v-if="!queue.length" class="empty">待播列表是空的，去曲库点一首吧。</p>
          <div v-for="(item, index) in queue" :key="item.id" class="track">
            <span class="track__index">{{ index + 1 }}</span>
            <div class="track__meta">
              <strong>{{ item.title }}</strong>
              <span>{{ item.artist }} · {{ item.requester?.name || '成员' }} 点播</span>
            </div>
            <button type="button" class="track__remove" aria-label="移除" @click="remove(item)">
              <el-icon><Close /></el-icon>
            </button>
          </div>
        </template>

        <template v-else>
          <p v-if="!history.length" class="empty">还没有播放记录。</p>
          <div v-for="item in history" :key="item.id" class="track">
            <div class="track__cover track__cover--muted">
              <el-icon><Timer /></el-icon>
            </div>
            <div class="track__meta">
              <strong>{{ item.title }}</strong>
              <span>{{ item.artist }} · {{ fromNow(item.playedAt) }}</span>
            </div>
            <button type="button" class="track__action track__action--ghost" @click="replay(item)">
              再点
            </button>
          </div>
        </template>
      </div>

      <footer class="music-panel__foot">
        <span><i class="live-dot" /> 所有人同步</span>
        <span v-if="state.updatedBy">最后操作：{{ state.updatedBy }}</span>
      </footer>
    </div>
  </el-drawer>
</template>

<script setup>
import { computed, onBeforeUnmount, ref, watch } from 'vue'
import { useStore } from 'vuex'
import { ElMessage } from 'element-plus'
import { formatDistance } from '@/utils/time'

const store = useStore()
const activeTab = ref('library')
const tick = ref(Date.now())
const dragging = ref(false)
const sliderTime = ref(0)
let timer = null

timer = setInterval(() => {
  tick.value = Date.now()
  if (!dragging.value) sliderTime.value = elapsed.value
}, 800)

onBeforeUnmount(() => clearInterval(timer))

const visible = computed({
  get: () => store.state.chat.player.panelOpen,
  set: (value) => (value ? store.dispatch('chat/openPlayerPanel') : store.dispatch('chat/closePlayerPanel'))
})

const song = computed(() => store.getters['chat/currentSong'])
const state = computed(() => store.getters['chat/playerState'])
const library = computed(() => store.getters['chat/playerLibrary'])
const queue = computed(() => store.getters['chat/playerQueue'])
const history = computed(() => store.getters['chat/playerHistory'])
const duration = computed(() => Math.max(1, Math.round((song.value?.durationMs || 0) / 1000)))

const elapsed = computed(() => {
  const base = Number(state.value.positionMs || 0)
  const drift = state.value.playing ? Math.max(0, tick.value - (state.value.updatedAt || tick.value)) : 0
  return Math.min(duration.value, Math.round((base + drift) / 1000))
})

watch(
  () => [song.value?.id, state.value.playing],
  () => {
    if (!dragging.value) sliderTime.value = elapsed.value
  },
  { immediate: true }
)

const tabs = computed(() => [
  { key: 'library', label: '曲库', count: library.value.length },
  { key: 'queue', label: '待播', count: queue.value.length },
  { key: 'history', label: '历史', count: history.value.length }
])

const modeLabel = computed(() => {
  if (state.value.mode === 'single') return '单曲'
  if (state.value.mode === 'shuffle') return '随机'
  return '顺序'
})

const modeTip = computed(() => `播放模式：${modeLabel.value}（点击切换）`)

async function control(action, extra = {}) {
  try {
    await store.dispatch('chat/controlPlayer', { action, ...extra })
  } catch (error) {
    ElMessage.error(error.message || '播放操作失败')
  }
}

function toggle() {
  control(state.value.playing ? 'pause' : 'play', { positionMs: Math.round(elapsed.value * 1000) })
}

function cycleMode() {
  const next = state.value.mode === 'list' ? 'single' : state.value.mode === 'single' ? 'shuffle' : 'list'
  control('mode', { mode: next })
  ElMessage.success(`已切换为${next === 'single' ? '单曲循环' : next === 'shuffle' ? '随机播放' : '顺序播放'}`)
}

function seek(value) {
  dragging.value = false
  control('seek', { positionMs: Math.round(value * 1000) })
}

async function request(track) {
  try {
    await store.dispatch('chat/requestSong', track.id)
    ElMessage.success(`已点播《${track.title}》`)
    activeTab.value = 'queue'
  } catch (error) {
    ElMessage.error(error.message || '点歌失败')
  }
}

async function replay(item) {
  if (!item.musicId) return
  await request({ id: item.musicId, title: item.title })
}

async function remove(item) {
  try {
    await store.dispatch('chat/controlPlayer', { action: 'remove', songId: item.id })
  } catch (error) {
    ElMessage.error(error.message || '移除失败')
  }
}

async function clearQueue() {
  try {
    await store.dispatch('chat/controlPlayer', { action: 'clear' })
    ElMessage.success('已清空待播列表')
  } catch (error) {
    ElMessage.error(error.message || '清空失败')
  }
}

function formatTime(seconds) {
  const total = Math.max(0, Math.round(Number(seconds) || 0))
  return `${Math.floor(total / 60)}:${String(total % 60).padStart(2, '0')}`
}

function fromNow(value) {
  if (!value) return '刚刚'
  return formatDistance(value)
}
</script>

<style scoped>
.music-panel {
  height: 100%;
  display: flex;
  flex-direction: column;
  background: #fff;
}

.music-panel__head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  padding: 20px 20px 12px;
}

.music-panel__head h2 {
  margin: 0;
  font-size: 16px;
  font-weight: 650;
}

.music-panel__head p {
  margin: 4px 0 0;
  font-size: 11.5px;
  color: var(--chat-text-3);
}

.close-btn {
  width: 30px;
  height: 30px;
  border: none;
  border-radius: 9px;
  background: #f4f5fa;
  color: #6b7488;
  display: grid;
  place-items: center;
}

.now {
  display: flex;
  gap: 14px;
  margin: 4px 20px 12px;
  padding: 14px;
  border-radius: 16px;
  background:
    radial-gradient(320px 140px at 0% 0%, rgba(99, 102, 241, 0.16), transparent 70%),
    linear-gradient(140deg, #1e1b4b, #312e81);
  color: #fff;
  overflow: hidden;
}

.now.is-idle {
  background: linear-gradient(140deg, #f1f3fa, #e9edf9);
  color: var(--chat-text);
}

.now__cover {
  position: relative;
  width: 58px;
  height: 58px;
  flex-shrink: 0;
  border-radius: 14px;
  display: grid;
  place-items: center;
  font-size: 24px;
  background: linear-gradient(135deg, var(--chat-accent), var(--chat-accent-2));
  box-shadow: 0 8px 20px rgba(0, 0, 0, 0.22);
  overflow: hidden;
}

.now__cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.now__wave {
  position: absolute;
  right: 5px;
  bottom: 5px;
  height: 13px;
  display: flex;
  align-items: flex-end;
  gap: 2px;
  padding: 2px 3px;
  border-radius: 4px;
  background: rgba(15, 23, 42, 0.32);
}

.now__wave i {
  width: 2px;
  background: #fff;
  animation: wave 1s ease-in-out infinite;
}

.now__wave i:nth-child(1) {
  height: 40%;
}

.now__wave i:nth-child(2) {
  height: 90%;
  animation-delay: 0.15s;
}

.now__wave i:nth-child(3) {
  height: 55%;
  animation-delay: 0.3s;
}

.now__wave i:nth-child(4) {
  height: 75%;
  animation-delay: 0.45s;
}

@keyframes wave {
  0%,
  100% {
    transform: scaleY(0.5);
  }
  50% {
    transform: scaleY(1);
  }
}

.now__meta {
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 3px;
  justify-content: center;
}

.now__label {
  font-size: 10px;
  letter-spacing: 0.08em;
  opacity: 0.7;
}

.now__meta strong {
  font-size: 14px;
  font-weight: 650;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.now__meta span:last-child {
  font-size: 11px;
  opacity: 0.72;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.progress {
  padding: 0 22px;
}

.progress :deep(.el-slider) {
  --el-slider-height: 4px;
  --el-slider-button-size: 12px;
}

.progress__time {
  display: flex;
  justify-content: space-between;
  font-size: 10.5px;
  color: var(--chat-text-3);
  margin-top: -2px;
  font-variant-numeric: tabular-nums;
}

.controls {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 8px 20px 12px;
}

.controls button {
  border: none;
  background: transparent;
  color: #5c6579;
  display: grid;
  place-items: center;
  width: 30px;
  height: 30px;
  border-radius: 9px;
  font-size: 17px;
}

.controls button:hover {
  background: #f2f4fa;
  color: var(--chat-accent);
}

.controls .play {
  width: 40px;
  height: 40px;
  border-radius: 50%;
  color: #fff;
  background: linear-gradient(135deg, var(--chat-accent), var(--chat-accent-2));
  box-shadow: 0 7px 16px rgba(79, 70, 229, 0.28);
}

.controls .play:hover {
  color: #fff;
}

.controls__main {
  display: flex;
  align-items: center;
  gap: 10px;
}

.mode {
  width: auto !important;
  display: flex !important;
  flex-direction: row;
  gap: 4px;
  padding: 0 9px;
  font-size: 10.5px !important;
  background: #f5f6fb !important;
  color: #6b7488 !important;
}

.tabs {
  display: flex;
  gap: 6px;
  padding: 0 20px;
  border-bottom: 1px solid var(--chat-border);
}

.tabs button {
  position: relative;
  border: none;
  background: transparent;
  padding: 9px 8px 11px;
  font-size: 12px;
  color: var(--chat-text-3);
  display: flex;
  align-items: center;
  gap: 4px;
}

.tabs button em {
  font-style: normal;
  font-size: 9.5px;
  background: #eef0f7;
  color: #8b93a7;
  padding: 1px 4px;
  border-radius: 999px;
}

.tabs button.is-active {
  color: var(--chat-accent);
  font-weight: 600;
}

.tabs button.is-active::after {
  content: '';
  position: absolute;
  left: 8px;
  right: 8px;
  bottom: -1px;
  height: 2px;
  border-radius: 2px;
  background: var(--chat-accent);
}

.panel-body {
  flex: 1;
  overflow-y: auto;
  padding: 8px 14px 14px;
}

.hint {
  margin: 2px 6px 8px;
  font-size: 10.5px;
  color: var(--chat-text-3);
}

.track {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 8px;
  border-radius: 12px;
}

.track:hover {
  background: #f7f8fc;
}

.track__cover {
  width: 38px;
  height: 38px;
  flex-shrink: 0;
  border-radius: 10px;
  display: grid;
  place-items: center;
  color: #fff;
  font-size: 16px;
  background: linear-gradient(135deg, #818cf8, #c084fc);
}

.track__cover--muted {
  background: #eef0f7;
  color: #9aa2b5;
}

.track__index {
  width: 18px;
  text-align: center;
  font-size: 10.5px;
  color: var(--chat-text-3);
}

.track__meta {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.track__meta strong {
  font-size: 12px;
  font-weight: 600;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.track__meta span {
  font-size: 10.5px;
  color: var(--chat-text-3);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.track__action {
  flex-shrink: 0;
  border: 1px solid var(--chat-border);
  background: #fff;
  color: var(--chat-accent);
  border-radius: 999px;
  padding: 4px 11px;
  font-size: 10.5px;
  font-weight: 600;
}

.track__action:hover {
  background: var(--chat-accent-soft);
}

.track__action:disabled {
  color: #9aa2b5;
  border-color: #e8eaf2;
  background: #f7f8fc;
  cursor: default;
}

.track__action--ghost {
  color: #6b7488;
}

.track__remove {
  width: 26px;
  height: 26px;
  border: none;
  border-radius: 8px;
  background: transparent;
  color: #9aa2b5;
  display: grid;
  place-items: center;
}

.track__remove:hover {
  background: #fee2e2;
  color: #dc2626;
}

.empty {
  margin: 30px 0;
  text-align: center;
  font-size: 11.5px;
  color: var(--chat-text-3);
}

.music-panel__foot {
  flex-shrink: 0;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 11px 20px;
  border-top: 1px solid var(--chat-border);
  font-size: 10.5px;
  color: var(--chat-text-3);
}

.live-dot {
  display: inline-block;
  width: 6px;
  height: 6px;
  margin-right: 5px;
  border-radius: 50%;
  background: #22c55e;
  box-shadow: 0 0 0 3px rgba(34, 197, 94, 0.14);
}
</style>
