<template>
  <div class="login-frame">
    <div class="login-card">
      <aside class="login-visual">
        <div class="login-visual__brand">
          <span class="login-visual__mark">
            <svg viewBox="0 0 24 24" fill="none" aria-hidden="true">
              <path
                d="M4.5 6.8A3.8 3.8 0 0 1 8.3 3h7.4a3.8 3.8 0 0 1 3.8 3.8v4.9a3.8 3.8 0 0 1-3.8 3.8h-4.1L7 19.2v-3.7h-.2a2.3 2.3 0 0 1-2.3-2.3V6.8Z"
                fill="currentColor"
              />
            </svg>
          </span>
          <div>
            <strong>Vates Chat</strong>
            <span>团队聊天室</span>
          </div>
        </div>

        <h1>在房间里，<br />和伙伴实时聊。</h1>
        <p class="login-visual__desc">消息、话题、点歌与通知实时同步，登录态与博客前台共用。</p>

        <div class="login-visual__art" aria-hidden="true">
          <span class="bubble bubble--a">今天把歌单补完了</span>
          <span class="bubble bubble--b">收到，晚点一起听</span>
          <span class="bubble bubble--c">已加入歌单 · 夜间专注</span>
        </div>

        <ul class="login-visual__points">
          <li><i />房间与成员实时在线</li>
          <li><i />歌词同步与命名歌单</li>
          <li><i />Web Push 离线提醒</li>
        </ul>
      </aside>

      <div class="login-panel">
        <h2>欢迎回来</h2>
        <p class="login-panel__sub">使用博客账号进入聊天室</p>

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

        <p class="login-hint">登录一次后回到 /chat/ 无需重复输入，右上角可随时退出。</p>
      </div>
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
  padding: 24px;
  background: transparent;
}

.login-card {
  width: min(880px, 100%);
  display: grid;
  grid-template-columns: 1.04fr 1fr;
  background: rgba(255, 255, 255, 0.92);
  border: 1px solid rgba(255, 255, 255, 0.75);
  border-radius: 20px;
  overflow: hidden;
  box-shadow: 0 30px 80px rgba(18, 44, 38, 0.18);
  backdrop-filter: blur(18px);
}

.login-visual {
  position: relative;
  display: flex;
  flex-direction: column;
  padding: 30px 30px 26px;
  background:
    radial-gradient(420px 260px at 88% 4%, rgba(255, 255, 255, 0.55), transparent 65%),
    linear-gradient(155deg, #cfe9df 0%, #dcefdc 52%, #efe6d2 100%);
  overflow: hidden;
}

.login-visual::after {
  content: '';
  position: absolute;
  right: -70px;
  bottom: -90px;
  width: 260px;
  height: 260px;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.28);
}

.login-visual__brand {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 26px;
}

.login-visual__mark {
  width: 38px;
  height: 38px;
  border-radius: 11px;
  display: grid;
  place-items: center;
  background: #0f766e;
  color: #fff;
  box-shadow: 0 8px 18px rgba(15, 118, 110, 0.28);
}

.login-visual__mark svg {
  width: 21px;
  height: 21px;
}

.login-visual__brand div {
  display: flex;
  flex-direction: column;
  gap: 1px;
}

.login-visual__brand strong {
  font-size: 13.5px;
  font-weight: 700;
  color: #143a34;
}

.login-visual__brand span {
  font-size: 10.5px;
  color: #4d6a62;
}

.login-visual h1 {
  margin: 0 0 10px;
  font-size: 27px;
  line-height: 1.35;
  font-weight: 700;
  letter-spacing: -0.015em;
  color: #143a34;
}

.login-visual__desc {
  margin: 0 0 20px;
  font-size: 12px;
  line-height: 1.7;
  color: #46655c;
  max-width: 300px;
}

.login-visual__art {
  position: relative;
  display: flex;
  flex-direction: column;
  gap: 8px;
  margin-bottom: 22px;
  max-width: 300px;
}

.bubble {
  align-self: flex-start;
  padding: 8px 12px;
  border-radius: 0 14px 14px 14px;
  background: rgba(255, 255, 255, 0.82);
  border: 1px solid rgba(255, 255, 255, 0.7);
  font-size: 11.5px;
  color: #2f4a44;
  box-shadow: 0 6px 16px rgba(30, 70, 60, 0.06);
}

.bubble--b {
  align-self: flex-end;
  border-radius: 14px 0 14px 14px;
  background: rgba(15, 118, 110, 0.92);
  border-color: transparent;
  color: #fff;
}

.bubble--c {
  align-self: flex-start;
  background: rgba(255, 255, 255, 0.62);
  color: #4d6a62;
  font-size: 11px;
}

.login-visual__points {
  list-style: none;
  margin: auto 0 0;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: 7px;
}

.login-visual__points li {
  display: flex;
  align-items: center;
  gap: 7px;
  font-size: 11px;
  color: #46655c;
}

.login-visual__points i {
  width: 5px;
  height: 5px;
  border-radius: 50%;
  background: #0f766e;
  flex-shrink: 0;
}

.login-panel {
  padding: 42px 38px 30px;
  display: flex;
  flex-direction: column;
  justify-content: center;
  background: #fff;
}

.login-panel h2 {
  margin: 0 0 6px;
  font-size: 21px;
  font-weight: 700;
  color: #1f2a28;
  letter-spacing: -0.01em;
}

.login-panel__sub {
  margin: 0 0 26px;
  font-size: 12px;
  color: #8a9491;
}

.login-field {
  display: flex;
  flex-direction: column;
  gap: 6px;
  margin-bottom: 14px;
}

.login-field > span {
  font-size: 11px;
  font-weight: 500;
  color: #5c6b67;
}

.login-error {
  margin: 0 0 10px;
  font-size: 11px;
  color: #c53030;
}

.login-submit {
  width: 100%;
  height: 40px;
  margin-top: 6px;
  font-size: 13px;
  font-weight: 600;
}

.login-hint {
  margin: 16px 0 0;
  font-size: 10.5px;
  line-height: 1.6;
  color: #a3aeab;
}

@media (max-width: 760px) {
  .login-card {
    grid-template-columns: minmax(0, 1fr);
  }

  .login-visual {
    padding: 22px 22px 20px;
  }

  .login-visual h1 {
    font-size: 22px;
  }

  .login-visual__art,
  .login-visual__points {
    display: none;
  }

  .login-panel {
    padding: 26px 24px 22px;
  }
}
</style>
