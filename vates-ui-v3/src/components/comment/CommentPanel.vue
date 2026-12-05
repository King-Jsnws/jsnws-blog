<template>
  <!-- 留言 / 文章评论共用面板：规则 + 输入栏 + 列表，结构与样式只在留言页维护一份 -->
  <div class="comment-panel">
    <div class="panel-rules">
      <div class="panel-rules-icon" aria-hidden="true">
        <svg viewBox="0 0 24 24" width="17" height="17" aria-hidden="true">
          <circle cx="12" cy="12" r="9" fill="none" stroke="currentColor" stroke-width="2"/>
          <path fill="currentColor" d="M11 10.5h2V17h-2zM11 7h2v2.2h-2z"/>
        </svg>
      </div>
      <div class="panel-rules-body">
        <div class="panel-rules-title">{{ rulesTitle }}</div>
        <ul class="panel-rules-list">
          <li v-for="(rule, index) in rules" :key="index">{{ rule }}</li>
        </ul>
      </div>
    </div>
    <div class="panel-bar">
      <span class="identity-v-wrap">
        <div class="panel-bar-avatar">
          <img v-if="userAvatar" :src="userAvatar" alt=""/>
          <span v-else>匿</span>
        </div>
        <span class="identity-v-badge" v-if="userHasIdentity" title="认证身份">
          <svg viewBox="0 0 24 24" aria-hidden="true"><path fill="#ffffff" d="M6.2 4.5h3.3l2.5 9.6 2.5-9.6h3.3L13.9 20h-3.8z"/></svg>
        </span>
      </span>
      <div class="panel-bar-input-wrap">
        <FloatInput input-id="panel-bar-input"
                    v-model="messageText"
                    label="说点什么，留下你的足迹...">
          <input id="panel-bar-input"
                 ref="messageInput"
                 class="panel-bar-input"
                 v-model="messageText"
                 maxlength="300"
                 @keyup.enter="publishMessage"/>
        </FloatInput>
        <el-popover v-model:visible="showEmoji"
                    :width="316"
                    placement="bottom-end"
                    trigger="click"
                    :show-arrow="false"
                    :offset="10"
                    popper-class="comment-panel-emoji-popper">
          <template #reference>
            <button class="panel-bar-emoji" type="button" aria-label="表情"
                    @click="rememberCaret">
              <i class="fa fa-smile-o"></i>
            </button>
          </template>
          <EmojiPanel @select="addEmoji"/>
        </el-popover>
      </div>
      <div class="panel-bar-actions">
        <span v-if="!isLogin" class="panel-bar-login" @click="$router.push('/user')">登录</span>
        <span class="panel-bar-count">{{ messageText.length }}/300</span>
        <button class="panel-bar-publish" @click="publishMessage">发送</button>
      </div>
    </div>
    <div class="panel-comments">
      <Comment ref="comment"
               :source="source"
               :type="type"
               :userId="userId"
               :hideCommentInput="true"
               :cardList="true"/>
    </div>
  </div>
</template>

<script>
  import FloatInput from "@/components/common/FloatInput.vue";
  import Comment from "./Comment.vue";
  import EmojiPanel from "./EmojiPanel.vue";

  export default {
    name: "CommentPanel",
    components: {
      Comment,
      EmojiPanel,
      FloatInput
    },
    props: {
      // message=留言页；article=文章评论，仅切换规则文案，结构与交互完全一致
      type: {
        type: String,
        default: "message"
      },
      source: {
        type: Number
      },
      userId: {
        type: Number
      }
    },
    data() {
      return {
        messageText: "",
        showEmoji: false,
        emojiCaret: null
      };
    },
    computed: {
      isArticle() {
        return this.type === "article";
      },
      rulesTitle() {
        return this.isArticle ? "评论规则" : "留言规则";
      },
      rules() {
        if (this.isArticle) {
          return [
            "请文明发言，禁止发布违法、违规、广告类内容",
            "欢迎分享你的想法，也可以提出对网站的建议",
            "系统会自动记录留言 IP 及地理位置信息用于安全审核",
            "遵守社区规范，共同维护友好的交流环境",
            "你的每一条评论都是对我最大的支持"
          ];
        }
        return [
          "请文明发言，禁止发布违法、违规、广告类内容",
          "留言内容支持 300 字以内，可回复他人留言",
          "系统会自动记录留言 IP 及地理位置信息用于安全审核",
          "遵守社区规范，共同维护友好的交流环境"
        ];
      },
      isLogin() {
        return !this.$common.isEmpty(this.$store.state.currentUser);
      },
      userAvatar() {
        if (!this.isLogin) {
          return "";
        }
        return this.$store.state.currentUser.avatar || "";
      },
      // 头像认证角标：主理人 / AI 站长 / 管理员才显示
      userHasIdentity() {
        if (!this.isLogin) {
          return false;
        }
        const user = this.$store.state.currentUser;
        const type = Number(user.userType);
        return user.isBoss === true || type === 1 || type === 2 || type === 5;
      }
    },
    methods: {
      // 打开表情面板前记录光标位置，表情插入到光标处
      rememberCaret() {
        const input = this.$refs.messageInput;
        this.emojiCaret = input ? input.selectionStart : this.messageText.length;
      },
      // 插入表情：面板抛出的就是 Waline 语法 token，走 v-model 同步，字数统计与 300 字上限一并生效
      addEmoji(token) {
        const length = this.messageText.length;
        const caret = this.emojiCaret === null || this.emojiCaret > length
          ? length : this.emojiCaret;
        const next = this.messageText.slice(0, caret) + token + this.messageText.slice(caret);
        if (next.length > 300) {
          this.$message({
            message: "留言内容不能超过300字！",
            type: "warning"
          });
          return;
        }
        this.messageText = next;
        this.emojiCaret = caret + token.length;
      },
      // 发布：复用 Comment 内部提交逻辑，接口与列表刷新保持一致
      publishMessage() {
        if (this.messageText.trim() === "") {
          this.$message({
            message: "你还没写呢~",
            type: "warning"
          });
          return;
        }

        this.$refs.comment.submitComment(this.messageText.trim());
        this.messageText = "";
      }
    }
  }
</script>

<style scoped>
  /* 规则卡 + 输入栏 + 列表共用的外框：沿用全站统一卡片外壳 */
  .comment-panel {
    width: 100%;
    margin-bottom: var(--ui-page-gap);
    border: var(--ui-card-border);
    border-radius: var(--ui-card-radius);
    background: var(--ui-card-bg);
    box-shadow: var(--ui-card-shadow);
    overflow: hidden;
  }

  /* 输入栏：底色交给共用外框（透明），只用一条细分隔线与上面的规则卡分层 */
  .panel-bar {
    --bar-avatar: #0f9f91;
    --bar-count: #64748b;
    display: flex;
    align-items: center;
    gap: 12px;
    box-sizing: border-box;
    width: 100%;
    padding: 14px 18px;
    border-top: 1px solid rgba(0, 0, 0, 0.12);
    background: transparent;
  }

  html.dark .panel-bar {
    --bar-count: #a8c4bf;
    border-top-color: rgba(255, 255, 255, 0.12);
  }

  .panel-bar-avatar {
    flex-shrink: 0;
    width: 36px;
    height: 36px;
    border-radius: 50%;
    overflow: hidden;
    background: var(--bar-avatar);
    color: #fff;
    font-size: var(--text-sm);
    line-height: var(--leading-sm);
    line-height: 36px;
    text-align: center;
    user-select: none;
  }

  .panel-bar-avatar img {
    display: block;
    width: 100%;
    height: 100%;
    object-fit: cover;
  }

  /* 输入框容器：作为表情按钮的定位参照 */
  .panel-bar-input-wrap {
    position: relative;
    display: flex;
    flex: 1 1 0;
    min-width: 0;
  }

  /* 表情按钮：嵌在输入胶囊内部右端，透明底 + 中性灰实线，hover 转虚线 */
  .panel-bar-emoji {
    position: absolute;
    top: 50%;
    right: 5px;
    transform: translateY(-50%);
    display: inline-flex;
    align-items: center;
    justify-content: center;
    width: 28px;
    height: 28px;
    padding: 0;
    border: 1px solid rgba(120, 120, 120, 0.16);
    border-radius: 50%;
    background: transparent;
    color: var(--textBlue);
    font-size: var(--text-md);
    line-height: var(--leading-md);
    cursor: pointer;
    box-shadow:
      0 2px 5px rgba(38, 38, 38, 0.07),
      0 1px 2px rgba(38, 38, 38, 0.04),
      inset 0 1px 0 rgba(255, 255, 255, 0.8),
      inset 0 -1px 0 rgba(112, 112, 112, 0.1);
    transition: color 0.22s ease, box-shadow 0.22s ease, border-color 0.22s ease, background-color 0.22s ease;
  }

  .panel-bar-emoji:hover {
    border-style: dashed;
    border-color: rgba(120, 120, 120, 0.42);
    background: transparent;
    box-shadow:
      0 3px 6px rgba(38, 38, 38, 0.1),
      0 1px 2px rgba(38, 38, 38, 0.05),
      inset 0 1px 0 rgba(255, 255, 255, 0.9),
      inset 0 -1px 0 rgba(112, 112, 112, 0.16);
  }

  .panel-bar-emoji:active {
    border-style: dashed;
    border-color: rgba(120, 120, 120, 0.42);
    box-shadow:
      0 3px 6px rgba(38, 38, 38, 0.1),
      0 1px 2px rgba(38, 38, 38, 0.05),
      inset 0 1px 0 rgba(255, 255, 255, 0.9),
      inset 0 -1px 0 rgba(112, 112, 112, 0.16);
    scale: 0.95;
  }

  html.dark .panel-bar-emoji {
    border-color: rgba(255, 255, 255, 0.16);
    color: var(--textBlue);
    box-shadow:
      0 2px 5px rgba(0, 0, 0, 0.3),
      0 1px 2px rgba(0, 0, 0, 0.24),
      inset 0 1px 0 rgba(255, 255, 255, 0.06),
      inset 0 -1px 0 rgba(0, 0, 0, 0.3);
  }

  html.dark .panel-bar-emoji:hover,
  html.dark .panel-bar-emoji:active {
    border-color: rgba(255, 255, 255, 0.4);
    box-shadow:
      0 3px 6px rgba(0, 0, 0, 0.38),
      0 1px 2px rgba(0, 0, 0, 0.28),
      inset 0 1px 0 rgba(255, 255, 255, 0.1),
      inset 0 -1px 0 rgba(0, 0, 0, 0.34);
  }

  .panel-bar-input {
    display: block;
    box-sizing: border-box;
    width: 100%;
    height: 38px;
    padding: 0 42px 0 26px;
    border: none;
    border-radius: var(--radius-pill);
    outline: none;
    background: #fff;
    color: #333;
    font-size: var(--text-sm);
    line-height: var(--leading-sm);
  }

  /* 浮动标签：同一套 FloatInput，按留言输入栏的胶囊规格覆盖变量 */
  .panel-bar-input-wrap :deep(.float-field) {
    flex: 1 1 0;
    min-width: 0;
    --float-radius: 999px;
    --float-notch-left: 22px;
    --float-border-color: rgba(17, 48, 44, 0.12);
    --float-label-color: #757575;
    --float-label-active-color: #333;
    --float-accent-color: #0db7be;
    --float-label-halo: var(--cardBg);
    --float-margin-bottom: 0;
  }

  html.dark .panel-bar-input-wrap :deep(.float-field) {
    --float-border-color: rgba(17, 48, 44, 0.16);
    --float-label-active-color: #e2e8f0;
    --float-accent-color: #7fe3d8;
  }

  .panel-bar-input-wrap :deep(.float-field:focus-within .float-label),
  .panel-bar-input-wrap :deep(.float-field.is-filled .float-label) {
    background: transparent;
  }

  .panel-bar-actions {
    display: flex;
    align-items: center;
    flex-shrink: 0;
    gap: 12px;
  }

  /* 未登录「登录」：透明底 + 中性灰实线 */
  .panel-bar-login {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    box-sizing: border-box;
    height: 34px;
    padding: 6px 12px;
    border: 1px solid rgba(120, 120, 120, 0.16);
    border-radius: var(--radius-md);
    background: transparent;
    color: var(--textBlue);
    font-size: var(--text-sm);
    line-height: var(--leading-sm);
    font-weight: 500;
    line-height: 20px;
    cursor: pointer;
    user-select: none;
    box-shadow:
      0 2px 5px rgba(38, 38, 38, 0.07),
      0 1px 2px rgba(38, 38, 38, 0.04),
      inset 0 1px 0 rgba(255, 255, 255, 0.8),
      inset 0 -1px 0 rgba(112, 112, 112, 0.1);
    transition: color 0.22s ease, box-shadow 0.22s ease, border-color 0.22s ease, background-color 0.22s ease;
  }

  .panel-bar-login:hover {
    border-style: dashed;
    border-color: rgba(120, 120, 120, 0.42);
    color: var(--textBlue);
    box-shadow:
      0 3px 6px rgba(38, 38, 38, 0.1),
      0 1px 2px rgba(38, 38, 38, 0.05),
      inset 0 1px 0 rgba(255, 255, 255, 0.9),
      inset 0 -1px 0 rgba(112, 112, 112, 0.16);
  }

  .panel-bar-login:active {
    border-style: dashed;
    border-color: rgba(120, 120, 120, 0.42);
    box-shadow:
      0 3px 6px rgba(38, 38, 38, 0.1),
      0 1px 2px rgba(38, 38, 38, 0.05),
      inset 0 1px 0 rgba(255, 255, 255, 0.9),
      inset 0 -1px 0 rgba(112, 112, 112, 0.16);
    scale: 0.95;
  }

  html.dark .panel-bar-login {
    border-color: rgba(255, 255, 255, 0.16);
    color: var(--textBlue);
    box-shadow:
      0 2px 5px rgba(0, 0, 0, 0.3),
      0 1px 2px rgba(0, 0, 0, 0.24),
      inset 0 1px 0 rgba(255, 255, 255, 0.06),
      inset 0 -1px 0 rgba(0, 0, 0, 0.3);
  }

  html.dark .panel-bar-login:hover,
  html.dark .panel-bar-login:active {
    border-color: rgba(255, 255, 255, 0.4);
    color: var(--textBlue);
    box-shadow:
      0 3px 6px rgba(0, 0, 0, 0.38),
      0 1px 2px rgba(0, 0, 0, 0.28),
      inset 0 1px 0 rgba(255, 255, 255, 0.1),
      inset 0 -1px 0 rgba(0, 0, 0, 0.34);
  }

  .panel-bar-count {
    color: var(--bar-count);
    font-size: var(--text-xs);
    line-height: var(--leading-xs);
    white-space: nowrap;
    user-select: none;
  }

  /* 「发送」：透明底 + 中性灰实线 + 蓝字（hover 转虚线） */
  .panel-bar-publish {
    box-sizing: border-box;
    height: 34px;
    padding: 6px 12px;
    border: 1px solid rgba(120, 120, 120, 0.16);
    border-radius: var(--radius-md);
    background: transparent;
    box-shadow:
      0 2px 5px rgba(38, 38, 38, 0.07),
      0 1px 2px rgba(38, 38, 38, 0.04),
      inset 0 1px 0 rgba(255, 255, 255, 0.8),
      inset 0 -1px 0 rgba(112, 112, 112, 0.1);
    color: var(--textBlue);
    font-size: var(--text-sm);
    line-height: var(--leading-sm);
    font-weight: 500;
    line-height: 20px;
    cursor: pointer;
    user-select: none;
    transition: color 0.22s ease, box-shadow 0.22s ease, border-color 0.22s ease, background-color 0.22s ease;
  }

  .panel-bar-publish:hover:not(:disabled) {
    border-style: dashed;
    border-color: rgba(120, 120, 120, 0.42);
    background: transparent;
    color: var(--textBlue);
    box-shadow:
      0 3px 6px rgba(38, 38, 38, 0.1),
      0 1px 2px rgba(38, 38, 38, 0.05),
      inset 0 1px 0 rgba(255, 255, 255, 0.9),
      inset 0 -1px 0 rgba(112, 112, 112, 0.16);
  }

  .panel-bar-publish:active:not(:disabled) {
    border-style: dashed;
    border-color: rgba(120, 120, 120, 0.42);
    box-shadow:
      0 3px 6px rgba(38, 38, 38, 0.1),
      0 1px 2px rgba(38, 38, 38, 0.05),
      inset 0 1px 0 rgba(255, 255, 255, 0.9),
      inset 0 -1px 0 rgba(112, 112, 112, 0.16);
    scale: 0.95;
  }

  .panel-bar-publish:disabled {
    background: transparent;
    border-color: rgba(120, 120, 120, 0.16);
    color: var(--textBlue);
    opacity: 0.55;
    box-shadow: none;
    cursor: not-allowed;
  }

  html.dark .panel-bar-publish {
    border-color: rgba(255, 255, 255, 0.16);
    color: var(--textBlue);
    box-shadow:
      0 2px 5px rgba(0, 0, 0, 0.3),
      0 1px 2px rgba(0, 0, 0, 0.24),
      inset 0 1px 0 rgba(255, 255, 255, 0.06),
      inset 0 -1px 0 rgba(0, 0, 0, 0.3);
  }

  html.dark .panel-bar-publish:hover:not(:disabled),
  html.dark .panel-bar-publish:active:not(:disabled) {
    border-color: rgba(255, 255, 255, 0.4);
    color: var(--textBlue);
    box-shadow:
      0 3px 6px rgba(0, 0, 0, 0.38),
      0 1px 2px rgba(0, 0, 0, 0.28),
      inset 0 1px 0 rgba(255, 255, 255, 0.1),
      inset 0 -1px 0 rgba(0, 0, 0, 0.34);
  }

  html.dark .panel-bar-publish:disabled {
    border-color: rgba(255, 255, 255, 0.16);
    color: var(--textBlue);
  }

  /* 规则卡：不再自带外框，四边描边与圆角交给外层 .comment-panel */
  .panel-rules {
    --rules-title: var(--fontColor);
    --rules-text: var(--fontColor);
    --rules-icon-bg: #e48608;
    --rules-icon-color: #000;
    display: flex;
    align-items: flex-start;
    box-sizing: border-box;
    width: 100%;
    padding: 15px 20px;
    background: transparent;
  }

  html.dark .panel-rules {
    --rules-title: #e6e6e6;
    --rules-text: #e6e6e6;
    --rules-icon-bg: #e8912f;
    --rules-icon-color: #ffab4d;
  }

  .panel-rules-icon {
    flex-shrink: 0;
    display: flex;
    align-items: center;
    justify-content: center;
    width: 20px;
    height: 20px;
    margin-top: 1px;
    color: var(--rules-icon-color);
  }

  .panel-rules-body {
    min-width: 0;
    margin-left: 10px;
  }

  .panel-rules-title {
    color: var(--rules-title);
    font-size: var(--text-md);
    font-weight: 700;
    line-height: 22px;
  }

  .panel-rules-list {
    margin: 6px 0 0;
    padding: 0;
    list-style: none;
    color: var(--rules-text);
    font-size: var(--text-sm);
    line-height: 1.8;
  }

  /* 列表段：纵向间距交给 Comment 自身的 .art-comment，避免与输入区分层重复 */
  .panel-comments {
    width: 100%;
    background: transparent;
  }

  @media screen and (max-width: 768px) {
    .panel-bar {
      flex-wrap: wrap;
      padding: 12px 14px;
      gap: 10px;
    }

    .panel-bar-input-wrap {
      flex: 1 1 calc(100% - 46px);
    }

    .panel-bar-actions {
      width: 100%;
      justify-content: flex-end;
    }

    .panel-rules {
      padding: 14px 16px;
    }
  }

  @media (prefers-reduced-motion: reduce) {
    .panel-bar-publish,
    .panel-bar-login,
    .panel-bar-emoji {
      transition: none;
    }

    .panel-bar-publish:active:not(:disabled),
    .panel-bar-login:active,
    .panel-bar-emoji:active {
      scale: 1;
    }
  }
</style>

<!-- 表情面板通过 el-popover 传送到 body，需用非 scoped 样式贴合评论区配色 -->
<style>
  .comment-panel-emoji-popper.el-popper {
    box-sizing: border-box;
    max-width: calc(100vw - 24px);
    padding: 10px;
    border: 1px solid #d8f1eb;
    border-radius: var(--radius-md);
    background: #f0fdfb;
    box-shadow: 0 12px 30px rgba(17, 48, 44, 0.14);
  }

  html.dark .comment-panel-emoji-popper.el-popper {
    background: #11302c;
    border-color: rgba(255, 255, 255, 0.10);
    box-shadow: 0 12px 30px rgba(0, 0, 0, 0.45);
  }

  .comment-panel-emoji-popper .el-popper__arrow {
    display: none;
  }
</style>
