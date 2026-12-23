<template>
  <div class="emoji-picker">
    <div v-if="title" class="emoji-picker__title">{{ title }}</div>
    <div class="emoji-grid">
      <button v-for="emoji in list" :key="emoji" type="button" class="emoji-grid__item" @click="$emit('select', emoji)">
        {{ emoji }}
      </button>
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'

const DEFAULT_EMOJIS = [
  '😀', '😄', '😁', '😆', '😅', '😂', '🙂', '😉',
  '😊', '😍', '🤔', '😎', '😭', '😤', '🥳', '🤝',
  '👏', '🙌', '👍', '👀', '🔥', '🎉', '❤️', '💯',
  '🚀', '✅', '❌', '☕', '🌙', '✨', '🍜', '⛺'
]

const props = defineProps({
  emojis: { type: Array, default: null },
  title: { type: String, default: '' }
})

defineEmits(['select'])

const list = computed(() => props.emojis || DEFAULT_EMOJIS)
</script>

<style scoped>
.emoji-picker {
  padding: 2px;
}

.emoji-picker__title {
  font-size: 11px;
  color: var(--chat-text-3);
  padding: 2px 4px 8px;
  font-weight: 500;
}

.emoji-grid {
  display: grid;
  grid-template-columns: repeat(8, 1fr);
  gap: 2px;
}

.emoji-grid__item {
  width: 28px;
  height: 28px;
  border: none;
  background: transparent;
  border-radius: 7px;
  font-size: 16px;
  line-height: 1;
  display: grid;
  place-items: center;
  transition: background 0.12s ease, transform 0.12s ease;
}

.emoji-grid__item:hover {
  background: #f0f2fa;
  transform: scale(1.12);
}
</style>
