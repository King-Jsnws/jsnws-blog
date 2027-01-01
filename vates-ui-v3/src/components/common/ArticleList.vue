<template>
  <div v-if="!$common.isEmpty(articleList)" class="recent-post-container">
    <div class="recent-post-item shadow-box background-opacity"
         v-for="(article, index) in articleList"
         :key="index"
         @click="$router.push({path: `/article/${article.slug || article.id}`})">
      <!-- 封面 -->
      <div class="recent-post-item-image" :class="{ leftImage: index % 2 !== 0, rightImage: index % 2 === 0 }">
        <div class="image-container">
          <el-image class="my-el-image"
                    lazy
                    :src="article.articleCover"
                    fit="cover">
            <template #error>
              <div class="image-slot myCenter" style="background-color: var(--lightGreen)">
                <div class="error-text">
                  <div>遇事不决，可问春风</div>
                </div>
              </div>
            </template>
          </el-image>
          <div class="transformCenter hasVideo" v-if="article.hasVideo">
            <svg viewBox="0 0 1024 1024" width="60" height="60">
              <path
                d="M514 114.3c-219.9 0-398.9 178.9-398.9 398.9 0.1 219.9 179 398.8 398.9 398.8 219.9 0 398.8-178.9 398.8-398.8S733.9 114.3 514 114.3z m173 421.9L437.1 680.5c-17.7 10.2-39.8-2.6-39.8-23V368.9c0-20.4 22.1-33.2 39.8-23L687 490.2c17.7 10.2 17.7 35.8 0 46z"
                fill="#0C0C0C"></path>
            </svg>
          </div>
        </div>
      </div>
      <div class="recent-post-item-post" :class="{ leftImage: index % 2 === 0, rightImage: index % 2 !== 0 }">
        <el-tooltip placement="top" effect="light">
          <template #content>
            <div>{{ article.articleTitle }}</div>
          </template>
          <h3 class="post-title">{{ article.articleTitle }}</h3>
        </el-tooltip>

        <!-- 信息 -->
        <div class="recent-post-desc">
          {{ article.articleContent }}
        </div>
        <!-- 底部整组：数据概览 + 分类标签 + 日期/字数/时长，统一贴卡片底部 -->
        <div class="post-bottom">
          <div class="post-stats-row">
          <span class="post-stat">
            <svg viewBox="0 0 1024 1024" width="14" height="14" style="vertical-align: -2px;">
              <path d="M14.656 512a497.344 497.344 0 1 0 994.688 0 497.344 497.344 0 1 0-994.688 0z"
                    fill="#FF0000"></path>
              <path
                d="M374.976 872.64c-48.299-100.032-22.592-157.44 14.421-211.37 40.448-58.966 51.115-117.611 51.115-117.611s31.659 41.386 19.115 106.005c56.149-62.72 66.816-162.133 58.325-200.405 127.317 88.746 181.59 281.002 108.181 423.381C1016 652.501 723.093 323.2 672.277 285.867c16.939 37.333 20.054 100.032-14.101 130.474-58.027-219.84-201.664-265.002-201.664-265.002 16.96 113.536-61.781 237.397-137.344 330.24-2.816-45.163-5.632-76.544-29.483-119.808-5.333 82.176-68.373 149.269-85.29 231.445-22.912 111.637 17.237 193.173 170.581 279.424z"
                fill="#FFFFFF"></path>
            </svg> {{ article.viewCount }} 热度
          </span>
          <span class="post-stat">
            <svg viewBox="0 0 1024 1024" width="14" height="14" style="vertical-align: -2px;">
              <path
                d="M113.834667 291.84v449.194667a29.013333 29.013333 0 0 0 28.842666 29.013333h252.928v90.453333l160.597334-90.453333h252.928a29.013333 29.013333 0 0 0 29.013333-29.013333V291.84a29.013333 29.013333 0 0 0-29.013333-29.013333h-665.6a29.013333 29.013333 0 0 0-29.696 29.013333z"
                fill="#FFDEAD"></path>
              <path
                d="M809.130667 262.826667h-665.6a29.013333 29.013333 0 0 0-28.842667 29.013333v40.106667a29.013333 29.013333 0 0 1 28.842667-29.013334h665.6a29.013333 29.013333 0 0 1 29.013333 29.013334V291.84a29.013333 29.013333 0 0 0-29.013333-29.013333z"
                fill="#FFF3DB"></path>
              <path
                d="M556.202667 770.048h252.928a29.013333 29.013333 0 0 0 29.013333-29.013333V362.837333s-59.733333 392.533333-724.309333 314.709334v63.488a29.013333 29.013333 0 0 0 28.842666 29.013333h253.098667v90.453333z"
                fill="#F2C182"></path>
              <path
                d="M619.008 632.32l101.888-35.157333-131.754667-76.117334 29.866667 111.274667zM891.904 148.992a61.44 61.44 0 0 0-84.138667 22.528l-19.968 34.133333 106.666667 61.610667 19.968-34.133333a61.781333 61.781333 0 0 0-22.528-84.138667z"
                fill="#69BAF9"></path>
              <path d="M775.338667 198.775467l131.669333 76.032-186.026667 322.218666-131.6864-76.032z"
                    fill="#F7FBFF"></path>
              <path
                d="M775.168 198.826667l-5.290667 9.216 59.221334 34.133333a34.133333 34.133333 0 0 1 12.458666 46.592l-139.946666 242.346667a34.133333 34.133333 0 0 1-46.762667 12.629333l-59.050667-34.133333-6.656 11.434666 88.746667 51.2L720.896 597.333333l186.026667-322.56z"
                fill="#D8E3F0"></path>
              <path
                d="M616.448 622.592l2.56 9.728 101.888-35.157333-44.885333-25.941334-59.562667 51.370667zM891.904 148.992c-1.024 0-2.218667-0.853333-3.242667-1.536A61.610667 61.610667 0 0 1 887.466667 204.8l-19.968 34.133333-73.728-42.496-5.12 8.704 106.666666 61.610667 19.968-34.133333a61.781333 61.781333 0 0 0-23.381333-83.626667z"
                fill="#599ED4"></path>
              <path
                d="M265.898667 417.621333H494.933333a17.066667 17.066667 0 1 0 0-34.133333H265.898667a17.066667 17.066667 0 1 0 0 34.133333zM265.898667 533.504H494.933333a17.066667 17.066667 0 0 0 0-34.133333H265.898667a17.066667 17.066667 0 0 0 0 34.133333z"
                fill="#3D3D63"></path>
              <path
                d="M959.488 354.645333a99.84 99.84 0 0 0-23.722667-127.488 78.677333 78.677333 0 0 0-142.848-64.170666l-11.605333 20.138666a17.066667 17.066667 0 0 0-20.821333 7.168l-32.085334 55.466667H142.677333a46.250667 46.250667 0 0 0-45.909333 46.08v449.194667a46.08 46.08 0 0 0 45.909333 46.08h236.032v73.386666a17.066667 17.066667 0 0 0 8.362667 14.848 17.066667 17.066667 0 0 0 8.704 2.218667 17.066667 17.066667 0 0 0 8.362667-2.218667l156.672-88.234666h248.32a46.08 46.08 0 0 0 46.08-46.08V398.677333L921.6 283.306667a17.066667 17.066667 0 0 0-4.266667-21.504l1.877334-3.413334a65.365333 65.365333 0 0 1 10.410666 79.189334l-53.077333 91.989333a56.832 56.832 0 0 0 20.821333 77.653333 17.066667 17.066667 0 0 0 24.234667-6.314666 17.066667 17.066667 0 0 0-6.997333-23.04 23.04 23.04 0 0 1-8.362667-31.061334z m-138.410667 386.389334a11.946667 11.946667 0 0 1-11.946666 11.946666H556.202667a17.066667 17.066667 0 0 0-8.362667 2.218667l-134.997333 76.117333v-61.269333a17.066667 17.066667 0 0 0-17.066667-17.066667H142.677333a11.946667 11.946667 0 0 1-11.776-11.946666V291.84a11.946667 11.946667 0 0 1 11.776-11.946667h565.930667L574.464 512a17.066667 17.066667 0 0 0-1.706667 12.970667L597.333333 615.253333H265.898667a17.066667 17.066667 0 1 0 0 34.133334h352.938666a17.066667 17.066667 0 0 0 5.802667 0l102.4-35.328a17.066667 17.066667 0 0 0 9.216-7.509334l85.333333-147.968z m-204.8-184.661334l63.829334 36.864-49.322667 17.066667z m206.848-170.666666v1.365333l-108.373333 186.709333-102.4-59.050666L781.482667 221.866667l102.4 59.050666z m76.458667-161.28L887.466667 244.224l-76.970667-44.373333 11.264-19.797334a44.544 44.544 0 1 1 77.141333 44.544z"
                fill="#3D3D63"></path>
            </svg> {{ article.commentCount }} 条评论
          </span>
          <span class="post-stat">
            <svg viewBox="0 0 1024 1024" width="14" height="14" style="vertical-align: -2px;">
              <path
                d="M510.671749 348.792894S340.102978 48.827055 134.243447 254.685563C-97.636714 486.565724 510.671749 913.435858 510.671749 913.435858s616.107079-419.070494 376.428301-658.749272c-194.095603-194.096626-376.428302 94.106308-376.428301 94.106308z"
                fill="#FF713C"></path>
              <path
                d="M510.666632 929.674705c-3.267417 0-6.534833-0.983397-9.326413-2.950192-16.924461-11.872399-414.71121-293.557896-435.220312-529.448394-5.170766-59.482743 13.879102-111.319341 56.643068-154.075121 51.043536-51.043536 104.911398-76.930113 160.095231-76.930114 112.524796 0 196.878996 106.48115 228.475622 153.195078 33.611515-45.214784 122.406864-148.20646 234.04343-148.20646 53.930283 0 105.46603 24.205285 153.210428 71.941496 45.063335 45.063335 64.954361 99.200326 59.133795 160.920016C935.306982 641.685641 536.758893 915.327952 519.80271 926.859589a16.205077 16.205077 0 0 1-9.136078 2.815116zM282.857183 198.75574c-46.25344 0-92.396363 22.682605-137.127124 67.413365-36.149315 36.157501-51.614541 78.120218-47.25321 128.291898 17.575284 202.089671 352.199481 455.119525 412.332023 499.049037 60.434417-42.86732 395.406538-289.147446 414.567947-492.458945 4.933359-52.344159-11.341303-96.465029-49.759288-134.88199-41.431621-41.423435-85.24243-62.424748-130.242319-62.424748-122.041544 0-220.005716 152.203494-220.989114 153.742547-3.045359 4.806469-8.53335 7.883551-14.101159 7.534603a16.257266 16.257266 0 0 1-13.736863-8.184403c-0.902556-1.587148-91.569532-158.081365-213.690893-158.081364z"
                fill="#885F44"></path>
            </svg> {{ article.likeCount }} 点赞
          </span>
          </div>
          <!-- 分类 标签：位于数据概览之后、底部信息之前 -->
          <MetaChips class="post-chips"
                     :sort="article.sort"
                     :labels="tagsOf(article)" />

          <!-- 底部：日期 / 字数 / 阅读时长 -->
          <div class="post-foot">
            <span class="foot-item">
              <svg viewBox="0 0 24 24" width="13" height="13" fill="currentColor" aria-hidden="true">
                <path d="M7 2h2v2h6V2h2v2h2a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2h2V2zm12 7H5v11h14V9zM7 11h4v4H7v-4z"></path>
              </svg>
              {{ article.createTime }}
            </span>
            <span class="foot-sep" aria-hidden="true"></span>
            <span class="foot-item">
              <svg viewBox="0 0 24 24" width="13" height="13" fill="currentColor" aria-hidden="true">
                <path d="M4 18a1 1 0 1 1 0-2h10a1 1 0 1 1 0 2H4zm0-5a1 1 0 1 1 0-2h16a1 1 0 1 1 0 2H4zm0-5a1 1 0 1 1 0-2h16a1 1 0 1 1 0 2H4z"></path>
              </svg>
              {{ wordCount(article) }} 字
            </span>
            <span class="foot-sep" aria-hidden="true"></span>
            <span class="foot-item">
              <svg viewBox="0 0 24 24" width="13" height="13" fill="currentColor" aria-hidden="true">
                <path d="M12 2a10 10 0 1 0 0 20 10 10 0 0 0 0-20zm1 11h-2V7h2zm0 6h-2v-2h2z"></path>
              </svg>
              {{ readMinutes(article) }} 分钟
            </span>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script>
  import MetaChips from "./MetaChips.vue";

  export default {
    components: {
      MetaChips
    },
    props: {
      articleList: {
        type: Array
      }
    },
    methods: {
      // 兼容 labels 数组与单个 label，保证多标签时逐一渲染
      tagsOf(article) {
        if (Array.isArray(article.labels) && article.labels.length > 0) {
          return article.labels;
        }
        return article.label ? [article.label] : [];
      },
      /** 粗略统计正文字数（去掉 markdown 符号与空白） */
      wordCount(article) {
        const text = (article.articleContent || '')
          .replace(/```[\s\S]*?```/g, '')
          .replace(/!\[[^\]]*\]\([^)]*\)/g, '')
          .replace(/\[[^\]]*\]\([^)]*\)/g, '')
          .replace(/[#>*`\-_~|]/g, '')
          .replace(/\s+/g, '');
        return text.length;
      },
      /** 按每分钟 400 字估算阅读时长，最少 1 分钟 */
      readMinutes(article) {
        return Math.max(1, Math.ceil(this.wordCount(article) / 400));
      }
    }
  }
</script>

<style scoped>
  .recent-post-container {
    /* 不再限制最大宽度：卡片列随中间主区域自适应铺满 */
    width: 100%;
    margin: 0;
  }

  .recent-post-container .recent-post-item:not(:last-child) {
    margin-bottom: var(--space-5);
  }

  .recent-post-item {
    height: 300px;
    position: relative;
    display: flex;
    flex-direction: row;
    user-select: none;
    cursor: pointer;
    overflow: hidden;
    border-radius: var(--radius-lg);
    animation: hideToShow 1s ease-in-out;
    /* 封面最大宽 = 卡片高度 × 16/9，保证 16:9 封面在宽屏下仍完整不被裁切 */
    --list-media-w: min(50%, 533px);
  }

  /* 浅色页面与卡片同为纯白，补一圈描边和卡面底色保持层次；深色主题保持原样 */
  html:not(.dark) .recent-post-item {
    border: var(--ui-card-border);
    background: var(--ui-card-bg);
  }

  .recent-post-item-image {
    width: var(--list-media-w);
    height: 100%;
    display: flex;
    align-items: center;
    background: #0a1220;
  }

  .recent-post-item-image :deep(.el-image__inner) {
    transition: all 1s;
  }

  .recent-post-item-image :deep(.el-image__inner):hover {
    transform: scale(1.2);
  }

  .leftImage {
    position: absolute;
    left: 0;
  }

  .rightImage {
    position: absolute;
    right: 0;
    text-align: right;
  }

  .recent-post-item-post {
    width: calc(100% - var(--list-media-w));
    height: 100%;
    display: flex;
    flex-direction: column;
    padding: var(--space-5) var(--space-6);
    text-align: left;
    overflow: hidden;
  }

  /* 标题：行首蓝色竖线，最多两行，超出以省略号收尾 */
  .recent-post-item-post h3.post-title {
    position: relative;
    flex: none;
    margin: 0;
    padding-left: 12px;
    font-size: var(--text-lg);
    line-height: var(--leading-lg);
    display: -webkit-box;
    -webkit-line-clamp: 2;
    -webkit-box-orient: vertical;
    overflow: hidden;
    word-break: break-word;
  }

  .recent-post-item-post h3.post-title::before {
    content: "";
    position: absolute;
    left: 0;
    top: 3px;
    bottom: 3px;
    width: 4px;
    border-radius: 2px;
    background-color: var(--themeBackground);
  }

  /* 分类与标签行：位于数据概览之后、底部信息之前 */
  .post-chips {
    flex: none;
    margin-top: 8px;
    max-width: 100%;
  }

  /* 底部整组：摘要之后留白，概览 / 标签 / 底部信息紧凑贴住卡片底边 */
  .post-bottom {
    order: 2;
    flex: none;
    margin-top: auto;
    display: flex;
    flex-direction: column;
    min-width: 0;
  }

  /* 摘要：两行截断 */
  .recent-post-desc {
    order: 1;
    flex: none;
    margin-top: 8px;
    font-size: var(--text-md);
    line-height: var(--leading-md);
    color: var(--greyFont);
    overflow: hidden;
    display: -webkit-box;
    -webkit-line-clamp: 2;
    -webkit-box-orient: vertical;
    word-break: break-word;
  }

  /* 数据概览：热度 / 评论 / 点赞 */
  .post-stats-row {
    flex: none;
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: 12px;
    margin-top: 8px;
    font-size: var(--text-xs);
    line-height: var(--leading-xs);
    color: var(--greyFont);
  }

  .post-stat {
    display: inline-flex;
    align-items: center;
    gap: 4px;
  }

  /* 底部：日期 / 字数 / 阅读时长 */
  .post-foot {
    flex: none;
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: 8px;
    padding-top: 8px;
    font-size: var(--text-xs);
    line-height: var(--leading-xs);
    color: var(--greyFont);
  }

  .foot-item {
    display: inline-flex;
    align-items: center;
    gap: 4px;
  }

  .foot-sep {
    flex: none;
    width: 1px;
    height: 10px;
    background-color: var(--lightGray);
  }

  .error-text {
    font-size: var(--text-lg);
    line-height: var(--leading-lg);
    letter-spacing: 8px;
    color: var(--white);
  }

  .image-container {
    position: relative;
    width: 100%;
    aspect-ratio: 16 / 9;
    overflow: hidden;
  }

  .hasVideo {
    padding: 0 20px;
    background: var(--maxMaxWhiteMask);
    border-radius: var(--radius-lg);
  }

  @media screen and (max-width: 700px) {
    .recent-post-item {
      /* 文字区内容较多，窄屏改为自适应高度，避免底部信息被裁切 */
      height: auto;
      position: unset;
      display: block;
      flex-direction: unset;
    }

    .recent-post-item-image {
      width: 100%;
      height: auto;
    }

    .leftImage {
      position: unset;
      left: unset;
    }

    .rightImage {
      position: unset;
      right: unset;
      text-align: unset;
    }

    .recent-post-item-post {
      width: 100%;
      min-height: 250px;
      position: relative;
      padding: var(--space-4) 20px;
    }

    .recent-post-desc {
      -webkit-line-clamp: 3;
    }
  }
</style>
