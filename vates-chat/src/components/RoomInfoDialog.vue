<template>
  <el-dialog
    v-model="visible"
    width="700px"
    align-center
    class="plain-dialog room-info-dialog"
    :show-close="false"
    @closed="reset"
  >
    <div class="info" v-loading="loading">
      <header class="info__head">
        <div
          class="info__mark"
          :style="{ background: `linear-gradient(135deg, ${room?.theme?.[0] || '#6366f1'}, ${room?.theme?.[1] || '#8b5cf6'})` }"
        >
          {{ room?.icon || '#' }}
        </div>
        <div class="info__title">
          <h2>{{ room?.name || '房间信息' }}</h2>
          <p>{{ room?.topic || '这个房间还没有设置话题' }}</p>
        </div>
        <button type="button" class="info__close" aria-label="关闭" @click="visible = false">
          <el-icon><Close /></el-icon>
        </button>
      </header>

      <template v-if="info">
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

        <div class="info__grid">
          <section class="panel">
            <header><h3>活跃成员</h3><span>按房间消息数</span></header>
            <div v-if="!info.topMembers?.length" class="panel__empty">还没有成员发言</div>
            <button
              v-for="member in info.topMembers"
              :key="member.id"
              type="button"
              class="member-row"
              @click="openCard(member.id)"
            >
              <el-avatar :src="member.avatar" :size="28" />
              <span class="member-row__name">{{ member.name }}</span>
              <strong>{{ member.count }}</strong>
            </button>
          </section>

          <section class="panel">
            <header><h3>房间档案</h3><span>数据概览</span></header>
            <dl class="facts">
              <div><dt>创建时间</dt><dd>{{ formatDate(info.createdAt) }}</dd></div>
              <div><dt>累计消息</dt><dd>{{ info.messageCount }} 条</dd></div>
              <div><dt>话题讨论</dt><dd>{{ info.threadCount }} 条</dd></div>
              <div><dt>媒体文件</dt><dd>{{ info.mediaCount }} 个</dd></div>
              <div><dt>点播歌曲</dt><dd>{{ info.songCount }} 次</dd></div>
              <div><dt>置顶消息</dt><dd>{{ info.pinnedCount }} 条</dd></div>
            </dl>
          </section>
        </div>
      </template>

      <div v-else-if="!loading" class="info__empty">房间信息加载失败，请稍后重试</div>
    </div>
  </el-dialog>
</template>

<script setup>
import { computed, ref } from 'vue'
import { useStore } from 'vuex'

const store = useStore()
const range = ref('hour')

const visible = computed({
  get: () => store.state.chat.roomInfo.open,
  set: (value) => (value ? null : store.dispatch('chat/closeRoomInfo'))
})

const info = computed(() => store.state.chat.roomInfo.data)
const loading = computed(() => store.state.chat.roomInfo.loading)
const room = computed(() => store.getters['chat/activeRoom'])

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

function reset() {
  range.value = 'hour'
}
</script>

<style scoped>
.info {
  min-height: 320px;
}

.info__head {
  display: flex;
  align-items: center;
  gap: 13px;
  margin-bottom: 18px;
}

.info__mark {
  width: 50px;
  height: 50px;
  border-radius: 15px;
  display: grid;
  place-items: center;
  font-size: 23px;
  color: #fff;
  box-shadow: 0 8px 18px rgba(79, 70, 229, 0.22);
  flex-shrink: 0;
}

.info__title {
  flex: 1;
  min-width: 0;
}

.info__title h2 {
  margin: 0;
  font-size: 18px;
  font-weight: 650;
}

.info__title p {
  margin: 5px 0 0;
  font-size: 12px;
  color: var(--chat-text-3);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.info__close {
  width: 30px;
  height: 30px;
  border: none;
  border-radius: 9px;
  background: #f4f5fa;
  color: #6b7488;
  display: grid;
  place-items: center;
}

.stat-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 10px;
  margin-bottom: 16px;
}

.stat {
  padding: 12px 13px;
  border-radius: 13px;
  background: linear-gradient(150deg, #f8f9ff, #f2f4fc);
  border: 1px solid #eef0f8;
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.stat span {
  font-size: 10.5px;
  color: var(--chat-text-3);
}

.stat strong {
  font-size: 22px;
  font-weight: 650;
  color: var(--chat-accent);
  line-height: 1.15;
}

.stat em {
  font-style: normal;
  font-size: 10px;
  color: #98a1b4;
}

.chart-card {
  border: 1px solid var(--chat-border);
  border-radius: 15px;
  padding: 14px 16px 10px;
  margin-bottom: 16px;
}

.chart-card__head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  margin-bottom: 10px;
}

.chart-card__head h3 {
  margin: 0;
  font-size: 12.5px;
  font-weight: 600;
}

.chart-card__head p {
  margin: 3px 0 0;
  font-size: 10.5px;
  color: var(--chat-text-3);
}

.chart-tabs {
  display: flex;
  gap: 4px;
  background: #f4f5fa;
  padding: 3px;
  border-radius: 9px;
}

.chart-tabs button {
  border: none;
  background: transparent;
  padding: 4px 9px;
  border-radius: 7px;
  font-size: 10.5px;
  color: #7a8295;
}

.chart-tabs button.is-active {
  background: #fff;
  color: var(--chat-accent);
  font-weight: 600;
  box-shadow: 0 1px 4px rgba(30, 36, 50, 0.08);
}

.chart {
  height: 132px;
  display: flex;
  align-items: flex-end;
  gap: 3px;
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
  min-width: 0;
}

.chart__bar {
  width: 100%;
  max-width: 22px;
  border-radius: 5px 5px 2px 2px;
  background: linear-gradient(180deg, var(--chat-accent-2), var(--chat-accent));
  min-height: 3px;
  transition: height 0.3s ease;
}

.chart__bar.is-zero {
  background: #e8eaf3;
}

.chart__col small {
  font-size: 8.5px;
  color: #a2aabc;
  white-space: nowrap;
  transform: scale(0.9);
}

.info__grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 12px;
}

.panel {
  border: 1px solid var(--chat-border);
  border-radius: 15px;
  padding: 13px 14px;
}

.panel header {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  margin-bottom: 9px;
}

.panel header h3 {
  margin: 0;
  font-size: 12.5px;
  font-weight: 600;
}

.panel header span {
  font-size: 10px;
  color: var(--chat-text-3);
}

.panel__empty {
  padding: 18px 0;
  text-align: center;
  font-size: 11px;
  color: var(--chat-text-3);
}

.member-row {
  width: 100%;
  display: flex;
  align-items: center;
  gap: 8px;
  border: none;
  background: transparent;
  padding: 5px 4px;
  border-radius: 9px;
  text-align: left;
}

.member-row:hover {
  background: #f7f8fc;
}

.member-row > :deep(.el-avatar) {
  flex: 0 0 28px;
  width: 28px;
  min-width: 28px;
  height: 28px;
}

.member-row__name {
  flex: 1;
  min-width: 0;
  font-size: 11.5px;
  color: var(--chat-text-2);
}

.member-row strong {
  font-size: 11px;
  color: var(--chat-accent);
}

.facts {
  margin: 0;
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 6px 12px;
}

.facts div {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: 6px;
}

.facts dt {
  font-size: 10.5px;
  color: var(--chat-text-3);
  white-space: nowrap;
}

.facts dd {
  margin: 0;
  font-size: 10.5px;
  color: var(--chat-text-2);
  font-weight: 600;
  white-space: nowrap;
}

.info__empty {
  padding: 60px 0;
  text-align: center;
  color: var(--chat-text-3);
  font-size: 12px;
}

@media (max-width: 720px) {
  .stat-grid {
    grid-template-columns: repeat(2, 1fr);
  }

  .info__grid {
    grid-template-columns: 1fr;
  }
}
</style>
