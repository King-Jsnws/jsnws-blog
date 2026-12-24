<template>
  <div class="verify-page">
    <div class="verify-card">
      <div class="verify-brand">
        <el-avatar :size="52" :src="$store.state.webInfo.avatar">{{ initial }}</el-avatar>
        <h1>{{ siteName }}</h1>
        <p>管理后台登录</p>
      </div>

      <div class="verify-field">
        <label for="verify-account">账号</label>
        <el-input id="verify-account" v-model="account" size="large"
                  placeholder="用户名或绑定邮箱" autocomplete="username"></el-input>
      </div>

      <div class="verify-field">
        <label for="verify-password">密码</label>
        <el-input id="verify-password" v-model="password" type="password" size="large"
                  show-password placeholder="登录密码" autocomplete="current-password"
                  @keyup.enter="login()"></el-input>
      </div>

      <el-button type="primary" size="large" class="verify-submit" @click="login()">登录后台</el-button>

      <p class="verify-tip">仅站长与授权成员可进入后台，密码加密后提交。</p>
    </div>
  </div>
</template>

<script>
  import { allowAdminEntry } from "../../utils/adminEntry";
  import { resolveSiteName } from "../../utils/siteBrand";

  export default {
    name: "VerifyView",

    data() {
      return {
        redirect: this.$route.query.redirect,
        account: "",
        password: ""
      }
    },

    computed: {
      siteName() {
        return resolveSiteName(this.$store.state.webInfo);
      },

      initial() {
        return this.siteName.slice(0, 1).toUpperCase();
      }
    },

    methods: {
      login() {
        if (this.$common.isEmpty(this.account) || this.$common.isEmpty(this.password)) {
          this.$message({
            message: "请输入账号或密码！",
            type: "error"
          });
          return;
        }

        let user = {
          account: this.account.trim(),
          password: this.$common.encrypt(this.password.trim()),
          isAdmin: true
        };

        this.$http.post("/user/login", user, true, false)
          .then((res) => {
            if (!this.$common.isEmpty(res.data)) {
              localStorage.setItem("adminToken", res.data.accessToken);
              this.$store.commit("loadCurrentAdmin", res.data);
              // 登录成功即写入后台进入标记：维护状态下也能从登录页直接进后台恢复站点
              allowAdminEntry();
              this.account = "";
              this.password = "";
              // 只接受站内路径，直接访问 /verify 或传入外部地址时后台仪表盘
              const target = typeof this.redirect === "string" && this.redirect.startsWith("/") ? this.redirect : "/welcome";
              this.$router.push(target);
            }
          })
          .catch((error) => {
            this.$message({
              message: error.message,
              type: "error"
            });
          });
      }
    }
  }
</script>

<style scoped>
  /* 登录页不在后台布局内，取不到 .admin-shell 的 token，沿用站点主题变量 */
  .verify-page {
    display: flex;
    align-items: center;
    justify-content: center;
    min-height: 100vh;
    padding: 24px;
    background-color: var(--background);
    background-image: var(--backgroundPicture, url('/images/login-bg.4f8a16.webp'));
    background-position: center center;
    background-size: cover;
    background-repeat: no-repeat;
  }

  .verify-card {
    width: 100%;
    max-width: 380px;
    padding: 34px 32px 26px;
    border-radius: 18px;
    border: 1px solid var(--borderColor);
    /* 用站点卡片色而不是半透明白：背景图很亮时也能保证表单文字对比度 */
    background: var(--cardBg, #fff);
    box-shadow: 0 24px 60px -30px rgba(0, 0, 0, 0.45);
  }

  .verify-brand {
    display: flex;
    flex-direction: column;
    align-items: center;
    gap: 8px;
    margin-bottom: 24px;
    text-align: center;
  }

  .verify-brand h1 {
    margin: 4px 0 0;
    font-size: 19px;
    font-weight: 700;
    letter-spacing: 0.5px;
    color: var(--fontColor, #1f2937);
  }

  .verify-brand p {
    margin: 0;
    font-size: 12px;
    letter-spacing: 0.08em;
    color: var(--maxGreyFont, #64748b);
    opacity: 0.7;
  }

  .verify-field {
    margin-bottom: 16px;
  }

  .verify-field label {
    display: block;
    margin-bottom: 6px;
    font-size: 13px;
    font-weight: 500;
    color: var(--fontColor, #475467);
  }

  /* 输入框跟随主题，避免深色下深底配灰字发闷 */
  .verify-field :deep(.el-input__wrapper) {
    border-radius: 10px;
    background: var(--subtleBg);
    box-shadow: 0 0 0 1px var(--borderColor) inset;
  }

  .verify-field :deep(.el-input__wrapper.is-focus) {
    box-shadow: 0 0 0 1px var(--themeBackground) inset;
  }

  .verify-submit {
    width: 100%;
    height: 42px;
    margin-top: 6px;
    border-radius: 10px;
    font-size: 14px;
    font-weight: 600;
  }

  .verify-tip {
    margin: 18px 0 0;
    font-size: 12px;
    line-height: 1.7;
    text-align: center;
    color: var(--maxGreyFont, #98a2b3);
    opacity: 0.75;
  }
</style>
