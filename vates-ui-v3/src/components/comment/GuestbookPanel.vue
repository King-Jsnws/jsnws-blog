<template>
  <!-- 留言页专属评论区：结构对齐 twikoo/Firefly 评论区（输入区在卡片顶部、列表统一分隔线、
       楼中楼直接缩进到父级正文列），配色与圆角全部走本站主题变量，文章页不受影响 -->
  <div class="gb">
    <div class="gb-card">
      <!-- 留言规则：恢复评论区重做前的结构（图标 + 标题 + 四条说明），压在卡片顶部 -->
      <div class="gb-rules">
        <div class="gb-rules-icon" aria-hidden="true">
          <svg viewBox="0 0 24 24" width="17" height="17" aria-hidden="true">
            <circle cx="12" cy="12" r="9" fill="none" stroke="currentColor" stroke-width="2"/>
            <path fill="currentColor" d="M11 10.5h2V17h-2zM11 7h2v2.2h-2z"/>
          </svg>
        </div>
        <div class="gb-rules-body">
          <div class="gb-rules-title">留言规则</div>
          <ul class="gb-rules-list">
            <li v-for="(rule, index) in rules" :key="index">{{ rule }}</li>
          </ul>
        </div>
      </div>
      <div class="gb-body">
        <!-- 输入区：昵称 / 邮箱 / 网址(可选) 一行 + 多行输入 + 底部工具栏（对齐参考站形态） -->
        <div class="gb-form">
          <div class="gb-fields">
            <label class="gb-field">
              <span class="gb-field-label">昵称</span>
              <span class="gb-field-hint">必填</span>
              <input class="gb-field-input"
                     v-model="guest.nickname"
                     type="text"
                     maxlength="20"
                     aria-label="昵称（必填）"/>
            </label>
            <label class="gb-field">
              <span class="gb-field-label">邮箱</span>
              <span class="gb-field-hint">必填</span>
              <input class="gb-field-input"
                     v-model="guest.email"
                     type="email"
                     maxlength="100"
                     aria-label="邮箱（必填）"/>
            </label>
            <label class="gb-field">
              <span class="gb-field-label">网址</span>
              <span class="gb-field-hint">可选</span>
              <input class="gb-field-input"
                     v-model="guest.website"
                     type="text"
                     maxlength="200"
                     aria-label="网址（可选）"/>
            </label>
          </div>
          <textarea ref="editor"
                    class="gb-editor-input"
                    v-model="messageText"
                    maxlength="300"
                    placeholder="欢迎评论"
                    @keydown.ctrl.enter="publish"></textarea>
          <div class="gb-bar">
            <div class="gb-bar-start">
              <!-- 表情 -->
              <el-popover v-model:visible="emojiVisible"
                          :width="316"
                          placement="top-start"
                          trigger="click"
                          :show-arrow="false"
                          :offset="10"
                          popper-class="gb-emoji-popper">
                <template #reference>
                  <button class="gb-tool" type="button" aria-label="表情" @click="rememberCaret">
                    <svg viewBox="0 0 24 24" aria-hidden="true">
                      <rect x="2" y="2" width="20" height="20" rx="6" fill="currentColor"/>
                      <circle cx="8.6" cy="10" r="1.5" fill="var(--ui-card-bg)"/>
                      <circle cx="15.4" cy="10" r="1.5" fill="var(--ui-card-bg)"/>
                      <path d="M8 14.4c1 1.2 2.3 1.8 4 1.8s3-0.6 4-1.8" stroke="var(--ui-card-bg)" stroke-width="1.6" stroke-linecap="round" fill="none"/>
                    </svg>
                  </button>
                </template>
                <EmojiPanel @select="addEmoji"/>
              </el-popover>
              <!-- 图片：上传后把地址插入输入框 -->
              <button class="gb-tool" type="button" aria-label="图片" title="图片" @click="pickImage">
                <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" aria-hidden="true">
                  <rect x="3" y="4" width="18" height="16" rx="3"/>
                  <circle cx="9" cy="9.5" r="1.6"/>
                  <path d="M4 17l5-4.5 4 3.5 3-2.5 4 3.5" stroke-linecap="round" stroke-linejoin="round"/>
                </svg>
              </button>
              <input ref="imageInput" class="gb-image-input" type="file" accept="image/*" @change="uploadImage"/>
              <!-- 表情包（bmoji） -->
              <el-popover v-model:visible="stickerVisible"
                          :width="316"
                          placement="top-start"
                          trigger="click"
                          :show-arrow="false"
                          :offset="10"
                          popper-class="gb-emoji-popper">
                <template #reference>
                  <button class="gb-tool" type="button" aria-label="表情包" title="表情包" @click="rememberCaret">
                    <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" aria-hidden="true">
                      <rect x="3" y="3" width="18" height="18" rx="4"/>
                      <circle cx="9" cy="9" r="1.4" fill="currentColor" stroke="none"/>
                      <path d="M15 7.5v4M13 9.5h4" stroke-linecap="round"/>
                      <path d="M8 16c1.2-1.2 2.5-1.8 4-1.8s2.8 0.6 4 1.8" stroke-linecap="round"/>
                    </svg>
                  </button>
                </template>
                <EmojiPanel initial-group="bmoji" @select="addEmoji"/>
              </el-popover>
              <!-- B站表情包 -->
              <el-popover v-model:visible="bilibiliVisible"
                          :width="316"
                          placement="top-start"
                          trigger="click"
                          :show-arrow="false"
                          :offset="10"
                          popper-class="gb-emoji-popper">
                <template #reference>
                  <button class="gb-tool" type="button" aria-label="B站表情" title="B站表情" @click="rememberCaret">
                    <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" aria-hidden="true">
                      <circle cx="12" cy="12" r="9"/>
                      <circle cx="9" cy="10" r="1.2" fill="currentColor" stroke="none"/>
                      <circle cx="15" cy="10" r="1.2" fill="currentColor" stroke="none"/>
                      <path d="M8.6 14.2c1 1.1 2.1 1.6 3.4 1.6s2.4-0.5 3.4-1.6" stroke-linecap="round"/>
                    </svg>
                  </button>
                </template>
                <EmojiPanel initial-group="bilibili" @select="addEmoji"/>
              </el-popover>
              <!-- OwO 颜文字 -->
              <el-popover v-model:visible="owoVisible"
                          :width="316"
                          placement="top-start"
                          trigger="click"
                          :show-arrow="false"
                          :offset="10"
                          popper-class="gb-emoji-popper">
                <template #reference>
                  <button class="gb-tool gb-tool-owo" type="button" aria-label="颜文字" @click="rememberCaret">OwO</button>
                </template>
                <div class="gb-owo">
                  <button v-for="face in owoFaces"
                          :key="face"
                          type="button"
                          class="gb-owo-item"
                          @click="addEmoji(face)">{{ face }}</button>
                </div>
              </el-popover>
            </div>
            <div class="gb-bar-end">
              <span class="gb-editor-count">{{ messageText.length }} 字</span>
              <button class="gb-login-btn" type="button" v-if="!isLogin" @click="toLogin">登录</button>
              <button class="gb-send" type="button" @click="publish">提交</button>
            </div>
          </div>
        </div>

        <!-- 留言列表 -->
        <div class="gb-list">
          <div class="gb-list-head">
            <span class="gb-count">{{ totalCount }} 条留言</span>
            <span class="gb-sort">
              <button type="button"
                      class="gb-sort-item"
                      :class="{ '__active': sortType === 'time_desc' }"
                      @click="changeSort('time_desc')">最新</button>
              <button type="button"
                      class="gb-sort-item"
                      :class="{ '__active': sortType === 'time_asc' }"
                      @click="changeSort('time_asc')">最早</button>
              <button type="button"
                      class="gb-sort-item"
                      :class="{ '__active': sortType === 'hot' }"
                      @click="changeSort('hot')">热门</button>
            </span>
          </div>

          <div id="gb-comments" class="gb-comments">
            <div class="gb-item" v-for="(item, index) in comments" :key="item.id">
              <span class="identity-v-wrap gb-avatar-wrap"
                    :class="{ 'gb-avatar-cardable': isCardEnabled(item) }"
                    @mouseenter="onAvatarEnter(item, $event)"
                    @mouseleave="onAvatarLeave"
                    @click="onAvatarClick(item, $event)">
                <div class="gb-avatar">
                  <img v-if="!$common.isEmpty(displayAvatar(item))" :src="displayAvatar(item)" alt=""
                       :srcset="$avatar.srcSet(displayAvatar(item), 40)"
                       loading="lazy" decoding="async"
                       @error="onAvatarError(item)"/>
                  <svg v-else class="gb-avatar-default" viewBox="0 0 24 24" aria-hidden="true">
                    <path fill="currentColor" d="M12 12a4.5 4.5 0 1 0 0-9 4.5 4.5 0 0 0 0 9Zm0 2c-4.2 0-7.6 2.3-7.6 5.1V21h15.2v-1.9c0-2.8-3.4-5.1-7.6-5.1Z"/>
                  </svg>
                </div>
                <span class="msg-card-badge" v-if="item.isAnonymous !== 1" title="实名用户">
                  <svg viewBox="0 0 1024 1024" width="9" height="9" aria-hidden="true">
                    <path fill="#ffffff" d="M406.656 726.72 243.712 563.776a38.4 38.4 0 0 1 54.336-54.336l108.608 108.608 319.552-319.552a38.4 38.4 0 1 1 54.336 54.336L460.992 726.72a38.4 38.4 0 0 1-54.336 0z"/>
                  </svg>
                </span>
              </span>

              <div class="gb-main">
                <!-- 头部：昵称 / 徽章 / 时间在左，点赞、回复在右 -->
                <div class="gb-head">
                  <div class="gb-meta">
                    <span class="msg-card-name"
                          :class="{ 'msg-card-name-ai': item.isAnonymous !== 1 && item.userId !== userId && item.userType === 5 }">{{ displayName(item) }}</span>
                    <span class="msg-card-top-tag" v-if="item.isTop === 1">置顶</span>
                    <span class="msg-site-badge" v-if="siteName && !item.isAnonymous && item.userId === userId" :title="siteName">
                      <svg viewBox="0 0 24 24" width="12" height="12" aria-hidden="true"><path fill="currentColor" d="M10 20v-6h4v6h5v-8h3L12 3 2 12h3v8z"/></svg>
                      {{ siteName }}
                    </span>
                    <span class="msg-card-boss" v-if="!item.isAnonymous && item.userId === userId" title="本站主理人">
                      <svg viewBox="0 0 24 24" width="11" height="11" aria-hidden="true"><path fill="currentColor" d="M5 16 3 5l5.5 5L12 4l3.5 6L21 5l-2 11H5zm0 2h14v2H5z"/></svg>
                      主理人
                    </span>
                    <span class="msg-card-member" v-if="!item.isAnonymous && item.userId !== userId && item.userType === 4" title="正式会员">正式会员</span>
                    <span class="msg-card-author" v-if="!item.isAnonymous && item.userId !== userId && item.userType === 3" title="作者">
                      <svg viewBox="0 0 24 24" width="12" height="12" aria-hidden="true"><path fill="currentColor" d="M3 17.25V21h3.75L17.81 9.94l-3.75-3.75L3 17.25zM20.71 7.04a1 1 0 0 0 0-1.41l-2.34-2.34a1 1 0 0 0-1.41 0l-1.83 1.83 3.75 3.75 1.83-1.83z"/></svg>
                      作　者
                    </span>
                    <span class="msg-card-admin" v-if="!item.isAnonymous && item.userId !== userId && item.userType === 2" title="管理员">
                      <svg viewBox="0 0 24 24" width="12" height="12" aria-hidden="true"><path fill="currentColor" d="M19.14 12.94c.04-.3.06-.61.06-.94 0-.32-.02-.64-.07-.94l2.03-1.58a.49.49 0 0 0 .12-.61l-1.92-3.32a.488.488 0 0 0-.59-.22l-2.39.96c-.5-.38-1.03-.7-1.62-.94l-.36-2.54a.484.484 0 0 0-.48-.41h-3.84c-.24 0-.43.17-.47.41l-.36 2.54c-.59.24-1.13.57-1.62.94l-2.39-.96c-.22-.08-.47 0-.59.22L2.74 8.87c-.12.21-.08.47.12.61l2.03 1.58c-.05.3-.09.63-.09.94s.02.64.07.94l-2.03 1.58a.49.49 0 0 0-.12.61l1.92 3.32c.12.22.37.29.59.22l2.39-.96c.5.38 1.03.7 1.62.94l.36 2.54c.05.24.24.41.48.41h3.84c.24 0 .44-.17.47-.41l.36-2.54c.59-.24 1.13-.56 1.62-.94l2.39.96c.22.08.47 0 .59-.22l1.92-3.32c.12-.22.07-.47-.12-.61l-2.01-1.58zM12 15.6c-1.98 0-3.6-1.62-3.6-3.6s1.62-3.6 3.6-3.6 3.6 1.62 3.6 3.6-1.62 3.6-3.6 3.6z"/></svg>
                      管理员
                    </span>
                    <span class="msg-card-ai" v-if="!item.isAnonymous && item.userId !== userId && item.userType === 5" title="AI 站长">AI站长</span>
                    <small class="gb-time">{{ formatDate(item.createTime) }}</small>
                  </div>
                  <div class="gb-actions">
                    <button class="gb-action gb-action-top"
                            v-if="isBoss"
                            type="button"
                            @click="toggleTop(item)">{{ item.isTop === 1 ? '取消置顶' : '置顶' }}</button>
                    <button class="gb-action"
                            type="button"
                            :class="{ '__active': item._liked }"
                            :aria-pressed="item._liked || false"
                            @click="like(item)">
                      <svg viewBox="0 0 512 512" aria-hidden="true">
                        <path fill="currentColor" d="M171.5 38.8C192.3 4 236.5-10 274 7.6l7.2 3.8C316 32.3 330 76.5 312.4 114l-14.1 30H408l7.4.4c36.3 3.7 64.6 34.4 64.6 71.6 0 13.2-3.6 25.4-9.8 36 6.1 10.6 9.7 22.8 9.8 36 0 18.3-6.9 34.8-18 47.5 1.3 5.3 2 10.8 2 16.5 0 25.1-12.9 47-32.2 59.9-1.9 35.5-29.4 64.2-64.4 67.7l-7.4.4H248c-18 0-35.9-3.4-52.6-9.9l-7.1-3-.7-.3-6.6-3.2-.7-.3-12.2-6.5c-12.3-6.5-23.3-14.7-32.9-24.1-4.1 26.9-27.3 47.4-55.3 47.4H56c-30.9 0-56-25.1-56-56V200c0-30.9 25.1-56 56-56h32c10.8 0 20.9 3.1 29.5 8.5L167.6 46l.6-1.2 2.7-5 .6-.9z"/>
                      </svg>
                      <span class="gb-action-count" v-if="item.likeCount > 0">{{ item.likeCount }}</span>
                    </button>
                    <button class="gb-action" type="button" @click="toggleReply(item, item)">
                      <svg viewBox="0 0 512 512" aria-hidden="true">
                        <path fill="currentColor" d="M51.9 384.9C19.3 344.6 0 294.4 0 240 0 107.5 114.6 0 256 0s256 107.5 256 240-114.6 240-256 240c-36.5 0-71.2-7.2-102.6-20L37 509.9c-3.7 1.6-7.5 2.1-11.5 2.1-14.1 0-25.5-11.4-25.5-25.5 0-4.3 1.1-8.5 3.1-12.2l48.8-89.4zm37.3-30.2c12.2 15.1 14.1 36.1 4.8 53.2l-18 33.1 58.5-25.1c11.8-5.1 25.2-5.2 37.1-.3 25.7 10.5 54.2 16.4 84.3 16.4 117.8 0 208-88.8 208-192S373.8 48 256 48 48 136.8 48 240c0 42.8 15.1 82.4 41.2 114.7z"/>
                      </svg>
                      <span class="gb-action-count" v-if="childTotalOf(item) > 0">{{ childTotalOf(item) }}</span>
                    </button>
                  </div>
                </div>

                <!-- 地区 / 浏览器 / 系统：沿用评论区重做前的旧样式与位置（昵称行下方、正文上方） -->
                <div class="gb-meta-ext"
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

                <div class="gb-content" v-html="item.commentContent"></div>

                <!-- 行内回复输入：点气泡按钮就地展开 -->
                <div class="gb-reply-editor" v-if="replyKey === itemKey(item, item)">
                  <input class="gb-reply-input"
                         v-model="replyText"
                         maxlength="300"
                         :placeholder="'回复 ' + displayName(item) + '：'"
                         @keydown.enter="submitReply(item, item)"/>
                  <button class="gb-send gb-reply-send" type="button" @click="submitReply(item, item)">发送</button>
                  <button class="gb-reply-cancel" type="button" @click="cancelReply">取消</button>
                </div>

                <!-- 楼中楼：缩进到父级正文列，头像更小 -->
                <div class="gb-replies"
                     v-if="!$common.isEmpty(item.childComments) && !$common.isEmpty(item.childComments.records)">
                  <div class="gb-item gb-sub" v-for="childItem in visibleChildren(item)" :key="childItem.id">
                    <span class="identity-v-wrap gb-avatar-wrap"
                          :class="{ 'gb-avatar-cardable': isCardEnabled(childItem) }"
                          @mouseenter="onAvatarEnter(childItem, $event)"
                          @mouseleave="onAvatarLeave"
                          @click="onAvatarClick(childItem, $event)">
                      <div class="gb-avatar gb-avatar-sub">
                        <img v-if="!$common.isEmpty(displayAvatar(childItem))" :src="displayAvatar(childItem)" alt=""
                             :srcset="$avatar.srcSet(displayAvatar(childItem), 26)"
                             loading="lazy" decoding="async"
                             @error="onAvatarError(childItem)"/>
                        <svg v-else class="gb-avatar-default" viewBox="0 0 24 24" aria-hidden="true">
                          <path fill="currentColor" d="M12 12a4.5 4.5 0 1 0 0-9 4.5 4.5 0 0 0 0 9Zm0 2c-4.2 0-7.6 2.3-7.6 5.1V21h15.2v-1.9c0-2.8-3.4-5.1-7.6-5.1Z"/>
                        </svg>
                      </div>
                      <span class="msg-card-badge" v-if="childItem.isAnonymous !== 1" title="实名用户">
                        <svg viewBox="0 0 1024 1024" width="9" height="9" aria-hidden="true">
                          <path fill="#ffffff" d="M406.656 726.72 243.712 563.776a38.4 38.4 0 0 1 54.336-54.336l108.608 108.608 319.552-319.552a38.4 38.4 0 1 1 54.336 54.336L460.992 726.72a38.4 38.4 0 0 1-54.336 0z"/>
                        </svg>
                      </span>
                    </span>
                    <div class="gb-main">
                      <div class="gb-head">
                        <div class="gb-meta">
                          <span class="msg-card-name msg-card-name-sub"
                                :class="{ 'msg-card-name-ai': childItem.isAnonymous !== 1 && childItem.userId !== userId && childItem.userType === 5 }">{{ displayName(childItem) }}</span>
                          <span class="msg-site-badge" v-if="siteName && !childItem.isAnonymous && childItem.userId === userId" :title="siteName">
                            <svg viewBox="0 0 24 24" width="12" height="12" aria-hidden="true"><path fill="currentColor" d="M10 20v-6h4v6h5v-8h3L12 3 2 12h3v8z"/></svg>
                            {{ siteName }}
                          </span>
                          <span class="msg-card-boss" v-if="!childItem.isAnonymous && childItem.userId === userId" title="本站主理人">
                            <svg viewBox="0 0 24 24" width="11" height="11" aria-hidden="true"><path fill="currentColor" d="M5 16 3 5l5.5 5L12 4l3.5 6L21 5l-2 11H5zm0 2h14v2H5z"/></svg>
                            主理人
                          </span>
                          <span class="msg-card-member" v-if="!childItem.isAnonymous && childItem.userId !== userId && childItem.userType === 4" title="正式会员">正式会员</span>
                          <span class="msg-card-author" v-if="!childItem.isAnonymous && childItem.userId !== userId && childItem.userType === 3" title="作者">
                            <svg viewBox="0 0 24 24" width="12" height="12" aria-hidden="true"><path fill="currentColor" d="M3 17.25V21h3.75L17.81 9.94l-3.75-3.75L3 17.25zM20.71 7.04a1 1 0 0 0 0-1.41l-2.34-2.34a1 1 0 0 0-1.41 0l-1.83 1.83 3.75 3.75 1.83-1.83z"/></svg>
                            作　者
                          </span>
                          <span class="msg-card-admin" v-if="!childItem.isAnonymous && childItem.userId !== userId && childItem.userType === 2" title="管理员">
                            <svg viewBox="0 0 24 24" width="12" height="12" aria-hidden="true"><path fill="currentColor" d="M19.14 12.94c.04-.3.06-.61.06-.94 0-.32-.02-.64-.07-.94l2.03-1.58a.49.49 0 0 0 .12-.61l-1.92-3.32a.488.488 0 0 0-.59-.22l-2.39.96c-.5-.38-1.03-.7-1.62-.94l-.36-2.54a.484.484 0 0 0-.48-.41h-3.84c-.24 0-.43.17-.47.41l-.36 2.54c-.59.24-1.13.57-1.62.94l-2.39-.96c-.22-.08-.47 0-.59.22L2.74 8.87c-.12.21-.08.47.12.61l2.03 1.58c-.05.3-.09.63-.09.94s.02.64.07.94l-2.03 1.58a.49.49 0 0 0-.12.61l1.92 3.32c.12.22.37.29.59.22l2.39-.96c.5.38 1.03.7 1.62.94l.36 2.54c.05.24.24.41.48.41h3.84c.24 0 .44-.17.47-.41l.36-2.54c.59-.24 1.13-.56 1.62-.94l2.39.96c.22.08.47 0 .59-.22l1.92-3.32c.12-.22.07-.47-.12-.61l-2.01-1.58zM12 15.6c-1.98 0-3.6-1.62-3.6-3.6s1.62-3.6 3.6-3.6 3.6 1.62 3.6 3.6-1.62 3.6-3.6 3.6z"/></svg>
                            管理员
                          </span>
                          <span class="msg-card-ai" v-if="!childItem.isAnonymous && childItem.userId !== userId && childItem.userType === 5" title="AI 站长">AI站长</span>
                          <small class="gb-time">{{ formatDate(childItem.createTime) }}</small>
                        </div>
                        <div class="gb-actions">
                          <button class="gb-action"
                                  type="button"
                                  :class="{ '__active': childItem._liked }"
                                  :aria-pressed="childItem._liked || false"
                                  @click="like(childItem)">
                            <svg viewBox="0 0 512 512" aria-hidden="true">
                              <path fill="currentColor" d="M171.5 38.8C192.3 4 236.5-10 274 7.6l7.2 3.8C316 32.3 330 76.5 312.4 114l-14.1 30H408l7.4.4c36.3 3.7 64.6 34.4 64.6 71.6 0 13.2-3.6 25.4-9.8 36 6.1 10.6 9.7 22.8 9.8 36 0 18.3-6.9 34.8-18 47.5 1.3 5.3 2 10.8 2 16.5 0 25.1-12.9 47-32.2 59.9-1.9 35.5-29.4 64.2-64.4 67.7l-7.4.4H248c-18 0-35.9-3.4-52.6-9.9l-7.1-3-.7-.3-6.6-3.2-.7-.3-12.2-6.5c-12.3-6.5-23.3-14.7-32.9-24.1-4.1 26.9-27.3 47.4-55.3 47.4H56c-30.9 0-56-25.1-56-56V200c0-30.9 25.1-56 56-56h32c10.8 0 20.9 3.1 29.5 8.5L167.6 46l.6-1.2 2.7-5 .6-.9z"/>
                            </svg>
                            <span class="gb-action-count" v-if="childItem.likeCount > 0">{{ childItem.likeCount }}</span>
                          </button>
                          <button class="gb-action" type="button" @click="toggleReply(childItem, item)">
                            <svg viewBox="0 0 512 512" aria-hidden="true">
                              <path fill="currentColor" d="M51.9 384.9C19.3 344.6 0 294.4 0 240 0 107.5 114.6 0 256 0s256 107.5 256 240-114.6 240-256 240c-36.5 0-71.2-7.2-102.6-20L37 509.9c-3.7 1.6-7.5 2.1-11.5 2.1-14.1 0-25.5-11.4-25.5-25.5 0-4.3 1.1-8.5 3.1-12.2l48.8-89.4zm37.3-30.2c12.2 15.1 14.1 36.1 4.8 53.2l-18 33.1 58.5-25.1c11.8-5.1 25.2-5.2 37.1-.3 25.7 10.5 54.2 16.4 84.3 16.4 117.8 0 208-88.8 208-192S373.8 48 256 48 48 136.8 48 240c0 42.8 15.1 82.4 41.2 114.7z"/>
                            </svg>
                          </button>
                        </div>
                      </div>
                      <!-- 地区 / 浏览器 / 系统：与主留言一致，位于昵称行下方、正文上方 -->
                      <div class="gb-meta-ext"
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
                      <div class="gb-content gb-content-sub">
                        <span class="gb-reply-to" v-if="!$common.isEmpty(childItem.parentUsername)">回复 @{{ childItem.parentUsername }} :</span>
                        <span v-html="childItem.commentContent"></span>
                      </div>
                      <div class="gb-reply-editor" v-if="replyKey === itemKey(childItem, item)">
                        <input class="gb-reply-input"
                               v-model="replyText"
                               maxlength="300"
                               :placeholder="'回复 ' + displayName(childItem) + '：'"
                               @keydown.enter="submitReply(childItem, item)"/>
                        <button class="gb-send gb-reply-send" type="button" @click="submitReply(childItem, item)">发送</button>
                        <button class="gb-reply-cancel" type="button" @click="cancelReply">取消</button>
                      </div>
                    </div>
                  </div>
                  <!-- 回复折叠：与列表一致使用文字按钮 -->
                  <button class="gb-replies-more"
                          type="button"
                          v-if="childTotalOf(item) > childPreviewCount"
                          :id="'gb-child-toggle-' + item.id"
                          @click="toggleChildren(item)">
                    {{ item.childExpanded ? '收起' : '展开剩余 ' + (childTotalOf(item) - visibleChildren(item).length) + ' 条回复' }}
                  </button>
                </div>
              </div>
            </div>
          </div>

          <!-- 空状态 -->
          <div class="gb-empty" v-if="comments.length === 0">
            <svg class="gb-empty-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.6"
                 stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
              <path d="M21 11.5a8.4 8.4 0 0 1-8.5 8.3 9.6 9.6 0 0 1-3.2-.5L4 21l1.7-4.6A8.1 8.1 0 0 1 4 11.5 8.4 8.4 0 0 1 12.5 3 8.4 8.4 0 0 1 21 11.5Z"/>
            </svg>
            <p>来发第一个留言啦~</p>
          </div>

          <!-- 加载更多：后端分页，一次 20 条 -->
          <button class="gb-more"
                  type="button"
                  v-if="comments.length > 0 && comments.length < pagination.total"
                  :disabled="listLoading"
                  @click="loadMore">
            {{ listLoading ? '加载中...' : '加载更多留言（剩余 ' + (pagination.total - comments.length) + ' 条）' }}
          </button>
        </div>
      </div>
    </div>

    <CommenterCard :open="cardVisible"
                   :user-id="cardUserId"
                   :comment-id="cardCommentId"
                   :anchor-el="cardAnchorEl"
                   @close="closeCommenterCard"
                   @keep="keepCommenterCard"
                   @release="releaseCommenterCard"/>
  </div>
</template>

<script>
  import AgentIcon from "./AgentIcon.vue";
  import EmojiPanel from "./EmojiPanel.vue";
  import CommenterCard from "./CommenterCard.vue";
  import { renderEmojiImages } from "../../utils/emoji";

  /**
   * 留言页评论区（独立于文章页 Comment，保证文章评论样式不受影响）
   * 结构对齐 twikoo 评论区：输入区在卡片顶部，列表项「头像 + 正文列」，
   * 点赞/回复在头部右侧，楼中楼缩进到父级正文列，配色全部使用站点主题变量。
   */
  export default {
    name: "GuestbookPanel",
    components: {
      AgentIcon,
      EmojiPanel,
      CommenterCard
    },
    props: {
      // 留言墙 source，与文章评论一致由页面传入
      source: {
        type: Number
      },
      // 站长 id，用于主理人标识与置顶入口
      userId: {
        type: Number
      }
    },
    data() {
      return {
        comments: [],
        // 评论者卡片：留言页与文章/随笔一致，登录用户按 userId、游客按 commentId
        cardVisible: false,
        cardUserId: 0,
        cardCommentId: 0,
        cardAnchorEl: null,
        cardOpenTimer: null,
        cardCloseTimer: null,
        // 全站留言总数（含楼中楼），用于列表标题；列表分页总数由 pagination.total 承担
        totalCount: 0,
        sortType: "time_desc",
        listLoading: false,
        pagination: {
          current: 1,
          size: 20,
          total: 0
        },
        messageText: "",
        // 游客留言表单：昵称、邮箱必填，网址可选；登录后自动用账号信息填充
        guest: {
          nickname: "",
          email: "",
          website: ""
        },
        emojiVisible: false,
        stickerVisible: false,
        bilibiliVisible: false,
        owoVisible: false,
        emojiCaret: null,
        replyKey: "",
        replyText: "",
        childPreviewCount: 5
      };
    },
    computed: {
      rules() {
        return [
          "请文明发言，禁止发布违法、违规、广告类内容",
          "留言内容支持 300 字以内，可回复他人留言",
          "系统会自动记录留言 IP 及地理位置信息用于安全审核",
          "遵守社区规范，共同维护友好的交流环境"
        ];
      },
      owoFaces() {
        return [
          "(๑•̀ㅂ•́)و✧", "(╯°□°）╯︵ ┻━┻", "┬─┬ ノ( ゜-゜ノ)", "(｡･ω･｡)", "(๑>؂<๑）",
          "(=・ω・=)", "(*/ω＼*)", "(￣▽￣)", "(°∀°)ﾉ", "( ´_ゝ｀)", "(｀・ω・´)", "(๑´ㅂ`๑)",
          "(・∀・*)", "(￣ε(#￣)", "(o´ω`o)", "( ゜- ゜)つロ", "(*ﾟ∀ﾟ*)", "(๑´•.̫ • `๑)",
          "(´；ω；`)", "(⌒▽⌒)", "ヾ(≧▽≦*)o", "(๑•̀ㅁ•́๑)✧", "(　・`ω・´)", "(｡•́︿•̀｡)"
        ];
      },
      isLogin() {
        return !this.$common.isEmpty(this.$store.state.currentUser);
      },
      // 站点名称：取 webName，缺失退回 webTitle（主理人徽章旁的站名胶囊）
      siteName() {
        const info = this.$store.state.webInfo || {};
        if (!this.$common.isEmpty(info.webName)) {
          return info.webName;
        }
        const title = Array.isArray(info.webTitle) ? info.webTitle.join('') : info.webTitle;
        return this.$common.isEmpty(title) ? '' : title;
      },
      isBoss() {
        const currentUser = this.$store.state.currentUser;
        return !this.$common.isEmpty(currentUser) && currentUser.id === this.userId;
      }
    },
    created() {
      this.fillAccountInfo();
      this.getComments(true);
      this.getTotal();
    },
    updated() {
      if (!this.$el || !this.$el.querySelectorAll) {
        return;
      }
      this.$el.querySelectorAll(".gb-content img").forEach(img => {
        if (!img.getAttribute("loading")) {
          img.setAttribute("loading", "lazy");
          img.setAttribute("decoding", "async");
        }
      });
    },
    beforeUnmount() {
      this.clearCardOpenTimer();
      this.clearCardCloseTimer();
    },
    methods: {
      formatDate(time) {
        return this.$common.isEmpty(time) ? "" : String(time).slice(0, 10);
      },
      // ===== 评论者卡片 =====
      isCardEnabled(comment) {
        return comment != null && (Number(comment.userId) > 0 || Number(comment.id) > 0);
      },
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
        if (this.cardVisible && Number(this.cardCommentId) === Number(comment.id)) {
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
      keepCommenterCard() {
        this.clearCardCloseTimer();
      },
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
      displayName(comment) {
        if (comment == null || comment.isAnonymous === 1) return "匿名网友";
        return comment.nickname || comment.username || "匿名网友";
      },
      // 匿名留言优先用匿名随机头像，登录用户沿用账号头像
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
      itemKey(comment, floorComment) {
        return floorComment.id + "-" + comment.id;
      },
      // 楼层接口返回的 childComments 是数组（总数在 childTotal），展开接口返回 {records,total}，统一成同一形状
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
      // 表情 / 图片 / 换行替换后再净化，避免用户输入 HTML 进入 v-html
      formatContent(records) {
        records.forEach(c => {
          c.commentContent = c.commentContent.replace(/\n/g, "<br/>");
          c.commentContent = this.$common.faceReg(c.commentContent);
          c.commentContent = this.$common.pictureReg(c.commentContent);
          c.commentContent = this.$common.sanitizeHtml(renderEmojiImages(c.commentContent));
          c._liked = !!c.liked;
        });
      },
      // 拉取主列表：reset=true 覆盖首页，false 追加下一页
      getComments(reset) {
        const pagination = {
          current: reset ? 1 : this.pagination.current + 1,
          size: this.pagination.size,
          total: 0,
          source: this.source,
          commentType: "message",
          floorCommentId: null,
          sortType: this.sortType
        };
        this.$http.post(this.$constant.baseURL + "/comment/listComment", pagination)
          .then((res) => {
            this.listLoading = false;
            const data = res.data || {};
            const records = data.records || [];
            this.pagination.current = pagination.current;
            this.pagination.total = data.total == null ? this.pagination.total : data.total;
            if (records.length === 0) {
              if (reset) {
                this.comments = [];
              }
              return;
            }
            this.normalizeChildComments(records);
            this.formatContent(records);
            records.forEach(c => {
              if (c.childComments && !this.$common.isEmpty(c.childComments.records)) {
                this.formatContent(c.childComments.records);
              }
            });
            this.comments = reset ? records : this.comments.concat(records);
          })
          .catch((error) => {
            this.listLoading = false;
            this.$message({
              message: error.message,
              type: "error"
            });
          });
      },
      loadMore() {
        if (this.listLoading) {
          return;
        }
        this.listLoading = true;
        this.getComments(false);
      },
      changeSort(type) {
        if (this.sortType === type) {
          return;
        }
        this.sortType = type;
        this.pagination.current = 1;
        this.comments = [];
        this.getComments(true);
      },
      getTotal() {
        this.$http.get(this.$constant.baseURL + "/comment/getCommentCount", {
          source: this.source,
          type: "message"
        })
          .then((res) => {
            if (!this.$common.isEmpty(res.data)) {
              this.totalCount = res.data;
            }
          })
          .catch((error) => {
            this.$message({
              message: error.message,
              type: "error"
            });
          });
      },
      // 子回复展示：默认 5 条，展开后展示已加载的全部
      visibleChildren(item) {
        const records = item.childComments && item.childComments.records;
        if (this.$common.isEmpty(records)) {
          return [];
        }
        return item.childExpanded || records.length <= this.childPreviewCount
          ? records
          : records.slice(0, this.childPreviewCount);
      },
      childTotalOf(item) {
        return item.childComments && item.childComments.total ? item.childComments.total : 0;
      },
      toggleChildren(item) {
        if (item.childExpanded) {
          item.childExpanded = false;
          return;
        }
        item.childExpanded = true;
        this.loadMoreChildren(item);
      },
      // 剩余回复按 floorCommentId 分页补齐，直到全部取回
      loadMoreChildren(item) {
        const childComments = item.childComments;
        if (!childComments || item.childLoading) {
          return;
        }
        if (childComments.records.length >= childComments.total) {
          return;
        }
        item.childLoading = true;
        const loadedPage = Math.ceil(childComments.records.length / this.childPreviewCount);
        const pagination = {
          current: Math.max(childComments.current || 1, loadedPage) + 1,
          size: this.childPreviewCount,
          total: 0,
          source: this.source,
          commentType: "message",
          floorCommentId: item.id
        };
        this.$http.post(this.$constant.baseURL + "/comment/listComment", pagination)
          .then((res) => {
            item.childLoading = false;
            if (!this.$common.isEmpty(res.data) && !this.$common.isEmpty(res.data.records)) {
              childComments.current = pagination.current;
              childComments.total = res.data.total;
              this.formatContent(res.data.records);
              childComments.records = childComments.records.concat(res.data.records);
              this.loadMoreChildren(item);
            }
          })
          .catch((error) => {
            item.childLoading = false;
            this.$message({
              message: error.message,
              type: "error"
            });
          });
      },
      verifyLogin() {
        if (!this.isLogin) {
          this.$message({
            message: "请先登录！",
            type: "warning"
          });
          return false;
        }
        return true;
      },
      like(comment) {
        if (!this.verifyLogin() || comment._liking) {
          return;
        }
        comment._liking = true;
        this.$http.post(this.$constant.baseURL + "/comment/likeComment", { commentId: comment.id })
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
      rememberCaret() {
        const editor = this.$refs.editor;
        this.emojiCaret = editor ? editor.selectionStart : this.messageText.length;
      },
      addEmoji(token) {
        const length = this.messageText.length;
        const caret = this.emojiCaret === null || this.emojiCaret > length ? length : this.emojiCaret;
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
      // 登录后优先使用账号信息填表，避免重复输入
      fillAccountInfo() {
        if (!this.isLogin) {
          return;
        }
        const user = this.$store.state.currentUser;
        this.guest.nickname = user.nickname || user.username || "";
        this.guest.email = user.email || "";
      },
      toLogin() {
        this.$router.push("/user");
      },
      // 游客留言必填校验：昵称、邮箱必填，邮箱需符合格式
      validateGuestForm() {
        if (this.isLogin) {
          return true;
        }
        const nickname = (this.guest.nickname || "").trim();
        if (nickname === "") {
          this.$message({
            message: "请填写昵称！",
            type: "warning"
          });
          return false;
        }
        const email = (this.guest.email || "").trim();
        if (email === "") {
          this.$message({
            message: "请填写邮箱！",
            type: "warning"
          });
          return false;
        }
        if (!/^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}$/.test(email)) {
          this.$message({
            message: "邮箱格式不正确！",
            type: "warning"
          });
          return false;
        }
        return true;
      },
      pickImage() {
        const input = this.$refs.imageInput;
        if (input) {
          input.click();
        }
      },
      // 图片先上传到资源库，再把地址插入输入框（列表渲染时会自动识别为图片）
      uploadImage(event) {
        const input = event.target;
        const file = input.files && input.files[0];
        input.value = "";
        if (!file) {
          return;
        }
        if (file.size > 5 * 1024 * 1024) {
          this.$message({
            message: "图片不能超过 5MB！",
            type: "warning"
          });
          return;
        }
        const formData = new FormData();
        formData.append("file", file);
        formData.append("type", "comment");
        formData.append("storeType", "local");
        this.$http.upload(this.$constant.baseURL + "/resource/upload", formData, false)
          .then((res) => {
            if (this.$common.isEmpty(res.data)) {
              this.$message({
                message: "图片上传失败！",
                type: "error"
              });
              return;
            }
            this.addEmoji(res.data);
          })
          .catch((error) => {
            this.$message({
              message: error.message,
              type: "error"
            });
          });
      },
      publish() {
        const content = this.messageText.trim();
        if (content === "") {
          this.$message({
            message: "你还没写呢~",
            type: "warning"
          });
          return;
        }
        if (!this.validateGuestForm()) {
          return;
        }
        this.messageText = "";
        const payload = {
          source: this.source,
          commentType: "message",
          commentContent: content
        };
        if (!this.isLogin) {
          payload.nickname = (this.guest.nickname || "").trim();
          payload.email = (this.guest.email || "").trim();
          payload.website = (this.guest.website || "").trim();
        }
        this.$http.post(this.$constant.baseURL + "/comment/saveComment", payload)
          .then(() => {
            this.$message({
              type: "success",
              message: "发送成功"
            });
            this.pagination.current = 1;
            this.getComments(true);
            this.getTotal();
          })
          .catch((error) => {
            this.messageText = content;
            this.$message({
              message: error.message,
              type: "error"
            });
          });
      },
      toggleReply(comment, floorComment) {
        if (!this.verifyLogin()) {
          return;
        }
        const key = this.itemKey(comment, floorComment);
        if (this.replyKey === key) {
          this.cancelReply();
          return;
        }
        this.replyKey = key;
        this.replyText = "";
      },
      cancelReply() {
        this.replyKey = "";
        this.replyText = "";
      },
      submitReply(comment, floorComment) {
        if (!this.verifyLogin()) {
          return;
        }
        const content = (this.replyText || "").trim();
        if (content === "") {
          this.$message({
            message: "你还没写呢~",
            type: "warning"
          });
          return;
        }
        this.$http.post(this.$constant.baseURL + "/comment/saveComment", {
          source: this.source,
          commentType: "message",
          floorCommentId: floorComment.id,
          commentContent: content,
          parentCommentId: comment.id,
          parentUserId: comment.userId
        })
          .then(() => {
            this.$message({
              type: "success",
              message: "发送成功"
            });
            this.cancelReply();
            // 楼层保持展开，拉第一页后再补齐剩余回复，保证刚发的回复可见
            floorComment.childExpanded = true;
            this.refreshChildren(floorComment);
            this.getTotal();
          })
          .catch((error) => {
            this.$message({
              message: error.message,
              type: "error"
            });
          });
      },
      refreshChildren(item) {
        const pagination = {
          current: 1,
          size: 10,
          total: 0,
          source: this.source,
          commentType: "message",
          floorCommentId: item.id
        };
        this.$http.post(this.$constant.baseURL + "/comment/listComment", pagination)
          .then((res) => {
            if (!this.$common.isEmpty(res.data) && !this.$common.isEmpty(res.data.records)) {
              item.childComments = res.data;
              this.formatContent(res.data.records);
              this.$nextTick(() => {
                this.loadMoreChildren(item);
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
      // 置顶 / 取消置顶：仅站长可见入口
      toggleTop(item) {
        const top = item.isTop !== 1;
        this.$http.post(this.$constant.baseURL + "/comment/topComment", {
          id: item.id,
          top: top
        })
          .then(() => {
            this.$message({
              type: "success",
              message: top ? "已置顶" : "已取消置顶"
            });
            this.pagination.current = 1;
            this.getComments(true);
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
  /* ===== 参考站对齐：卡片 32px 内边距 / 16px 圆角，列表用底部分隔线而非子卡片 ===== */
  .gb {
    /* 恢复重做前的主栏宽度：撑满页面容器，左右边距只由 .comment-content 的页面内边距控制 */
    width: 100%;
  }

  /* 留言规则：恢复重做前的规则块结构（信息图标 + 标题 + 四条说明），压在卡片顶部 */
  .gb-rules {
    --rules-title: var(--fontColor);
    --rules-text: var(--fontColor);
    --rules-icon-color: #000;
    display: flex;
    align-items: flex-start;
    box-sizing: border-box;
    width: 100%;
    /* 与重做前实测一致：桌面 15px 20px，移动端 14px 16px */
    padding: 15px 20px;
    border-bottom: 1px solid var(--ui-card-border-color);
  }

  html.dark .gb-rules {
    --rules-title: #e6e6e6;
    --rules-text: #e6e6e6;
    --rules-icon-color: #ffab4d;
  }

  .gb-rules-icon {
    flex-shrink: 0;
    display: flex;
    align-items: center;
    justify-content: center;
    width: 20px;
    height: 20px;
    margin-top: 1px;
    color: var(--rules-icon-color);
  }

  .gb-rules-body {
    min-width: 0;
    margin-left: 10px;
  }

  .gb-rules-title {
    color: var(--rules-title);
    font-size: var(--text-md);
    font-weight: 700;
    line-height: 22px;
  }

  .gb-rules-list {
    margin: 6px 0 0;
    padding: 0;
    list-style: none;
    color: var(--rules-text);
    font-size: var(--text-sm);
    line-height: 1.8;
  }

  .gb-card {
    box-sizing: border-box;
    width: 100%;
    padding: 0;
    border: var(--ui-card-border);
    border-radius: var(--ui-card-radius);
    background: var(--ui-card-bg);
    box-shadow: var(--ui-card-shadow);
  }

  /* 卡内正文：规则块以下的输入区与列表，保持重做前的整卡内边距 */
  .gb-body {
    box-sizing: border-box;
    padding: var(--space-6);
  }

  /* ---------- 输入区（单框：字段行 + 多行输入 + 工具栏） ---------- */
  .gb-form {
    box-sizing: border-box;
    overflow: hidden;
    border: 1px solid var(--cardBorder);
    border-radius: var(--radius-md);
    background: var(--ui-card-bg);
    transition: border-color 0.22s ease;
  }

  .gb-form:focus-within {
    border-color: var(--themeBackground);
  }

  /* 顶部一行三个字段，中间用细分隔线 */
  .gb-fields {
    display: flex;
    align-items: stretch;
    border-bottom: 1px solid var(--cardBorder);
  }

  .gb-field {
    box-sizing: border-box;
    display: flex;
    align-items: center;
    gap: 6px;
    flex: 1 1 0;
    min-width: 0;
    height: 42px;
    padding: 0 15px;
    cursor: text;
  }

  .gb-field + .gb-field {
    border-left: 1px solid var(--cardBorder);
  }

  /* 字段标签 + 必填/可选小字提示 */
  .gb-field-label {
    flex-shrink: 0;
    color: var(--fontColor);
    font-size: var(--text-sm);
    line-height: var(--leading-sm);
  }

  .gb-field-hint {
    flex-shrink: 0;
    color: var(--greyFont);
    font-size: var(--text-xs);
    line-height: var(--leading-xs);
  }

  .gb-field-input {
    box-sizing: border-box;
    flex: 1 1 0;
    min-width: 0;
    height: 100%;
    padding: 0;
    border: 0;
    outline: none;
    background: transparent;
    color: var(--fontColor);
    font-family: inherit;
    font-size: var(--text-sm);
  }

  /* 多行输入：与字段行同框，无独立边框 */
  .gb-editor-input {
    box-sizing: border-box;
    display: block;
    width: 100%;
    min-height: 150px;
    padding: 12px 15px;
    border: 0;
    outline: none;
    background: transparent;
    color: var(--fontColor);
    font-family: inherit;
    font-size: var(--text-sm);
    line-height: var(--leading-md);
    resize: none;
  }

  .gb-editor-input::placeholder {
    color: var(--greyFont);
  }

  /* 底部工具栏：左侧工具图标，右侧字数 + 登录 + 提交 */
  .gb-bar {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: var(--space-3);
    padding: 0 12px 10px 10px;
  }

  .gb-bar-start,
  .gb-bar-end {
    display: flex;
    align-items: center;
    gap: var(--space-2);
  }

  .gb-bar-end {
    gap: var(--space-3);
  }

  .gb-tool {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    width: 26px;
    height: 26px;
    padding: 0;
    border: 0;
    background: transparent;
    color: var(--greyFont);
    font-size: var(--text-xs);
    line-height: 1;
    cursor: pointer;
    transition: color 0.22s ease;
  }

  .gb-tool svg {
    width: 18px;
    height: 18px;
  }

  .gb-tool:hover {
    color: var(--themeBackground);
  }

  .gb-tool-owo {
    width: auto;
    padding: 0 4px;
    font-size: var(--text-sm);
    font-weight: 700;
    letter-spacing: 0.4px;
  }

  .gb-image-input {
    display: none;
  }

  .gb-owo {
    display: grid;
    grid-template-columns: repeat(3, minmax(0, 1fr));
    gap: 6px;
    max-height: 220px;
    overflow-y: auto;
  }

  .gb-owo-item {
    padding: 6px 4px;
    border: 0;
    border-radius: var(--radius-sm);
    background: transparent;
    color: var(--fontColor);
    font-size: var(--text-xs);
    line-height: 1.4;
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
    cursor: pointer;
  }

  .gb-owo-item:hover {
    background: var(--hoverBg);
    color: var(--themeBackground);
  }

  .gb-editor-count {
    color: var(--greyFont);
    font-size: var(--text-xs);
    line-height: var(--leading-xs);
    pointer-events: none;
    user-select: none;
    white-space: nowrap;
  }

  /* 登录按钮：与提交按钮同高，描边形态 */
  .gb-login-btn {
    box-sizing: border-box;
    height: 32px;
    padding: 0 14px;
    border: 1px solid var(--cardBorder);
    border-radius: var(--radius-sm);
    background: transparent;
    color: var(--fontColor);
    font-size: var(--text-xs);
    line-height: 1;
    cursor: pointer;
    transition: border-color 0.22s ease, color 0.22s ease;
  }

  .gb-login-btn:hover {
    border-color: var(--themeBackground);
    color: var(--themeBackground);
  }

  /* 提交按钮：实心主题色小按钮，尺寸与参考站一致（padding 9/15、12px 字号） */
  .gb-send {
    box-sizing: border-box;
    height: 32px;
    padding: 0 15px;
    border: 1px solid var(--themeBackground);
    border-radius: var(--radius-sm);
    background: var(--themeBackground);
    color: var(--ui-accent-contrast);
    font-size: var(--text-xs);
    line-height: 1;
    font-weight: 500;
    cursor: pointer;
    transition: opacity 0.22s ease, transform 0.18s ease;
  }

  .gb-send:hover {
    opacity: 0.88;
  }

  .gb-send:active {
    transform: scale(0.97);
  }

  /* ---------- 列表 ---------- */
  .gb-list {
    margin-top: var(--space-5);
  }

  .gb-list-head {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: var(--space-3);
    margin-bottom: var(--space-4);
  }

  .gb-count {
    color: var(--themeBackground);
    font-size: var(--text-lg);
    font-weight: 700;
    line-height: var(--leading-lg);
  }

  .gb-sort {
    display: flex;
    align-items: center;
    gap: 15px;
  }

  .gb-sort-item {
    padding: 0;
    border: 0;
    background: transparent;
    color: var(--greyFont);
    font-size: var(--text-xs);
    font-weight: 700;
    line-height: var(--leading-xs);
    cursor: pointer;
    transition: color 0.22s ease;
  }

  .gb-sort-item:hover {
    color: var(--themeBackground);
  }

  .gb-sort-item.__active {
    color: var(--themeBackground);
  }

  /* 单条留言：头像 + 正文列；顶层用底部分隔线 */
  .gb-item {
    display: flex;
    align-items: flex-start;
  }

  .gb-comments > .gb-item {
    margin-top: var(--space-4);
    padding-bottom: var(--space-4);
    border-bottom: 1px solid var(--cardBorder);
  }

  .gb-comments > .gb-item:first-child {
    margin-top: 0;
  }

  .gb-comments > .gb-item:last-child {
    padding-bottom: 0;
    border-bottom: none;
  }

  .gb-avatar-wrap {
    flex-shrink: 0;
    margin-right: var(--space-4);
  }

  .gb-avatar {
    display: flex;
    align-items: center;
    justify-content: center;
    width: 40px;
    height: 40px;
    overflow: hidden;
    /* 留言页头像统一圆形（输入区 / 主留言 / 子回复共用），图片 cover 避免变形 */
    border-radius: 50%;
    background: var(--subtleBg);
    color: var(--greyFont);
    font-size: var(--text-sm);
    line-height: 1;
    user-select: none;
  }

  .gb-avatar img {
    display: block;
    width: 100%;
    height: 100%;
    object-fit: cover;
  }

  /* 无头像时用统一的人像剪影，不用昵称首字（避免出现「匿」这类字样） */
  .gb-avatar-default {
    width: 62%;
    height: 62%;
    opacity: 0.55;
  }

  /* 可打开评论者卡片的头像：留言页与文章区交互一致 */
  .gb-avatar-cardable {
    cursor: pointer;
  }

  .gb-avatar-cardable .gb-avatar {
    transition: box-shadow 0.18s ease, transform 0.18s ease;
  }

  .gb-avatar-cardable:hover .gb-avatar {
    box-shadow: 0 0 0 2px rgba(15, 159, 145, 0.45);
    transform: translateY(-1px);
  }

  /* 楼中楼头像：参考站 26px，同样圆形 */
  .gb-avatar-sub {
    width: 26px;
    height: 26px;
    border-radius: 50%;
    font-size: var(--text-xs);
  }

  /* 子回复小头像上的角标按头像等比缩小，贴齐头像内缘，避免压住昵称与正文 */
  .gb-sub .msg-card-badge {
    width: 11px;
    height: 11px;
    border-width: 1.5px;
    right: 0;
    bottom: 0;
  }

  .gb-sub .msg-card-badge svg {
    width: 6px;
    height: 6px;
  }

  .gb-main {
    flex: 1 1 0;
    min-width: 0;
  }

  .gb-head {
    display: flex;
    align-items: flex-start;
    justify-content: space-between;
    gap: var(--space-3);
  }

  .gb-meta {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: 8px;
    min-width: 0;
  }

  /* ===== 徽章：沿用评论权重做前的留言页原样式（胶囊 + 图标 + 扫光），
     与文章页 Comment.vue 的 msg-card-* 保持一致，改动互不影响 ===== */
  .gb-avatar-wrap {
    position: relative;
  }

  /* 实名用户认证角标：头像右下角绿色圆 + 白色对勾 */
  .msg-card-badge {
    position: absolute;
    right: -2px;
    bottom: -2px;
    width: 16px;
    height: 16px;
    border-radius: 50%;
    background: #2ed573;
    border: 2px solid #fff;
    display: flex;
    align-items: center;
    justify-content: center;
    box-sizing: border-box;
    box-shadow: 0 1px 2px rgba(0, 0, 0, 0.15);
  }

  .msg-card-name {
    color: #0f766e;
    font-size: var(--text-sm);
    line-height: var(--leading-sm);
    font-weight: 700;
    word-break: break-all;
  }

  .msg-card-name-sub {
    font-size: var(--text-xs);
    line-height: var(--leading-xs);
  }

  html.dark .msg-card-name {
    color: #5eead4;
  }

  .msg-card-boss {
    --badge-sheen: rgba(255, 255, 255, 0.62);
    position: relative;
    display: inline-flex;
    align-items: center;
    gap: 3px;
    padding: 1px 7px;
    border: 1px solid rgba(230, 0, 18, 0.52);
    border-radius: var(--radius-pill);
    overflow: hidden;
    background: rgba(230, 0, 18, 0.18);
    color: rgb(230, 0, 18);
    font-size: var(--text-xs);
    font-weight: 600;
    line-height: 16px;
    user-select: none;
    box-shadow: 0 1px 3px rgba(230, 0, 18, 0.16);
  }

  /* 站点名称徽章：与主理人徽章同属主理人色系，底色与描边浅一档 */
  .msg-site-badge {
    --badge-sheen: rgba(255, 255, 255, 0.62);
    position: relative;
    display: inline-flex;
    align-items: center;
    gap: 3px;
    padding: 1px 7px;
    border: 1px solid rgba(230, 0, 18, 0.46);
    border-radius: var(--radius-pill);
    overflow: hidden;
    background: rgba(230, 0, 18, 0.12);
    color: rgb(230, 0, 18);
    font-size: var(--text-xs);
    font-weight: 600;
    line-height: 16px;
    white-space: nowrap;
    text-overflow: ellipsis;
    user-select: none;
    box-shadow: 0 1px 3px rgba(230, 0, 18, 0.12);
  }

  /* 正式会员徽章：中性灰档 */
  .msg-card-member {
    --badge-sheen: rgb(198, 207, 215);
    position: relative;
    display: inline-flex;
    align-items: center;
    gap: 3px;
    padding: 1px 7px;
    border: 1px solid rgba(90, 106, 122, 0.46);
    border-radius: var(--radius-pill);
    overflow: hidden;
    background: rgba(90, 106, 122, 0.14);
    color: rgb(54, 72, 88);
    font-size: var(--text-xs);
    font-weight: 600;
    line-height: 16px;
    user-select: none;
    box-shadow: 0 1px 3px rgba(54, 72, 88, 0.12);
  }

  .msg-card-member svg {
    color: rgb(54, 72, 88);
    filter: drop-shadow(0 0 1.92px rgba(54, 72, 88, 0.2));
  }

  /* 作者徽章：蓝色档，内边距随文字自适应 */
  .msg-card-author {
    --badge-sheen: rgb(150, 211, 255);
    position: relative;
    display: inline-flex;
    align-items: center;
    justify-content: center;
    gap: 2px;
    padding: 1px 8px;
    border: 1px solid color-mix(in srgb, var(--themeBackground) 46%, transparent);
    border-radius: var(--radius-pill);
    overflow: hidden;
    background: color-mix(in srgb, var(--themeBackground) 14%, transparent);
    color: rgb(23, 139, 192);
    font-size: var(--text-xs);
    font-weight: 600;
    line-height: 16px;
    white-space: nowrap;
    user-select: none;
    box-shadow: 0 1px 3px rgba(23, 139, 192, 0.12);
  }

  .msg-card-author svg {
    color: rgb(23, 139, 192);
    filter: drop-shadow(0 0 1.92px rgba(23, 139, 192, 0.2));
  }

  /* 管理员徽章：金色档 */
  .msg-card-admin {
    --badge-sheen: rgb(255, 224, 138);
    position: relative;
    display: inline-flex;
    align-items: center;
    gap: 3px;
    padding: 1px 7px;
    border: 1px solid rgba(232, 173, 37, 0.46);
    border-radius: var(--radius-pill);
    overflow: hidden;
    background: rgba(232, 173, 37, 0.14);
    color: rgb(150, 112, 20);
    font-size: var(--text-xs);
    font-weight: 600;
    line-height: 16px;
    user-select: none;
    box-shadow: 0 1px 3px rgba(150, 112, 20, 0.12);
  }

  .msg-card-admin svg {
    color: rgb(150, 112, 20);
    filter: drop-shadow(0 0 1.92px rgba(150, 112, 20, 0.2));
  }

  .msg-card-boss svg,
  .msg-site-badge svg {
    color: rgb(230, 0, 18);
    filter: drop-shadow(0 0 1.92px rgba(230, 0, 18, 0.25));
  }

  /* AI 站长：淡紫胶囊（昵称与徽章同色系） */
  .msg-card-name-ai {
    display: inline-block;
    max-width: 14em;
    padding: 0 9px;
    overflow: hidden;
    border: 1px solid #c3b9ff;
    border-radius: var(--radius-pill);
    background: #e5e2ff;
    color: #5c49c7 !important;
    -webkit-text-fill-color: #5c49c7;
    line-height: 1.35;
    white-space: nowrap;
    text-overflow: ellipsis;
    word-break: normal;
    vertical-align: middle;
  }

  .msg-card-ai {
    display: inline-flex;
    align-items: center;
    gap: 3px;
    padding: 1px 9px;
    border: 1px solid #c3b9ff;
    border-radius: var(--radius-pill);
    background: #e5e2ff;
    color: #5c49c7;
    font-size: var(--text-xs);
    font-weight: 600;
    line-height: 18px;
    white-space: nowrap;
    user-select: none;
  }

  html.dark .msg-card-name.msg-card-name-ai {
    border-color: #6e5fd0;
    background: #2b2456;
    color: #cfc7ff !important;
    -webkit-text-fill-color: #cfc7ff;
  }

  html.dark .msg-card-ai {
    border-color: #6e5fd0;
    background: #2b2456;
    color: #cfc7ff;
  }

  /* 置顶标识 */
  .msg-card-top-tag {
    padding: 1px 7px;
    border-radius: var(--radius-sm);
    background: #ef4444;
    color: #fff;
    font-size: var(--text-xs);
    font-weight: 600;
    line-height: 16px;
    user-select: none;
  }

  html.dark .msg-card-top-tag {
    background: #dc2626;
    color: #fff;
  }

  /* 主理人用户名跟随徽章色系并带流光 */
  .gb-meta:has(.msg-card-boss) .msg-card-name {
    color: transparent;
    -webkit-text-fill-color: transparent;
    background-image: linear-gradient(100deg,
      rgb(230, 0, 18) 0%,
      rgb(230, 0, 18) 42%,
      rgb(255, 255, 255) 50%,
      rgb(230, 0, 18) 58%,
      rgb(230, 0, 18) 100%);
    background-size: 250% 100%;
    background-repeat: no-repeat;
    background-position: 100% 0;
    -webkit-background-clip: text;
    background-clip: text;
    animation: gb-name-shimmer 3s linear infinite;
  }

  .gb-meta:has(.msg-card-author) .msg-card-name,
  .gb-meta:has(.msg-card-admin) .msg-card-name,
  .gb-meta:has(.msg-card-member) .msg-card-name {
    color: transparent;
    -webkit-text-fill-color: transparent;
    background-size: 250% 100%;
    background-repeat: no-repeat;
    background-position: 100% 0;
    -webkit-background-clip: text;
    background-clip: text;
    animation: gb-name-shimmer 3s linear infinite;
  }

  .gb-meta:has(.msg-card-author) .msg-card-name {
    background-image: linear-gradient(100deg,
      rgb(23, 139, 192) 0%,
      rgb(23, 139, 192) 42%,
      rgb(190, 226, 255) 50%,
      rgb(23, 139, 192) 58%,
      rgb(23, 139, 192) 100%);
  }

  .gb-meta:has(.msg-card-admin) .msg-card-name {
    background-image: linear-gradient(100deg,
      rgb(150, 112, 20) 0%,
      rgb(150, 112, 20) 42%,
      rgb(255, 224, 138) 50%,
      rgb(150, 112, 20) 58%,
      rgb(150, 112, 20) 100%);
  }

  .gb-meta:has(.msg-card-member) .msg-card-name {
    background-image: linear-gradient(100deg,
      rgb(54, 72, 88) 0%,
      rgb(54, 72, 88) 42%,
      rgb(198, 207, 215) 50%,
      rgb(54, 72, 88) 58%,
      rgb(54, 72, 88) 100%);
  }

  @keyframes gb-name-shimmer {
    0% {
      background-position: 100% 0;
    }
    100% {
      background-position: 0% 0;
    }
  }

  /* 徽章扫光：115deg 遮罩，颜色由 --badge-sheen 提供 */
  .msg-card-member::after,
  .msg-card-author::after,
  .msg-card-admin::after,
  .msg-card-boss::after,
  .msg-site-badge::after {
    content: '';
    position: absolute;
    inset: 0;
    border-radius: inherit;
    background: var(--badge-sheen);
    -webkit-mask-image: linear-gradient(115deg,
      transparent 42%,
      rgba(255, 255, 255, 0.5) 46%,
      #fff 48%,
      #fff 52%,
      rgba(255, 255, 255, 0.5) 54%,
      transparent 58%);
    mask-image: linear-gradient(115deg,
      transparent 42%,
      rgba(255, 255, 255, 0.5) 46%,
      #fff 48%,
      #fff 52%,
      rgba(255, 255, 255, 0.5) 54%,
      transparent 58%);
    -webkit-mask-size: 238% 100%;
    mask-size: 238% 100%;
    -webkit-mask-repeat: no-repeat;
    mask-repeat: no-repeat;
    -webkit-mask-position: 100% 0;
    mask-position: 100% 0;
    opacity: 0.55;
    pointer-events: none;
    animation: gb-badge-shimmer 3s linear 0s infinite;
  }

  @keyframes gb-badge-shimmer {
    0% {
      -webkit-mask-position: 100% 0;
      mask-position: 100% 0;
    }
    100% {
      -webkit-mask-position: 0% 0;
      mask-position: 0% 0;
    }
  }

  /* 深色模式：提亮各档徽章，与友链深色配色一致 */
  html.dark .msg-card-boss {
    border-color: rgba(255, 120, 130, 0.52);
    background: rgba(255, 120, 130, 0.18);
    color: rgb(255, 120, 130);
    box-shadow: 0 1px 3px rgba(255, 59, 74, 0.24);
  }

  html.dark .msg-site-badge {
    border-color: rgba(255, 59, 74, 0.46);
    background: rgba(255, 59, 74, 0.14);
    color: rgb(255, 120, 130);
    box-shadow: 0 1px 3px rgba(255, 59, 74, 0.18);
  }

  html.dark .msg-card-member {
    --badge-sheen: rgb(188, 197, 206);
    border-color: rgba(170, 178, 186, 0.46);
    background: rgba(170, 178, 186, 0.14);
    color: rgb(230, 232, 234);
    box-shadow: 0 1px 3px rgba(0, 0, 0, 0.18);
  }

  html.dark .msg-card-member svg {
    color: rgb(230, 232, 234);
    filter: drop-shadow(0 0 1.92px rgba(230, 232, 234, 0.2));
  }

  html.dark .msg-card-author {
    --badge-sheen: rgb(214, 240, 255);
    border-color: rgba(99, 179, 255, 0.46);
    background: rgba(99, 179, 255, 0.14);
    color: rgb(147, 205, 255);
    box-shadow: 0 1px 3px rgba(0, 0, 0, 0.18);
  }

  html.dark .msg-card-author svg {
    color: rgb(147, 205, 255);
    filter: drop-shadow(0 0 1.92px rgba(147, 205, 255, 0.2));
  }

  html.dark .msg-card-admin {
    --badge-sheen: rgb(255, 236, 186);
    border-color: rgba(232, 173, 37, 0.46);
    background: rgba(232, 173, 37, 0.14);
    color: rgb(240, 210, 140);
    box-shadow: 0 1px 3px rgba(0, 0, 0, 0.18);
  }

  html.dark .msg-card-admin svg {
    color: rgb(240, 210, 140);
    filter: drop-shadow(0 0 1.92px rgba(240, 210, 140, 0.2));
  }

  html.dark .msg-card-boss svg,
  html.dark .msg-site-badge svg {
    color: rgb(255, 120, 130);
    filter: drop-shadow(0 0 1.92px rgba(255, 120, 130, 0.25));
  }

  html.dark .gb-meta:has(.msg-card-boss) .msg-card-name {
    color: transparent;
    -webkit-text-fill-color: transparent;
    background-image: linear-gradient(100deg,
      rgb(255, 120, 130) 0%,
      rgb(255, 120, 130) 42%,
      rgb(255, 255, 255) 50%,
      rgb(255, 120, 130) 58%,
      rgb(255, 120, 130) 100%);
  }

  html.dark .gb-meta:has(.msg-card-author) .msg-card-name {
    color: transparent;
    -webkit-text-fill-color: transparent;
    background-image: linear-gradient(100deg,
      rgb(147, 205, 255) 0%,
      rgb(147, 205, 255) 42%,
      rgb(255, 255, 255) 50%,
      rgb(147, 205, 255) 58%,
      rgb(147, 205, 255) 100%);
  }

  html.dark .gb-meta:has(.msg-card-admin) .msg-card-name {
    color: transparent;
    -webkit-text-fill-color: transparent;
    background-image: linear-gradient(100deg,
      rgb(240, 210, 140) 0%,
      rgb(240, 210, 140) 42%,
      rgb(255, 255, 255) 50%,
      rgb(240, 210, 140) 58%,
      rgb(240, 210, 140) 100%);
  }

  html.dark .gb-meta:has(.msg-card-member) .msg-card-name {
    color: transparent;
    -webkit-text-fill-color: transparent;
    background-image: linear-gradient(100deg,
      rgb(230, 232, 234) 0%,
      rgb(230, 232, 234) 42%,
      rgb(255, 255, 255) 50%,
      rgb(230, 232, 234) 58%,
      rgb(230, 232, 234) 100%);
  }

  @media (prefers-reduced-motion: reduce) {
    .msg-card-member::after,
    .msg-card-author::after,
    .msg-card-admin::after,
    .msg-card-boss::after,
    .msg-site-badge::after {
      animation: none;
      opacity: 0;
    }

    .gb-meta:has(.msg-card-boss) .msg-card-name,
    .gb-meta:has(.msg-card-author) .msg-card-name,
    .gb-meta:has(.msg-card-admin) .msg-card-name,
    .gb-meta:has(.msg-card-member) .msg-card-name {
      animation: none;
    }
  }

  .gb-time {
    color: var(--greyFont);
    font-size: var(--text-xs);
    font-weight: 400;
    line-height: 18px;
    white-space: nowrap;
  }

  /* 右侧操作：点赞 / 回复图标 + 计数 */
  .gb-actions {
    display: flex;
    align-items: center;
    flex-shrink: 0;
    gap: var(--space-2);
  }

  .gb-action {
    display: inline-flex;
    align-items: center;
    gap: 4px;
    padding: 0;
    border: 0;
    background: transparent;
    color: var(--greyFont);
    font-size: var(--text-xs);
    line-height: 1;
    cursor: pointer;
    transition: color 0.22s ease;
  }

  .gb-action svg {
    width: 16px;
    height: 16px;
    flex-shrink: 0;
  }

  .gb-action:hover,
  .gb-action.__active {
    color: var(--themeBackground);
  }

  .gb-action-count {
    line-height: 1;
  }

  .gb-action-top {
    padding: 0 6px;
    border: 1px solid var(--cardBorder);
    border-radius: var(--radius-sm);
    line-height: 20px;
  }

  .gb-content {
    margin-top: var(--space-2);
    color: var(--fontColor);
    font-size: var(--text-md);
    line-height: var(--leading-md);
    word-break: break-word;
    overflow-wrap: anywhere;
  }

  .gb-content-sub {
    font-size: var(--text-sm);
    line-height: var(--leading-sm);
  }

  .gb-content :deep(img) {
    max-width: 100%;
    height: auto;
    vertical-align: middle;
  }

  .gb-reply-to {
    color: var(--themeBackground);
  }

  /* 地区 / 浏览器 / 系统：沿用评论区重做前的旧药丸样式（10px 灰字、浅底、细边框） */
  .gb-meta-ext {
    /* 统一基准字号，使 0.625em 正好落在 10px，与旧版一致 */
    font-size: 1rem;
    display: flex;
    align-items: center;
    flex-wrap: wrap;
    gap: 0.25em;
    margin-top: 0.35em;
    line-height: 1;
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

  html.dark .art-loc,
  html.dark .art-browser,
  html.dark .art-os {
    border-color: rgba(255, 255, 255, 0.1);
    background: rgba(255, 255, 255, 0.06);
    color: #94a3b8;
  }

  /* 行内回复输入 */
  .gb-reply-editor {
    display: flex;
    align-items: center;
    gap: var(--space-2);
    margin-top: var(--space-3);
  }

  .gb-reply-input {
    box-sizing: border-box;
    flex: 1 1 0;
    min-width: 0;
    height: 32px;
    padding: 0 12px;
    border: 1px solid var(--cardBorder);
    border-radius: var(--radius-sm);
    outline: none;
    background: var(--ui-card-bg);
    color: var(--fontColor);
    font-family: inherit;
    font-size: var(--text-sm);
    transition: border-color 0.22s ease;
  }

  .gb-reply-input::placeholder {
    color: var(--greyFont);
  }

  .gb-reply-input:focus {
    border-color: var(--themeBackground);
  }

  .gb-reply-cancel {
    padding: 0;
    border: 0;
    background: transparent;
    color: var(--greyFont);
    font-size: var(--text-xs);
    cursor: pointer;
  }

  .gb-reply-cancel:hover {
    color: var(--themeBackground);
  }

  /* 楼中楼：直接缩进到父级正文列（与参考站一致，不再额外左移） */
  .gb-replies {
    margin-top: var(--space-4);
  }

  .gb-sub + .gb-sub {
    margin-top: var(--space-4);
  }

  .gb-sub .gb-avatar-wrap {
    margin-right: var(--space-4);
  }

  .gb-replies-more {
    margin-top: var(--space-3);
    padding: 0;
    border: 0;
    background: transparent;
    color: var(--themeBackground);
    font-size: var(--text-xs);
    cursor: pointer;
  }

  /* 空状态 */
  .gb-empty {
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    min-height: 160px;
    color: var(--greyFont);
  }

  .gb-empty-icon {
    width: 32px;
    height: 32px;
    margin-bottom: var(--space-2);
    opacity: 0.6;
  }

  .gb-empty p {
    margin: 0;
    font-size: var(--text-sm);
  }

  /* 加载更多 */
  .gb-more {
    display: block;
    width: 100%;
    margin-top: var(--space-4);
    padding: 8px 12px;
    border: 1px solid var(--cardBorder);
    border-radius: var(--radius-sm);
    background: transparent;
    color: var(--themeBackground);
    font-size: var(--text-sm);
    cursor: pointer;
    transition: border-color 0.22s ease, background-color 0.22s ease;
  }

  .gb-more:hover:not(:disabled) {
    border-color: var(--themeBackground);
    background: var(--hoverBg);
  }

  .gb-more:disabled {
    color: var(--greyFont);
    cursor: default;
  }

  /* ---------- 移动端 ---------- */
  @media screen and (max-width: 768px) {
    .gb-body {
      padding: var(--space-4);
    }

    .gb-rules {
      padding: 14px var(--space-4);
    }

    .gb-avatar {
      width: 32px;
      height: 32px;
    }

    .gb-avatar-wrap {
      margin-right: var(--space-3);
    }

    /* 移动端字段行改为纵向堆叠，避免挤成一条 */
    .gb-fields {
      flex-direction: column;
    }

    .gb-field {
      height: 38px;
      padding: 0 12px;
    }

    .gb-field + .gb-field {
      border-left: 0;
      border-top: 1px solid var(--cardBorder);
    }

    .gb-editor-input {
      min-height: 96px;
      padding: 8px 12px;
    }

    .gb-count {
      font-size: var(--text-md);
      line-height: var(--leading-md);
    }

    .gb-content {
      font-size: var(--text-sm);
      line-height: var(--leading-sm);
    }

    .gb-avatar-sub {
      width: 24px;
      height: 24px;
    }

    /* 移动端小头像更小，角标再收一档 */
    .gb-sub .msg-card-badge {
      width: 10px;
      height: 10px;
      border-width: 1.5px;
    }

    .gb-sub .msg-card-badge svg {
      width: 5px;
      height: 5px;
    }
  }

  @media (prefers-reduced-motion: reduce) {
    .gb-editor-input,
    .gb-send,
    .gb-login-btn,
    .gb-tool,
    .gb-sort-item,
    .gb-action,
    .gb-more,
    .gb-reply-input {
      transition: none;
    }

    .gb-send:active {
      transform: none;
    }
  }
</style>

<!-- 表情面板传送到 body，需非 scoped 样式贴合评论区配色 -->
<style>
  .gb-emoji-popper.el-popper {
    box-sizing: border-box;
    max-width: calc(100vw - 24px);
    padding: 10px;
    border: 1px solid var(--cardBorder);
    border-radius: var(--radius-md);
    background: var(--ui-card-bg);
    box-shadow: var(--shadow-float);
  }

  .gb-emoji-popper .el-popper__arrow {
    display: none;
  }
</style>
