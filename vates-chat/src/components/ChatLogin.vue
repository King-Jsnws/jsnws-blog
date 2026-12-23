<template>
  <div class="login-frame">
    <div class="login-card">
      <div class="login-brand">
        <span class="login-brand__mark">
          <svg viewBox="0 0 24 24" fill="none" aria-hidden="true">
            <path
              d="M4.5 6.8A3.8 3.8 0 0 1 8.3 3h7.4a3.8 3.8 0 0 1 3.8 3.8v4.9a3.8 3.8 0 0 1-3.8 3.8h-4.1L7 19.2v-3.7h-.2a2.3 2.3 0 0 1-2.3-2.3V6.8Z"
              fill="currentColor"
            />
          </svg>
        </span>
        <div>
          <h1>Vates Chat</h1>
          <p>使用博客账号进入团队聊天室</p>
        </div>
      </div>

      <el-form class="login-form" @submit.prevent="submit">
        <label class="login-field">
          <span>账号 / 邮箱</span>
          <el-input v-model="account" placeholder="请输入博客账号" autocomplete="username" @keyup.enter="submit" />
        </label>
        <label class="login-field">
          <span>密码</span>
          <el-input
            v-model="password"
            type="password"
            show-password
            placeholder="请输入密码"
            autocomplete="current-password"
            @keyup.enter="submit"
          />
        </label>

        <p v-if="error" class="login-error">{{ error }}</p>

        <el-button class="login-submit" type="primary" round :loading="loading" native-type="submit">
          {{ loading ? '正在登录…' : '进入聊天室' }}
        </el-button>
      </el-form>

      <p class="login-hint">登录态与博客前台共用，登录一次后回到 /chat/ 无需重复输入。</p>
    </div>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { login } from '@/utils/auth'

const account = ref('')
const password = ref('')
const loading = ref(false)
const error = ref('')

async function submit() {
  if (loading.value) return
  if (!account.value.trim() || !password.value) {
    error.value = '请输入账号和密码'
    return
  }
  loading.value = true
  error.value = ''
  try {
    await login(account.value.trim(), password.value)
    location.reload()
  } catch (err) {
    error.value = err.message || '登录失败'
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-frame {
  height: 100vh;
  height: 100dvh;
  display: grid;
  place-items: center;
  padding: 20px;
  background:
    radial-gradient(900px 500px at 12% 8%, #e0f1ec 0%, transparent 60%),
    radial-gradient(800px 500px at 92% 90%, #eef6e6 0%, transparent 62%),
    #f7fbf9;
}

.login-card {
  width: min(400px, 100%);
  padding: 32px 30px 24px;
  background: rgba(255, 255, 255, 0.94);
  border: 1px solid var(--chat-border);
  border-radius: 20px;
  box-shadow: 0 26px 70px rgba(23, 42, 38, 0.14);
  backdrop-filter: blur(12px);
}

.login-brand {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 26px;
}

.login-brand__mark {
  width: 46px;
  height: 46px;
  border-radius: 14px;
  display: grid;
  place-items: center;
  color: #fff;
  background: linear-gradient(140deg, #12968c, #0f766e 60%, #0d9488);
  box-shadow: 0 10px 22px rgba(15, 118, 110, 0.26);
}

.login-brand__mark svg {
  width: 24px;
  height: 24px;
}

.login-brand h1 {
  margin: 0 0 3px;
  font-size: 19px;
  font-weight: 700;
  letter-spacing: 0.01em;
}

.login-brand p {
  margin: 0;
  font-size: 12px;
  color: var(--chat-text-3);
}

.login-form {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.login-field {
  display: flex;
  flex-direction: column;
  gap: 7px;
}

.login-field span {
  font-size: 12px;
  font-weight: 600;
  color: var(--chat-text-2);
}

.login-error {
  margin: -4px 0 0;
  font-size: 12px;
  color: #e11d48;
}

.login-submit {
  width: 100%;
  height: 40px;
  font-weight: 600;
  letter-spacing: 0.02em;
}

.login-hint {
  margin: 18px 0 0;
  font-size: 11px;
  line-height: 1.6;
  color: var(--chat-text-3);
  text-align: center;
}
</style>
