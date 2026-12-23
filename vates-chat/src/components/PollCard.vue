<template>
  <div v-if="poll" class="poll-card">
    <div class="poll-head">
      <span class="poll-tag">投票</span>
      <strong>{{ poll.question }}</strong>
    </div>
    <div class="poll-options">
      <button
        v-for="(option, index) in poll.options"
        :key="index"
        type="button"
        class="poll-option"
        :class="{ 'is-mine': option.mine, 'is-voted': poll.voted }"
        :disabled="disabled"
        @click="$emit('vote', index)"
      >
        <span class="poll-option__bar" :style="{ width: percent(option) }" />
        <span class="poll-option__label">
          <el-icon v-if="option.mine"><CircleCheckFilled /></el-icon>
          {{ option.text }}
        </span>
        <span class="poll-option__count">{{ option.count }} 票 · {{ percent(option) }}</span>
      </button>
    </div>
    <div class="poll-foot">
      <span>{{ poll.total }} 人已投</span>
      <span>{{ poll.voted ? '再次点击可取消或改投' : '点击选项投票' }}</span>
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  poll: { type: Object, default: null },
  disabled: { type: Boolean, default: false }
})

defineEmits(['vote'])

const percent = computed(() => (option) => {
  const total = props.poll?.total || 0
  if (!total) return '0%'
  return `${Math.round((option.count / total) * 100)}%`
})
</script>

<style scoped>
.poll-card {
  width: min(420px, 100%);
  padding: 13px 15px 11px;
  background: #fff;
  border: 1px solid #e8eaf3;
  border-radius: 4px 14px 14px 14px;
  box-shadow: 0 3px 14px rgba(30, 36, 50, 0.05);
}

.poll-head {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 11px;
}

.poll-tag {
  font-size: 9.5px;
  font-weight: 700;
  letter-spacing: 0.06em;
  color: var(--chat-accent);
  background: var(--chat-accent-soft);
  border-radius: 5px;
  padding: 2px 6px;
  flex-shrink: 0;
}

.poll-head strong {
  font-size: 13px;
  font-weight: 600;
  color: #2f3646;
  line-height: 1.5;
}

.poll-options {
  display: flex;
  flex-direction: column;
  gap: 7px;
}

.poll-option {
  position: relative;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  width: 100%;
  min-height: 34px;
  padding: 0 11px;
  border: 1px solid #e7eaf3;
  border-radius: 9px;
  background: #fbfbfe;
  font-size: 12px;
  color: #3d4557;
  text-align: left;
  overflow: hidden;
  transition: border-color 0.15s ease, background 0.15s ease;
}

.poll-option:hover:not(:disabled) {
  border-color: #c7cff5;
  background: #fff;
}

.poll-option:disabled {
  cursor: default;
}

.poll-option__bar {
  position: absolute;
  left: 0;
  top: 0;
  bottom: 0;
  background: linear-gradient(90deg, rgba(15, 118, 110, 0.13), rgba(13, 148, 136, 0.09));
  transition: width 0.3s ease;
}

.poll-option.is-mine {
  border-color: #c7d0fc;
  background: #f5f6ff;
}

.poll-option.is-mine .poll-option__bar {
  background: linear-gradient(90deg, rgba(15, 118, 110, 0.24), rgba(13, 148, 136, 0.16));
}

.poll-option__label {
  position: relative;
  display: inline-flex;
  align-items: center;
  gap: 4px;
  font-weight: 500;
  z-index: 1;
}

.poll-option__label .el-icon {
  color: var(--chat-accent);
  font-size: 13px;
}

.poll-option__count {
  position: relative;
  flex-shrink: 0;
  font-size: 10.5px;
  color: #8a93a6;
  z-index: 1;
}

.poll-foot {
  display: flex;
  justify-content: space-between;
  gap: 10px;
  margin-top: 9px;
  font-size: 10px;
  color: #a2aabc;
}
</style>
