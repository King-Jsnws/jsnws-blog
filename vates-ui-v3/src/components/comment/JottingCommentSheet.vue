<template>
  <transition name="js-inline">
    <section v-if="visible" class="js-inline" role="region" aria-label="随笔评论">
      <div class="js-inline-title">{{ total }} 条评论</div>
      <div class="js-list">
        <div v-if="loading" class="js-state">评论加载中…</div>
        <template v-else>
          <div v-if="comments.length === 0" class="js-state">还没有评论，快来抢沙发</div>

          <div class="js-thread" v-for="item in comments" :key="item.id">
            <div class="js-comment">
              <div class="js-avatar"
                   :class="{ 'js-avatar-cardable': isCardEnabled(item) }"
                   @mouseenter="onAvatarEnter(item, $event)"
                   @mouseleave="onAvatarLeave"
                   @click="onAvatarClick(item, $event)">
                <img v-if="!$common.isEmpty(displayAvatar(item))" :src="displayAvatar(item)" alt=""
                     :srcset="$avatar.srcSet(displayAvatar(item), 36)"
                     loading="lazy" decoding="async" @error="onAvatarError(item)"/>
                <span v-else>{{ displayName(item).charAt(0) }}</span>
              </div>
              <div class="js-main">
                <div class="js-name">{{ displayName(item) }}</div>
                <div class="js-content" v-html="item.commentContent"></div>
                <div class="js-meta">
                  <span class="js-time">{{ formatTime(item.createTime) }}</span>
                  <span class="js-reply-num" v-if="childTotalOf(item) > 0">{{ childTotalOf(item) }} 条回复</span>
                  <span class="js-reply-btn" @click="startReply(item, item)">回复</span>
                </div>
              </div>
              <button class="js-like" :class="{ 'is-liked': item._liked }" type="button"
                      @click="like(item)">
                <svg viewBox="0 0 24 24" width="16" height="16" aria-hidden="true">
                  <path fill="currentColor" d="M12 21s-7.5-4.7-9.5-9A5.4 5.4 0 0 1 12 6.3 5.4 5.4 0 0 1 21.5 12c-2 4.3-9.5 9-9.5 9z"/>
                </svg>
                <span>{{ item.likeCount || 0 }}</span>
              </button>
            </div>

            <!-- 楼中楼只展开一层：直接平铺子评论，不再向下递归 -->
            <div class="js-comment js-child" v-for="child in childListOf(item)" :key="child.id">
              <div class="js-avatar"
                   :class="{ 'js-avatar-cardable': isCardEnabled(child) }"
                   @mouseenter="onAvatarEnter(child, $event)"
                   @mouseleave="onAvatarLeave"
                   @click="onAvatarClick(child, $event)">
                <img v-if="!$common.isEmpty(displayAvatar(child))" :src="displayAvatar(child)" alt=""
                     :srcset="$avatar.srcSet(displayAvatar(child), 30)"
                     loading="lazy" decoding="async" @error="onAvatarError(child)"/>
                <span v-else>{{ displayName(child).charAt(0) }}</span>
              </div>
              <div class="js-main">
                <div class="js-name">{{ displayName(child) }}</div>
                <div class="js-content">
                  <span v-if="atName(item, child)" class="js-at">@{{ atName(item, child) }}</span>
                  <span v-html="child.commentContent"></span>
                </div>
                <div class="js-meta">
                  <span class="js-time">{{ formatTime(child.createTime) }}</span>
                  <span class="js-reply-btn" @click="startReply(child, item)">回复</span>
                </div>
              </div>
              <button class="js-like" :class="{ 'is-liked': child._liked }" type="button"
                      @click="like(child)">
                <svg viewBox="0 0 24 24" width="16" height="16" aria-hidden="true">
                  <path fill="currentColor" d="M12 21s-7.5-4.7-9.5-9A5.4 5.4 0 0 1 12 6.3 5.4 5.4 0 0 1 21.5 12c-2 4.3-9.5 9-9.5 9z"/>
                </svg>
                <span>{{ child.likeCount || 0 }}</span>
              </button>
            </div>

            <div class="js-more-replies"
                 v-if="childTotalOf(item) > childListOf(item).length"
                 @click="loadChildren(item)">
              展开更多回复
            </div>
          </div>

          <div class="js-load-more" v-if="comments.length < total" @click="loadMore">加载更多评论</div>
        </template>
      </div>

      <footer class="js-inline-foot">
        <template v-if="isLogin">
          <div class="js-reply-hint" v-if="replyTarget">
            回复 @{{ replyTarget.nickname }}
            <span class="js-reply-cancel" @click="clearReply">取消</span>
          </div>
          <div class="js-input-row">
            <!-- 圆角输入框内部：左侧可编辑区（表情直接渲染成图片），右侧表情入口 -->
            <div class="js-input-wrap">
              <div ref="editorRef"
                   class="js-editor"
                   contenteditable="true"
                   role="textbox"
                   :data-placeholder="replyTarget ? '回复 @' + replyTarget.nickname : '说点什么…'"
                   @input="onEditorInput"
                   @keydown.enter.exact.prevent="submit"
                   @keyup="saveSelection"
                   @mouseup="saveSelection"></div>
              <el-popover placement="top-start" :width="360" trigger="click">
                <template #reference>
                  <button class="js-emoji" type="button" aria-label="表情"
                          @mousedown.prevent @click="rememberCaret">
                    <i class="fa fa-smile-o"></i>
                  </button>
                </template>
                <EmojiPanel @select="addEmoji"/>
              </el-popover>
            </div>
            <button class="js-send" type="button"
                    @click="submit">发送</button>
          </div>
        </template>
        <div v-else class="js-login-tip" @click="goLogin">登录后参与评论</div>
      </footer>

      <CommenterCard :open="cardVisible"
                     :user-id="cardUserId"
                     :comment-id="cardCommentId"
                     :anchor-el="cardAnchorEl"
                     @close="closeCommenterCard"
                     @keep="keepCommenterCard"
                     @release="releaseCommenterCard"/>
    </section>
  </transition>
</template>

<script>
  import EmojiPanel from './EmojiPanel.vue'
  import CommenterCard from './CommenterCard.vue'
  import { emojiUrl, renderEmojiImages } from '../../utils/emoji'

  export default {
    name: 'JottingCommentSheet',
    props: {
      visible: {
        type: Boolean,
        default: false
      },
      jottingId: {
        type: [Number, String],
        default: null
      }
    },
    components: {
      EmojiPanel,
      CommenterCard
    },
    emits: ['changeTotal'],
    data() {
      return {
        loading: false,
        comments: [],
        total: 0,
        current: 1,
        size: 10,
        replyTarget: null,
        draft: '',
        savedRange: null,
        submitting: false,
        likingIds: {},
        // 评论者卡片：随笔评论区与文章/留言一致
        cardVisible: false,
        cardUserId: 0,
        cardCommentId: 0,
        cardAnchorEl: null,
        cardOpenTimer: null,
        cardCloseTimer: null
      }
    },
    computed: {
      isLogin() {
        return !this.$common.isEmpty(this.$store.state.currentUser)
      }
    },
    watch: {
      visible: {
        immediate: true,
        handler(val) {
          if (val) {
            this.open()
          }
        }
      }
    },
    beforeUnmount() {
      this.clearCardOpenTimer()
      this.clearCardCloseTimer()
    },
    methods: {
      // ===== 评论者卡片：随笔评论区 =====
      isCardEnabled(comment) {
        return comment != null && (Number(comment.userId) > 0 || Number(comment.id) > 0)
      },
      isFinePointer() {
        return navigator.maxTouchPoints === 0
      },
      onAvatarEnter(comment, event) {
        if (!this.isCardEnabled(comment) || !this.isFinePointer()) {
          return
        }
        this.clearCardCloseTimer()
        this.clearCardOpenTimer()
        const anchor = event.currentTarget
        this.cardOpenTimer = setTimeout(() => this.openCommenterCard(comment, anchor), 160)
      },
      onAvatarLeave() {
        if (!this.isFinePointer()) {
          return
        }
        this.clearCardOpenTimer()
        this.scheduleCardClose()
      },
      onAvatarClick(comment, event) {
        if (!this.isCardEnabled(comment)) {
          return
        }
        event.stopPropagation()
        this.clearCardOpenTimer()
        if (this.cardVisible && Number(this.cardCommentId) === Number(comment.id)) {
          this.closeCommenterCard()
          return
        }
        this.openCommenterCard(comment, event.currentTarget)
      },
      openCommenterCard(comment, anchor) {
        this.clearCardCloseTimer()
        this.cardUserId = Number(comment.userId) || 0
        this.cardCommentId = Number(comment.id) || 0
        this.cardAnchorEl = anchor
        this.cardVisible = true
      },
      closeCommenterCard() {
        this.clearCardOpenTimer()
        this.clearCardCloseTimer()
        this.cardVisible = false
      },
      keepCommenterCard() {
        this.clearCardCloseTimer()
      },
      releaseCommenterCard() {
        if (this.isFinePointer()) {
          this.scheduleCardClose()
        }
      },
      scheduleCardClose() {
        this.clearCardCloseTimer()
        this.cardCloseTimer = setTimeout(() => {
          this.cardVisible = false
          this.cardCloseTimer = null
        }, 220)
      },
      clearCardOpenTimer() {
        if (this.cardOpenTimer) {
          clearTimeout(this.cardOpenTimer)
          this.cardOpenTimer = null
        }
      },
      clearCardCloseTimer() {
        if (this.cardCloseTimer) {
          clearTimeout(this.cardCloseTimer)
          this.cardCloseTimer = null
        }
      },
      displayAvatar(comment) {
        return comment.isAnonymous === 1 && !this.$common.isEmpty(comment.anonymousAvatar)
          ? comment.anonymousAvatar
          : comment.avatar
      },
      onAvatarError(comment) {
        if (comment.isAnonymous === 1) {
          comment.anonymousAvatar = ''
        } else {
          comment.avatar = ''
        }
      },
      open() {
        this.comments = []
        this.total = 0
        this.current = 1
        this.replyTarget = null
        this.draft = ''
        this.savedRange = null
        if (this.$refs.editorRef) {
          this.$refs.editorRef.innerHTML = ''
        }
        this.fetchList(true)
      },
      fetchList(reset) {
        if (this.jottingId === null || this.jottingId === undefined) {
          return
        }
        this.loading = true
        const pagination = {
          current: this.current,
          size: this.size,
          source: String(this.jottingId),
          commentType: 'jotting',
          // 点赞多的排前面；点赞数相同按时间倒序（后端 hot 排序）
          sortType: 'hot'
        }
        this.$http.post(this.$constant.baseURL + '/comment/listComment', pagination)
          .then((res) => {
            const data = res.data || {}
            const records = data.records || []
            this.comments = reset ? records : this.comments.concat(records)
            this.total = Number(data.total) || 0
            this.$emit('changeTotal', this.total)
            this.emoji(records)
          })
          .catch((error) => {
            this.loading = false
            this.$message({ message: error.message, type: 'error' })
          })
          .finally(() => {
            this.loading = false
          })
      },
      loadMore() {
        if (this.loading || this.comments.length >= this.total) {
          return
        }
        this.current += 1
        this.fetchList(false)
      },
      loadChildren(item) {
        const pagination = {
          current: (item._childPage || 1) + 1,
          size: 10,
          source: String(this.jottingId),
          commentType: 'jotting',
          floorCommentId: item.id
        }
        this.$http.post(this.$constant.baseURL + '/comment/listComment', pagination)
          .then((res) => {
            const records = (res.data && res.data.records) || []
            item.childComments = (item.childComments || []).concat(records)
            item._childPage = pagination.current
            this.emoji(records)
          })
          .catch((error) => {
            this.$message({ message: error.message, type: 'error' })
          })
      },
      // 列表渲染前统一处理换行、表情 token 与图片标记，和站内其他评论区保持一致
      emoji(list) {
        (list || []).forEach((c) => {
          if (c.commentContent) {
            let content = String(c.commentContent).replace(/\n/g, '<br/>')
            content = this.$common.faceReg(content)
            content = this.$common.pictureReg(content)
            c.commentContent = this.$common.sanitizeHtml(renderEmojiImages(content))
          }
          c._liked = !!c.liked
          if (c.childComments && c.childComments.length) {
            this.emoji(c.childComments)
          }
        })
      },
      // 记录可编辑区里的光标位置（点击表情按钮前调用，避免焦点转移后丢失）
      rememberCaret() {
        this.saveSelection()
      },
      saveSelection() {
        const editor = this.$refs.editorRef
        const selection = window.getSelection()
        if (!editor || !selection || selection.rangeCount === 0) {
          return
        }
        const range = selection.getRangeAt(0)
        if (editor.contains(range.commonAncestorContainer)) {
          this.savedRange = range.cloneRange()
        }
      },
      onEditorInput() {
        this.syncDraft()
        this.saveSelection()
      },
      // 可编辑区 → 提交用文本：表情图片还原成 token，换行还原成 \n
      syncDraft() {
        const editor = this.$refs.editorRef
        if (!editor) {
          this.draft = ''
          return
        }
        let text = ''
        const walk = (node) => {
          node.childNodes.forEach((child) => {
            if (child.nodeType === 3) {
              text += child.nodeValue
            } else if (child.nodeName === 'IMG') {
              text += child.dataset.token || ''
            } else if (child.nodeName === 'BR') {
              text += '\n'
            } else {
              walk(child)
            }
          })
        }
        walk(editor)
        this.draft = text
      },
      // 选中表情后直接插入表情图片，编辑时看到的就是图；dataset.token 负责提交给后端
      addEmoji(token) {
        const match = /^:([^/]+)\/(.+):$/.exec(token)
        if (!match) {
          return
        }
        const editor = this.$refs.editorRef
        if (!editor) {
          return
        }
        const image = document.createElement('img')
        image.className = 'js-emoji-img'
        image.src = emojiUrl(match[1], match[2])
        image.alt = match[2]
        image.dataset.token = token
        const space = document.createTextNode(' ')
        const selection = window.getSelection()
        let range = this.savedRange
        if (!range || !editor.contains(range.commonAncestorContainer)) {
          range = document.createRange()
          range.selectNodeContents(editor)
          range.collapse(false)
        }
        range.deleteContents()
        range.insertNode(image)
        image.after(space)
        range.setStartAfter(space)
        range.collapse(true)
        if (selection) {
          selection.removeAllRanges()
          selection.addRange(range)
        }
        this.savedRange = range.cloneRange()
        editor.focus()
        this.syncDraft()
        if (this.draft.length > 300) {
          this.$message({ message: '评论内容不能超过300字！', type: 'warning' })
        }
      },
      childListOf(item) {
        return item.childComments || []
      },
      childTotalOf(item) {
        return Number(item.childTotal) || 0
      },
      displayName(comment) {
        if (comment == null || comment.isAnonymous === 1) {
          return '匿名网友'
        }
        return comment.nickname || comment.username || '匿名网友'
      },
      // 回复楼中楼里的其他评论时显示 @ 对方昵称；自己回复自己也照常显示
      atName(floor, child) {
        if (!child.parentCommentId || String(child.parentCommentId) === String(floor.id)) {
          return ''
        }
        if (!this.$common.isEmpty(child.parentUsername)) {
          return child.parentUsername
        }
        const target = this.childListOf(floor).find((c) => String(c.id) === String(child.parentCommentId))
        return target ? this.displayName(target) : ''
      },
      formatTime(time) {
        if (this.$common.isEmpty(time)) {
          return ''
        }
        const stamp = new Date(String(time).replace(/-/g, '/')).getTime()
        if (Number.isNaN(stamp)) {
          return String(time).slice(0, 10)
        }
        const diff = Date.now() - stamp
        if (diff < 60000) {
          return '刚刚'
        }
        if (diff < 3600000) {
          return Math.floor(diff / 60000) + ' 分钟前'
        }
        if (diff < 86400000) {
          return Math.floor(diff / 3600000) + ' 小时前'
        }
        if (diff < 7 * 86400000) {
          return Math.floor(diff / 86400000) + ' 天前'
        }
        return String(time).slice(0, 10)
      },
      startReply(comment, floor) {
        if (!this.isLogin) {
          this.$message({ message: '请先登录！', type: 'warning' })
          return
        }
        this.replyTarget = {
          commentId: comment.id,
          floorId: floor.id,
          userId: comment.userId,
          nickname: this.displayName(comment)
        }
        this.$nextTick(() => {
          if (this.$refs.editorRef) {
            this.$refs.editorRef.focus()
          }
        })
      },
      clearReply() {
        this.replyTarget = null
      },
      submit() {
        const content = (this.draft || '').trim()
        if (content === '') {
          this.$message({ message: '你还没写呢~', type: 'warning' })
          return
        }
        if (content.length > 300) {
          this.$message({ message: '评论内容不能超过300字！', type: 'warning' })
          return
        }
        if (this.submitting) {
          return
        }
        const payload = {
          source: String(this.jottingId),
          commentType: 'jotting',
          commentContent: content
        }
        if (this.replyTarget) {
          payload.floorCommentId = this.replyTarget.floorId
          payload.parentCommentId = this.replyTarget.commentId
          payload.parentUserId = this.replyTarget.userId
        }
        this.submitting = true
        this.$http.post(this.$constant.baseURL + '/comment/saveComment', payload)
          .then(() => {
            this.$message({ message: '发送成功', type: 'success' })
            this.draft = ''
            this.savedRange = null
            if (this.$refs.editorRef) {
              this.$refs.editorRef.innerHTML = ''
            }
            this.replyTarget = null
            this.current = 1
            this.fetchList(true)
          })
          .catch((error) => {
            this.$message({ message: error.message, type: 'error' })
          })
          .finally(() => {
            this.submitting = false
          })
      },
      like(comment) {
        if (!this.isLogin) {
          this.$message({ message: '请先登录！', type: 'warning' })
          return
        }
        if (this.likingIds[comment.id]) {
          return
        }
        this.likingIds[comment.id] = true
        this.$http.post(this.$constant.baseURL + '/comment/likeComment', { commentId: comment.id })
          .then((res) => {
            const data = res.data || {}
            comment.likeCount = Number(data.likeCount) || 0
            comment._liked = !!data.liked
          })
          .catch((error) => {
            this.$message({ message: error.message, type: 'error' })
          })
          .finally(() => {
            this.likingIds[comment.id] = false
          })
      },
      goLogin() {
        this.$router.push('/user')
      }
    }
  }
</script>

<style scoped>
  /* 随笔卡片内联评论：展开后直接占据卡片内部，不再使用底部弹层 */
  .js-inline {
    margin-top: 14px;
    padding-top: 4px;
    border-top: 1px dashed var(--borderColor);
  }

  .js-inline-title {
    margin-bottom: 2px;
    font-size: 13px;
    font-weight: 600;
    line-height: 20px;
    color: var(--greyFontColor);
  }

  .js-list {
    max-height: 360px;
    overflow-y: auto;
    overscroll-behavior: contain;
    padding: 0 2px;
  }

  .js-state {
    padding: 28px 0;
    text-align: center;
    font-size: var(--text-sm);
    color: var(--greyFontColor);
  }

  .js-comment {
    display: flex;
    align-items: flex-start;
    gap: 10px;
    padding: 12px 0;
  }

  .js-comment.js-child {
    padding: 8px 0 8px 42px;
  }

  .js-avatar {
    display: flex;
    align-items: center;
    justify-content: center;
    flex-shrink: 0;
    width: 36px;
    height: 36px;
    border-radius: 50%;
    overflow: hidden;
    background-color: var(--borderColor);
    color: var(--greyFontColor);
    font-size: 14px;
  }

  .js-comment.js-child .js-avatar {
    width: 30px;
    height: 30px;
    font-size: 12px;
  }

  .js-avatar img {
    width: 100%;
    height: 100%;
    object-fit: cover;
  }

  /* 可打开评论者卡片的头像 */
  .js-avatar-cardable {
    cursor: pointer;
    transition: box-shadow 0.18s ease;
  }

  .js-avatar-cardable:hover {
    box-shadow: 0 0 0 2px rgba(15, 159, 145, 0.45);
  }

  .js-main {
    flex: 1;
    min-width: 0;
  }

  .js-name {
    font-size: 13px;
    font-weight: 600;
    color: var(--fontColor);
    line-height: 20px;
  }

  .js-content {
    margin-top: 2px;
    font-size: 14px;
    line-height: 22px;
    color: var(--fontColor);
    word-break: break-word;
  }

  .js-content :deep(img) {
    max-width: 100%;
    border-radius: 6px;
    vertical-align: middle;
  }

  /* 已发布评论里的行内表情：固定 1.2em，垂直居中，不撑高行高 */
  .js-content :deep(.art-comment-emoji-img) {
    width: 1.2em;
    height: 1.2em;
    margin: 0 1px;
    vertical-align: middle;
  }

  .js-at {
    margin-right: 4px;
    color: var(--textBlue);
    font-weight: 500;
  }

  .js-meta {
    display: flex;
    align-items: center;
    gap: 12px;
    margin-top: 4px;
    font-size: 12px;
    color: var(--greyFontColor);
    line-height: 18px;
  }

  .js-reply-btn {
    cursor: pointer;
  }

  .js-reply-btn:hover {
    color: var(--textBlue);
  }

  .js-like {
    display: flex;
    flex-direction: column;
    align-items: center;
    flex-shrink: 0;
    gap: 2px;
    padding: 2px 0 0 6px;
    border: none;
    background-color: transparent;
    color: var(--greyFontColor);
    font-size: 11px;
    cursor: pointer;
  }

  .js-like.is-liked {
    color: #fe2c55;
  }

  .js-more-replies {
    margin-left: 42px;
    padding: 6px 0 10px;
    font-size: 12px;
    color: var(--textBlue);
    cursor: pointer;
  }

  .js-load-more {
    padding: 14px 0;
    text-align: center;
    font-size: 13px;
    color: var(--greyFontColor);
    cursor: pointer;
  }

  .js-inline-foot {
    padding: 10px 0 0;
    border-top: 1px solid var(--borderColor);
  }

  .js-reply-hint {
    display: flex;
    align-items: center;
    justify-content: space-between;
    margin-bottom: 8px;
    font-size: 12px;
    color: var(--greyFontColor);
  }

  .js-reply-cancel {
    color: var(--textBlue);
    cursor: pointer;
  }

  .js-input-row {
    display: flex;
    align-items: center;
    gap: 8px;
  }

  /* 圆角输入框外壳：内部左侧可编辑，右侧表情入口 */
  .js-input-wrap {
    display: flex;
    align-items: center;
    gap: 6px;
    flex: 1;
    min-width: 0;
    height: 38px;
    padding: 0 8px 0 14px;
    border: 1px solid var(--borderColor);
    border-radius: 19px;
    background-color: var(--background);
    transition: border-color 0.2s ease;
  }

  .js-input-wrap:focus-within {
    border-color: var(--themeBackground);
  }

  .js-editor {
    flex: 1;
    min-width: 0;
    outline: none;
    white-space: nowrap;
    overflow-x: auto;
    overflow-y: hidden;
    color: var(--fontColor);
    font-size: 14px;
    line-height: 22px;
    scrollbar-width: none;
  }

  .js-editor::-webkit-scrollbar {
    display: none;
  }

  .js-editor:empty::before {
    content: attr(data-placeholder);
    color: var(--greyFontColor);
    pointer-events: none;
  }

  /* 编辑区表情：与正文同一行内尺寸，垂直居中，不影响行高 */
  .js-emoji-img {
    width: 1.2em;
    height: 1.2em;
    margin: 0 1px;
    vertical-align: middle;
  }

  /* 表情按钮：与留言页 .message-bar-emoji 完全一致（圆描边 + 同尺寸 + 同交互） */
  .js-emoji {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    flex: none;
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

  .js-emoji i {
    line-height: 1;
  }

  .js-emoji:hover {
    border-style: dashed;
    border-color: rgba(120, 120, 120, 0.42);
    background: transparent;
    box-shadow:
      0 3px 6px rgba(38, 38, 38, 0.1),
      0 1px 2px rgba(38, 38, 38, 0.05),
      inset 0 1px 0 rgba(255, 255, 255, 0.9),
      inset 0 -1px 0 rgba(112, 112, 112, 0.16);
  }

  .js-emoji:active {
    border-style: dashed;
    border-color: rgba(120, 120, 120, 0.42);
    box-shadow:
      0 3px 6px rgba(38, 38, 38, 0.1),
      0 1px 2px rgba(38, 38, 38, 0.05),
      inset 0 1px 0 rgba(255, 255, 255, 0.9),
      inset 0 -1px 0 rgba(112, 112, 112, 0.16);
    scale: 0.95;
  }

  html.dark .js-emoji {
    border-color: rgba(255, 255, 255, 0.16);
    color: var(--textBlue);
    box-shadow:
      0 2px 5px rgba(0, 0, 0, 0.3),
      0 1px 2px rgba(0, 0, 0, 0.24),
      inset 0 1px 0 rgba(255, 255, 255, 0.06),
      inset 0 -1px 0 rgba(0, 0, 0, 0.3);
  }

  html.dark .js-emoji:hover,
  html.dark .js-emoji:active {
    border-color: rgba(255, 255, 255, 0.4);
    box-shadow:
      0 3px 6px rgba(0, 0, 0, 0.38),
      0 1px 2px rgba(0, 0, 0, 0.28),
      inset 0 1px 0 rgba(255, 255, 255, 0.1),
      inset 0 -1px 0 rgba(0, 0, 0, 0.34);
  }

  /* 发送按钮：与留言页 .message-bar-publish 同一套外观（透明底 + 中性灰实线 + 蓝字） */
  .js-send {
    flex-shrink: 0;
    box-sizing: border-box;
    height: 34px;
    padding: 6px 14px;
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
    line-height: 20px;
    font-weight: 500;
    cursor: pointer;
    user-select: none;
    transition: color 0.22s ease, box-shadow 0.22s ease, border-color 0.22s ease, background-color 0.22s ease;
  }

  .js-send:hover {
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

  .js-send:active {
    border-style: dashed;
    border-color: rgba(120, 120, 120, 0.42);
    box-shadow:
      0 3px 6px rgba(38, 38, 38, 0.1),
      0 1px 2px rgba(38, 38, 38, 0.05),
      inset 0 1px 0 rgba(255, 255, 255, 0.9),
      inset 0 -1px 0 rgba(112, 112, 112, 0.16);
    scale: 0.95;
  }

  html.dark .js-send {
    border-color: rgba(255, 255, 255, 0.16);
    color: var(--textBlue);
    box-shadow:
      0 2px 5px rgba(0, 0, 0, 0.3),
      0 1px 2px rgba(0, 0, 0, 0.24),
      inset 0 1px 0 rgba(255, 255, 255, 0.06),
      inset 0 -1px 0 rgba(0, 0, 0, 0.3);
  }

  html.dark .js-send:hover,
  html.dark .js-send:active {
    border-color: rgba(255, 255, 255, 0.4);
    color: var(--textBlue);
    box-shadow:
      0 3px 6px rgba(0, 0, 0, 0.38),
      0 1px 2px rgba(0, 0, 0, 0.28),
      inset 0 1px 0 rgba(255, 255, 255, 0.1),
      inset 0 -1px 0 rgba(0, 0, 0, 0.34);
  }

  .js-login-tip {
    padding: 10px 0;
    text-align: center;
    font-size: 14px;
    color: var(--textBlue);
    cursor: pointer;
  }

  .js-inline-enter-active,
  .js-inline-leave-active {
    transition: opacity 0.18s ease;
  }

  .js-inline-enter-from,
  .js-inline-leave-to {
    opacity: 0;
  }
</style>
