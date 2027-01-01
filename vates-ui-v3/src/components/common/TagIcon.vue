<template>
  <!-- 全站统一的「标签」图标：与侧栏标签卡标题同款（描边 tag + 圆孔），不带宽底/方框 -->
  <svg class="tag-glyph"
       :width="size"
       :height="size"
       viewBox="0 0 24 24"
       fill="none"
       stroke="currentColor"
       stroke-width="1.6"
       stroke-linecap="round"
       stroke-linejoin="round"
       aria-hidden="true">
    <path d="M20.6 13.3 13.3 20.6a2 2 0 0 1-2.8 0l-7.1-7.1a2 2 0 0 1-.6-1.5l.3-6a2 2 0 0 1 1.9-1.9l6-.3a2 2 0 0 1 1.5.6l7.1 7.1a2 2 0 0 1 0 2.8z"></path>
    <circle cx="8.2" cy="8.2" r="1.4"></circle>
  </svg>
</template>

<script>
/**
 * 标签占位图标：替换原来的「#」字符。
 * 尺寸由调用方传入（chips 12–13、页面标题 20），颜色随 currentColor。
 */
export default {
  name: "TagIcon",
  props: {
    size: {
      type: [Number, String],
      default: 13
    }
  }
};
</script>

<style scoped>
.tag-glyph {
  display: inline-block;
  flex: 0 0 auto;
  margin-right: 5px;
  vertical-align: -2px;
}
</style>
