<template>
  <div class="music-panel">
    <header class="music-panel__head">
      <h2>点歌台</h2>
      <span class="sync-pill"><i /> 房间同步</span>
    </header>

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

    <section class="now" :class="{ 'is-idle': !song }">
      <div class="now__cover">
        <img v-if="song?.cover" :src="song.cover" alt="" />
        <el-icon v-else><Headset /></el-icon>
        <span v-if="state.playing" class="now__wave"><i /><i /><i /><i /></span>
      </div>
      <div class="now__meta">
        <span class="now__label">{{ song ? (state.playing ? '正在播放' : '已暂停') : '还没有播放中的歌曲' }}</span>
        <strong>{{ song?.title || '从曲库点一首歌' }}</strong>
        <span class="now__sub">
          {{
            song
              ? `${song.artist || '未知歌手'}${song.requester ? ' · ' + song.requester.name + ' 点播' : ''}`
              : '房间里的所有人会同步听到同一段音乐'
          }}
        </span>
      </div>
    </section>

    <template v-if="song">
      <div class="progress">
        <el-slider v-model="sliderTime" :max="duration" :show-tooltip="false" @input="dragging = true" @change="seek" />
        <div class="progress__time">
          <span>{{ formatTime(dragging ? sliderTime : elapsed) }}</span>
          <span>{{ formatTime(duration) }}</span>
        </div>
      </div>

      <div class="player-actions">
        <button type="button" class="play-pill" @click="toggle">
          <el-icon v-if="state.playing"><VideoPause /></el-icon>
          <el-icon v-else><VideoPlay /></el-icon>
          <span>{{ state.playing ? '暂停' : '播放' }}</span>
        </button>

        <button type="button" class="round-btn" aria-label="上一首" title="上一首" @click="control('prev')">
          <el-icon><CaretLeft /></el-icon>
        </button>
        <button type="button" class="round-btn" aria-label="下一首" title="下一首" @click="control('next')">
          <el-icon><CaretRight /></el-icon>
        </button>

        <span class="player-actions__spacer" />

        <el-tooltip :content="modeTip" placement="top">
          <button type="button" class="round-btn" :aria-label="modeTip" @click="cycleMode">
            <el-icon v-if="state.mode === 'single'"><RefreshRight /></el-icon>
            <el-icon v-else-if="state.mode === 'shuffle'"><Sort /></el-icon>
            <el-icon v-else><List /></el-icon>
          </button>
        </el-tooltip>
        <el-tooltip content="清空待播" placement="top">
          <button type="button" class="round-btn" aria-label="清空待播" @click="clearQueue">
            <el-icon><Delete /></el-icon>
          </button>
        </el-tooltip>
      </div>
    </template>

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
          <button type="button" class="track__action track__action--ghost" @click="replay(item)">再点</button>
        </div>
      </template>
    </div>

    <footer class="music-panel__foot">
      <span><i class="live-dot" /> 所有人同步</span>
      <span v-if="state.updatedBy">最后操作：{{ state.updatedBy }}</span>
    </footer>
  </div>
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
  min-height: 0;
  display: flex;
  flex-direction: column;
  background: linear-gradient(180deg, rgba(255, 255, 255, 0.8), rgba(255, 255, 255, 0.62));
  backdrop-filter: blur(22px) saturate(1.08);
}

.music-panel__head {
  flex-shrink: 0;
  display: flex;
  align-items: center;
  gap: 8px;
  height: 64px;
  padding: 0 18px;
  border-bottom: 1px solid var(--chat-border);
}

.music-panel__head h2 {
  margin: 0;
  font-size: 14px;
  font-weight: 600;
}

.sync-pill {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  height: 20px;
  padding: 0 8px;
  border-radius: 999px;
  background: var(--chat-accent-soft);
  color: var(--chat-accent);
  font-size: 10.5px;
  font-weight: 500;
}

.sync-pill i {
  width: 5px;
  height: 5px;
  border-radius: 50%;
  background: currentColor;
}

.now {
  display: flex;
  gap: 12px;
  margin: 14px 16px 10px;
  padding: 12px;
  border: 1px solid var(--chat-border);
  border-radius: 14px;
  background: linear-gradient(160deg, #fbfdfc, #f5faf8);
}

.now.is-idle {
  background: #fafcfb;
}

.now__cover {
  position: relative;
  width: 54px;
  height: 54px;
  flex-shrink: 0;
  border-radius: 12px;
  display: grid;
  place-items: center;
  font-size: 22px;
  color: #fff;
  background: linear-gradient(140deg, #12968c, #0f766e);
  overflow: hidden;
}

.now.is-idle .now__cover {
  background: #eef4f2;
  color: #a5b1ad;
}

.now__cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.now__wave {
  position: absolute;
  right: 4px;
  bottom: 4px;
  height: 12px;
  display: flex;
  align-items: flex-end;
  gap: 2px;
  padding: 2px 3px;
  border-radius: 4px;
  background: rgba(10, 32, 29, 0.34);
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
  gap: 2px;
  justify-content: center;
}

.now__label {
  font-size: 10px;
  font-weight: 500;
  letter-spacing: 0.04em;
  color: var(--chat-accent);
}

.now__meta strong {
  font-size: 14px;
  font-weight: 600;
  color: var(--chat-text);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.now__sub {
  font-size: 11.5px;
  color: var(--chat-text-3);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.progress {
  padding: 0 18px;
}

.progress :deep(.el-slider) {
  --el-slider-height: 3px;
  --el-slider-button-size: 11px;
}

.progress__time {
  display: flex;
  justify-content: space-between;
  margin-top: -2px;
  font-size: 10.5px;
  color: var(--chat-text-3);
  font-variant-numeric: tabular-nums;
}

.player-actions {
  display: flex;
  align-items: center;
  gap: 4px;
  padding: 10px 16px 12px;
}

.play-pill {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 5px;
  width: 104px;
  height: 36px;
  border: none;
  border-radius: 999px;
  background: var(--chat-accent);
  color: #fff;
  font-size: 12px;
  font-weight: 600;
  transition: background 0.15s ease, transform 0.12s ease;
}

.play-pill:hover {
  background: #0c655e;
}

.play-pill:active {
  transform: scale(0.97);
}

.player-actions__spacer {
  flex: 1;
}

.round-btn {
  width: 32px;
  height: 32px;
  border: none;
  border-radius: 8px;
  background: transparent;
  color: #7d8884;
  display: grid;
  place-items: center;
  font-size: 16px;
  transition: background 0.15s ease, color 0.15s ease, transform 0.12s ease;
}

.round-btn:hover {
  background: #f3f7f6;
  color: var(--chat-accent);
}

.tabs {
  flex-shrink: 0;
  display: flex;
  gap: 4px;
  padding: 8px 16px;
  border-bottom: 1px solid var(--chat-border);
}

.tabs button {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  height: 36px;
  padding: 0 12px;
  border: none;
  border-radius: 8px;
  background: transparent;
  color: var(--chat-text-2);
  font-size: 13px;
  font-weight: 500;
  transition: background 0.15s ease, color 0.15s ease;
}

.tabs button:hover {
  background: #f5f8f7;
}

.tabs button.is-active {
  color: var(--chat-accent);
  background: var(--chat-accent-soft);
}

.tabs button em {
  font-style: normal;
  font-size: 10.5px;
  font-weight: 500;
  color: #a9b4b0;
}

.tabs button.is-active em {
  color: var(--chat-accent);
}

.panel-body {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  padding: 6px 10px 10px;
}

.hint {
  margin: 4px 8px 6px;
  font-size: 11px;
  color: var(--chat-text-3);
}

.track {
  display: flex;
  align-items: center;
  gap: 10px;
  min-height: 52px;
  padding: 6px 8px;
  border-radius: 10px;
  transition: background 0.14s ease;
}

.track:hover {
  background: #f5f8f7;
}

.track__cover {
  width: 36px;
  height: 36px;
  flex-shrink: 0;
  border-radius: 9px;
  display: grid;
  place-items: center;
  color: #fff;
  font-size: 15px;
  background: linear-gradient(140deg, #12968c, #0f766e);
}

.track__cover--muted {
  background: #eef4f2;
  color: #9faba7;
}

.track__index {
  width: 18px;
  text-align: center;
  font-size: 11px;
  color: var(--chat-text-3);
}

.track__meta {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 1px;
}

.track__meta strong {
  font-size: 13px;
  font-weight: 500;
  color: var(--chat-text);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.track__meta span {
  font-size: 11px;
  color: var(--chat-text-3);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.track__action {
  flex-shrink: 0;
  height: 28px;
  padding: 0 12px;
  border: 1px solid var(--chat-border);
  border-radius: 8px;
  background: #fff;
  color: var(--chat-accent);
  font-size: 11.5px;
  font-weight: 600;
  transition: background 0.15s ease, border-color 0.15s ease, transform 0.12s ease;
}

.track__action:hover {
  background: var(--chat-accent-soft);
  border-color: var(--chat-accent-line);
}

.track__action:disabled {
  color: #9faba7;
  border-color: var(--chat-border);
  background: #f7faf9;
  cursor: default;
}

.track__action--ghost {
  color: var(--chat-text-2);
}

.track__remove {
  width: 26px;
  height: 26px;
  flex-shrink: 0;
  border: none;
  border-radius: 7px;
  background: transparent;
  color: #9faba7;
  display: grid;
  place-items: center;
  font-size: 13px;
}

.track__remove:hover {
  background: #fee2e2;
  color: var(--chat-red);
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
  padding: 11px 18px;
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
}

@media (max-width: 900px) {
  .music-panel__head {
    height: 56px;
  }
}
</style>
