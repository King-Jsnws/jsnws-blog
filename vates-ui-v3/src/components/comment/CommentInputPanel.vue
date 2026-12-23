<template>
  <div class="art-comment-panel">
    <!-- 评论规则：标题 + 四条规则，规则文案沿用留言页，仅标题改为「评论规则」 -->
    <div class="art-comment-rules">
      <div class="art-comment-rules-icon" aria-hidden="true">
        <!-- 浅蓝圆角方形底板 + 白色对话气泡 + 三条蓝色横条（纯内联 SVG，无外链） -->
        <svg viewBox="0 0 24 24" focusable="false" aria-hidden="true">
          <path fill="var(--rules-icon-bubble)"
                d="M20.5 15.5a2.5 2.5 0 0 1-2.5 2.5H7.5l-4 4V5.5A2.5 2.5 0 0 1 6 3h12a2.5 2.5 0 0 1 2.5 2.5z"/>
          <rect x="7" y="6.3" width="8.8" height="1.7" rx="0.85" fill="currentColor"/>
          <rect x="7" y="9" width="7" height="1.7" rx="0.85" fill="currentColor"/>
          <rect x="7" y="11.7" width="4.6" height="1.7" rx="0.85" fill="currentColor"/>
        </svg>
      </div>
      <div class="art-comment-rules-body">
        <div class="art-comment-rules-title">评论规则</div>
        <ul class="art-comment-rules-list">
          <li>请文明发言，禁止发布违法、违规、广告类内容</li>
          <li>欢迎分享你的想法，也可以提出对网站的建议</li>
          <li>系统会自动记录留言 IP 及地理位置信息用于安全审核</li>
          <li>遵守社区规范，共同维护友好的交流环境</li>
          <li>你的每一条评论都是对我最大的支持</li>
        </ul>
      </div>
    </div>
    <!-- 留言输入栏：提交仍走 Comment 原有的 submitComment 接口与刷新逻辑 -->
    <div class="art-comment-bar">
      <span class="identity-v-wrap">
        <div class="art-comment-bar-avatar">
          <img v-if="userAvatar" :src="userAvatar" :srcset="$avatar.srcSet(userAvatar, 36)" alt="" loading="lazy" decoding="async"/>
          <span v-else>匿</span>
        </div>
      </span>
      <!-- 输入框：表情按钮绝对定位在胶囊内部右端 -->
      <div class="art-comment-bar-input-wrap">
        <FloatInput input-id="art-comment-input"
                    v-model="commentText"
                    label="说点什么，留下你的足迹...">
          <input id="art-comment-input"
                 ref="artCommentInput"
                 class="art-comment-bar-input"
                 v-model="commentText"
                 maxlength="300"
                 @keyup.enter="publishComment"/>
        </FloatInput>
        <el-popover v-model:visible="commentEmojiVisible"
                    :width="316"
                    placement="bottom-end"
                    trigger="click"
                    :show-arrow="false"
                    :offset="10"
                    popper-class="art-comment-emoji-popper">
          <template #reference>
            <button class="art-comment-bar-emoji" type="button" aria-label="表情"
                    @click="rememberCommentCaret">
              <i class="fa fa-smile-o"></i>
            </button>
          </template>
          <EmojiPanel @select="addCommentEmoji"/>
        </el-popover>
      </div>
      <div class="art-comment-bar-actions">
        <span v-if="!isLogin" class="art-comment-bar-login" @click="$router.push('/user')">登录</span>
        <span class="art-comment-bar-count">{{ commentText.length }}/300</span>
        <button class="art-comment-bar-publish" @click="publishComment">发送</button>
      </div>
    </div>
  </div>
</template>

<script>
  import EmojiPanel from "./EmojiPanel.vue";
  import FloatInput from "@/components/common/FloatInput.vue";

  /**
   * 评论 / 留言输入区：规则卡 + 头像胶囊输入框 + 表情面板 + 字数与发送。
   * 从 Comment.vue 拆出，只负责输入与校验；提交由父组件监听 submit 后走原有接口。
   */
  export default {
    name: "CommentInputPanel",
    components: {
      EmojiPanel,
      FloatInput
    },
    data() {
      return {
        // 评论区输入栏：内容、表情面板开关与插入位置
        commentText: "",
        commentEmojiVisible: false,
        commentEmojiCaret: null
      };
    },

    computed: {
      // 输入栏头像与登录入口：未登录时展示匿名占位与「登录」
      isLogin() {
        return !this.$common.isEmpty(this.$store.state.currentUser);
      },
      userAvatar() {
        if (!this.isLogin) {
          return "";
        }
        return this.$store.state.currentUser.avatar || "";
      }
    },

    methods: {
      // 打开表情面板前记录光标位置，表情插入到光标处
      rememberCommentCaret() {
        const input = this.$refs.artCommentInput;
        this.commentEmojiCaret = input ? input.selectionStart : this.commentText.length;
      },
      // 插入表情：面板抛出的就是 Waline 语法 token，走 v-model 同步，字数统计与 300 字上限一并生效
      addCommentEmoji(token) {
        const length = this.commentText.length;
        const caret = this.commentEmojiCaret === null || this.commentEmojiCaret > length
          ? length : this.commentEmojiCaret;
        const next = this.commentText.slice(0, caret) + token + this.commentText.slice(caret);
        if (next.length > 300) {
          this.$message({
            message: "留言内容不能超过300字！",
            type: "warning"
          });
          return;
        }
        this.commentText = next;
        this.commentEmojiCaret = caret + token.length;
      },
      // 发送留言：校验通过后交给父组件，接口与列表刷新逻辑仍由 Comment.vue 负责
      publishComment() {
        if (this.commentText.trim() === "") {
          this.$message({
            message: "你还没写呢~",
            type: "warning"
          });
          return;
        }
        this.$emit("submit", this.commentText.trim());
        this.commentText = "";
      }
    }
  }
</script>

<style scoped>
  /* 输入区：外框已交给 .art-comment-card，自身不再描边、不再留外边距 */
  .art-comment-panel {
    width: 100%;
    background: transparent;
  }

  /* 留言规则：文字（标题 / 四条规则 / 图标里的「!」）统一用全站正文黑，
     字号、字重、行高与内边距与留言页保持一致 */
  .art-comment-rules {
    --rules-title: var(--fontColor);
    --rules-text: var(--fontColor);
    /* 规则图标：浅蓝圆角方形底板 + 白色气泡 + 蓝色横条，颜色均取自蓝色主题 */
    --rules-icon-bg: #5aa9f8;
    --rules-icon-line: #5aa9f8;
    --rules-icon-bubble: #ffffff;
    display: flex;
    align-items: flex-start;
    box-sizing: border-box;
    width: 100%;
    padding: 15px 20px;
    background: transparent;
  }

  html.dark .art-comment-rules {
    /* 深色主题正文亮色 #e6e6e6 */
    --rules-title: #e6e6e6;
    --rules-text: #e6e6e6;
    /* 深色下底板上提亮，保证白气泡仍清晰可辨 */
    --rules-icon-bg: #7cbcff;
    --rules-icon-line: #7cbcff;
    --rules-icon-bubble: #ffffff;
  }

  /* 图标容器尺寸、上边距与文字间距保持原样，仅把圆形「!」换成内联 SVG 气泡图标 */
  .art-comment-rules-icon {
    flex-shrink: 0;
    width: 20px;
    height: 20px;
    margin-top: 1px;
    border-radius: var(--radius-sm);
    background: var(--rules-icon-bg);
    color: var(--rules-icon-line);
    user-select: none;
  }

  .art-comment-rules-icon svg {
    display: block;
    width: 100%;
    height: 100%;
  }

  .art-comment-rules-body {
    min-width: 0;
    margin-left: 10px;
  }

  .art-comment-rules-title {
    color: var(--rules-title);
    font-size: var(--text-md);
    line-height: var(--leading-md);
    font-weight: 700;
    line-height: 22px;
  }

  .art-comment-rules-list {
    margin: 6px 0 0;
    padding: 0;
    list-style: none;
    color: var(--rules-text);
    font-size: 14.5px;
    line-height: 1.8;
  }

  /* 留言输入栏：底色交给共用外框（透明），只用一条细分隔线与规则卡分层 */
  .art-comment-bar {
    --bar-login: #0db7be;
    --bar-avatar: #0f9f91;
    --bar-count: #64748b;
    display: flex;
    align-items: center;
    gap: 12px;
    box-sizing: border-box;
    width: 100%;
    /* 骑线标签盒上沿在 field 顶边之上约 6.4px，14px 内边距仍留 7.6px 净空，不压顶边 */
    padding: 14px 18px;
    border-top: 1px solid rgba(0, 0, 0, 0.12);
    background: transparent;
  }

  html.dark .art-comment-bar {
    --bar-count: #a8c4bf;
    border-top-color: rgba(255, 255, 255, 0.12);
  }

  .art-comment-bar-avatar {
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

  .art-comment-bar-avatar img {
    display: block;
    width: 100%;
    height: 100%;
    object-fit: cover;
  }

  /* 输入框容器：作为表情按钮的定位参照 */
  .art-comment-bar-input-wrap {
    position: relative;
    display: flex;
    flex: 1 1 0;
    min-width: 0;
  }

  /* 表情按钮：嵌在输入胶囊内部右端，透明底 + 中性灰实线，hover 转虚线 */
  .art-comment-bar-emoji {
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

  .art-comment-bar-emoji:hover {
    border-style: dashed;
    border-color: rgba(120, 120, 120, 0.42);
    background: transparent;
    box-shadow:
      0 3px 6px rgba(38, 38, 38, 0.1),
      0 1px 2px rgba(38, 38, 38, 0.05),
      inset 0 1px 0 rgba(255, 255, 255, 0.9),
      inset 0 -1px 0 rgba(112, 112, 112, 0.16);
  }

  .art-comment-bar-emoji:active {
    border-style: dashed;
    border-color: rgba(120, 120, 120, 0.42);
    box-shadow:
      0 3px 6px rgba(38, 38, 38, 0.1),
      0 1px 2px rgba(38, 38, 38, 0.05),
      inset 0 1px 0 rgba(255, 255, 255, 0.9),
      inset 0 -1px 0 rgba(112, 112, 112, 0.16);
    scale: 0.95;
  }

  html.dark .art-comment-bar-emoji {
    border-color: rgba(255, 255, 255, 0.16);
    color: var(--textBlue);
    box-shadow:
      0 2px 5px rgba(0, 0, 0, 0.3),
      0 1px 2px rgba(0, 0, 0, 0.24),
      inset 0 1px 0 rgba(255, 255, 255, 0.06),
      inset 0 -1px 0 rgba(0, 0, 0, 0.3);
  }

  html.dark .art-comment-bar-emoji:hover,
  html.dark .art-comment-bar-emoji:active {
    border-color: rgba(255, 255, 255, 0.4);
    box-shadow:
      0 3px 6px rgba(0, 0, 0, 0.38),
      0 1px 2px rgba(0, 0, 0, 0.28),
      inset 0 1px 0 rgba(255, 255, 255, 0.1),
      inset 0 -1px 0 rgba(0, 0, 0, 0.34);
  }

  .art-comment-bar-input {
    display: block;
    box-sizing: border-box;
    width: 100%;
    height: 38px;
    /* 左侧留出半圆端头空间，文字不贴圆弧；右侧留出表情按钮宽度 + 间距 */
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
  .art-comment-bar-input-wrap :deep(.float-field) {
    flex: 1 1 0;
    min-width: 0;
    --float-radius: 999px;
    /* 缺口比标签盒左右各外扩 2px，起点后移 2px 保持实际开口不压到左侧半圆 */
    --float-notch-left: 22px;
    --float-border-color: rgba(17, 48, 44, 0.12);
    --float-label-color: #757575;
    --float-label-active-color: #333;
    --float-accent-color: #0db7be;
    --float-label-halo: var(--cardBg);
    --float-margin-bottom: 0;
  }

  html.dark .art-comment-bar-input-wrap :deep(.float-field) {
    /* 胶囊输入框在深色下仍是白底，用深色 alpha 才能看见静止态描边 */
    --float-border-color: rgba(17, 48, 44, 0.16);
    /* 上浮后标签落在深色输入栏底上，需要浅色文字与强调色 */
    --float-label-active-color: #e2e8f0;
    --float-accent-color: #7fe3d8;
  }

  /* 上浮标签保持透明（不再铺白底）：骑在白胶囊上时用卡片底色做 1px 描边，
     浅色下字形边缘干净，深色下浅色文字也能从白胶囊上分辨出来 */
  .art-comment-bar-input-wrap :deep(.float-field:focus-within .float-label),
  .art-comment-bar-input-wrap :deep(.float-field.is-filled .float-label) {
    background: transparent;
  }

  .art-comment-bar-actions {
    display: flex;
    align-items: center;
    flex-shrink: 0;
    gap: 12px;
  }

  /* 未登录「登录」：透明底 + 中性灰实线 */
  .art-comment-bar-login {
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

  .art-comment-bar-login:hover {
    border-style: dashed;
    border-color: rgba(120, 120, 120, 0.42);
    color: var(--textBlue);
    box-shadow:
      0 3px 6px rgba(38, 38, 38, 0.1),
      0 1px 2px rgba(38, 38, 38, 0.05),
      inset 0 1px 0 rgba(255, 255, 255, 0.9),
      inset 0 -1px 0 rgba(112, 112, 112, 0.16);
  }

  .art-comment-bar-login:active {
    border-style: dashed;
    border-color: rgba(120, 120, 120, 0.42);
    box-shadow:
      0 3px 6px rgba(38, 38, 38, 0.1),
      0 1px 2px rgba(38, 38, 38, 0.05),
      inset 0 1px 0 rgba(255, 255, 255, 0.9),
      inset 0 -1px 0 rgba(112, 112, 112, 0.16);
    scale: 0.95;
  }

  html.dark .art-comment-bar-login {
    border-color: rgba(255, 255, 255, 0.16);
    color: var(--textBlue);
    box-shadow:
      0 2px 5px rgba(0, 0, 0, 0.3),
      0 1px 2px rgba(0, 0, 0, 0.24),
      inset 0 1px 0 rgba(255, 255, 255, 0.06),
      inset 0 -1px 0 rgba(0, 0, 0, 0.3);
  }

  html.dark .art-comment-bar-login:hover,
  html.dark .art-comment-bar-login:active {
    border-color: rgba(255, 255, 255, 0.4);
    color: var(--textBlue);
    box-shadow:
      0 3px 6px rgba(0, 0, 0, 0.38),
      0 1px 2px rgba(0, 0, 0, 0.28),
      inset 0 1px 0 rgba(255, 255, 255, 0.1),
      inset 0 -1px 0 rgba(0, 0, 0, 0.34);
  }

  .art-comment-bar-count {
    color: var(--bar-count);
    font-size: var(--text-xs);
    line-height: var(--leading-xs);
    white-space: nowrap;
    user-select: none;
  }

  /* 「发送」：透明底 + 中性灰实线 + 蓝字（hover 转虚线） */
  .art-comment-bar-publish {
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

  .art-comment-bar-publish:hover:not(:disabled) {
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

  .art-comment-bar-publish:active:not(:disabled) {
    border-style: dashed;
    border-color: rgba(120, 120, 120, 0.42);
    box-shadow:
      0 3px 6px rgba(38, 38, 38, 0.1),
      0 1px 2px rgba(38, 38, 38, 0.05),
      inset 0 1px 0 rgba(255, 255, 255, 0.9),
      inset 0 -1px 0 rgba(112, 112, 112, 0.16);
    scale: 0.95;
  }

  .art-comment-bar-publish:disabled {
    background: transparent;
    border-color: rgba(120, 120, 120, 0.16);
    color: var(--textBlue);
    opacity: 0.55;
    box-shadow: none;
    cursor: not-allowed;
  }

  html.dark .art-comment-bar-publish {
    border-color: rgba(255, 255, 255, 0.16);
    color: var(--textBlue);
    box-shadow:
      0 2px 5px rgba(0, 0, 0, 0.3),
      0 1px 2px rgba(0, 0, 0, 0.24),
      inset 0 1px 0 rgba(255, 255, 255, 0.06),
      inset 0 -1px 0 rgba(0, 0, 0, 0.3);
  }

  html.dark .art-comment-bar-publish:hover:not(:disabled),
  html.dark .art-comment-bar-publish:active:not(:disabled) {
    border-color: rgba(255, 255, 255, 0.4);
    color: var(--textBlue);
    box-shadow:
      0 3px 6px rgba(0, 0, 0, 0.38),
      0 1px 2px rgba(0, 0, 0, 0.28),
      inset 0 1px 0 rgba(255, 255, 255, 0.1),
      inset 0 -1px 0 rgba(0, 0, 0, 0.34);
  }

  html.dark .art-comment-bar-publish:disabled {
    border-color: rgba(255, 255, 255, 0.16);
    color: var(--textBlue);
  }

  @media screen and (max-width: 768px) {
    .art-comment-bar {
      flex-wrap: wrap;
      padding: 12px 14px;
      gap: 10px;
    }

    .art-comment-bar-input-wrap {
      flex: 1 1 calc(100% - 46px);
    }

    .art-comment-bar-actions {
      width: 100%;
      justify-content: flex-end;
    }

    .art-comment-rules {
      padding: 14px 16px;
    }

    .art-comment-rules-list {
      /* 窄屏再降半档，保证最长一条在 390 下整句单行不出现单字换行 */
      font-size: 13.5px;
      line-height: 1.75;
    }
  }

  @media (prefers-reduced-motion: reduce) {
    .art-comment-bar-publish,
    .art-comment-bar-login,
    .art-comment-bar-emoji {
      transition: none;
    }

    .art-comment-bar-publish:active:not(:disabled),
    .art-comment-bar-login:active,
    .art-comment-bar-emoji:active {
      scale: 1;
    }
  }
</style>
