<template>
  <div>
    <!-- 文章页：规则卡、输入栏、评论标题与列表合并为一张连续大卡片；
         留言页 hideCommentInput=true 时不加外框，继续沿用页面级 message-panel -->
    <div :class="{ 'art-comment-card': !hideCommentInput }">
    <!-- 评论输入区（留言页用 hideCommentInput 隐藏，改用留言页页面级输入栏）：
         留言规则卡 + 头像/胶囊浮动标签输入框/表情/字数/发送，视觉与留言页保持一致 -->
    <CommentInputPanel v-if="!hideCommentInput" @submit="submitComment"/>

    <!-- 评论列表：标题/排序 + 主评论 + 楼中楼 + 评论者卡片，全部在 CommentThread 内 -->
    <CommentThread ref="thread"
                   :source="source"
                   :type="type"
                   :user-id="userId"
                   :card-list="cardList"
                   @changeTotal="onChangeTotal"/>
    </div>
  </div>
</template>

<script>
  import CommentInputPanel from "./CommentInputPanel.vue";
  import CommentThread from "./CommentThread.vue";

  /**
   * 文章评论区 / 留言页评论区外壳：统一卡片外框 + 输入区 + 列表。
   * 输入区见 CommentInputPanel，列表与楼中楼见 CommentThread，提交后由子组件自行刷新。
   */
  export default {
    components: {
      CommentInputPanel,
      CommentThread
    },
    props: {
      source: {
        type: Number
      },
      type: {
        type: String
      },
      userId: {
        type: Number
      },
      // 留言页只保留留言列表，隐藏顶部输入框与空态提示；文章页默认 false 不受影响
      hideCommentInput: {
        type: Boolean,
        default: false
      },
      // 留言页使用卡片式留言列表；文章页默认 false，保持原有评论区样式
      cardList: {
        type: Boolean,
        default: false
      }
    },
    methods: {
      // 提交留言：接口与返回处理保持原样，成功后让列表回到第一页重新拉取
      submitComment(commentContent) {
        let comment = {
          source: this.source,
          commentType: this.type,
          commentContent: commentContent
        };

        this.$http.post("/comment/saveComment", comment)
          .then((res) => {
            this.$message({
              type: 'success',
              message: '发送成功'
            });
            if (this.$refs.thread) {
              this.$refs.thread.reload();
            }
          })
          .catch((error) => {
            this.$message({
              message: error.message,
              type: "error"
            });
          });
      },
      // 列表总数变化时继续向上抛，外部（留言页）行为不变
      onChangeTotal(total) {
        this.$emit("changeTotal", total);
      }
    }
  }
</script>

<style scoped>
  /* 合并外框：规则卡、输入栏、标题、列表同属一张卡，只在外层留一圈描边与上下大圆角 */
  .art-comment-card {
    width: 100%;
    margin-bottom: 30px;
    border: 1px solid #000;
    border-radius: var(--radius-lg);
    background: transparent;
    overflow: hidden;
  }

  html.dark .art-comment-card {
    /* 纯黑描边在深色页面底上不可见，改用 38% 的浅灰描边 */
    border-color: rgba(230, 230, 230, 0.38);
  }
</style>

<style>
  /* 面板宽度由 el-popover 的 :width 控制（宽度是内联样式，CSS 里的 width 会被覆盖）；
     这里只兜住窄屏上限，格子用弹性列，宽度被压缩时也不会溢出底板 */
  .art-comment-emoji-popper.el-popper {
    box-sizing: border-box;
    max-width: calc(100vw - 24px);
    padding: 10px;
    border: 1px solid #d8f1eb;
    border-radius: var(--radius-md);
    background: #f0fdfb;
    box-shadow: 0 12px 30px rgba(17, 48, 44, 0.14);
  }

  html.dark .art-comment-emoji-popper.el-popper {
    background: #11302c;
    border-color: rgba(255, 255, 255, 0.10);
    box-shadow: 0 12px 30px rgba(0, 0, 0, 0.45);
  }

  .art-comment-emoji-popper .el-popper__arrow {
    display: none;
  }

  /* 评论正文里由 token 渲染出的图片表情（v-html 内容，scoped 样式覆盖不到） */
  .art-comment-emoji-img {
    display: inline-block;
    width: 24px;
    height: 24px;
    margin: 0 1px;
    vertical-align: middle;
  }
</style>
