<template>
  <div>
    <div class="message-hero">
      <!-- 背景层：从后台随机背景中取图，保留原来的主题遮罩与 cover 铺满 -->
      <div class="message-background my-animation-hero-fade" aria-hidden="true" :style="backgroundStyle"></div>
      <!-- 输入框：发射按钮内嵌在胶囊右端，聚焦/有内容时淡入 -->
      <div class="message-in my-animation-hero-fade">
        <div class="message-input-wrap">
          <!-- 复用登录/注册页那套浮动标签：标签上浮压在上边框、缺口按标签宽度真实挖空 -->
          <FloatInput input-id="message-input"
                      v-model="messageContent"
                      label="留下点什么啦~">
            <input id="message-input"
                   class="message-input"
                   type="text"
                   v-model="messageContent"
                   @click="show = true"
                   @focus="show = true"
                   @input="onMessageInput"
                   @blur="onMessageBlur"
                   @keyup.enter="submitMessage"
                   maxlength="60"/>
          </FloatInput>
          <button class="message-send"
                  :class="{ 'is-visible': show }"
                  @mousedown.prevent
                  @click="submitMessage">发射
          </button>
        </div>
      </div>
      <!-- 弹幕 -->
      <div class="barrage-container">
        <Barrage :barrage-list="barrageList" :loop="true" />
      </div>
    </div>
    <div class="comment-wrap my-animation-slide-bottom">
      <div class="comment-content">
        <!-- 留言评论区：留言页专属组件（结构对齐参考站评论区），文章页仍用 CommentPanel，互不影响 -->
        <GuestbookPanel :source="$constant.source"
                        :userId="$constant.userId"/>
      </div>
      <MyFooter></MyFooter>
    </div>
  </div>
</template>

<script>
  import Barrage from "../components/common/Barrage.vue";
  import GuestbookPanel from "../components/comment/GuestbookPanel.vue";
  import FloatInput from "../components/common/FloatInput.vue";
  import MyFooter from "../components/common/MyFooter.vue";
  import { pickSiteBackground } from "../utils/siteBackground";

  export default {
    components: {
      Barrage,
      GuestbookPanel,
      FloatInput,
      MyFooter
    },
    data() {
      return {
        show: false,
        messageContent: "",
        // background: {"background": "url(" + this.$store.state.webInfo.backgroundImage + ") center center / cover no-repeat"},
        barrageList: []
      };
    },
    created() {
      // 弹幕层只取树洞数据；留言板的留言只在下方留言区展示，两者不混用
      this.getTreeHole();
    },
    computed: {
      // 留言页背景：与全站共用随机背景规则，保留原来的主题遮罩
      backgroundStyle() {
        const image = pickSiteBackground(this.$store.state.webInfo);
        return {
          background: "linear-gradient(var(--heroMask), var(--heroMask)), url(\"" + image + "\") center center / cover no-repeat"
        };
      }
    },
    methods: {
      getTreeHole() {
        // 弹幕只做氛围展示、没有列表交互：取第一页（较大 pageSize）即可，
        // 后端带 pageNum/pageSize 时返回 Page，不带参仍是数组，两种都兼容
        this.$http.get("/webInfo/listTreeHole", {pageNum: 1, pageSize: 100})
          .then((res) => {
            const payload = res ? res.data : null;
            const list = Array.isArray(payload)
              ? payload
              : (payload && Array.isArray(payload.records) ? payload.records : []);
            list.forEach(m => {
              this.barrageList.push({
                id: m.id,
                avatar: m.avatar,
                nickname: m.nickname,
                msg: m.message,
                time: Math.floor(Math.random() * 5 + 10)
              });
            });
          })
          .catch((error) => {
            this.$message({
              message: error.message,
              type: "error"
            });
          });
      },
      // 树洞输入框：有内容才显示内嵌的发射按钮
      onMessageInput() {
        this.show = this.messageContent.trim().length > 0;
      },
      // 失焦时若没有内容则收起按钮，避免空输入时按钮常驻
      onMessageBlur() {
        if (this.messageContent.trim() === "") {
          this.show = false;
        }
      },
      submitMessage() {
        if (this.messageContent.trim() === "") {
          this.$message({
            message: "你还没写呢~",
            type: "warning"
          });
          return;
        }

        let treeHole = {
          message: this.messageContent.trim()
        };

        if (!this.$common.isEmpty(this.$store.state.currentUser) && !this.$common.isEmpty(this.$store.state.currentUser.avatar)) {
          treeHole.avatar = this.$store.state.currentUser.avatar;
        }


        this.$http.post("/webInfo/saveTreeHole", treeHole)
          .then((res) => {
            this.$message({
              type: "success",
              message: "发送成功"
            });
            if (!this.$common.isEmpty(res.data)) {
              this.barrageList.push({
                id: res.data.id,
                avatar: res.data.avatar,
                nickname: res.data.nickname,
                msg: res.data.message,
                time: Math.floor(Math.random() * 5 + 10)
              });
            }
          })
          .catch((error) => {
            this.$message({
              message: error.message,
              type: "error"
            });
          });

        this.messageContent = "";
        this.show = false;
      }
    }
  }
</script>

<style scoped>

  /* 首屏背景区域：高度与背景层一致，作为 message-in 的定位参照 */
  .message-hero {
    position: relative;
    height: 100vh;
    height: 100dvh;
  }

  .message-background {
    position: fixed;
    top: 0;
    left: 0;
    width: 100vw;
    height: 100vh;
    height: 100dvh;
    z-index: -1;
    /* 与首页导航栏 ::before 完全一致：同一张 --toolbar 图、cover 居中 + 主题遮罩变量；
       末尾一层是首页默认背景图，静态资源前缀未配置时兜底，保证深浅模式下都有底图可读 */
    background: linear-gradient(var(--heroMask), var(--heroMask)),
                var(--toolbar, url('/images/home-default-bg.webp')) center center / cover no-repeat,
                url('/images/home-default-bg.webp') center center / cover no-repeat;
  }

  /* 贴在背景区域偏下位置：距下沿留出空隙，水平居中，随页面滚动而非固定悬浮 */
  .message-in {
    position: absolute;
    left: 50%;
    bottom: 70px;
    transform: translateX(-50%);
    color: var(--white);
    width: min(360px, calc(100% - 32px));
    z-index: 10;
  }

  /* 输入胶囊：保持原宽度（外层容器 70%），发射按钮绝对定位嵌在右端 */
  .message-input-wrap {
    position: relative;
    width: 70%;
    margin: 0 auto;
  }

  /* 浮动标签：复用 FloatInput 的结构与 mask 缺口，只按树洞胶囊的规格覆盖变量 */
  .message-input-wrap :deep(.float-field) {
    /* 胶囊端头：圆角取到高度一半，形成完整半圆 */
    --float-radius: 999px;
    /* 缺口起点让开左侧半圆（约为半高 + 余量），保证缺口落在平直的上边框段上 */
    --float-notch-left: 20px;
    --float-border-color: var(--white);
    --float-label-color: rgba(255, 255, 255, 0.92);
    --float-label-active-color: var(--white);
    --float-accent-color: var(--white);
    --float-margin-bottom: 0;
  }

  .message-input {
    display: block;
    box-sizing: border-box;
    width: 100%;
    outline: none;
    /* 边框交给 FloatInput 自绘（.float-border），原生边框会在标签处透出线 */
    border: none;
    border-radius: 999px;
    color: var(--white);
    background: var(--transparent);
    /* 左侧留出半圆端头的空间，文字不贴圆弧；右侧预留按钮空间，按钮出现时文字不被遮挡 */
    padding: 10px 72px 10px 26px;
  }

  /* 半透明浅色胶囊按钮：默认隐藏，聚焦/有内容时淡入 */
  .message-send {
    position: absolute;
    top: 50%;
    right: 4px;
    transform: translateY(-50%);
    padding: 6px 12px;
    /* 描边与圆角：1px 实线纯白、两端全圆角胶囊，底色与文字样式保持不变 */
    border: 1px solid #fff;
    border-radius: 999px;
    background: rgba(255, 255, 255, 0.26);
    box-shadow: 0 2px 5px rgba(0, 0, 0, 0.12), inset 0 1px 0 rgba(255, 255, 255, 0.22);
    color: var(--white);
    font-size: 14px;
    font-weight: 500;
    line-height: 20px;
    cursor: pointer;
    user-select: none;
    backdrop-filter: blur(6px);
    -webkit-backdrop-filter: blur(6px);
    opacity: 0;
    visibility: hidden;
    pointer-events: none;
    transition: opacity 0.22s ease, visibility 0.22s ease,
                border-color 0.22s ease, box-shadow 0.22s ease, background-color 0.22s ease;
  }

  .message-send.is-visible {
    opacity: 1;
    visibility: visible;
    pointer-events: auto;
  }

  /* 弹幕发射键不参与前台按钮统一：悬停只提亮底色，描边保持纯白，不做虚线描边与按压缩放 */
  .message-send:hover {
    border-color: #fff;
    background: rgba(255, 255, 255, 0.42);
  }

  .barrage-container {
    position: absolute;
    top: 50px;
    left: 0;
    right: 0;
    bottom: 0;
    /* 明确压在固定背景层（z-index: -1）之上，弹幕始终可见 */
    z-index: 2;
    height: calc(100% - 50px);
    width: 100%;
    user-select: none;
    overflow: hidden;
  }

  .comment-wrap {
    background: var(--ui-page-bg);
    position: absolute;
    top: 100vh;
    width: 100%;
  }

  .comment-content {
    box-sizing: border-box;
    width: var(--ui-page-inline);
    /* 留言页主栏沿用原布局宽度：居中 1008px，规则区与留言列表随主栏收窄 */
    max-width: 1008px;
    margin: 0 auto;
    padding: 40px var(--ui-page-gutter) var(--ui-page-bottom);
  }
</style>
