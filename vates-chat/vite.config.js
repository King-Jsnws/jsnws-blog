import { fileURLToPath, URL } from 'node:url'
import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'

// 聊天室作为博客的 /chat 子路径运行（与参考站 https://lengxiqwq.com/chat/ 对齐）
export default defineConfig({
  base: '/chat/',
  plugins: [vue()],
  resolve: {
    alias: {
      '@': fileURLToPath(new URL('./src', import.meta.url))
    }
  },
  server: {
    host: '0.0.0.0',
    port: 8080,
    strictPort: true
  }
})
