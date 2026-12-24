<template>
  <div class="admin-empty">
    <span class="admin-empty__icon">
      <el-icon>
        <component :is="icon"/>
      </el-icon>
    </span>
    <slot>
      <span v-if="title" class="admin-empty__title">{{ title }}</span>
      <span v-if="desc" class="admin-empty__desc">{{ desc }}</span>
    </slot>
    <div v-if="$slots.action" class="admin-empty__action">
      <slot name="action"/>
    </div>
  </div>
</template>

<script>
  /**
   * 后台统一空态：列表无数据、筛选无结果时使用。
   */
  export default {
    name: "AdminEmpty",
    props: {
      title: {
        type: String,
        default: "暂无数据"
      },
      desc: {
        type: String,
        default: ""
      },
      // 图标名或图标组件
      icon: {
        type: [String, Object, Function],
        default: "Box"
      }
    }
  }
</script>
