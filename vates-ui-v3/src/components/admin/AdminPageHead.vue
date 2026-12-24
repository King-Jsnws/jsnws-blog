<template>
  <div class="admin-page-head">
    <div class="admin-page-head__main">
      <h2>
        <span v-if="back" class="admin-page-head__back" @click="goBack">
          <el-icon><ArrowLeft/></el-icon>
        </span>
        {{ title }}
      </h2>
      <p v-if="desc">{{ desc }}</p>
      <div v-if="$slots.meta" class="admin-page-head__meta">
        <slot name="meta"/>
      </div>
    </div>
    <div v-if="$slots.actions" class="admin-page-head__actions">
      <slot name="actions"/>
    </div>
  </div>
</template>

<script>
  /**
   * 后台统一页头：标题 + 描述 + 右侧操作区。
   * 只承载展示，不包含任何业务逻辑；返回行为仅在传入 back 时提供。
   */
  export default {
    name: "AdminPageHead",
    props: {
      title: {
        type: String,
        default: ""
      },
      desc: {
        type: String,
        default: ""
      },
      // 传入路由字符串或 true：显示返回箭头，true 时回退到上一页
      back: {
        type: [Boolean, String],
        default: false
      }
    },
    emits: ["back"],
    methods: {
      goBack() {
        this.$emit("back");
        if (typeof this.back === "string") {
          this.$router.push({ path: this.back });
        } else if (window.history.length > 1) {
          this.$router.back();
        }
      }
    }
  }
</script>

<style scoped>
  .admin-page-head__back {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    width: 26px;
    height: 26px;
    margin-right: -4px;
    border-radius: var(--admin-radius-sm, 8px);
    color: var(--admin-text-secondary, #667085);
    cursor: pointer;
    transition: background-color 0.18s ease, color 0.18s ease;
  }

  .admin-page-head__back:hover {
    background: var(--admin-hover, #f1f5f9);
    color: var(--admin-primary, #4c6fff);
  }
</style>
