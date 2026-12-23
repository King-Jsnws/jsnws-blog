<template>
  <div v-if="song" class="music-bar">
    <button class="music-bar__cover" type="button" aria-label="打开点歌台" @click="openPanel">
      <img v-if="song.cover" :src="song.cover" alt="" />
      <el-icon v-else><Headset /></el-icon>
      <span v-if="state.playing" class="bars"><i /><i /><i /></span>
    </button>

    <div class="music-bar__meta">
      <strong :title="song.title">{{ song.title }}</strong>
      <span>{{ song.artist || '未知歌手' }}<template v-if="requester"> · {{ requester }} 点播</template></span>
    </div>

    <div class="music-bar__controls">
      <button type="button" class="ctrl" aria-label="上一首" @click="control('prev')">
        <el-icon><CaretLeft /></el-icon>
      </button>
      <button type="button" class="ctrl ctrl--play" aria-label="播放或暂停" @click="toggle">
        <el-icon v-if="needsGesture"><VideoPlay /></el-icon>
        <el-icon v-else-if="state.playing"><VideoPause /></el-icon>
        <el-icon v-else><VideoPlay /></el-icon>
      </button>
      <button type="button" class="ctrl" aria-label="下一首" @click="control('next')">
        <el-icon><CaretRight /></el-icon>
      </button>
    </div>

    <div class="music-bar__progress">
      <span class="time">{{ formatTime(dragging ? sliderTime : elapsed) }}</span>
      <el-slider
        v-model="sliderTime"
        :max="duration"
        :show-tooltip="false"
        @input="dragging = true"
        @change="seek"
      />
      <span class="time">{{ formatTime(duration) }}</span>
    </div>

    <div class="music-bar__right">
      <span v-if="needsGesture" class="gesture-tip">点击播放</span>
      <el-tooltip :content="muted ? '取消静音' : '静音'" placement="top">
        <button type="button" class="ctrl" :aria-label="muted ? '取消静音' : '静音'" @click="toggleMute">
          <el-icon><Mute v-if="muted || volume === 0" /><Microphone v-else /></el-icon>
        </button>
      </el-tooltip>
      <button type="button" class="queue-btn" aria-label="打开点歌台" @click="openPanel">
        <el-icon><List /></el-icon>
        <span v-if="queueLength">{{ queueLength }}</span>
      </button>
    </div>

    <audio ref="audioRef" preload="metadata" @ended="onEnded" @error="onError" />
  </div>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useStore } from 'vuex'
import { ElMessage } from 'element-plus'
import { TrackSynth, isSynthTrack } from '@/utils/synth'

const store = useStore()
const audioRef = ref(null)
const tick = ref(Date.now())
const dragging = ref(false)
const sliderTime = ref(0)
const muted = ref(localStorage.getItem('chat-music-muted') === '1')
const volume = ref(muted.value ? 0 : 0.7)
const playBlocked = ref(false)
const mediaBroken = ref(false)
const synth = new TrackSynth()
let timer = null
let lastSongId = ''
let endedSongId = ''

const song = computed(() => store.getters['chat/currentSong'])
const synthMode = computed(() => isSynthTrack(song.value) || mediaBroken.value)
const state = computed(() => store.getters['chat/playerState'])
const needsGesture = computed(() => store.state.chat.player.needsGesture)
const queueLength = computed(() => store.getters['chat/playerQueue'].length)
const requester = computed(() => song.value?.requester?.name || '')
const duration = computed(() => Math.max(1, Math.round((song.value?.durationMs || 0) / 1000)))

const elapsed = computed(() => {
  const base = Number(state.value.positionMs || 0)
  const playing = state.value.playing
  const drift = playing ? Math.max(0, tick.value - (state.value.updatedAt || tick.value)) : 0
  return Math.min(duration.value, Math.round((base + drift) / 1000))
})

watch(
  () => [song.value?.id, state.value.playing, state.value.updatedAt],
  () => {
    if (!dragging.value) sliderTime.value = elapsed.value
    syncAudio()
  },
  { immediate: true }
)

watch(song, (value) => {
  if (value?.id && value.id !== lastSongId) {
    lastSongId = value.id
    endedSongId = ''
    playBlocked.value = false
    synth.reset(value.id)
  }
})

timer = setInterval(() => {
  tick.value = Date.now()
  if (!dragging.value) sliderTime.value = elapsed.value
  if (synthMode.value && state.value.playing) {
    synth.tick(effectiveSeconds(), song.value?.id || '', true)
    if (effectiveSeconds() >= duration.value - 0.2 && endedSongId !== song.value?.id) {
      endedSongId = song.value?.id || ''
      onEnded()
    }
  }
}, 500)

onMounted(() => {
  sliderTime.value = elapsed.value
  synth.setVolume(volume.value)
  syncAudio()
})

onBeforeUnmount(() => {
  clearInterval(timer)
  if (audioRef.value) audioRef.value.pause()
  synth.pause()
})

function effectiveSeconds() {
  const base = Number(state.value.positionMs || 0)
  const drift = state.value.playing ? Math.max(0, Date.now() - (state.value.updatedAt || Date.now())) : 0
  return Math.min(duration.value, (base + drift) / 1000)
}

function syncAudio() {
  const audio = audioRef.value
  if (!audio) return
  if (!song.value) {
    audio.pause()
    audio.removeAttribute('src')
    audio.dataset.songId = ''
    lastSongId = ''
    synth.pause()
    return
  }
  if (synthMode.value) {
    audio.pause()
    audio.removeAttribute('src')
    audio.dataset.songId = ''
    if (state.value.playing) {
      synth.resume().then((ready) => {
        if (!ready) {
          playBlocked.value = true
          store.commit('chat/SET_PLAYER_NEEDS_GESTURE', true)
          return
        }
        synth.tick(effectiveSeconds(), song.value.id, true)
      })
    } else {
      synth.pause()
    }
    return
  }
  if (!audio.src || audio.dataset.songId !== song.value.id) {
    audio.dataset.songId = song.value.id
    audio.src = song.value.url
    audio.load()
  }
  const target = effectiveSeconds()
  if (!dragging.value && Number.isFinite(audio.duration) && Math.abs(audio.currentTime - target) > 1.6) {
    audio.currentTime = target
  }
  audio.volume = volume.value
  if (state.value.playing) {
    const promise = audio.play()
    if (promise && promise.catch) {
      promise
        .then(() => {
          playBlocked.value = false
          store.commit('chat/SET_PLAYER_NEEDS_GESTURE', false)
        })
        .catch(() => {
          playBlocked.value = true
          store.commit('chat/SET_PLAYER_NEEDS_GESTURE', true)
        })
    }
  } else {
    audio.pause()
  }
}

async function control(action, extra = {}) {
  try {
    await store.dispatch('chat/controlPlayer', { action, ...extra })
  } catch (error) {
    ElMessage.error(error.message || '播放操作失败')
  }
}

function toggle() {
  if (synthMode.value) {
    if (state.value.playing && needsGesture.value) {
      synth.resume().then((ready) => {
        if (ready) {
          playBlocked.value = false
          store.commit('chat/SET_PLAYER_NEEDS_GESTURE', false)
          synth.tick(effectiveSeconds(), song.value?.id || '', true)
        }
      })
      return
    }
    if (state.value.playing) {
      control('pause', { positionMs: Math.round(effectiveSeconds() * 1000) })
    } else {
      synth.resume()
      control('play', { positionMs: Math.round(effectiveSeconds() * 1000) })
    }
    return
  }
  const audio = audioRef.value
  if (state.value.playing) {
    if (audio?.paused) {
      audio
        .play()
        .then(() => store.commit('chat/SET_PLAYER_NEEDS_GESTURE', false))
        .catch(() => {})
      return
    }
    control('pause', { positionMs: Math.round((audio?.currentTime || 0) * 1000) })
  } else {
    control('play', { positionMs: Math.round((audio?.currentTime || 0) * 1000) })
    if (audio) {
      audio
        .play()
        .then(() => store.commit('chat/SET_PLAYER_NEEDS_GESTURE', false))
        .catch(() => {})
    }
  }
}

function seek(value) {
  dragging.value = false
  if (synthMode.value) synth.reset(song.value?.id || '')
  const audio = audioRef.value
  if (audio) audio.currentTime = value
  control('seek', { positionMs: Math.round(value * 1000) })
}

function openPanel() {
  store.dispatch('chat/openPlayerPanel')
}

function toggleMute() {
  muted.value = !muted.value
  volume.value = muted.value ? 0 : 0.7
  localStorage.setItem('chat-music-muted', muted.value ? '1' : '0')
  if (audioRef.value) audioRef.value.volume = volume.value
  synth.setVolume(volume.value)
}

function onEnded() {
  if (!song.value) return
  control('ended', { songId: song.value.id }).catch(() => {})
}

function onError() {
  if (!song.value) return
  // 精简容器里媒体解码可能不可用，自动切到 Web Audio 合成器，不打断房间同步
  mediaBroken.value = true
  playBlocked.value = false
  syncAudio()
}

function formatTime(seconds) {
  const total = Math.max(0, Math.round(Number(seconds) || 0))
  const min = Math.floor(total / 60)
  const sec = total % 60
  return `${min}:${String(sec).padStart(2, '0')}`
}
</script>

<style scoped>
.music-bar {
  flex-shrink: 0;
  height: 60px;
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 0 16px;
  border-top: 1px solid var(--chat-border);
  background: linear-gradient(180deg, #fbfcff, #f6f8ff);
}

.music-bar__cover {
  position: relative;
  width: 40px;
  height: 40px;
  flex-shrink: 0;
  border: none;
  border-radius: 12px;
  overflow: hidden;
  display: grid;
  place-items: center;
  color: #fff;
  font-size: 18px;
  background: linear-gradient(135deg, var(--chat-accent), var(--chat-accent-2));
  box-shadow: 0 6px 14px rgba(15, 118, 110, 0.2);
}

.music-bar__cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.bars {
  position: absolute;
  right: 4px;
  bottom: 4px;
  display: flex;
  align-items: flex-end;
  gap: 1.5px;
  height: 10px;
  padding: 2px 3px;
  border-radius: 4px;
  background: rgba(15, 23, 42, 0.36);
}

.bars i {
  width: 2px;
  height: 100%;
  background: #fff;
  border-radius: 2px;
  animation: bar 0.9s ease-in-out infinite;
}

.bars i:nth-child(2) {
  animation-delay: 0.2s;
}

.bars i:nth-child(3) {
  animation-delay: 0.4s;
}

@keyframes bar {
  0%,
  100% {
    height: 30%;
  }
  50% {
    height: 100%;
  }
}

.music-bar__meta {
  display: flex;
  flex-direction: column;
  gap: 2px;
  min-width: 0;
  width: 168px;
  flex-shrink: 0;
}

.music-bar__meta strong {
  font-size: 12.5px;
  font-weight: 600;
  color: var(--chat-text);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.music-bar__meta span {
  font-size: 10.5px;
  color: var(--chat-text-3);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.music-bar__controls {
  display: flex;
  align-items: center;
  gap: 4px;
  flex-shrink: 0;
}

.ctrl {
  width: 28px;
  height: 28px;
  border: none;
  border-radius: 9px;
  background: transparent;
  color: #5c6579;
  display: grid;
  place-items: center;
  font-size: 15px;
  transition: background 0.15s ease, color 0.15s ease;
}

.ctrl:hover {
  background: #eef1fb;
  color: var(--chat-accent);
}

.ctrl--play {
  width: 34px;
  height: 34px;
  border-radius: 50%;
  color: #fff;
  background: linear-gradient(135deg, var(--chat-accent), var(--chat-accent-2));
  box-shadow: 0 5px 12px rgba(15, 118, 110, 0.24);
  font-size: 16px;
}

.ctrl--play:hover {
  color: #fff;
  filter: brightness(1.05);
}

.music-bar__progress {
  flex: 1;
  min-width: 120px;
  display: flex;
  align-items: center;
  gap: 9px;
}

.music-bar__progress :deep(.el-slider) {
  flex: 1;
  --el-slider-height: 3px;
  --el-slider-button-size: 11px;
}

.time {
  font-size: 10.5px;
  color: var(--chat-text-3);
  font-variant-numeric: tabular-nums;
  width: 32px;
  text-align: center;
  flex-shrink: 0;
}

.music-bar__right {
  display: flex;
  align-items: center;
  gap: 6px;
  flex-shrink: 0;
}

.gesture-tip {
  font-size: 10.5px;
  color: #b45309;
  background: #fef3c7;
  padding: 2px 7px;
  border-radius: 999px;
}

.queue-btn {
  position: relative;
  width: 30px;
  height: 30px;
  border: 1px solid var(--chat-border);
  border-radius: 9px;
  background: #fff;
  color: #5c6579;
  display: grid;
  place-items: center;
  font-size: 14px;
}

.queue-btn span {
  position: absolute;
  top: -5px;
  right: -5px;
  min-width: 15px;
  height: 15px;
  padding: 0 3px;
  border-radius: 999px;
  background: var(--chat-accent);
  color: #fff;
  font-size: 8.5px;
  font-weight: 700;
  display: grid;
  place-items: center;
}

@media (max-width: 900px) {
  .music-bar {
    height: 54px;
    gap: 8px;
    padding: 0 10px;
  }

  .music-bar__meta {
    width: auto;
    flex: 1;
  }

  .music-bar__progress,
  .music-bar__right .gesture-tip {
    display: none;
  }
}
</style>
