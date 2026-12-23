<template>
  <div class="code-block">
    <div class="code-block__bar">
      <span class="code-block__lang">{{ languageLabel }}</span>
      <button type="button" class="code-block__copy" @click="copy">{{ copied ? '已复制' : '复制' }}</button>
    </div>
    <pre class="scroll-thin"><code class="hljs" v-html="html"></code></pre>
  </div>
</template>

<script setup>
import { computed, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { highlightCode } from '@/utils/markdown'

const props = defineProps({
  code: { type: Object, default: () => ({ language: 'text', code: '' }) }
})

const copied = ref(false)

const result = computed(() => highlightCode(props.code?.code, props.code?.language))
const html = computed(() => result.value.html)
const languageLabel = computed(() => (props.code?.language || 'text').toLowerCase())

async function copy() {
  const text = props.code?.code || ''
  try {
    await navigator.clipboard.writeText(text)
  } catch {
    const textarea = document.createElement('textarea')
    textarea.value = text
    document.body.appendChild(textarea)
    textarea.select()
    document.execCommand('copy')
    textarea.remove()
  }
  copied.value = true
  ElMessage.success('代码已复制')
  setTimeout(() => {
    copied.value = false
  }, 1600)
}
</script>
