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
      <template v-if="activeTab === 'lyrics'">
        <div v-if="!lyricsLines.length" class="lyrics-empty">
          <el-icon><Microphone /></el-icon>
          <strong>{{ song ? '这首歌还没有歌词' : '还没有播放中的歌曲' }}</strong>
          <span>{{ song ? '自托管曲目可在后台上传 LRC 歌词' : '从曲库点一首歌，歌词会跟随进度高亮' }}</span>
        </div>
        <div v-else ref="lyricsBox" class="lyrics">
          <button
            v-for="(line, index) in lyricsLines"
            :key="index"
            type="button"
            class="lyrics__line"
            :class="{ 'is-active': index === activeLyric, 'is-past': index < activeLyric }"
            :data-line="index"
            @click="seekLyric(line.time)"
          >
            {{ line.text }}
          </button>
          <p class="lyrics__foot">歌词由本站曲库提供 · 点击任意一句可跳转</p>
        </div>
      </template>

      <template v-else-if="activeTab === 'library'">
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
            class="track__collect"
            :disabled="!activePlaylist"
            title="加入当前歌单"
            @click="collect(track)"
          >
            收藏
          </button>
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
        <div class="playlists-bar">
          <button
            v-for="pl in playlists"
            :key="pl.id"
            type="button"
            class="playlists-bar__item"
            :class="{ 'is-active': pl.id === activePlaylistId }"
            @click="selectPlaylist(pl.id)"
          >
            {{ pl.name }}<em>{{ pl.songCount }}</em>
          </button>
          <button type="button" class="playlists-bar__new" aria-label="新建歌单" @click="createPlaylist">
            <el-icon><Plus /></el-icon>
          </button>
        </div>

        <div v-if="activePlaylist" class="playlist-head">
          <div>
            <strong>{{ activePlaylist.name }}</strong>
            <span>#{{ roomName }} · {{ activePlaylist.songCount }} 首</span>
          </div>
          <div class="playlist-head__actions">
            <button v-if="activePlaylist.editable" type="button" @click="renamePlaylist">重命名</button>
            <button v-if="activePlaylist.editable" type="button" class="is-danger" @click="removePlaylist">删除</button>
          </div>
        </div>

        <p v-if="!playlists.length" class="empty">这个房间还没有歌单，点右上角 + 新建一张。</p>
        <p v-else-if="activePlaylist && !activePlaylist.songs.length" class="empty">歌单还是空的，去「曲库」点收藏。</p>

        <div v-for="(track, index) in activePlaylist?.songs || []" :key="track.musicId" class="track">
          <span class="track__index">{{ index + 1 }}</span>
          <div class="track__meta">
            <strong>{{ track.title }}</strong>
            <span>{{ track.artist }} · {{ formatTime(track.durationMs / 1000) }}</span>
          </div>
          <button type="button" class="track__action" @click="request({ id: track.musicId, title: track.title })">
            点歌
          </button>
          <button type="button" class="track__remove" aria-label="移出歌单" @click="removeFromPlaylist(track)">
            <el-icon><Close /></el-icon>
          </button>
        </div>

        <div class="queue-block">
          <div class="playlist-head">
            <div>
              <strong>本房间待播</strong>
              <span>{{ queue.length }} 首同步队列</span>
            </div>
            <div class="playlist-head__actions">
              <button v-if="queue.length" type="button" @click="clearQueue">清空</button>
            </div>
          </div>
          <p v-if="!queue.length" class="empty">待播队列是空的。</p>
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
import { ElMessage, ElMessageBox } from 'element-plus'
import { formatDistance } from '@/utils/time'

const store = useStore()
const activeTab = ref('lyrics')
const tick = ref(Date.now())
const dragging = ref(false)
const sliderTime = ref(0)
const lyricsBox = ref(null)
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
const playlists = computed(() => store.getters['chat/playerPlaylists'])
const activePlaylist = computed(() => store.getters['chat/activePlaylist'])
const activePlaylistId = computed(() => store.state.chat.player.playlistId)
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
  { key: 'lyrics', label: '歌词', count: lyricsLines.value.length },
  { key: 'library', label: '曲库', count: library.value.length },
  { key: 'queue', label: '歌单', count: playlists.value.length },
  { key: 'history', label: '历史', count: history.value.length }
])

const roomName = computed(() => store.getters['chat/activeRoom']?.name || '当前房间')

/** 当前歌曲对应曲库里的歌词（LRC 文本） */
const lyricsRaw = computed(() => {
  const track = library.value.find((item) => item.id === song.value?.musicId)
  return track?.lyrics || ''
})

/** 解析 [mm:ss.xx] 时间轴，按时间升序 */
const lyricsLines = computed(() => {
  const raw = lyricsRaw.value
  if (!raw) return []
  const lines = []
  raw.split(/\r?\n/).forEach((row) => {
    const match = row.match(/^\[(\d{1,2}):(\d{2})(?:[.:](\d{1,3}))?\](.*)$/)
    if (!match) return
    const text = match[4].trim()
    if (!text) return
    const fraction = match[3] ? Number(`0.${match[3].padEnd(2, '0').slice(0, 2)}`) : 0
    lines.push({
      time: Number(match[1]) * 60 + Number(match[2]) + fraction,
      text
    })
  })
  return lines.sort((a, b) => a.time - b.time)
})

const activeLyric = computed(() => {
  const seconds = elapsed.value
  let index = -1
  lyricsLines.value.forEach((line, i) => {
    if (line.time <= seconds + 0.15) index = i
  })
  return index
})

watch(activeLyric, (index) => {
  if (index < 0 || !lyricsBox.value) return
  const box = lyricsBox.value
  const line = box.querySelector(`[data-line="${index}"]`)
  if (!line) return
  const target = line.offsetTop - box.clientHeight / 2 + line.clientHeight / 2
  box.scrollTo({ top: Math.max(0, target), behavior: 'smooth' })
})

function seekLyric(seconds) {
  if (!song.value) return
  dragging.value = false
  control('seek', { positionMs: Math.round(seconds * 1000) })
  if (!state.value.playing) control('play', { positionMs: Math.round(seconds * 1000) })
}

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

/* ---------------- 命名歌单 ---------------- */

function selectPlaylist(playlistId) {
  store.dispatch('chat/selectPlaylist', playlistId)
}

async function createPlaylist() {
  try {
    const { value } = await ElMessageBox.prompt('给这张歌单起个名字，房间内成员都能看到', '新建歌单', {
      inputPlaceholder: '例如：夜间专注 / 午后轻音乐',
      confirmButtonText: '创建',
      cancelButtonText: '取消',
      inputValidator: (input) => (input && input.trim() ? true : '歌单名称不能为空')
    })
    await store.dispatch('chat/createPlaylist', value.trim())
    ElMessage.success('歌单已创建')
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') ElMessage.error(error.message || '创建歌单失败')
  }
}

async function renamePlaylist() {
  if (!activePlaylist.value) return
  try {
    const { value } = await ElMessageBox.prompt('修改歌单名称', '重命名歌单', {
      inputValue: activePlaylist.value.name,
      confirmButtonText: '保存',
      cancelButtonText: '取消',
      inputValidator: (input) => (input && input.trim() ? true : '歌单名称不能为空')
    })
    await store.dispatch('chat/renamePlaylist', { playlistId: activePlaylist.value.id, name: value.trim() })
    ElMessage.success('已重命名')
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') ElMessage.error(error.message || '重命名失败')
  }
}

async function removePlaylist() {
  if (!activePlaylist.value) return
  try {
    await ElMessageBox.confirm(`删除歌单「${activePlaylist.value.name}」？歌单里的曲目不会影响曲库。`, '删除歌单', {
      confirmButtonText: '删除',
      cancelButtonText: '取消',
      type: 'warning'
    })
    await store.dispatch('chat/deletePlaylist', activePlaylist.value.id)
    ElMessage.success('歌单已删除')
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') ElMessage.error(error.message || '删除失败')
  }
}

async function collect(track) {
  if (!activePlaylist.value) {
    ElMessage.warning('先新建或选择一张歌单')
    return
  }
  try {
    await store.dispatch('chat/addSongToPlaylist', {
      playlistId: activePlaylist.value.id,
      musicId: track.id
    })
    ElMessage.success(`已加入「${activePlaylist.value.name}」`)
  } catch (error) {
    ElMessage.error(error.message || '收藏失败')
  }
}

async function removeFromPlaylist(track) {
  if (!activePlaylist.value) return
  try {
    await store.dispatch('chat/removeSongFromPlaylist', {
      playlistId: activePlaylist.value.id,
      musicId: track.musicId
    })
  } catch (error) {
    ElMessage.error(error.message || '移出歌单失败')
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

.lyrics {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 1px;
  padding: 10px 6px 24px;
}

.lyrics__line {
  max-width: 100%;
  padding: 3px 10px;
  border: none;
  border-radius: 7px;
  background: transparent;
  color: #97a3a0;
  font-size: 13px;
  line-height: 2;
  text-align: center;
  transition: color 0.2s ease, font-size 0.2s ease, transform 0.2s ease;
}

.lyrics__line:hover {
  color: var(--chat-accent);
  background: rgba(255, 255, 255, 0.6);
}

.lyrics__line.is-past {
  color: #aab5b2;
}

.lyrics__line.is-active {
  color: var(--chat-accent);
  font-size: 15px;
  font-weight: 700;
  transform: scale(1.02);
}

.lyrics__foot {
  margin: 16px 0 0;
  font-size: 10px;
  color: #aab4b1;
}

.lyrics-empty {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 5px;
  padding: 44px 16px;
  text-align: center;
  color: var(--chat-text-3);
}

.lyrics-empty .el-icon {
  font-size: 26px;
  color: var(--chat-accent);
  opacity: 0.5;
  margin-bottom: 2px;
}

.lyrics-empty strong {
  font-size: 12.5px;
  font-weight: 600;
  color: var(--chat-text-2);
}

.lyrics-empty span {
  font-size: 11px;
}

.playlist-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  padding: 6px 8px 8px;
  border-bottom: 1px dashed var(--chat-border);
  margin-bottom: 4px;
}

.playlist-head strong {
  display: block;
  font-size: 12px;
  font-weight: 600;
  color: var(--chat-text);
}

.playlist-head span {
  font-size: 10.5px;
  color: var(--chat-text-3);
}

.playlist-head__clear {
  height: 24px;
  padding: 0 10px;
  border: none;
  border-radius: 999px;
  background: var(--chat-accent-soft);
  color: var(--chat-accent);
  font-size: 11px;
  font-weight: 600;
}

.playlists-bar {
  display: flex;
  align-items: center;
  gap: 5px;
  padding: 4px 6px 8px;
  overflow-x: auto;
}

.playlists-bar__item {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  height: 26px;
  padding: 0 10px;
  border: none;
  border-radius: 999px;
  background: #f2f6f4;
  color: var(--chat-text-2);
  font-size: 11px;
  white-space: nowrap;
  flex-shrink: 0;
  transition: background 0.15s ease, color 0.15s ease;
}

.playlists-bar__item em {
  font-style: normal;
  font-size: 10px;
  color: var(--chat-text-3);
}

.playlists-bar__item.is-active {
  background: var(--chat-accent-soft);
  color: var(--chat-accent);
  font-weight: 600;
}

.playlists-bar__item.is-active em {
  color: var(--chat-accent);
}

.playlists-bar__new {
  width: 26px;
  height: 26px;
  display: grid;
  place-items: center;
  border: 1px dashed var(--chat-accent-line);
  border-radius: 999px;
  background: transparent;
  color: var(--chat-accent);
  flex-shrink: 0;
}

.playlists-bar__new:hover {
  background: var(--chat-accent-soft);
}

.playlist-head__actions {
  display: flex;
  align-items: center;
  gap: 6px;
}

.playlist-head__actions button {
  height: 23px;
  padding: 0 9px;
  border: none;
  border-radius: 999px;
  background: #f2f6f4;
  color: var(--chat-text-2);
  font-size: 10.5px;
}

.playlist-head__actions button:hover {
  background: var(--chat-accent-soft);
  color: var(--chat-accent);
}

.playlist-head__actions button.is-danger:hover {
  background: #fdecec;
  color: #c53030;
}

.queue-block {
  margin-top: 14px;
  padding-top: 4px;
  border-top: 1px solid var(--chat-border);
}

.track__collect {
  height: 24px;
  padding: 0 10px;
  margin-right: 4px;
  border: 1px solid var(--chat-accent-line);
  border-radius: 999px;
  background: transparent;
  color: var(--chat-accent);
  font-size: 10.5px;
  flex-shrink: 0;
}

.track__collect:hover:not(:disabled) {
  background: var(--chat-accent-soft);
}

.track__collect:disabled {
  opacity: 0.4;
  cursor: default;
}

.playlist-head__clear:hover {
  background: #d7ebe5;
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
