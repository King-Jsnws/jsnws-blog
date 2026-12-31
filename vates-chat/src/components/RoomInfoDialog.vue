<template>
  <el-dialog
    v-model="visible"
    width="980px"
    align-center
    class="plain-dialog room-info-dialog"
    :show-close="false"
    @closed="reset"
  >
    <div class="info" v-loading="loading">
      <button type="button" class="info__close" aria-label="关闭" @click="visible = false">
        <el-icon><Close /></el-icon>
      </button>

      <template v-if="info">
        <aside class="room-side">
          <div class="room-side__scroll scroll-thin">
            <div class="room-hero">
              <span
                class="room-hero__mark"
                :style="{
                  background: `linear-gradient(135deg, ${room?.theme?.[0] || '#0f766e'}, ${room?.theme?.[1] || '#0d9488'})`
                }"
              >
                {{ room?.icon || '#' }}
              </span>
              <div class="room-hero__text">
                <h2>{{ room?.name || '房间信息' }}</h2>
                <p class="room-hero__chips">
                  <span class="chip chip--mint">{{ info.onlineCount }} 人在线</span>
                  <span class="chip chip--plain">{{ info.memberCount }} 位成员</span>
                </p>
                <p class="room-hero__meta">创建于 {{ formatDate(info.createdAt) }}</p>
              </div>
            </div>

            <p class="room-side__topic">{{ room?.topic || '这个房间还没有设置话题' }}</p>

            <div class="side-card">
              <div class="side-card__head">
                <span>房间概览</span>
                <em>{{ info.messageCount }} 条消息</em>
              </div>
              <div class="side-stats">
                <div><strong>{{ info.memberCount }}</strong><span>成员</span></div>
                <div><strong>{{ info.onlineCount }}</strong><span>在线</span></div>
                <div><strong>{{ info.threadCount }}</strong><span>话题</span></div>
                <div><strong>{{ info.pinnedCount }}</strong><span>置顶</span></div>
              </div>
            </div>

            <div class="side-card">
              <div class="side-card__head">
                <span>房间信息</span>
                <em>数据档案</em>
              </div>
              <div class="side-rows">
                <div class="side-row">
                  <span>房间 ID</span>
                  <button type="button" @click="copyRoomId">
                    {{ room?.id || '—' }}
                    <el-icon><CopyDocument /></el-icon>
                  </button>
                </div>
                <div class="side-row">
                  <span>创建时间</span>
                  <strong>{{ formatDate(info.createdAt) }}</strong>
                </div>
                <div class="side-row">
                  <span>累计消息</span>
                  <strong>{{ info.messageCount }} 条</strong>
                </div>
                <div class="side-row">
                  <span>媒体文件</span>
                  <strong>{{ info.mediaCount }} 个</strong>
                </div>
                <div class="side-row">
                  <span>点播歌曲</span>
                  <strong>{{ info.songCount }} 次</strong>
                </div>
              </div>
            </div>

            <div v-if="info.topMembers?.length" class="side-card">
              <div class="side-card__head">
                <span>活跃成员</span>
                <em>按发言量</em>
              </div>
              <div class="avatar-strip">
                <button
                  v-for="member in info.topMembers.slice(0, 6)"
                  :key="member.id"
                  type="button"
                  class="avatar-strip__item"
                  :title="member.name"
                  @click="openCard(member.id)"
                >
                  <el-avatar :src="member.avatar" :size="30" />
                  <span>{{ member.name }}</span>
                </button>
              </div>
            </div>
          </div>

          <div class="room-side__foot">
            <button type="button" class="room-share" @click="shareRoom">复制房间链接</button>
          </div>
        </aside>

        <section class="room-main">
          <div class="room-tabs">
            <button
              v-for="tabItem in tabs"
              :key="tabItem.key"
              type="button"
              class="room-tab"
              :class="{ 'is-active': tab === tabItem.key }"
              @click="tab = tabItem.key"
            >
              {{ tabItem.label }}<em>{{ tabItem.count }}</em>
            </button>
          </div>

          <div class="room-body scroll-thin">
            <template v-if="tab === 'overview'">
              <div class="stat-grid">
                <div v-for="item in stats" :key="item.label" class="stat">
                  <span>{{ item.label }}</span>
                  <strong>{{ item.value }}</strong>
                  <em v-if="item.hint">{{ item.hint }}</em>
                </div>
              </div>

              <section class="chart-card">
                <div class="chart-card__head">
                  <div>
                    <h3>消息活跃度</h3>
                    <p>近 24 小时共 {{ dayTotal }} 条消息</p>
                  </div>
                  <div class="chart-tabs">
                    <button type="button" :class="{ 'is-active': range === 'hour' }" @click="range = 'hour'">24 小时</button>
                    <button type="button" :class="{ 'is-active': range === 'day' }" @click="range = 'day'">近 7 天</button>
                  </div>
                </div>
                <div class="chart">
                  <div v-for="(point, index) in points" :key="`${range}-${index}`" class="chart__col" :title="`${point.label} · ${point.value} 条`">
                    <span class="chart__bar" :style="{ height: `${barHeight(point)}%` }" :class="{ 'is-zero': !point.value }" />
                    <small v-if="showLabel(index)">{{ point.label }}</small>
                  </div>
                </div>
              </section>
            </template>

            <template v-else-if="tab === 'members'">
              <div v-if="!info.topMembers?.length" class="room-empty">还没有成员发言</div>
              <button
                v-for="(member, index) in info.topMembers"
                :key="member.id"
                type="button"
                class="member-row"
                @click="openCard(member.id)"
              >
                <span class="member-row__rank">{{ index + 1 }}</span>
                <el-avatar :src="member.avatar" :size="32" />
                <span class="member-row__name">{{ member.name }}</span>
                <span class="member-row__count">{{ member.count }} 条消息</span>
                <span class="member-row__go">名片</span>
              </button>
            </template>

            <template v-else>
              <dl class="facts">
                <div><dt>创建时间</dt><dd>{{ formatDate(info.createdAt) }}</dd></div>
                <div><dt>累计消息</dt><dd>{{ info.messageCount }} 条</dd></div>
                <div><dt>话题讨论</dt><dd>{{ info.threadCount }} 条</dd></div>
                <div><dt>媒体文件</dt><dd>{{ info.mediaCount }} 个</dd></div>
                <div><dt>点播歌曲</dt><dd>{{ info.songCount }} 次</dd></div>
                <div><dt>置顶消息</dt><dd>{{ info.pinnedCount }} 条</dd></div>
              </dl>
            </template>
          </div>
        </section>
      </template>

      <div v-else-if="!loading" class="info__empty">房间信息加载失败，请稍后重试</div>
    </div>
  </el-dialog>
</template>

<script setup>
import { computed, ref } from 'vue'
import { useStore } from 'vuex'
import { ElMessage } from 'element-plus'

const store = useStore()
const range = ref('hour')
const tab = ref('overview')

const visible = computed({
  get: () => store.state.chat.roomInfo.open,
  set: (value) => (value ? null : store.dispatch('chat/closeRoomInfo'))
})

const info = computed(() => store.state.chat.roomInfo.data)
const loading = computed(() => store.state.chat.roomInfo.loading)
const room = computed(() => store.getters['chat/activeRoom'])

const tabs = computed(() => [
  { key: 'overview', label: '数据概览', count: info.value?.messageCount || 0 },
  { key: 'members', label: '活跃成员', count: info.value?.topMembers?.length || 0 },
  { key: 'archive', label: '房间档案', count: 6 }
])

const stats = computed(() => {
  if (!info.value) return []
  return [
    { label: '成员', value: info.value.memberCount, hint: `${info.value.onlineCount} 在线` },
    { label: '今日消息', value: info.value.todayCount, hint: `近 7 天 ${info.value.weekCount}` },
    { label: '累计消息', value: info.value.messageCount, hint: `话题 ${info.value.threadCount}` },
    { label: '媒体', value: info.value.mediaCount, hint: `点歌 ${info.value.songCount}` }
  ]
})

const points = computed(() => {
  if (!info.value) return []
  return range.value === 'hour' ? info.value.hourly || [] : info.value.daily || []
})

const maxValue = computed(() => Math.max(1, ...points.value.map((point) => point.value)))
const dayTotal = computed(() =>
  (info.value?.hourly || []).reduce((total, point) => total + point.value, 0)
)

function barHeight(point) {
  if (!point.value) return 3
  return Math.max(8, Math.round((point.value / maxValue.value) * 100))
}

function showLabel(index) {
  if (range.value === 'day') return true
  return index % 4 === 0 || index === points.value.length - 1
}

function formatDate(value) {
  if (!value) return '未知'
  return new Date(value).toLocaleDateString('zh-CN', { year: 'numeric', month: 'long', day: 'numeric' })
}

function openCard(userId) {
  store.dispatch('chat/openMemberCard', userId)
}

function copyRoomId() {
  const id = room.value?.id
  if (!id) return
  navigator.clipboard?.writeText(id).then(
    () => ElMessage.success('房间 ID 已复制'),
    () => ElMessage.warning('复制失败，请手动选择')
  )
}

function shareRoom() {
  const link = `${location.origin}/chat/?room=${room.value?.id || ''}`
  navigator.clipboard?.writeText(link).then(
    () => ElMessage.success('房间链接已复制'),
    () => ElMessage.warning('复制失败，请手动复制')
  )
}

function reset() {
  range.value = 'hour'
  tab.value = 'overview'
}
</script>

<style scoped>
.info {
  position: relative;
  display: grid;
  grid-template-columns: 348px minmax(0, 1fr);
  height: min(660px, 82vh);
  min-height: 420px;
  background: #fff;
  border-radius: 16px;
  overflow: hidden;
}

.info__close {
  position: absolute;
  top: 14px;
  right: 14px;
  z-index: 3;
  width: 28px;
  height: 28px;
  display: grid;
  place-items: center;
  border: none;
  border-radius: 8px;
  background: transparent;
  color: #8a9491;
}

.info__close:hover {
  background: #f1f4f3;
  color: var(--chat-text);
}

/* ---------- 左栏 ---------- */

.room-side {
  display: flex;
  flex-direction: column;
  min-height: 0;
  padding: 20px 18px 16px 20px;
  background: #f6f9f8;
  border-right: 1px solid rgba(0, 0, 0, 0.05);
}

.room-side__scroll {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  padding-right: 6px;
}

.room-hero {
  display: flex;
  gap: 14px;
  padding: 4px 0 12px;
}

.room-hero__mark {
  width: 72px;
  height: 72px;
  border-radius: 20px;
  display: grid;
  place-items: center;
  font-size: 32px;
  color: #fff;
  flex-shrink: 0;
  box-shadow: 0 10px 22px rgba(15, 118, 110, 0.2);
}

.room-hero__text {
  min-width: 0;
}

.room-hero__text h2 {
  margin: 4px 0 8px;
  font-size: 21px;
  font-weight: 700;
  color: #1f2a28;
  letter-spacing: -0.01em;
}

.room-hero__chips {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  margin: 0 0 6px;
}

.chip {
  display: inline-flex;
  align-items: center;
  height: 20px;
  padding: 0 8px;
  border-radius: 999px;
  font-size: 10.5px;
  font-weight: 600;
}

.chip--mint {
  background: #e6f2ee;
  color: #0f766e;
}

.chip--plain {
  background: rgba(0, 0, 0, 0.045);
  color: #6f7c79;
  font-weight: 500;
}

.room-hero__meta {
  margin: 0;
  font-size: 10.5px;
  color: #8a9491;
}

.room-side__topic {
  margin: 0 0 12px;
  padding: 10px 12px;
  font-size: 12.5px;
  line-height: 1.7;
  color: #4d5b58;
  background: #fff;
  border: 1px solid rgba(0, 0, 0, 0.045);
  border-radius: 10px;
}

.side-card {
  margin-bottom: 10px;
  padding: 11px 12px 12px;
  background: #fff;
  border: 1px solid rgba(0, 0, 0, 0.045);
  border-radius: 12px;
}

.side-card__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 9px;
  font-size: 11px;
  color: #8a9491;
}

.side-card__head em {
  font-style: normal;
  font-size: 10px;
  color: #a3aeab;
}

.side-stats {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 6px;
}

.side-stats div {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.side-stats strong {
  font-size: 15px;
  font-weight: 700;
  color: #26302e;
}

.side-stats span {
  font-size: 9.5px;
  color: #9aa4a1;
}

.side-rows {
  display: flex;
  flex-direction: column;
  gap: 7px;
}

.side-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  font-size: 10.5px;
  color: #8a9491;
}

.side-row strong {
  font-weight: 500;
  color: #4d5b58;
}

.side-row button {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  border: none;
  background: transparent;
  padding: 0;
  font-size: 10.5px;
  color: #4d5b58;
  max-width: 170px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.side-row button:hover {
  color: var(--chat-accent);
}

.avatar-strip {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.avatar-strip__item {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 3px;
  border: none;
  background: transparent;
  padding: 0;
  width: 46px;
}

.avatar-strip__item span {
  font-size: 9.5px;
  color: #6f7c79;
  max-width: 46px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.room-side__foot {
  padding-top: 12px;
}

.room-share {
  width: 100%;
  height: 40px;
  border: none;
  border-radius: 9px;
  background: #0f766e;
  color: #fff;
  font-size: 13px;
  font-weight: 600;
  transition: background 0.15s ease, transform 0.12s ease;
}

.room-share:hover {
  background: #0c635c;
}

.room-share:active {
  transform: scale(0.985);
}

/* ---------- 右栏 ---------- */

.room-main {
  display: flex;
  flex-direction: column;
  min-width: 0;
  min-height: 0;
  padding: 20px 22px 16px;
  background: #fbfcfc;
}

.room-tabs {
  display: flex;
  align-items: center;
  gap: 8px;
  padding-bottom: 12px;
  border-bottom: 1px solid rgba(0, 0, 0, 0.05);
  flex-shrink: 0;
}

.room-tab {
  height: 30px;
  padding: 0 12px;
  display: inline-flex;
  align-items: center;
  gap: 5px;
  border: none;
  border-radius: 999px;
  background: transparent;
  color: var(--chat-text-2);
  font-size: 12.5px;
  font-weight: 500;
  transition: background 0.15s ease, color 0.15s ease;
}

.room-tab em {
  font-style: normal;
  font-size: 10.5px;
  color: #9aa4a1;
}

.room-tab:hover {
  background: #f0f4f3;
}

.room-tab.is-active {
  background: var(--chat-accent);
  color: #fff;
}

.room-tab.is-active em {
  color: rgba(255, 255, 255, 0.78);
}

.room-body {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  padding: 14px 4px 4px 0;
}

.stat-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 8px;
  margin-bottom: 12px;
}

.stat {
  display: flex;
  flex-direction: column;
  gap: 3px;
  padding: 11px 12px;
  background: #fff;
  border: 1px solid rgba(0, 0, 0, 0.05);
  border-radius: 10px;
}

.stat span {
  font-size: 10px;
  color: #9aa4a1;
}

.stat strong {
  font-size: 19px;
  font-weight: 700;
  color: #26302e;
  line-height: 1.2;
}

.stat em {
  font-style: normal;
  font-size: 9.5px;
  color: #8a9491;
}

.chart-card {
  padding: 12px 14px 10px;
  background: #fff;
  border: 1px solid rgba(0, 0, 0, 0.05);
  border-radius: 12px;
}

.chart-card__head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 10px;
  margin-bottom: 10px;
}

.chart-card h3 {
  margin: 0 0 3px;
  font-size: 12.5px;
  font-weight: 600;
  color: #26302e;
}

.chart-card p {
  margin: 0;
  font-size: 10.5px;
  color: #9aa4a1;
}

.chart-tabs {
  display: flex;
  gap: 4px;
}

.chart-tabs button {
  height: 24px;
  padding: 0 9px;
  border: none;
  border-radius: 999px;
  background: #f2f6f4;
  color: #7c8885;
  font-size: 10.5px;
}

.chart-tabs button.is-active {
  background: var(--chat-accent-soft);
  color: var(--chat-accent);
  font-weight: 600;
}

.chart {
  display: flex;
  align-items: flex-end;
  gap: 4px;
  height: 150px;
  padding-top: 6px;
}

.chart__col {
  flex: 1;
  height: 100%;
  display: flex;
  flex-direction: column;
  justify-content: flex-end;
  align-items: center;
  gap: 5px;
}

.chart__bar {
  width: 100%;
  max-width: 18px;
  border-radius: 4px 4px 2px 2px;
  background: linear-gradient(180deg, #5fb7a7, #0f766e);
  opacity: 0.85;
  min-height: 3px;
}

.chart__bar.is-zero {
  background: #e8eeeb;
  opacity: 1;
}

.chart__col small {
  font-size: 9px;
  color: #a3aeab;
  white-space: nowrap;
}

.member-row {
  width: 100%;
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px 12px;
  margin-bottom: 8px;
  border: 1px solid rgba(0, 0, 0, 0.05);
  border-radius: 10px;
  background: #fff;
  text-align: left;
  transition: border-color 0.15s ease, box-shadow 0.15s ease;
}

.member-row:hover {
  border-color: rgba(15, 118, 110, 0.22);
  box-shadow: 0 4px 14px rgba(15, 118, 110, 0.06);
}

.member-row__rank {
  width: 18px;
  font-size: 11px;
  color: #a3aeab;
  text-align: center;
}

.member-row__name {
  flex: 1;
  font-size: 12.5px;
  font-weight: 500;
  color: #26302e;
}

.member-row__count {
  font-size: 11px;
  color: #8a9491;
}

.member-row__go {
  height: 24px;
  padding: 0 10px;
  display: inline-flex;
  align-items: center;
  border-radius: 999px;
  background: #e6f2ee;
  color: #0f766e;
  font-size: 11px;
  font-weight: 600;
}

.room-empty {
  padding: 60px 0;
  text-align: center;
  font-size: 12px;
  color: #a3aeab;
}

.facts {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 8px;
  margin: 0;
}

.facts div {
  display: flex;
  flex-direction: column;
  gap: 3px;
  padding: 11px 12px;
  background: #fff;
  border: 1px solid rgba(0, 0, 0, 0.05);
  border-radius: 10px;
}

.facts dt {
  font-size: 10px;
  color: #9aa4a1;
}

.facts dd {
  margin: 0;
  font-size: 14px;
  font-weight: 600;
  color: #26302e;
}

.info__empty {
  grid-column: 1 / -1;
  display: grid;
  place-items: center;
  min-height: 260px;
  font-size: 12px;
  color: var(--chat-text-3);
}

@media (max-width: 900px) {
  .info {
    grid-template-columns: minmax(0, 1fr);
    height: min(84vh, 760px);
    overflow-y: auto;
  }

  .room-side {
    border-right: none;
    border-bottom: 1px solid rgba(0, 0, 0, 0.05);
  }

  .room-side__scroll {
    overflow: visible;
  }

  .room-body {
    overflow: visible;
  }

  .stat-grid {
    grid-template-columns: 1fr 1fr;
  }
}
</style>

<style>
.room-info-dialog.el-dialog {
  max-width: 94vw;
  padding: 0;
  border-radius: 16px;
  overflow: hidden;
  background: #fff;
}

.room-info-dialog .el-dialog__header,
.room-info-dialog .el-dialog__headerbtn {
  display: none;
}

.room-info-dialog .el-dialog__body {
  padding: 0;
}
</style>
