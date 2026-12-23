<template>
  <div v-if="comments.length > 0">

    <!-- 统一评论/留言模板（文章页与留言页共用，标题按 cardList 区分） -->
    <div class="art-comment">
      <div class="art-list-title">
        <span class="art-list-title-main">{{ cardList ? '全部留言' : '评论' }}</span>
        <span class="art-list-title-divider"></span>
        <span class="art-list-title-sub">{{ total }} 条{{ cardList ? '留言' : '评论' }}</span>
        <ul class="art-sort">
          <li :class="{ active: sortType === 'time_asc' }" @click="changeSortType('time_asc')">按正序</li>
          <li :class="{ active: sortType === 'time_desc' }" @click="changeSortType('time_desc')">按倒序</li>
          <li :class="{ active: sortType === 'hot' }" @click="changeSortType('hot')">按热度</li>
        </ul>
      </div>
      <div id="comment-content" class="art-card-list">
        <div class="art-card-item" v-for="(item, index) in comments" :key="index">
          <div class="art-user">
            <span class="identity-v-wrap"
                  :class="{ 'art-avatar-cardable': isCardEnabled(item) }"
                  @mouseenter="onAvatarEnter(item, $event)"
                  @mouseleave="onAvatarLeave"
                  @click="onAvatarClick(item, $event)">
              <div class="art-avatar">
                <img v-if="!$common.isEmpty(displayAvatar(item))" :src="displayAvatar(item)" alt=""
                     :srcset="$avatar.srcSet(displayAvatar(item), 52)"
                     loading="lazy" decoding="async"
                     @error="onAvatarError(item)"/>
                <span v-else>{{ displayName(item).charAt(0) }}</span>
              </div>
            </span>
          </div>
          <div class="art-card">
            <div class="art-card-head">
              <span class="art-name"
                    :class="{ 'art-name-boss': !item.isAnonymous && item.userId === userId, 'art-name-admin': !item.isAnonymous && item.userId !== userId && item.userType === 2, 'art-name-author': !item.isAnonymous && item.userId !== userId && item.userType === 3, 'art-name-member': !item.isAnonymous && item.userId !== userId && item.userType === 4, 'art-name-ai': !item.isAnonymous && item.userId !== userId && item.userType === 5 }"
                    :data-name="displayName(item)">{{ displayName(item) }}</span>
              <span class="art-top-tag" v-if="item.isTop === 1">置顶</span>
              <span class="art-site-badge" v-if="siteName && !item.isAnonymous && item.userId === userId" :title="siteName">
                <svg viewBox="0 0 24 24" width="11" height="11" aria-hidden="true"><path fill="currentColor" d="M10 20v-6h4v6h5v-8h3L12 3 2 12h3v8z"/></svg>
                {{ siteName }}
              </span>
              <span class="art-boss" v-if="!item.isAnonymous && item.userId === userId" title="本站主理人">
                <svg viewBox="0 0 24 24" width="12" height="12" aria-hidden="true"><path fill="currentColor" d="M5 16 3 5l5.5 5L12 4l3.5 6L21 5l-2 11H5zm0 2h14v2H5z"/></svg>
                主理人
              </span>
              <span class="art-member" v-if="!item.isAnonymous && item.userId !== userId && item.userType === 4" title="正式会员">正式会员</span>
              <span class="art-author" v-if="!item.isAnonymous && item.userId !== userId && item.userType === 3" title="作者">
                <svg viewBox="0 0 24 24" width="12" height="12" aria-hidden="true"><path fill="currentColor" d="M3 17.25V21h3.75L17.81 9.94l-3.75-3.75L3 17.25zM20.71 7.04a1 1 0 0 0 0-1.41l-2.34-2.34a1 1 0 0 0-1.41 0l-1.83 1.83 3.75 3.75 1.83-1.83z"/></svg>
                作　者
              </span>
              <span class="art-admin" v-if="!item.isAnonymous && item.userId !== userId && item.userType === 2" title="管理员">
                <svg viewBox="0 0 24 24" width="12" height="12" aria-hidden="true"><path fill="currentColor" d="M19.14 12.94c.04-.3.06-.61.06-.94 0-.32-.02-.64-.07-.94l2.03-1.58a.49.49 0 0 0 .12-.61l-1.92-3.32a.488.488 0 0 0-.59-.22l-2.39.96c-.5-.38-1.03-.7-1.62-.94l-.36-2.54a.484.484 0 0 0-.48-.41h-3.84c-.24 0-.43.17-.47.41l-.36 2.54c-.59.24-1.13.57-1.62.94l-2.39-.96c-.22-.08-.47 0-.59.22L2.74 8.87c-.12.21-.08.47.12.61l2.03 1.58c-.05.3-.09.63-.09.94s.02.64.07.94l-2.03 1.58a.49.49 0 0 0-.12.61l1.92 3.32c.12.22.37.29.59.22l2.39-.96c.5.38 1.03.7 1.62.94l.36 2.54c.05.24.24.41.48.41h3.84c.24 0 .44-.17.47-.41l.36-2.54c.59-.24 1.13-.56 1.62-.94l2.39.96c.22.08.47 0 .59-.22l1.92-3.32c.12-.22.07-.47-.12-.61l-2.01-1.58zM12 15.6c-1.98 0-3.6-1.62-3.6-3.6s1.62-3.6 3.6-3.6 3.6 1.62 3.6 3.6-1.62 3.6-3.6 3.6z"/></svg>
                管理员
              </span>
              <span class="art-ai" v-if="!item.isAnonymous && item.userId !== userId && item.userType === 5" title="AI 站长">
                <svg viewBox="0 0 24 24" width="12" height="12" aria-hidden="true"><path fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" d="M12 21v-8"/><path fill="currentColor" d="M12 13C7.6 13 5.2 10.7 5.2 6.6 9.6 6.6 12 8.9 12 13Z"/><path fill="currentColor" d="M12 11.4c3.5 0 6-2.3 6-6.2-3.5 0-6 2.5-6 6.2Z"/></svg>
                AI站长
              </span>
              <span class="art-date">{{ formatDate(item.createTime) }}</span>
              <span class="art-reply-count"
                    v-if="!$common.isEmpty(item.childComments) && item.childComments.total > 0">
                {{ item.childComments.total }} 回复
              </span>
              <div class="art-actions">
                <span class="art-top-btn"
                      v-if="isBoss"
                      @click="toggleTop(item)">
                  {{ item.isTop === 1 ? '取消置顶' : '置顶' }}
                </span>
                <span class="art-btn" @click="artToggleInlineReply(item, item)">回复</span>
              </div>
              <button class="art-like-btn" type="button" @click="artLike(item)" :aria-pressed="item._liked || false">
                <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" aria-hidden="true">
                  <path d="M20.8 4.6a5.5 5.5 0 0 0-7.8 0L12 5.7l-1.1-1.1a5.5 5.5 0 0 0-7.8 7.8L12 21l8.8-8.6a5.5 5.5 0 0 0 0-7.8Z"/>
                </svg>
                <span>{{ item.likeCount || 0 }}</span>
              </button>
            </div>
            <div class="art-meta"
                 v-if="!$common.isEmpty(item.location) || !$common.isEmpty(item.browser) || !$common.isEmpty(item.os)">
              <span class="art-loc" v-if="!$common.isEmpty(item.location)">
                <svg viewBox="0 0 1024 1024" width="10" height="10" aria-hidden="true" class="art-loc-icon">
                  <path fill="currentColor" d="M512 64C334 64 190 208 190 386c0 242 322 574 322 574s322-332 322-574C834 208 690 64 512 64z m0 448a106 106 0 1 1 0-212 106 106 0 0 1 0 212z"/>
                </svg>
                {{ item.location }}
              </span>
              <span class="art-browser" v-if="!$common.isEmpty(item.browser)">
                <AgentIcon kind="browser" :name="item.browser"></AgentIcon>{{ item.browser }}
              </span>
              <span class="art-os" v-if="!$common.isEmpty(item.os)">
                <AgentIcon kind="os" :name="item.os"></AgentIcon>{{ item.os }}
              </span>
            </div>
            <div class="art-card-body" v-html="item.commentContent"></div>
            <!-- 行内回复输入条：点「回复」就地展开，文章评论仍要求登录 -->
            <div class="art-inline-reply" v-if="artInlineReplyKey === artInlineKey(item, item)">
              <FloatInput :input-id="'art-inline-reply-' + artInlineKey(item, item)"
                          v-model="artInlineReplyText"
                          :label="'回复 ' + displayName(item) + '：'">
                <input :id="'art-inline-reply-' + artInlineKey(item, item)"
                       class="art-inline-input"
                       v-model="artInlineReplyText"
                       maxlength="300"
                       @keyup.enter="artSubmitInlineReply(item, item)"/>
              </FloatInput>
              <button class="art-inline-send" @click="artSubmitInlineReply(item, item)">发送</button>
              <span class="art-inline-cancel" @click="artCancelInlineReply">取消</span>
            </div>
            <!-- 楼中楼：左侧虚线引用块 -->
            <div class="art-child-list"
                 v-if="!$common.isEmpty(item.childComments) && !$common.isEmpty(item.childComments.records)">
              <div class="art-child" v-for="(childItem, i) in artVisibleChildren(item)" :key="i">
                <div class="art-user">
                  <span class="identity-v-wrap"
                        :class="{ 'art-avatar-cardable': isCardEnabled(childItem) }"
                        @mouseenter="onAvatarEnter(childItem, $event)"
                        @mouseleave="onAvatarLeave"
                        @click="onAvatarClick(childItem, $event)">
                    <div class="art-avatar art-child-avatar">
                      <img v-if="!$common.isEmpty(childItem.avatar)" :src="childItem.avatar"
                           :srcset="$avatar.srcSet(childItem.avatar, 36)" alt=""
                           @error="childItem.avatar = ''"/>
                      <span v-else>{{ displayName(childItem).charAt(0) }}</span>
                    </div>
                  </span>
                </div>
                <div class="art-card">
                  <div class="art-card-head">
                    <span class="art-name"
                          :class="{ 'art-name-boss': childItem.userId === userId, 'art-name-admin': !childItem.isAnonymous && childItem.userId !== userId && childItem.userType === 2, 'art-name-author': !childItem.isAnonymous && childItem.userId !== userId && childItem.userType === 3, 'art-name-member': !childItem.isAnonymous && childItem.userId !== userId && childItem.userType === 4, 'art-name-ai': !childItem.isAnonymous && childItem.userId !== userId && childItem.userType === 5 }"
                          :data-name="displayName(childItem)">{{ displayName(childItem) }}</span>
                    <span class="art-site-badge" v-if="siteName && !childItem.isAnonymous && childItem.userId === userId" :title="siteName">
                      <svg viewBox="0 0 24 24" width="11" height="11" aria-hidden="true"><path fill="currentColor" d="M10 20v-6h4v6h5v-8h3L12 3 2 12h3v8z"/></svg>
                      {{ siteName }}
                    </span>
                    <span class="art-boss" v-if="childItem.userId === userId" title="本站主理人">
                      <svg viewBox="0 0 24 24" width="12" height="12" aria-hidden="true"><path fill="currentColor" d="M5 16 3 5l5.5 5L12 4l3.5 6L21 5l-2 11H5zm0 2h14v2H5z"/></svg>
                      主理人
                    </span>
                    <span class="art-member" v-if="!childItem.isAnonymous && childItem.userId !== userId && childItem.userType === 4" title="正式会员">正式会员</span>
                    <span class="art-author" v-if="!childItem.isAnonymous && childItem.userId !== userId && childItem.userType === 3" title="作者">
                      <svg viewBox="0 0 24 24" width="12" height="12" aria-hidden="true"><path fill="currentColor" d="M3 17.25V21h3.75L17.81 9.94l-3.75-3.75L3 17.25zM20.71 7.04a1 1 0 0 0 0-1.41l-2.34-2.34a1 1 0 0 0-1.41 0l-1.83 1.83 3.75 3.75 1.83-1.83z"/></svg>
                      作　者
                    </span>
                    <span class="art-admin" v-if="!childItem.isAnonymous && childItem.userId !== userId && childItem.userType === 2" title="管理员">
                      <svg viewBox="0 0 24 24" width="12" height="12" aria-hidden="true"><path fill="currentColor" d="M19.14 12.94c.04-.3.06-.61.06-.94 0-.32-.02-.64-.07-.94l2.03-1.58a.49.49 0 0 0 .12-.61l-1.92-3.32a.488.488 0 0 0-.59-.22l-2.39.96c-.5-.38-1.03-.7-1.62-.94l-.36-2.54a.484.484 0 0 0-.48-.41h-3.84c-.24 0-.43.17-.47.41l-.36 2.54c-.59.24-1.13.57-1.62.94l-2.39-.96c-.22-.08-.47 0-.59.22L2.74 8.87c-.12.21-.08.47.12.61l2.03 1.58c-.05.3-.09.63-.09.94s.02.64.07.94l-2.03 1.58a.49.49 0 0 0-.12.61l1.92 3.32c.12.22.37.29.59.22l2.39-.96c.5.38 1.03.7 1.62.94l.36 2.54c.05.24.24.41.48.41h3.84c.24 0 .44-.17.47-.41l.36-2.54c.59-.24 1.13-.56 1.62-.94l2.39.96c.22.08.47 0 .59-.22l1.92-3.32c.12-.22.07-.47-.12-.61l-2.01-1.58zM12 15.6c-1.98 0-3.6-1.62-3.6-3.6s1.62-3.6 3.6-3.6 3.6 1.62 3.6 3.6-1.62 3.6-3.6 3.6z"/></svg>
                      管理员
                    </span>
                    <span class="art-ai" v-if="!childItem.isAnonymous && childItem.userId !== userId && childItem.userType === 5" title="AI 站长">
                      <svg viewBox="0 0 24 24" width="12" height="12" aria-hidden="true"><path fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" d="M12 21v-8"/><path fill="currentColor" d="M12 13C7.6 13 5.2 10.7 5.2 6.6 9.6 6.6 12 8.9 12 13Z"/><path fill="currentColor" d="M12 11.4c3.5 0 6-2.3 6-6.2-3.5 0-6 2.5-6 6.2Z"/></svg>
                      AI站长
                    </span>
                    <span class="art-date">{{ formatDate(childItem.createTime) }}</span>
                    <div class="art-actions">
                      <span class="art-btn" @click="artToggleInlineReply(childItem, item)">回复</span>
                      <button class="art-like-btn" type="button" @click="artLike(childItem)" :aria-pressed="childItem._liked || false">
                        <svg width="13" height="13" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" aria-hidden="true">
                          <path d="M20.8 4.6a5.5 5.5 0 0 0-7.8 0L12 5.7l-1.1-1.1a5.5 5.5 0 0 0-7.8 7.8L12 21l8.8-8.6a5.5 5.5 0 0 0 0-7.8Z"/>
                        </svg>
                        <span>{{ childItem.likeCount || 0 }}</span>
                      </button>
                    </div>
                  </div>
                  <div class="art-meta"
                       v-if="!$common.isEmpty(childItem.location) || !$common.isEmpty(childItem.browser) || !$common.isEmpty(childItem.os)">
                    <span class="art-loc" v-if="!$common.isEmpty(childItem.location)">
                      <svg viewBox="0 0 1024 1024" width="10" height="10" aria-hidden="true" class="art-loc-icon">
                        <path fill="currentColor" d="M512 64C334 64 190 208 190 386c0 242 322 574 322 574s322-332 322-574C834 208 690 64 512 64z m0 448a106 106 0 1 1 0-212 106 106 0 0 1 0 212z"/>
                      </svg>
                      {{ childItem.location }}
                    </span>
                    <span class="art-browser" v-if="!$common.isEmpty(childItem.browser)">
                      <AgentIcon kind="browser" :name="childItem.browser"></AgentIcon>{{ childItem.browser }}
                    </span>
                    <span class="art-os" v-if="!$common.isEmpty(childItem.os)">
                      <AgentIcon kind="os" :name="childItem.os"></AgentIcon>{{ childItem.os }}
                    </span>
                  </div>
                  <div class="art-card-body art-child-body">
                    <template v-if="!$common.isEmpty(childItem.parentUsername)">
                      <span class="art-child-at">@{{ childItem.parentUsername }}</span>
                    </template>
                    <span v-html="childItem.commentContent"></span>
                  </div>
                  <div class="art-inline-reply" v-if="artInlineReplyKey === artInlineKey(childItem, item)">
                    <FloatInput :input-id="'art-inline-reply-' + artInlineKey(childItem, item)"
                                v-model="artInlineReplyText"
                                :label="'回复 ' + displayName(childItem) + '：'">
                      <input :id="'art-inline-reply-' + artInlineKey(childItem, item)"
                             class="art-inline-input"
                             v-model="artInlineReplyText"
                             maxlength="300"
                             @keyup.enter="artSubmitInlineReply(childItem, item)"/>
                    </FloatInput>
                    <button class="art-inline-send" @click="artSubmitInlineReply(childItem, item)">发送</button>
                    <span class="art-inline-cancel" @click="artCancelInlineReply">取消</span>
                  </div>
                </div>
              </div>
              <!-- 楼中楼折叠：默认 5 条，入口为描边小按钮 -->
              <div class="art-fold-btn"
                   v-if="artChildTotalOf(item) > artChildPreviewCount"
                   :id="'art-child-toggle-' + item.id"
                   @click="artToggleChildren(item)">
                {{ item.artChildExpanded ? '收起' : '展开剩余 ' + (artChildTotalOf(item) - artVisibleChildren(item).length) + ' 条回复' }}
              </div>
            </div>
          </div>
        </div>
      </div>
      <!-- 主评论列表：首屏 20 条，超出部分继续加载，全部展示后入口消失 -->
      <div class="art-fold-btn art-list-fold"
           v-if="comments.length < pagination.total"
           @click="artLoadMoreComments">
        展开剩余 {{ pagination.total - comments.length }} 条留言
      </div>
    </div>
  </div>

  <!-- 空状态：轻量居中占位，与留言页共用同一套样式 -->
  <div v-else class="art-comment-empty">
    <span class="art-comment-empty-icon" aria-hidden="true">
      <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.6"
           stroke-linecap="round" stroke-linejoin="round">
        <path d="M21 11.5a8.4 8.4 0 0 1-8.5 8.3 9.6 9.6 0 0 1-3.2-.5L4 21l1.7-4.6A8.1 8.1 0 0 1 4 11.5 8.4 8.4 0 0 1 12.5 3 8.4 8.4 0 0 1 21 11.5Z"/>
      </svg>
    </span>
    <p>来发第一个留言啦~</p>
  </div>

  <!-- 评论者卡片：文章评论区启用（留言页匿名 userId=0 不启用），Teleport 到 body 自动避让 -->
  <CommenterCard :open="cardVisible"
                 :user-id="cardUserId"
                 :comment-id="cardCommentId"
                 :anchor-el="cardAnchorEl"
                 @close="closeCommenterCard"
                 @keep="keepCommenterCard"
                 @release="releaseCommenterCard"/>
</template>

<script>
  import CommenterCard from "./CommenterCard.vue";
  import FloatInput from "@/components/common/FloatInput.vue";
  import AgentIcon from "./AgentIcon.vue";

  /**
   * 评论 / 留言列表：标题与排序、主评论、楼中楼折叠与行内回复、评论者卡片。
   * 从 Comment.vue 拆出，数据拉取与交互逻辑保持不变，只通过 changeTotal 对外同步总数。
   */
  export default {
    name: "CommentThread",
    components: {
      AgentIcon,
      CommenterCard,
      FloatInput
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
      // 留言页使用「全部留言」文案；文章页默认 false，保持「评论」
      cardList: {
        type: Boolean,
        default: false
      }
    },
    data() {
      return {
        total: 0,
        // 文章评论区独立的一套折叠/行内回复状态，与留言页互不共享
        artChildPreviewCount: 5,
        artInlineReplyKey: "",
        artInlineReplyText: "",
        artListLoading: false,
        // 评论者卡片：当前展示用户、定位锚点与 hover 开关计时器
        cardVisible: false,
        cardUserId: 0,
        cardCommentId: 0,
        cardAnchorEl: null,
        cardOpenTimer: null,
        cardCloseTimer: null,
        comments: [],
        // 评论排序：time_desc=按倒序(默认) / time_asc=按正序 / hot=按热度
        sortType: "time_desc",
        // 主留言列表：首屏 20 条，展开时按 20 条一页继续追加
        pagination: {
          current: 1,
          size: 10,
          total: 0,
          source: this.source,
          commentType: this.type,
          floorCommentId: null
        }
      };
    },

    computed: {
      // 站长判定：与后端 vates.boss-user-id 保持一致（前端常量 userId 即站长 id）
      isBoss() {
        const currentUser = this.$store.state.currentUser;
        return !this.$common.isEmpty(currentUser) && currentUser.id === this.userId;
      },
      // 站点名称：取 webName，缺失退回 webTitle
      siteName() {
        const info = this.$store.state.webInfo || {};
        if (!this.$common.isEmpty(info.webName)) {
          return info.webName;
        }
        const title = Array.isArray(info.webTitle) ? info.webTitle.join('') : info.webTitle;
        return this.$common.isEmpty(title) ? '' : title;
      }
    },

    created() {
      // 留言页与文章评论区统一首屏取 20 条，超出部分由「展开剩余 N 条留言」继续加载
      this.pagination.size = 20;
      this.getComments(this.pagination);
      this.getTotal();
    },

    updated() {
      // v-html 渲染出的正文图片不受模板控制，渲染后补上原生懒加载，首屏外不请求
      if (!this.$el || !this.$el.querySelectorAll) {
        return;
      }
      this.$el.querySelectorAll('.art-card-body img').forEach(img => {
        if (!img.getAttribute("loading")) {
          img.setAttribute("loading", "lazy");
          img.setAttribute("decoding", "async");
        }
      });
    },
    // 离开页面时清理评论者卡片的 hover 计时器，避免异步关闭残留
    beforeUnmount() {
      this.clearCardOpenTimer();
      this.clearCardCloseTimer();
    },
    methods: {
      // 卡片列表只展示日期部分，数据仍来自接口返回的 createTime
      formatDate(time) {
        return this.$common.isEmpty(time) ? "" : String(time).slice(0, 10);
      },
      // ==================== 评论者卡片 ====================
      // 文章 / 留言 / 随笔评论均启用；登录用户按 userId，游客按 commentId 取单条卡片
      isCardEnabled(comment) {
        return comment != null && (Number(comment.userId) > 0 || Number(comment.id) > 0);
      },
      // 桌面鼠标启用 hover；触屏设备（maxTouchPoints > 0）走点击，
      // 不依赖 matchMedia 的 hover 能力描述（部分无头浏览器会误报 hover:none）
      isFinePointer() {
        return navigator.maxTouchPoints === 0;
      },
      onAvatarEnter(comment, event) {
        if (!this.isCardEnabled(comment) || !this.isFinePointer()) {
          return;
        }
        this.clearCardCloseTimer();
        this.clearCardOpenTimer();
        const anchor = event.currentTarget;
        this.cardOpenTimer = setTimeout(() => this.openCommenterCard(comment, anchor), 160);
      },
      onAvatarLeave() {
        if (!this.isFinePointer()) {
          return;
        }
        this.clearCardOpenTimer();
        this.scheduleCardClose();
      },
      onAvatarClick(comment, event) {
        if (!this.isCardEnabled(comment)) {
          return;
        }
        event.stopPropagation();
        this.clearCardOpenTimer();
        if (this.cardVisible && Number(this.cardUserId) === Number(comment.userId)) {
          this.closeCommenterCard();
          return;
        }
        this.openCommenterCard(comment, event.currentTarget);
      },
      openCommenterCard(comment, anchor) {
        this.clearCardCloseTimer();
        this.cardUserId = Number(comment.userId) || 0;
        this.cardCommentId = Number(comment.id) || 0;
        this.cardAnchorEl = anchor;
        this.cardVisible = true;
      },
      closeCommenterCard() {
        this.clearCardOpenTimer();
        this.clearCardCloseTimer();
        this.cardVisible = false;
      },
      // 鼠标进入卡片本体：取消待关闭
      keepCommenterCard() {
        this.clearCardCloseTimer();
      },
      // 鼠标离开卡片：稍后关闭，留出从卡片移回头像的时间
      releaseCommenterCard() {
        if (this.isFinePointer()) {
          this.scheduleCardClose();
        }
      },
      scheduleCardClose() {
        this.clearCardCloseTimer();
        this.cardCloseTimer = setTimeout(() => {
          this.cardVisible = false;
          this.cardCloseTimer = null;
        }, 220);
      },
      clearCardOpenTimer() {
        if (this.cardOpenTimer) {
          clearTimeout(this.cardOpenTimer);
          this.cardOpenTimer = null;
        }
      },
      clearCardCloseTimer() {
        if (this.cardCloseTimer) {
          clearTimeout(this.cardCloseTimer);
          this.cardCloseTimer = null;
        }
      },
      // 显示名称：匿名显示"匿名网友"；非匿名优先昵称，没有则用用户名
      displayName(comment) {
        if (comment == null || comment.isAnonymous === 1) return "匿名网友";
        return comment.nickname || comment.username || "匿名网友";
      },
      // 切换评论排序方式，重置到第一页重新拉取
      changeSortType(type) {
        if (this.sortType === type) return;
        this.sortType = type;
        this.pagination.current = 1;
        this.comments = [];
        this.getComments(this.pagination);
      },
      // 点赞/取消评论（楼层或楼中楼）：登录后按用户维度记录，前端防连点
      artLike(comment) {
        if (this.$common.isEmpty(this.$store.state.currentUser)) {
          this.$message({
            message: "请先登录！",
            type: "warning"
          });
          return;
        }
        if (comment._liking) return;
        comment._liking = true;
        this.$http.post("/comment/likeComment", { commentId: comment.id })
          .then((res) => {
            const data = res.data || {};
            comment.likeCount = Number(data.likeCount) || 0;
            comment._liked = !!data.liked;
          })
          .catch((error) => {
            this.$message({
              message: error.message,
              type: "error"
            });
          })
          .finally(() => {
            comment._liking = false;
          });
      },
      getTotal() {
        this.$http.get("/comment/getCommentCount", {source: this.source, type: this.type})
          .then((res) => {
            if (!this.$common.isEmpty(res.data)) {
              this.total = res.data;
              // 通知外层（留言页）当前留言总数，便于把列表并入卡片时控制显隐
              this.$emit("changeTotal", this.total);
            }
          })
          .catch((error) => {
            this.$message({
              message: error.message,
              type: "error"
            });
          });
      },
      // 楼层接口的 childComments 是子评论数组（子评论总数在 childTotal、页码在 childCurrent），
      // 与展开子评论接口返回的 {records, total} 形状不同；这里统一成同一种形状，
      // 否则模板读不到 childComments.records 会一直把楼中楼判为空，直到本人回复后本地被覆盖成 {records} 才显示
      normalizeChildComments(comments) {
        comments.forEach(c => {
          if (Array.isArray(c.childComments)) {
            c.childComments = {
              records: c.childComments,
              total: c.childTotal == null ? c.childComments.length : c.childTotal,
              current: c.childCurrent == null ? 1 : c.childCurrent
            };
          }
        });
      },
      emoji(comments, flag) {
        comments.forEach(c => {
          // 换行、表情包/图片标记与净化统一走 $common.commentHtml，避免各处重复实现
          c.commentContent = this.$common.commentHtml(c.commentContent);
          c._liked = !!c.liked;
          if (flag) {
            if (!this.$common.isEmpty(c.childComments) && !this.$common.isEmpty(c.childComments.records)) {
              c.childComments.records.forEach(cc => {
                cc.commentContent = this.$common.commentHtml(cc.commentContent);
                cc._liked = !!cc.liked;
              });
            }
          }
        });
      },
      getComments(pagination) {
        // 主评论列表携带排序方式；楼中楼回复由 artLoadMoreChildren / artRefreshChildren 单独拉取
        pagination.sortType = this.sortType;
        this.$http.post("/comment/listComment", pagination)
          .then((res) => {
            if (!this.$common.isEmpty(res.data) && !this.$common.isEmpty(res.data.records)) {
              this.comments = res.data.records;
              this.normalizeChildComments(this.comments);
              pagination.total = res.data.total;
              this.emoji(this.comments, true);
              this.$nextTick(() => {
                this.$common.imgShow("#comment-content .pictureReg");
              });
            }
          })
          .catch((error) => {
            this.$message({
              message: error.message,
              type: "error"
            });
          });
      },
      // 匿名留言优先使用匿名随机头像，普通留言沿用账号头像
      displayAvatar(comment) {
        return comment.isAnonymous === 1 && !this.$common.isEmpty(comment.anonymousAvatar)
          ? comment.anonymousAvatar
          : comment.avatar;
      },
      onAvatarError(comment) {
        if (comment.isAnonymous === 1) {
          comment.anonymousAvatar = "";
        } else {
          comment.avatar = "";
        }
      },
      // 置顶 / 取消置顶：仅站长可见入口，成功后回到第一页重新拉取列表
      toggleTop(item) {
        const top = item.isTop !== 1;
        this.$http.post("/comment/topComment", {
          id: item.id,
          top: top
        })
          .then(() => {
            this.$message({
              type: "success",
              message: top ? "已置顶" : "已取消置顶"
            });
            this.pagination.current = 1;
            this.getComments(this.pagination);
          })
          .catch((error) => {
            this.$message({
              message: error.message,
              type: "error"
            });
          });
      },
      // ==================== 文章评论区（独立一套，不复用留言页的折叠/行内回复状态） ====================
      artInlineKey(comment, floorComment) {
        return "art-" + floorComment.id + "-" + comment.id;
      },
      artVisibleChildren(item) {
        const records = item.childComments && item.childComments.records;
        if (this.$common.isEmpty(records)) {
          return [];
        }
        return item.artChildExpanded || records.length <= this.artChildPreviewCount
          ? records
          : records.slice(0, this.artChildPreviewCount);
      },
      artChildTotalOf(item) {
        return item.childComments && item.childComments.total ? item.childComments.total : 0;
      },
      artToggleChildren(item) {
        if (item.artChildExpanded) {
          this.artCollapseChildren(item);
          return;
        }
        item.artChildExpanded = true;
        this.artLoadMoreChildren(item);
      },
      // 收起：记录入口收起前相对视口的位置，收起后精确补偿；补偿目标夹取在可达范围内
      artCollapseChildren(item) {
        const el = document.getElementById("art-child-toggle-" + item.id);
        if (!el) {
          item.artChildExpanded = false;
          return;
        }
        const beforeTop = el.getBoundingClientRect().top;
        const list = el.closest(".art-card-list");
        if (list) {
          list.style.overflowAnchor = "none";
        }
        item.artChildExpanded = false;
        this.$nextTick(() => {
          const current = window.scrollY;
          const afterTop = el.getBoundingClientRect().top;
          const max = Math.max(document.documentElement.scrollHeight - window.innerHeight, 0);
          const target = Math.min(Math.max(current + afterTop - beforeTop, 0), max);
          if (Math.abs(target - current) > 1) {
            window.scrollTo(0, target);
          }
          if (list) {
            list.style.overflowAnchor = "";
          }
        });
      },
      // 剩余回复未加载时按 floorCommentId + current/size 继续取，直到全部取回
      artLoadMoreChildren(item) {
        const childComments = item.childComments;
        if (!childComments || item.artChildLoading) {
          return;
        }
        if (childComments.records.length >= childComments.total) {
          return;
        }
        item.artChildLoading = true;
        const loadedPage = Math.ceil(childComments.records.length / this.artChildPreviewCount);
        const pagination = {
          current: Math.max(childComments.current || 1, loadedPage) + 1,
          size: this.artChildPreviewCount,
          total: 0,
          source: this.source,
          commentType: this.type,
          floorCommentId: item.id
        };
        this.$http.post("/comment/listComment", pagination)
          .then((res) => {
            item.artChildLoading = false;
            if (!this.$common.isEmpty(res.data) && !this.$common.isEmpty(res.data.records)) {
              childComments.current = pagination.current;
              childComments.total = res.data.total;
              childComments.records = childComments.records.concat(res.data.records);
              this.emoji(res.data.records, false);
              this.$nextTick(() => {
                this.$common.imgShow("#comment-content .pictureReg");
              });
              this.artLoadMoreChildren(item);
            }
          })
          .catch((error) => {
            item.artChildLoading = false;
            this.$message({
              message: error.message,
              type: "error"
            });
          });
      },
      // 主评论展开：按 size=20 继续取下一页并追加，补齐后入口消失
      artLoadMoreComments() {
        if (this.artListLoading || this.comments.length >= this.pagination.total) {
          return;
        }
        this.artListLoading = true;
        const pagination = {
          current: this.pagination.current + 1,
          size: this.pagination.size,
          total: 0,
          source: this.source,
          commentType: this.type,
          floorCommentId: null
        };
        this.$http.post("/comment/listComment", pagination)
          .then((res) => {
            this.artListLoading = false;
            if (!this.$common.isEmpty(res.data) && !this.$common.isEmpty(res.data.records)) {
              this.pagination.current = pagination.current;
              this.pagination.total = res.data.total;
              this.normalizeChildComments(res.data.records);
              this.comments = this.comments.concat(res.data.records);
              this.emoji(res.data.records, true);
              this.$nextTick(() => {
                this.$common.imgShow("#comment-content .pictureReg");
              });
              this.artLoadMoreComments();
            }
          })
          .catch((error) => {
            this.artListLoading = false;
            this.$message({
              message: error.message,
              type: "error"
            });
          });
      },
      artToggleInlineReply(comment, floorComment) {
        // 文章评论不支持匿名：未登录不展开输入条，直接提示
        if (this.$common.isEmpty(this.$store.state.currentUser)) {
          this.$message({
            message: "请先登录！",
            type: "error"
          });
          return;
        }
        if (this.artInlineReplyKey === this.artInlineKey(comment, floorComment)) {
          this.artCancelInlineReply();
          return;
        }
        this.artInlineReplyKey = this.artInlineKey(comment, floorComment);
        this.artInlineReplyText = "";
      },
      artCancelInlineReply() {
        this.artInlineReplyKey = "";
        this.artInlineReplyText = "";
      },
      artSubmitInlineReply(comment, floorComment) {
        if (this.$common.isEmpty(this.$store.state.currentUser)) {
          this.$message({
            message: "请先登录！",
            type: "error"
          });
          return;
        }
        const content = (this.artInlineReplyText || "").trim();
        if (content === "") {
          this.$message({
            message: "你还没写呢~",
            type: "warning"
          });
          return;
        }
        this.artSubmitReply(comment, floorComment, content);
        this.artCancelInlineReply();
      },
      artSubmitReply(targetComment, floorComment, commentContent) {
        const comment = {
          source: this.source,
          commentType: this.type,
          floorCommentId: floorComment.id,
          commentContent: commentContent,
          parentCommentId: targetComment.id,
          parentUserId: targetComment.userId
        };
        // 该楼保持展开，拉取第一页后再补齐剩余回复，保证刚发的回复可见
        floorComment.artChildExpanded = true;
        this.$http.post("/comment/saveComment", comment)
          .then((res) => {
            this.$message({
              type: 'success',
              message: '发送成功'
            });
            this.artRefreshChildren(floorComment);
            this.getTotal();
          })
          .catch((error) => {
            this.$message({
              message: error.message,
              type: "error"
            });
          });
      },
      artRefreshChildren(item) {
        const pagination = {
          current: 1,
          size: 10,
          total: 0,
          source: this.source,
          commentType: this.type,
          floorCommentId: item.id
        };
        this.$http.post("/comment/listComment", pagination)
          .then((res) => {
            if (!this.$common.isEmpty(res.data) && !this.$common.isEmpty(res.data.records)) {
              item.childComments = res.data;
              this.emoji(res.data.records, false);
              this.$nextTick(() => {
                this.$common.imgShow("#comment-content .pictureReg");
                this.artLoadMoreChildren(item);
              });
            }
          })
          .catch((error) => {
            this.$message({
              message: error.message,
              type: "error"
            });
          });
      },
      // 提交成功后回到第一页重新拉取，行为与拆分前保持一致
      reload() {
        this.pagination = {
          current: 1,
          size: this.pagination.size,
          total: 0,
          source: this.source,
          commentType: this.type,
          floorCommentId: null
        };
        this.getComments(this.pagination);
        this.getTotal();
      }
    }
  }
</script>

<style scoped>
  /* ===== 文章评论区：留言卡片的独立副本（仅 art-* 生效，与留言页样式互不影响） ===== */
  /* 评论段：并入同一张卡，透明底，只用一条细分隔线与输入栏分层 */
  .art-comment {
    box-sizing: border-box;
    width: 100%;
    padding: 16px 20px 20px;
    border-top: 1px solid rgba(0, 0, 0, 0.12);
    background: transparent;
  }

  html.dark .art-comment {
    border-top-color: rgba(255, 255, 255, 0.12);
  }

  /* 标题区与列表之间沿用同一条细分隔线；负外边距抵消左右内边距，让分隔线通栏铺满卡片 */
  .art-comment .art-list-title {
    margin-left: -20px;
    margin-right: -20px;
    padding: 0 20px 10px;
    border-bottom: 1px solid rgba(17, 48, 44, 0.07);
  }

  html.dark .art-comment .art-list-title {
    border-bottom-color: rgba(255, 255, 255, 0.08);
  }

  /* 空状态：轻量居中占位（小图标 + 一行文案），与输入区之间保留一条细分隔线 */
  .art-comment-empty {
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    gap: 8px;
    box-sizing: border-box;
    padding: 28px 20px 30px;
    border-top: 1px solid rgba(0, 0, 0, 0.12);
    color: var(--greyFont);
    text-align: center;
    user-select: none;
  }

  html.dark .art-comment-empty {
    border-top-color: rgba(255, 255, 255, 0.12);
    color: #94a3b8;
  }

  .art-comment-empty-icon {
    display: block;
    width: 28px;
    height: 28px;
    opacity: 0.75;
  }

  .art-comment-empty-icon svg {
    display: block;
    width: 100%;
    height: 100%;
  }

  .art-comment-empty p {
    margin: 0;
    font-size: var(--text-sm);
    line-height: var(--leading-sm);
  }

  .art-list-title {
    display: flex;
    align-items: center;
    margin-bottom: 16px;
    user-select: none;
  }

  /* 评论排序：胶囊式标签，靠右排列 */
  .art-sort {
    display: flex;
    align-items: center;
    gap: 6px;
    margin: 0;
    margin-left: auto;
    padding: 0;
    list-style: none;
  }

  .art-sort li {
    padding: 3px 12px;
    border: 1px solid rgba(120, 120, 120, 0.2);
    border-radius: var(--radius-pill);
    background: transparent;
    color: #94a3b8;
    font-size: var(--text-xs);
    font-weight: 500;
    line-height: var(--leading-xs);
    cursor: pointer;
    transition: all 0.2s ease;
  }

  .art-sort li:hover {
    border-color: rgba(120, 120, 120, 0.4);
    color: #64748b;
  }

  .art-sort li.active {
    border-color: #0f766e;
    background: #0f766e;
    color: #fff;
  }

  .art-list-title-main {
    color: #0f766e;
    font-size: var(--text-md);
    line-height: var(--leading-md);
    font-weight: 700;
  }

  .art-list-title-divider {
    width: 1px;
    height: 14px;
    margin: 0 10px;
    background: #cbe9e3;
  }

  .art-list-title-sub {
    color: #94a3b8;
    font-size: var(--text-sm);
    line-height: var(--leading-sm);
  }

  /* 列表透明底、不画外框，卡片之间只用 1px 分隔线区分 */
  .art-card-list {
    box-sizing: border-box;
    width: 100%;
    background: transparent;
  }

  .art-card-item {
    position: relative;
    display: flex;
    padding: 0.5em 0;
  }

  .art-card {
    flex: 1;
    width: 0;
    min-width: 0;
    box-sizing: border-box;
    padding-bottom: 0.5em;
    border-bottom: 1px dashed rgba(0, 0, 0, 0.09);
    background: transparent;
  }

  .art-card-item:last-child .art-card {
    border-bottom: 0;
  }

  .art-card-head {
    display: flex;
    align-items: center;
    flex-wrap: wrap;
    gap: 0.5rem;
    line-height: 1.5;
  }

  /* 名字行与左侧头像垂直居中 */
  .art-card-item > .art-card > .art-card-head {
    padding-top: 0.5rem;
  }

  .art-child .art-card-head {
    padding-top: 0.2rem;
  }

  .art-user {
    position: relative;
    flex-shrink: 0;
    align-self: flex-start;
    margin-right: 0.75em;
  }

  .art-avatar {
    flex-shrink: 0;
    width: 3.25rem;
    height: 3.25rem;
    border-radius: 50%;
    overflow: hidden;
    background: #e5e7eb;
    color: #94a3b8;
    font-size: var(--text-sm);
    line-height: var(--leading-sm);
    line-height: 3.25rem;
    text-align: center;
    user-select: none;
  }

  .art-avatar img {
    display: block;
    width: 100%;
    height: 100%;
    object-fit: cover;
  }

  /* 可打开评论者卡片的头像：桌面 hover 高亮，移动端可点击 */
  .art-avatar-cardable {
    cursor: pointer;
  }

  .art-avatar-cardable .art-avatar {
    transition: box-shadow 0.18s ease, transform 0.18s ease;
  }

  .art-avatar-cardable:hover .art-avatar,
  .art-avatar-cardable:focus-visible .art-avatar {
    box-shadow: 0 0 0 2px rgba(15, 159, 145, 0.45);
    transform: translateY(-1px);
  }

  .art-meta {
    display: flex;
    align-items: center;
    flex-wrap: wrap;
    gap: 0.25em;
    margin-top: 0.35em;
    line-height: 1;
  }

  .art-top-tag {
    padding: 1px 8px;
    border-radius: var(--radius-sm);
    background: #ef4444;
    color: #fff;
    font-size: var(--text-xs);
    line-height: var(--leading-xs);
    font-weight: 600;
    line-height: 18px;
    user-select: none;
  }

  .art-loc,
  .art-browser,
  .art-os {
    display: inline-block;
    max-width: 100%;
    padding: 2px 4px;
    border: 1px solid rgba(0, 0, 0, 0.06);
    border-radius: 0.2em;
    background: #f8f8f8;
    color: #999;
    font-size: 0.625em;
    line-height: 1.5;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  .art-loc-icon {
    vertical-align: -1px;
    margin-right: 2px;
  }

  .art-date {
    color: #999;
    font-size: 0.75em;
    user-select: none;
  }

  .art-actions {
    display: flex;
    align-items: center;
    gap: 0.75em;
    margin-left: auto;
    flex-shrink: 0;
    line-height: 1;
  }

  .art-reply-count {
    color: #999;
    font-size: 0.75em;
    line-height: 1;
    user-select: none;
  }

  /* 置顶 / 回复：描边按钮，尺寸与「发送」一致 */
  .art-top-btn,
  .art-btn {
    box-sizing: border-box;
    display: inline-flex;
    align-items: center;
    height: 26px;
    padding: 0 10px;
    border: 1px solid rgba(120, 120, 120, 0.16);
    border-radius: var(--radius-sm);
    background: transparent;
    box-shadow:
      0 2px 5px rgba(38, 38, 38, 0.07),
      0 1px 2px rgba(38, 38, 38, 0.04),
      inset 0 1px 0 rgba(255, 255, 255, 0.8),
      inset 0 -1px 0 rgba(112, 112, 112, 0.1);
    color: var(--textBlue);
    font-size: 0.75em;
    font-weight: 500;
    line-height: 1;
    cursor: pointer;
    user-select: none;
    transition: border-color 0.2s ease, box-shadow 0.2s ease, scale 0.1s ease;
  }

  .art-top-btn:hover,
  .art-btn:hover {
    border-style: dashed;
    border-color: rgba(120, 120, 120, 0.42);
    box-shadow:
      0 3px 6px rgba(38, 38, 38, 0.1),
      0 1px 2px rgba(38, 38, 38, 0.05),
      inset 0 1px 0 rgba(255, 255, 255, 0.9),
      inset 0 -1px 0 rgba(112, 112, 112, 0.16);
  }

  .art-top-btn:active,
  .art-btn:active {
    scale: 0.95;
  }

  /* 点赞按钮：尺寸与「回复」按钮一致，主题色为粉红色爱心 */
  .art-like-btn {
    display: inline-flex;
    align-items: center;
    gap: 3px;
    height: 26px;
    padding: 0 10px;
    margin-top: 2px;
    border: 1px solid rgba(230, 120, 130, 0.36);
    border-radius: var(--radius-sm);
    background: transparent;
    color: #e65c6c;
    font-size: 0.75em;
    font-weight: 500;
    line-height: 1;
    cursor: pointer;
    user-select: none;
    transition: border-color 0.2s ease, background 0.2s ease, color 0.2s ease, scale 0.1s ease;
  }

  .art-like-btn:hover {
    border-color: rgba(230, 120, 130, 0.6);
    background: rgba(230, 120, 130, 0.08);
  }

  .art-like-btn:active {
    scale: 0.93;
  }

  .art-like-btn[aria-pressed="true"] {
    border-color: #e65c6c;
    background: rgba(230, 92, 108, 0.12);
    color: #ff4d5e;
  }

  .art-like-btn svg {
    flex-shrink: 0;
  }

  .art-fold-btn {
    display: block;
    width: fit-content;
    margin: 0.5em auto 0;
    padding: 0;
    border: 0;
    background: transparent;
    color: #999;
    font-size: 0.75em;
    line-height: 1.5;
    cursor: pointer;
    user-select: none;
    transition: color 0.2s ease;
  }

  .art-fold-btn:hover {
    color: #27ae60;
  }

  .art-list-fold {
    margin: 0.75em auto 0;
  }

  .art-card-body {
    margin: 0.625em 0 0.75em;
    color: #334155;
    font-size: var(--text-sm);
    line-height: var(--leading-sm);
    word-break: break-word;
  }

  .art-card-body img {
    max-width: 100%;
  }

  /* 楼中楼：左侧虚线引用块 */
  .art-child-list {
    margin-top: 0.5em;
    border-left: 1px dashed rgba(0, 0, 0, 0.09);
  }

  .art-child {
    display: flex;
    padding: 0.5em 0 0.5em 0.5em;
    margin: 0;
    border: 0;
    border-radius: 0;
    background: transparent;
  }

  .art-child .art-card {
    padding-bottom: 0;
    border-bottom: 0;
  }

  .art-child .art-meta {
    margin-top: 0.25em;
  }

  .art-child-avatar {
    width: 2.25rem;
    height: 2.25rem;
    font-size: var(--text-xs);
    line-height: var(--leading-xs);
    line-height: 2.25rem;
  }

  .art-child-body {
    margin-top: 0.5em;
    font-size: var(--text-sm);
    line-height: var(--leading-sm);
  }

  .art-child-at {
    margin-right: 4px;
    color: #0f766e;
    font-weight: 600;
  }

  /* 行内回复条：描边框只包输入框本体（与留言页一致），发送/取消落在框外右侧 */
  .art-inline-reply {
    display: flex;
    align-items: center;
    gap: 8px;
    margin: 12px 0 2px 46px;
    padding: 0;
    background: transparent;
  }

  .art-inline-input {
    display: block;
    box-sizing: border-box;
    width: 100%;
    height: 30px;
    padding: 0 10px;
    border: none;
    border-radius: 0;
    outline: none;
    background: transparent;
    color: #4b5563;
    font-size: var(--text-sm);
    line-height: var(--leading-sm);
  }

  /* 输入框自己描边：宽度 = 行宽 - 发送 - 取消 - 两侧 8px 间距，右端不再顶到发送 */
  .art-inline-reply :deep(.float-field) {
    flex: 1 1 auto;
    min-width: 0;
    --float-radius: 10px;
    --float-notch-left: 12px;
    --float-label-size: 13px;
    --float-border-color: rgba(120, 120, 120, 0.16);
    --float-label-color: #9ca3af;
    --float-label-active-color: #4b5563;
    --float-accent-color: var(--themeBackground);
    --float-margin-bottom: 0;
  }

  .art-inline-reply :deep(.float-field:focus-within .float-border) {
    border-color: color-mix(in srgb, var(--themeBackground) 50%, transparent);
  }

  .art-inline-send,
  .art-inline-cancel {
    flex-shrink: 0;
    display: inline-flex;
    align-items: center;
    justify-content: center;
    box-sizing: border-box;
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

  .art-inline-send:hover,
  .art-inline-cancel:hover {
    border-style: dashed;
    border-color: rgba(120, 120, 120, 0.42);
    box-shadow:
      0 3px 6px rgba(38, 38, 38, 0.1),
      0 1px 2px rgba(38, 38, 38, 0.05),
      inset 0 1px 0 rgba(255, 255, 255, 0.9),
      inset 0 -1px 0 rgba(112, 112, 112, 0.16);
  }

  .art-inline-send:active,
  .art-inline-cancel:active {
    border-style: dashed;
    border-color: rgba(120, 120, 120, 0.42);
    box-shadow:
      0 3px 6px rgba(38, 38, 38, 0.1),
      0 1px 2px rgba(38, 38, 38, 0.05),
      inset 0 1px 0 rgba(255, 255, 255, 0.9),
      inset 0 -1px 0 rgba(112, 112, 112, 0.16);
    scale: 0.95;
  }

  @media (prefers-reduced-motion: reduce) {
    .art-btn,
    .art-fold-btn,
    .art-inline-reply,
    .art-inline-send,
    .art-inline-cancel {
      transition: none;
    }

    .art-btn:active,
    .art-fold-btn:active {
      scale: 1;
    }
  }

  html.dark .art-list-title-main {
    color: #5eead4;
  }

  html.dark .art-sort li {
    border-color: rgba(255, 255, 255, 0.16);
    color: #94a3b8;
  }

  html.dark .art-sort li:hover {
    border-color: rgba(255, 255, 255, 0.3);
    color: #cbd5e1;
  }

  html.dark .art-sort li.active {
    border-color: #5eead4;
    background: #5eead4;
    color: #0f172a;
  }

  html.dark .art-list-title-divider {
    background: #334155;
  }

  html.dark .art-list-title-sub {
    color: #94a3b8;
  }

  html.dark .art-card {
    border-bottom-color: rgba(255, 255, 255, 0.08);
  }

  html.dark .art-top-tag {
    background: #dc2626;
  }

  html.dark .art-loc,
  html.dark .art-browser,
  html.dark .art-os {
    border-color: rgba(255, 255, 255, 0.1);
    background: rgba(255, 255, 255, 0.06);
    color: #94a3b8;
  }

  html.dark .art-date {
    color: #94a3b8;
  }

  html.dark .art-reply-count {
    color: #94a3b8;
  }

  html.dark .art-top-btn,
  html.dark .art-btn {
    border-color: rgba(255, 255, 255, 0.16);
    color: var(--textBlue);
    box-shadow:
      0 2px 5px rgba(0, 0, 0, 0.3),
      0 1px 2px rgba(0, 0, 0, 0.24),
      inset 0 1px 0 rgba(255, 255, 255, 0.06),
      inset 0 -1px 0 rgba(0, 0, 0, 0.3);
  }

  html.dark .art-top-btn:hover,
  html.dark .art-btn:hover,
  html.dark .art-top-btn:active,
  html.dark .art-btn:active {
    border-color: rgba(255, 255, 255, 0.4);
    color: var(--textBlue);
    box-shadow:
      0 3px 6px rgba(0, 0, 0, 0.38),
      0 1px 2px rgba(0, 0, 0, 0.28),
      inset 0 1px 0 rgba(255, 255, 255, 0.1),
      inset 0 -1px 0 rgba(0, 0, 0, 0.34);
  }

  html.dark .art-fold-btn {
    color: #94a3b8;
  }

  html.dark .art-fold-btn:hover {
    color: #2ecc71;
  }

  html.dark .art-like-btn {
    border-color: rgba(255, 140, 150, 0.3);
    color: #ff9aa7;
  }

  html.dark .art-like-btn:hover {
    border-color: rgba(255, 140, 150, 0.55);
    background: rgba(255, 120, 130, 0.12);
  }

  html.dark .art-like-btn[aria-pressed="true"] {
    border-color: #ff6b7a;
    background: rgba(255, 107, 122, 0.18);
    color: #ff6b7a;
  }

  html.dark .art-card-body {
    color: #cbd5e1;
  }

  html.dark .art-child-list {
    border-left-color: rgba(255, 255, 255, 0.1);
  }

  html.dark .art-child {
    border-color: transparent;
    background: transparent;
  }

  html.dark .art-child-at {
    color: #5eead4;
  }

  html.dark .art-inline-input {
    color: #e2e8f0;
  }

  html.dark .art-inline-reply :deep(.float-field) {
    --float-border-color: rgba(255, 255, 255, 0.16);
    --float-label-color: #94a3b8;
    --float-label-active-color: #e2e8f0;
    --float-accent-color: var(--themeBackground);
  }

  html.dark .art-inline-reply :deep(.float-field:focus-within .float-border) {
    border-color: rgba(99, 179, 255, 0.5);
  }

  html.dark .art-inline-send,
  html.dark .art-inline-cancel {
    border-color: rgba(255, 255, 255, 0.16);
    color: var(--textBlue);
    box-shadow:
      0 2px 5px rgba(0, 0, 0, 0.3),
      0 1px 2px rgba(0, 0, 0, 0.24),
      inset 0 1px 0 rgba(255, 255, 255, 0.06),
      inset 0 -1px 0 rgba(0, 0, 0, 0.3);
  }

  html.dark .art-inline-send:hover,
  html.dark .art-inline-cancel:hover,
  html.dark .art-inline-send:active,
  html.dark .art-inline-cancel:active {
    border-color: rgba(255, 255, 255, 0.4);
    color: var(--textBlue);
    box-shadow:
      0 3px 6px rgba(0, 0, 0, 0.38),
      0 1px 2px rgba(0, 0, 0, 0.28),
      inset 0 1px 0 rgba(255, 255, 255, 0.1),
      inset 0 -1px 0 rgba(0, 0, 0, 0.34);
  }

  @media screen and (max-width: 600px) {
    .art-avatar {
      width: 2.25rem;
      height: 2.25rem;
      font-size: var(--text-xs);
      line-height: var(--leading-xs);
      line-height: var(--leading-xs);
      line-height: 2.25rem;
    }

    .art-child-avatar {
      width: 2rem;
      height: 2rem;
      line-height: 2rem;
    }

    .art-inline-reply {
      flex-wrap: wrap;
      gap: 8px;
    }

    .art-inline-reply :deep(.float-field) {
      flex: 1 1 100%;
    }

    .art-inline-send {
      margin-left: auto;
    }

    /* 窄屏：评论段左右内边距收窄，标题分隔线用同位负外边距继续通栏 */
    .art-comment {
      padding: 14px 14px 16px;
    }

    .art-comment .art-list-title {
      margin-left: -14px;
      margin-right: -14px;
      padding: 0 14px 10px;
    }

    .art-comment-empty {
      padding: 24px 14px 26px;
    }
  }
</style>
