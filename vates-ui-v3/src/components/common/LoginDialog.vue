<template>
  <!-- 首页/任意前台页弹出的登录框：供 ?login=1&redirect=xxx 与站外页面回跳使用 -->
  <el-dialog v-model="visible"
             :title="title"
             width="380px"
             align-center
             append-to-body
             :close-on-click-modal="false"
             class="login-dialog"
             @closed="reset">
    <p class="login-dialog__tip">{{ tip }}</p>
    <div class="login-dialog__field">
      <el-input v-model="account"
                placeholder="账号 / 邮箱"
                clearable
                autocomplete="username"
                @keyup.enter="submit"></el-input>
    </div>
    <div class="login-dialog__field">
      <el-input v-model="password"
                type="password"
                placeholder="密码"
                show-password
                autocomplete="current-password"
                @keyup.enter="submit"></el-input>
    </div>
    <template #footer>
      <el-button @click="visible = false">取消</el-button>
      <el-button type="primary" :loading="loading" @click="submit">登 录</el-button>
    </template>
  </el-dialog>
</template>

<script>
  export default {
    name: 'LoginDialog',

    props: {
      modelValue: {
        type: Boolean,
        default: false
      },
      title: {
        type: String,
        default: '登录博客账号'
      },
      tip: {
        type: String,
        default: '登录后即可继续操作，账号与博客前台一致。'
      }
    },

    emits: ['update:modelValue', 'success'],

    data() {
      return {
        account: '',
        password: '',
        loading: false
      }
    },

    computed: {
      visible: {
        get() {
          return this.modelValue
        },
        set(value) {
          this.$emit('update:modelValue', value)
        }
      }
    },

    methods: {
      reset() {
        this.account = ''
        this.password = ''
        this.loading = false
      },

      submit() {
        if (this.loading) {
          return
        }
        if (this.$common.isEmpty(this.account) || this.$common.isEmpty(this.password)) {
          this.$message({
            message: '请输入账号或密码！',
            type: 'error'
          })
          return
        }
        this.loading = true
        // 与 /user 页登录保持一致：密码 AES 加密后表单提交
        this.$http.post('/user/login', {
          account: this.account.trim(),
          password: this.$common.encrypt(this.password.trim())
        }, false, false)
          .then((res) => {
            if (this.$common.isEmpty(res.data)) {
              return
            }
            this.$store.commit('loadCurrentUser', res.data)
            localStorage.setItem('userToken', res.data.accessToken)
            // 1 主理人 / 2 管理员 / 3 作者 / 5 AI 站长可进入后台
            if (res.data.isBoss || [1, 2, 3, 5].includes(res.data.userType)) {
              this.$store.commit('loadCurrentAdmin', res.data)
              localStorage.setItem('adminToken', res.data.accessToken)
            } else {
              this.$store.commit('loadCurrentAdmin', {})
              localStorage.removeItem('adminToken')
            }
            this.account = ''
            this.password = ''
            this.visible = false
            this.$emit('success', res.data)
          })
          .catch((error) => {
            this.$message({
              message: error.message,
              type: 'error'
            })
          })
          .finally(() => {
            this.loading = false
          })
      }
    }
  }
</script>

<style scoped>
  .login-dialog__tip {
    margin: 0 0 14px;
    font-size: 13px;
    line-height: 1.7;
    color: var(--fontColor, #475569);
    opacity: .72;
  }

  .login-dialog__field {
    margin-bottom: 12px;
  }
</style>
